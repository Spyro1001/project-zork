package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.include.ResolvedSource;
import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.*;

import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SemanticModelTest {
    @TempDir Path root;

    private ResolvedSource source(String code) throws IOException {
        return SemanticFixtures.source(root,Map.of("test.zil",code));
    }

    private static Declaration declarationAt(ResolvedSource source,int i,DeclarationKind kind) {
        return declaration(kind,(FormNode)source.entryPoint().document().expressions().get(i),i);
    }

    private static SymbolReference referenceAt(ResolvedSource source,int i,SymbolDomain domain) {
        return reference(domain,source.entryPoint().document().expressions().get(i),i);
    }

    private static SemanticModel model(ResolvedSource source,List<Declaration> declarations, SymbolIndex index,
                                       List<ReferenceAnalysis> references) {
        return new SemanticModel(source,declarations,List.of(),index,references,List.of());
    }

    @Test void emptyModelRetainsAcceptedSourceAndIdentities() throws IOException {
        var source=source("");
        var model=model(source,List.of(),new SymbolIndex(Map.of()),List.of());
        var success=new SemanticAnalysisResult.Success(model);
        assertSame(source,model.source());
        assertSame(model,success.model());
        assertSame(source,success.source());
        assertSame(source.manifest(),success.manifest());
        assertEquals(source.identity(),success.identity());
        assertTrue(success.diagnostics().isEmpty());
    }

    @Test void completedModelSupportsAllOutcomesIncludingForwardReference() throws IOException {
        var source=source("A B C %<OTHER> <ROOM A> <ROOM B> <OBJECT B>");
        var a=declarationAt(source,4,DeclarationKind.ROOM);
        var b=declarationAt(source,5,DeclarationKind.ROOM);
        var c=declarationAt(source,6,DeclarationKind.OBJECT);
        var index=index(a,b,c);
        var group=index.group(key(SymbolDomain.ENTITY,"B")).orElseThrow();
        var reviewNode=source.entryPoint().document().expressions().get(3);
        var reviewExpression=new ReviewRequiredExpression(SourceProvenance.of(3,reviewNode),reviewNode,"reader evaluation");
        var refs=List.of(new ReferenceAnalysis(referenceAt(source,0,SymbolDomain.ENTITY),new ResolvedReference(a.symbols().getFirst())),
                new ReferenceAnalysis(referenceAt(source,1,SymbolDomain.ENTITY),new AmbiguousReference(group)),
                new ReferenceAnalysis(referenceAt(source,2,SymbolDomain.ENTITY),new UnresolvedReference()),
                new ReferenceAnalysis(new SymbolReference(SymbolDomain.ENTITY,Optional.empty(),reviewExpression),
                        new ReviewRequiredReference("reader evaluation")));
        var model=model(source,List.of(a,b,c),index,refs);
        assertEquals(List.of(a,b,c),model.declarations());
        assertSame(group,((AmbiguousReference)model.references().get(1).resolution()).candidates());
        assertEquals(refs,model.references());
    }

    @Test void multipleIncludeOccurrencesDoNotExpandDocumentsOrDeclarations() throws IOException {
        var source=SemanticFixtures.source(root,Map.of("test.zil","<INSERT-FILE \"Z\"> <INSERT-FILE \"A\"> <INSERT-FILE \"Z\">",
                "a.zil","<OBJECT SENSOR>", "z.zil","<ROOM SENSOR>", "unused.zil","<ROOM UNUSED>"));
        assertEquals(3,source.documents().size());
        assertEquals(3,source.occurrences().size());
        var z=declaration(DeclarationKind.ROOM,(FormNode)source.documents().get(1).document().expressions().getFirst(),0);
        var a=declaration(DeclarationKind.OBJECT,(FormNode)source.documents().get(2).document().expressions().getFirst(),0);
        var model=model(source,List.of(z,a),index(z,a),List.of());
        assertEquals(List.of("z.zil","a.zil"),model.declarations().stream().map(d -> d.provenance().span().sourcePath().value()).toList());
        assertEquals(2,model.symbolIndex().lookup(key(SymbolDomain.ENTITY,"SENSOR")).size());
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(a,z),index(a,z),List.of()));
    }

    @Test void inactiveAndMalformedCandidatesCannotEnterActiveIndex() throws IOException {
        var source=source(";<ROOM A> '<ROOM B> <ROOM>");
        var nodes=source.entryPoint().document().expressions();
        var a=(FormNode)((PrefixNode)nodes.get(0)).operand();
        var b=(FormNode)((PrefixNode)nodes.get(1)).operand();
        var c=(FormNode)nodes.get(2);
        var rejected=List.of(new DeclarationCandidate(DeclarationKind.ROOM,DeclarationContext.SUPPRESSED,SourceProvenance.of(0,a),a),
                new DeclarationCandidate(DeclarationKind.ROOM,DeclarationContext.DIRECTLY_QUOTED,SourceProvenance.of(1,b),b),
                new DeclarationCandidate(DeclarationKind.ROOM,DeclarationContext.ACTIVE_TOP_LEVEL,SourceProvenance.of(2,c),c));
        // This constructor-only fixture does not classify or diagnose the malformed header.
        var model=new SemanticModel(source,List.of(),rejected,new SymbolIndex(Map.of()),List.of(),List.of());
        assertEquals(rejected,model.unacceptedCandidates());
        assertTrue(model.symbolIndex().entries().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new SemanticModel(source,List.of(),List.of(rejected.getFirst(),rejected.getFirst()),new SymbolIndex(Map.of()),List.of(),List.of()));
        assertThrows(IllegalArgumentException.class, () -> new SemanticModel(source,List.of(),rejected.reversed(),new SymbolIndex(Map.of()),List.of(),List.of()));
    }

    @Test void errorFindingsPreventAuthoritativeModelPublication() throws IOException {
        var source=source("<ROOM>");
        var error=new SemanticDiagnostic(SemanticDiagnosticCode.INVALID_DECLARATION,"missing identifier",source.entryPoint().document().expressions().getFirst().span());
        assertThrows(IllegalArgumentException.class, () -> new SemanticModel(source,List.of(),List.of(),new SymbolIndex(Map.of()),List.of(),List.of(error)));
        var failure=new SemanticAnalysisResult.Failure(source,List.of(error));
        assertSame(source,failure.source());
        assertSame(error,failure.diagnostics().getFirst());
        assertEquals(source.identity(),failure.identity());
        assertThrows(IllegalArgumentException.class, () -> new SemanticAnalysisResult.Failure(source,List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticAnalysisResult.Success(null));
    }

    @Test void priorSourceAndWarningFindingsKeptAndSortIsStable() throws IOException {
        var source=source("A B");
        var nodes=source.entryPoint().document().expressions();
        var early=new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE,"one",nodes.getFirst().span());
        var tie=new SemanticDiagnostic(SemanticDiagnosticCode.UNSUPPORTED_REFERENCE,"two",nodes.getFirst().span());
        var late=new SemanticDiagnostic(SemanticDiagnosticCode.DUPLICATE_DECLARATION,"three",nodes.getLast().span());
        var supplied=new ArrayList<>(List.of(late,tie,early));
        var model=new SemanticModel(source,List.of(),List.of(),new SymbolIndex(Map.of()),List.of(),supplied);
        supplied.clear();
        assertEquals(List.of(tie,early,late),model.semanticDiagnostics());
        assertSame(tie,model.diagnostics().getFirst());
        assertThrows(UnsupportedOperationException.class, () -> model.semanticDiagnostics().clear());
        assertThrows(UnsupportedOperationException.class, () -> model.diagnostics().clear());
        assertThrows(IllegalArgumentException.class, () -> new SemanticAnalysisResult.Failure(source,model.semanticDiagnostics()));
    }

    @Test void foreignAndOutOfBoundsDiagnosticLocationsRejected() throws IOException {
        var source=source("A");
        for(var span:List.of(span("absent.zil",0,1),span("test.zil",0,2))) {
            var error=new SemanticDiagnostic(SemanticDiagnosticCode.INVALID_DECLARATION,"finding",span);
            assertThrows(IllegalArgumentException.class, () -> new SemanticAnalysisResult.Failure(source,List.of(error)));
        }
    }

    @Test void indexCannotOmitAddOrReorderCandidates() throws IOException {
        var source=source("<ROOM A> <OBJECT A> <ROOM B>");
        var a=declarationAt(source,0,DeclarationKind.ROOM);
        var b=declarationAt(source,1,DeclarationKind.OBJECT);
        var c=declarationAt(source,2,DeclarationKind.ROOM);
        var declarations=List.of(a,b,c);
        assertThrows(IllegalArgumentException.class, () -> model(source,declarations,index(a,c),List.of()));
        assertThrows(IllegalArgumentException.class, () -> model(source,declarations,index(b,a,c),List.of()));
        assertThrows(IllegalArgumentException.class, () -> model(source,declarations,index(c,a,b),List.of()));
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(a,b),index(a,b,c),List.of()));
    }

    @Test void duplicateIdentitiesAndContradictoryCandidateListsRejected() throws IOException {
        var source=source("<ROOM A>");
        var d=declarationAt(source,0,DeclarationKind.ROOM);
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(d,d),index(d),List.of()));
        assertThrows(IllegalArgumentException.class, () -> new SemanticModel(source,List.of(d),List.of(d.candidate()),index(d),List.of(),List.of()));
    }

    @ParameterizedTest @ValueSource(ints={1,2,100})
    void declarationCannotClaimNonexistentExpressionIndex(int i) throws IOException {
        var source=source("<ROOM A>");
        var d=declaration(DeclarationKind.ROOM,(FormNode)source.entryPoint().document().expressions().getFirst(),i);
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(d),index(d),List.of()));
    }

    @Test void declarationCannotClaimUnrelatedSourceOrForm() throws IOException {
        var source=source("<ROOM A>");
        var forged=declaration(DeclarationKind.ROOM,"<ROOM B>");
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(forged),index(forged),List.of()));
        var foreign=declaration(DeclarationKind.ROOM,(FormNode)document(new SourcePath("other.zil"),"<ROOM A>").expressions().getFirst(),0);
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(foreign),index(foreign),List.of()));
    }

    @Test void suppliedReferenceOutcomesMustAgreeWithCompleteIndex() throws IOException {
        var source=source("A B <ROOM A> <OBJECT A> <ROOM B>");
        var a=declarationAt(source,2,DeclarationKind.ROOM);
        var b=declarationAt(source,3,DeclarationKind.OBJECT);
        var c=declarationAt(source,4,DeclarationKind.ROOM);
        var declarations=List.of(a,b,c);
        var index=index(a,b,c);
        var ref=referenceAt(source,0,SymbolDomain.ENTITY);
        assertThrows(IllegalArgumentException.class, () -> model(source,declarations,index,List.of(new ReferenceAnalysis(ref,new ResolvedReference(a.symbols().getFirst())))));
        assertThrows(IllegalArgumentException.class, () -> model(source,declarations,index,List.of(new ReferenceAnalysis(ref,new UnresolvedReference()))));
        var key=ref.key().orElseThrow();
        var wrong=new AmbiguousReference(new SymbolCandidates(key,index.lookup(key).reversed()));
        assertThrows(IllegalArgumentException.class, () -> model(source,declarations,index,List.of(new ReferenceAnalysis(ref,wrong))));
        var unique=referenceAt(source,1,SymbolDomain.ENTITY);
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(a,b),index(a,b),List.of(new ReferenceAnalysis(unique,new ResolvedReference(c.symbols().getFirst())))));
    }

    @Test void referencesMustRetainSourceOrderAndValidProvenance() throws IOException {
        var source=source("A B");
        var a=new ReferenceAnalysis(referenceAt(source,0,SymbolDomain.ENTITY),new UnresolvedReference());
        var b=new ReferenceAnalysis(referenceAt(source,1,SymbolDomain.ENTITY),new UnresolvedReference());
        var index=new SymbolIndex(Map.of());
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(),index,List.of(b,a)));
        var foreign=reference(SymbolDomain.ENTITY,document(new SourcePath("elsewhere.zil"),"A").expressions().getFirst(),0);
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(),index,List.of(new ReferenceAnalysis(foreign,new UnresolvedReference()))));
    }

    @Test void aggregateDefensivelyCopiesEveryCollectionAndHasValueEquality() throws IOException {
        var source=source("A <ROOM A> ;<ROOM B>");
        var d=declarationAt(source,1,DeclarationKind.ROOM);
        var reference=new ReferenceAnalysis(referenceAt(source,0,SymbolDomain.ENTITY),new ResolvedReference(d.symbols().getFirst()));
        var inert=(FormNode)((PrefixNode)source.entryPoint().document().expressions().get(2)).operand();
        var candidate=new DeclarationCandidate(DeclarationKind.ROOM,DeclarationContext.SUPPRESSED,SourceProvenance.of(2,inert),inert);
        var ds=new ArrayList<>(List.of(d));
        var cs=new ArrayList<>(List.of(candidate));
        var refs=new ArrayList<>(List.of(reference));
        var model=new SemanticModel(source,ds,cs,index(d),refs,List.of());
        ds.clear();cs.clear();refs.clear();
        assertEquals(List.of(d),model.declarations());
        assertEquals(List.of(candidate),model.unacceptedCandidates());
        assertEquals(List.of(reference),model.references());
        assertThrows(UnsupportedOperationException.class, () -> model.declarations().clear());
        assertThrows(UnsupportedOperationException.class, () -> model.unacceptedCandidates().clear());
        assertThrows(UnsupportedOperationException.class, () -> model.references().clear());
        var independent=new SemanticModel(source,List.of(d),List.of(candidate),index(d),List.of(reference),List.of());
        assertEquals(independent,model);
        assertEquals(independent.hashCode(),model.hashCode());
        assertEquals(new SemanticAnalysisResult.Success(independent),new SemanticAnalysisResult.Success(model));
    }

    @Test void requiredAggregateAndFailureArgumentsRejectNulls() throws IOException {
        var source=source("");
        var index=new SymbolIndex(Map.of());
        assertThrows(NullPointerException.class, () -> new SemanticModel(null,List.of(),List.of(),index,List.of(),List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,null,List.of(),index,List.of(),List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,List.of(),null,index,List.of(),List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,List.of(),List.of(),null,List.of(),List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,List.of(),List.of(),index,null,List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,List.of(),List.of(),index,List.of(),null));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,Arrays.asList((Declaration)null),List.of(),index,List.of(),List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,List.of(),Arrays.asList((DeclarationCandidate)null),index,List.of(),List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,List.of(),List.of(),index,Arrays.asList((ReferenceAnalysis)null),List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticModel(source,List.of(),List.of(),index,List.of(),Arrays.asList((SemanticDiagnostic)null)));
        assertThrows(NullPointerException.class, () -> new SemanticAnalysisResult.Failure(null,List.of()));
        assertThrows(NullPointerException.class, () -> new SemanticAnalysisResult.Failure(source,null));
        assertThrows(NullPointerException.class, () -> new SemanticAnalysisResult.Failure(source,Arrays.asList((SemanticDiagnostic)null)));
    }
    @Test void snapshotRemainsUsableAfterPhysicalSourceDeletion() throws IOException {
        var source=source("A <ROOM A>");
        Files.delete(root.resolve("test.zil"));
        var declaration=declarationAt(source,1,DeclarationKind.ROOM);
        var reference=new ReferenceAnalysis(referenceAt(source,0,SymbolDomain.ENTITY),
                new ResolvedReference(declaration.symbols().getFirst()));
        var model=model(source,List.of(declaration),index(declaration),List.of(reference));
        assertSame(source,model.source());
        assertSame(declaration.sourceNode(),source.entryPoint().document().expressions().getLast());
    }

    @Test void forgedTopLevelReferenceCannotClaimOriginalSpan() throws IOException {
        var source=source("A");
        var forged=new ReferenceAnalysis(reference(SymbolDomain.ENTITY,"B"),new UnresolvedReference());
        assertThrows(IllegalArgumentException.class, () -> model(source,List.of(),new SymbolIndex(Map.of()),List.of(forged)));
    }

    @Test void duplicateHeavyReferencesShareCandidateGroupWithoutCopying() throws IOException {
        int count=1024;
        var source=source("ABOVE ".repeat(count)+"<DIRECTIONS "+"ABOVE ".repeat(count)+">");
        var declaration=declarationAt(source,count,DeclarationKind.DIRECTIONS);
        var index=index(declaration);
        var key=key(SymbolDomain.DIRECTION,"ABOVE");
        var group=index.group(key).orElseThrow();
        var refs=new ArrayList<ReferenceAnalysis>();
        for(int i=0;i<count;i++) {
            refs.add(new ReferenceAnalysis(referenceAt(source,i,SymbolDomain.DIRECTION),new AmbiguousReference(group)));
        }
        var model=model(source,List.of(declaration),index,refs);
        assertEquals(count,group.occurrences().size());
        assertEquals(count,model.references().size());
        for(var analysis:model.references()) {
            assertSame(group,((AmbiguousReference)analysis.resolution()).candidates());
        }
    }

    @Test void independentlyParsedEquivalentSnapshotsHaveEqualModelValues() throws IOException {
        var source=SemanticFixtures.source(root.resolve("first"),Map.of("test.zil","A <ROOM A>"));
        var other=SemanticFixtures.source(root.resolve("second"),Map.of("test.zil","A <ROOM A>"));
        var a=declarationAt(source,1,DeclarationKind.ROOM);
        var b=declarationAt(other,1,DeclarationKind.ROOM);
        var first=model(source,List.of(a),index(a),List.of(new ReferenceAnalysis(
                referenceAt(source,0,SymbolDomain.ENTITY),new ResolvedReference(a.symbols().getFirst()))));
        var second=model(other,List.of(b),index(b),List.of(new ReferenceAnalysis(
                referenceAt(other,0,SymbolDomain.ENTITY),new ResolvedReference(b.symbols().getFirst()))));
        assertNotSame(a.sourceNode(),b.sourceNode());
        assertEquals(first,second);
        assertEquals(first.hashCode(),second.hashCode());
    }
}
