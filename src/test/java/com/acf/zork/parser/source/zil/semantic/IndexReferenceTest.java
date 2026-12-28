package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;

class IndexReferenceTest {
    @Test void duplicateMembersInSameDeclarationAreDistinctCandidates() {
        var d = declaration(DeclarationKind.DIRECTIONS, "<DIRECTIONS ABOVE ABOVE BELOW>");
        var index = index(d);
        var key = key(SymbolDomain.DIRECTION,"ABOVE");
        var group = index.group(key).orElseThrow();
        assertEquals(d.symbols().subList(0,2),group.occurrences());
        assertSame(group.occurrences(), index.lookup(key));
        var ambiguous = new AmbiguousReference(group);
        assertSame(group, ambiguous.candidates());
        assertEquals(List.of(key,key(SymbolDomain.DIRECTION,"BELOW")),List.copyOf(index.entries().keySet()));
    }

    @Test void roomAndObjectShareDomainButNotDeclarationIdentity() {
        var doc = document(PATH,"<ROOM SENSOR> <OBJECT SENSOR> <GLOBAL SENSOR 1>");
        var a = declaration(DeclarationKind.ROOM,(com.acf.zork.parser.source.zil.syntax.FormNode)doc.expressions().get(0),0);
        var b = declaration(DeclarationKind.OBJECT,(com.acf.zork.parser.source.zil.syntax.FormNode)doc.expressions().get(1),1);
        var c = declaration(DeclarationKind.GLOBAL,(com.acf.zork.parser.source.zil.syntax.FormNode)doc.expressions().get(2),2);
        var index = index(a,b,c);
        assertEquals(List.of(a.symbols().getFirst(),b.symbols().getFirst()),index.lookup(key(SymbolDomain.ENTITY,"SENSOR")));
        assertEquals(c.symbols(),index.lookup(key(SymbolDomain.VARIABLE,"SENSOR")));
        assertNotEquals(a.id(),b.id());
    }

    @ParameterizedTest @EnumSource(SymbolDomain.class)
    void emptyLookupIsImmutable(SymbolDomain domain) {
        var index=new SymbolIndex(Map.of());
        var key=key(domain,"MISSING");
        assertTrue(index.group(key).isEmpty());
        assertTrue(index.lookup(key).isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> index.lookup(key).add(direction("ABOVE")));
    }

    @ParameterizedTest @ValueSource(strings={"above","Above","ABOVE ","OTHER","ABOVE!"," ABOVE"})
    void lookupsDoNotNormalize(String spelling) {
        var d=declaration(DeclarationKind.DIRECTIONS,"<DIRECTIONS ABOVE>");
        assertTrue(index(d).lookup(key(SymbolDomain.DIRECTION,spelling)).isEmpty());
    }

    @Test void reviewRequiredSymbolNotAllowedInCandidateGroup() {
        var c=candidate(DeclarationKind.ROOM,form("<ROOM A>"),0);
        var s=symbol(c,1,SymbolEligibility.REVIEW_REQUIRED);
        assertThrows(IllegalArgumentException.class, () -> new SymbolCandidates(s.key(),List.of(s)));
        assertThrows(IllegalArgumentException.class, () -> new ResolvedReference(s));
        assertTrue(index(new Declaration(c,List.of(s),List.of())).lookup(s.key()).isEmpty());
    }

    @ParameterizedTest @EnumSource(value=SymbolDomain.class,names={"DIRECTION"},mode=EnumSource.Mode.EXCLUDE)
    void candidateGroupRejectsWrongDomain(SymbolDomain domain) {
        var s=direction("ABOVE");
        assertThrows(IllegalArgumentException.class, () -> new SymbolCandidates(key(domain,"ABOVE"),List.of(s)));
    }

    @ParameterizedTest @ValueSource(strings={"BELOW","above","Above"," ABOVE"})
    void candidateGroupRejectsWrongSpelling(String name) {
        var s=direction("ABOVE");
        assertThrows(IllegalArgumentException.class, () -> new SymbolCandidates(key(SymbolDomain.DIRECTION,name),List.of(s)));
    }

    @Test void groupRejectsEmptyDuplicateAndNulls() {
        var s=direction("ABOVE");
        assertThrows(IllegalArgumentException.class, () -> new SymbolCandidates(s.key(),List.of()));
        assertThrows(IllegalArgumentException.class, () -> new SymbolCandidates(s.key(),List.of(s,s)));
        assertThrows(NullPointerException.class, () -> new SymbolCandidates(null,List.of(s)));
        assertThrows(NullPointerException.class, () -> new SymbolCandidates(s.key(),null));
        assertThrows(NullPointerException.class, () -> new SymbolCandidates(s.key(),Arrays.asList((DeclaredSymbol)null)));
    }

