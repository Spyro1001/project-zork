package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.syntax.*;
import com.acf.zork.parser.source.zil.lexer.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;

class SemanticValueTest {
    static Stream<Arguments> mappings() {
        return Stream.of(Arguments.of(DeclarationKind.ROOM, SymbolDomain.ENTITY),
                Arguments.of(DeclarationKind.OBJECT, SymbolDomain.ENTITY),
                Arguments.of(DeclarationKind.ROUTINE, SymbolDomain.ROUTINE),
                Arguments.of(DeclarationKind.GLOBAL, SymbolDomain.VARIABLE),
                Arguments.of(DeclarationKind.CONSTANT, SymbolDomain.CONSTANT),
                Arguments.of(DeclarationKind.DIRECTIONS, SymbolDomain.DIRECTION),
                Arguments.of(DeclarationKind.PROPDEF, SymbolDomain.PROPERTY_DEFAULT));
    }

    @ParameterizedTest @MethodSource("mappings")
    void approvedDomains(DeclarationKind kind, SymbolDomain domain) {
        assertSame(domain, kind.domain());
    }

    @Test void exactEnumInventory() {
        assertEquals(List.of("ROOM","OBJECT","ROUTINE","GLOBAL","CONSTANT","DIRECTIONS","PROPDEF"),
                Arrays.stream(DeclarationKind.values()).map(Enum::name).toList());
        assertEquals(List.of("ENTITY","ROUTINE","VARIABLE","CONSTANT","DIRECTION","PROPERTY_DEFAULT"),
                Arrays.stream(SymbolDomain.values()).map(Enum::name).toList());
    }

    @ParameterizedTest @ValueSource(strings={"A","a","A-B","A?","A!","a:b","  A "," ","A\\B","Å","Å","ß","İ","字","🧪"})
    void exactSpellingRetained(String spelling) {
        var name = new SymbolName(spelling);
        assertEquals(spelling, name.value());
        assertEquals(name, new SymbolName(new String(spelling)));
        assertEquals(name.hashCode(), new SymbolName(spelling).hashCode());
    }

    static Stream<Arguments> differingNames() {
        return Stream.of(Arguments.of("A","a"), Arguments.of("A"," A"), Arguments.of("A","A "),
                Arguments.of("Å","Å"), Arguments.of("ß","SS"), Arguments.of("I","ı"),
                Arguments.of("A:B","B"), Arguments.of("A\\B","AB"));
    }

    @ParameterizedTest @MethodSource("differingNames")
    void doesNotNormalize(String first, String second) {
        assertNotEquals(new SymbolName(first), new SymbolName(second));
        assertNotEquals(key(SymbolDomain.ENTITY, first), key(SymbolDomain.ENTITY, second));
    }

    static Stream<Arguments> domainPairs() {
        return Arrays.stream(SymbolDomain.values()).flatMap(a -> Arrays.stream(SymbolDomain.values()).map(b -> Arguments.of(a,b)));
    }

    @ParameterizedTest @MethodSource("domainPairs")
    void sameSpellingOnlyMatchesWithinDomain(SymbolDomain a, SymbolDomain b) {
        var left = key(a, "SENSOR");
        var right = key(b, "SENSOR");
        assertEquals(a == b, left.equals(right));
        if (a == b) assertEquals(left.hashCode(), right.hashCode());
    }

    @Test void emptyNameRejected() { assertThrows(IllegalArgumentException.class, () -> new SymbolName("")); }
    @Test void nullNameRejected() { assertThrows(NullPointerException.class, () -> new SymbolName(null)); }
    @Test void nullKeyNameRejected() { assertThrows(NullPointerException.class, () -> new SymbolKey(SymbolDomain.ENTITY, null)); }
    @Test void nullDomainRejected() { assertThrows(NullPointerException.class, () -> new SymbolKey(null, new SymbolName("A"))); }
    @Test void nullIdProvenanceRejected() { assertThrows(NullPointerException.class, () -> new DeclarationId(null)); }
    @Test void nullProvenanceSpanRejected() { assertThrows(NullPointerException.class, () -> new SourceProvenance(0, null)); }
    @Test void nullNodeRejected() { assertThrows(NullPointerException.class, () -> SourceProvenance.of(0, null)); }

    @ParameterizedTest @ValueSource(ints={-1,-2,Integer.MIN_VALUE})
    void invalidIndexRejected(int index) {
        assertThrows(IllegalArgumentException.class, () -> new SourceProvenance(index, span("test.zil",0,1)));
    }

    @ParameterizedTest @ValueSource(ints={0,1,10,Integer.MAX_VALUE})
    void provenancePreservesIndex(int index) {
        var atom = atom("A");
        var provenance = SourceProvenance.of(index, atom);
        assertEquals(index, provenance.expressionIndex());
        assertEquals(atom.span(), provenance.span());
        assertEquals(new DeclarationId(provenance), new DeclarationId(SourceProvenance.of(index, atom)));
    }

    @ParameterizedTest @ValueSource(ints={0,1,100})
    void zeroWidthOccurrenceRejected(int offset) {
        assertThrows(IllegalArgumentException.class, () -> new SourceProvenance(0, span("test.zil",offset,offset)));
    }

    @Test void occurrenceIdentityDistinguishesPathIndexAndSpan() {
        var base = new DeclarationId(new SourceProvenance(0, span("a.zil",0,3)));
        assertNotEquals(base, new DeclarationId(new SourceProvenance(0, span("b.zil",0,3))));
        assertNotEquals(base, new DeclarationId(new SourceProvenance(1, span("a.zil",0,3))));
        assertNotEquals(base, new DeclarationId(new SourceProvenance(0, span("a.zil",1,4))));
        assertNotEquals(base, new DeclarationId(new SourceProvenance(0, span("a.zil",0,4))));
    }

    @ParameterizedTest @EnumSource(DeclarationContext.class)
    void candidatePreservesContext(DeclarationContext context) {
        var form = form("<ROOM SENSOR>");
        var candidate = new DeclarationCandidate(DeclarationKind.ROOM, context, provenance(form), form);
        assertSame(form, candidate.sourceNode());
        assertEquals(context, candidate.context());
        assertEquals(new DeclarationId(provenance(form)), candidate.id());
    }

    @Test void candidateNullContracts() {
        var f = form("<ROOM A>");
        assertThrows(NullPointerException.class, () -> new DeclarationCandidate(null, DeclarationContext.ACTIVE_TOP_LEVEL, provenance(f), f));
        assertThrows(NullPointerException.class, () -> new DeclarationCandidate(DeclarationKind.ROOM, null, provenance(f), f));
        assertThrows(NullPointerException.class, () -> new DeclarationCandidate(DeclarationKind.ROOM, DeclarationContext.ACTIVE_TOP_LEVEL, null, f));
        assertThrows(NullPointerException.class, () -> new DeclarationCandidate(DeclarationKind.ROOM, DeclarationContext.ACTIVE_TOP_LEVEL, provenance(f), null));
    }

    @Test void candidateRejectsUnrelatedSpan() {
        var f = form("<ROOM A>");
        assertThrows(IllegalArgumentException.class, () -> new DeclarationCandidate(DeclarationKind.ROOM,
                DeclarationContext.ACTIVE_TOP_LEVEL, new SourceProvenance(0, span("other.zil",0,f.span().length())), f));
    }
}