    @Test void groupAndIndexDefensivelyCopyCollectionsAndViews() {
        var d=declaration(DeclarationKind.DIRECTIONS,"<DIRECTIONS ABOVE ABOVE>");
        var a=d.symbols().getFirst();
        var list=new ArrayList<>(d.symbols());
        var group=new SymbolCandidates(a.key(),list);
        var map=new LinkedHashMap<SymbolKey,SymbolCandidates>();
        map.put(a.key(),group);
        var index=new SymbolIndex(map);
        list.clear(); map.clear();
        assertEquals(d.symbols(),group.occurrences());
        assertSame(group,index.group(a.key()).orElseThrow());
        assertThrows(UnsupportedOperationException.class, () -> group.occurrences().clear());
        assertThrows(UnsupportedOperationException.class, () -> group.occurrences().set(0,a));
        assertThrows(UnsupportedOperationException.class, () -> group.occurrences().reversed().add(a));
        assertThrows(UnsupportedOperationException.class, () -> index.entries().put(a.key(),group));
        assertThrows(UnsupportedOperationException.class, () -> index.entries().clear());
        assertThrows(UnsupportedOperationException.class, () -> index.entries().keySet().remove(a.key()));
        assertThrows(UnsupportedOperationException.class, () -> index.entries().values().clear());
        assertThrows(UnsupportedOperationException.class, () -> index.entries().entrySet().iterator().next().setValue(group));
    }

    @Test void indexRejectsNullsMismatchedEntriesAndNullQueries() {
        var s=direction("ABOVE");
        var group=new SymbolCandidates(s.key(),List.of(s));
        var map=new LinkedHashMap<SymbolKey,SymbolCandidates>();
        map.put(null,group);
        assertThrows(NullPointerException.class, () -> new SymbolIndex(map));
        map.clear(); map.put(s.key(),null);
        assertThrows(NullPointerException.class, () -> new SymbolIndex(map));
        assertThrows(NullPointerException.class, () -> new SymbolIndex(null));
        map.clear(); map.put(key(SymbolDomain.DIRECTION,"BELOW"),group);
        assertThrows(IllegalArgumentException.class, () -> new SymbolIndex(map));
        var empty=new SymbolIndex(Map.of());
        assertThrows(NullPointerException.class, () -> empty.lookup(null));
        assertThrows(NullPointerException.class, () -> empty.group(null));
    }

    @Test void indexValueEqualityIncludesEncounterOrder() {
        var d=declaration(DeclarationKind.DIRECTIONS,"<DIRECTIONS ABOVE BELOW ABOVE>");
        var a=index(d);
        var b=index(declaration(DeclarationKind.DIRECTIONS,"<DIRECTIONS ABOVE BELOW ABOVE>"));
        assertEquals(a,b);
        assertEquals(a.hashCode(),b.hashCode());
        var reversed=new LinkedHashMap<SymbolKey,SymbolCandidates>();
        new ArrayList<>(a.entries().entrySet()).reversed().forEach(e -> reversed.put(e.getKey(),e.getValue()));
        assertNotEquals(a,new SymbolIndex(reversed));
        var above=key(SymbolDomain.DIRECTION,"ABOVE");
        var reversedMembers=new LinkedHashMap<>(a.entries());
        reversedMembers.put(above,new SymbolCandidates(above,a.lookup(above).reversed()));
        assertNotEquals(a,new SymbolIndex(reversedMembers));
    }

    @Test void outcomesAndReferenceOccurrenceAreSeparateValues() {
        var d=declaration(DeclarationKind.DIRECTIONS,"<DIRECTIONS ABOVE ABOVE>");
        var ref=reference(SymbolDomain.DIRECTION,"ABOVE");
        var one=new ReferenceAnalysis(ref,new ResolvedReference(d.symbols().getFirst()));
        var two=new ReferenceAnalysis(ref,new AmbiguousReference(index(d).group(ref.key().orElseThrow()).orElseThrow()));
        var three=new ReferenceAnalysis(ref,new UnresolvedReference());
        var four=new ReferenceAnalysis(ref,new ReviewRequiredReference("context requires review"));
        assertSame(ref,one.reference());
        assertSame(ref,two.reference());
        assertSame(ref,three.reference());
        assertSame(ref,four.reference());
        assertEquals(4,Set.of(one,two,three,four).size());
        assertEquals(three,new ReferenceAnalysis(reference(SymbolDomain.DIRECTION,"ABOVE"),new UnresolvedReference()));
        assertEquals(three.hashCode(),new ReferenceAnalysis(ref,new UnresolvedReference()).hashCode());
    }

    @Test void resolutionNullAndCardinalityContracts() {
        var s=direction("ABOVE");
        var ref=reference(SymbolDomain.DIRECTION,"ABOVE");
        assertThrows(NullPointerException.class, () -> new ResolvedReference(null));
        assertThrows(NullPointerException.class, () -> new AmbiguousReference(null));
        assertThrows(IllegalArgumentException.class, () -> new AmbiguousReference(new SymbolCandidates(s.key(),List.of(s))));
        assertThrows(NullPointerException.class, () -> new ReviewRequiredReference(null));
        assertThrows(NullPointerException.class, () -> new ReferenceAnalysis(null,new UnresolvedReference()));
        assertThrows(NullPointerException.class, () -> new ReferenceAnalysis(ref,null));
    }

    @ParameterizedTest @ValueSource(strings={""," ","\t","\n"})
    void reviewReasonCannotBeBlank(String value) {
        assertThrows(IllegalArgumentException.class, () -> new ReviewRequiredReference(value));
    }

    @ParameterizedTest @EnumSource(value=SymbolDomain.class,names={"DIRECTION"},mode=EnumSource.Mode.EXCLUDE)
    void resolutionCannotCarryWrongDomain(SymbolDomain domain) {
        var d=declaration(DeclarationKind.DIRECTIONS,"<DIRECTIONS ABOVE ABOVE>");
        var ref=reference(domain,"ABOVE");
        assertThrows(IllegalArgumentException.class, () -> new ReferenceAnalysis(ref,new ResolvedReference(d.symbols().getFirst())));
        assertThrows(IllegalArgumentException.class, () -> new ReferenceAnalysis(ref,new AmbiguousReference(index(d).group(d.symbols().getFirst().key()).orElseThrow())));
    }

    @ParameterizedTest @ValueSource(strings={"above","OTHER","Above"})
    void resolutionCannotCarryWrongName(String name) {
        var d=declaration(DeclarationKind.DIRECTIONS,"<DIRECTIONS ABOVE ABOVE>");
        var ref=reference(SymbolDomain.DIRECTION,name);
        assertThrows(IllegalArgumentException.class, () -> new ReferenceAnalysis(ref,new ResolvedReference(d.symbols().getFirst())));
        assertThrows(IllegalArgumentException.class, () -> new ReferenceAnalysis(ref,new AmbiguousReference(index(d).group(d.symbols().getFirst().key()).orElseThrow())));
    }

    @Test void namedReferenceMustMatchExactSourceAndNullsRejected() {
        var r=reference(SymbolDomain.ENTITY,"A");
        assertThrows(IllegalArgumentException.class, () -> new SymbolReference(SymbolDomain.ENTITY,Optional.of(new SymbolName("a")),r.expression()));
        assertThrows(NullPointerException.class, () -> new SymbolReference(null,r.name(),r.expression()));
        assertThrows(NullPointerException.class, () -> new SymbolReference(r.domain(),null,r.expression()));
        assertThrows(NullPointerException.class, () -> new SymbolReference(r.domain(),r.name(),null));
    }

    @Test void unsupportedComputedReferenceDoesNotNeedSyntheticName() {
        var f=form("<COMPUTE>");
        var r=new SymbolReference(SymbolDomain.ENTITY,Optional.empty(),new ComputedExpression(provenance(f),f));
        assertTrue(r.key().isEmpty());
        assertSame(f,r.expression().sourceNode());
        assertThrows(IllegalArgumentException.class, () -> new ReferenceAnalysis(r,new UnresolvedReference()));
        assertInstanceOf(ReviewRequiredReference.class,new ReferenceAnalysis(r,new ReviewRequiredReference("computed")).resolution());
        var named=new SymbolReference(SymbolDomain.DIRECTION,Optional.of(new SymbolName("ABOVE")),r.expression());
        assertThrows(IllegalArgumentException.class, () -> new ReferenceAnalysis(named,new ResolvedReference(direction("ABOVE"))));
    }
}
