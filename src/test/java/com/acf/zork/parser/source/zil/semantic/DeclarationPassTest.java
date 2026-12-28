package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.FormNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;

class DeclarationPassTest {
    @TempDir Path root;

    @ParameterizedTest @EnumSource(DeclarationKind.class)
    void realPassRecognizesEveryCategory(DeclarationKind kind) throws Exception {
        String tail = switch (kind) {
            case ROOM, OBJECT -> " (SIZE 4)";
            case ROUTINE -> " () <CALL>";
            case GLOBAL, CONSTANT, PROPDEF -> " 1";
            case DIRECTIONS -> " B A";
        };
        var src = source(root, Map.of("test.zil", "<" + kind + " ;NOTE A" + tail + ">"));
        var result = new DeclarationPass().analyze(src);
        assertTrue(result.successful());
        var declaration = result.declarations().getFirst();
        assertEquals(kind, declaration.kind());
        assertSame(src.documents().getFirst().document().expressions().getFirst(), declaration.sourceNode());
        assertEquals(kind == DeclarationKind.DIRECTIONS ? List.of("A","B","A") : List.of("A"),
                declaration.symbols().stream().map(s -> s.name().value()).toList());
        for (var symbol : declaration.symbols()) {
            assertEquals(kind.domain(),symbol.domain());
            assertTrue(result.symbolIndex().orElseThrow().lookup(symbol.key()).stream().anyMatch(s -> s == symbol));
        }
        assertEquals(1,result.candidatesExamined());
        assertTrue(declaration.properties().isEmpty());
    }

    @Test void sourceGraphOrderIdentityAndConservation() throws Exception {
        var src = source(root, Map.of(
                "test.zil", "<ROOM R> <INSERT-FILE \"zeta\"> <GLOBAL G 1> <INSERT-FILE \"alpha\"> <INSERT-FILE \"zeta\"> <OBJECT X>",
                "zeta.zil", "<ROOM X> <INSERT-FILE \"shared\"> ;<ROOM INERT> <ROUTINE X ()>",
                "shared.zil", "<DIRECTIONS A A B>",
                "alpha.zil", "<INSERT-FILE \"shared\"> <OBJECT X> <CONSTANT G 2>",
                "unreferenced.zil", "<OBJECT NEVER>"));
        var result = new DeclarationPass().analyze(src);
        assertTrue(result.successful());
        assertTrue(result.traversalComplete());
        assertSame(src,result.source());
        assertEquals(List.of("test.zil","test.zil","test.zil","zeta.zil","zeta.zil","shared.zil","alpha.zil","alpha.zil"),
                result.declarations().stream().map(d -> d.provenance().span().sourcePath().value()).toList());
        assertEquals(List.of(0,2,5,0,3,0,1,2),
                result.declarations().stream().map(d -> d.provenance().expressionIndex()).toList());
        assertEquals(List.of(DeclarationKind.ROOM,DeclarationKind.GLOBAL,DeclarationKind.OBJECT,DeclarationKind.ROOM,
                DeclarationKind.ROUTINE,DeclarationKind.DIRECTIONS,DeclarationKind.OBJECT,DeclarationKind.CONSTANT),
                result.declarations().stream().map(Declaration::kind).toList());
        assertEquals(9,result.candidatesExamined());
        assertEquals(1,result.unacceptedCandidates().size());
        assertEquals(2,result.unacceptedCandidates().getFirst().provenance().expressionIndex());
        assertEquals("zeta.zil",result.unacceptedCandidates().getFirst().provenance().span().sourcePath().value());
        var index = result.symbolIndex().orElseThrow();
        assertEquals(List.of(key(SymbolDomain.ENTITY,"R"), key(SymbolDomain.VARIABLE,"G"),key(SymbolDomain.ENTITY,"X"),
                key(SymbolDomain.ROUTINE,"X"),key(SymbolDomain.DIRECTION,"A"),key(SymbolDomain.DIRECTION,"B"),
                key(SymbolDomain.CONSTANT,"G")),List.copyOf(index.entries().keySet()));
        assertEquals(List.of("test.zil","zeta.zil","alpha.zil"),
                index.lookup(key(SymbolDomain.ENTITY,"X")).stream().map(s -> s.provenance().span().sourcePath().value()).toList());
        assertEquals(2,index.lookup(key(SymbolDomain.DIRECTION,"A")).size());
        assertTrue(index.lookup(key(SymbolDomain.ENTITY,"NEVER")).isEmpty());
        assertEquals(10,index.entries().values().stream().mapToInt(g -> g.occurrences().size()).sum());
        var seen = new HashSet<SourceProvenance>();
        for (var d : result.declarations()) {
            var form = (FormNode)src.document(d.provenance().span().sourcePath()).orElseThrow().document()
                    .expressions().get(d.provenance().expressionIndex());
            assertSame(form,d.sourceNode());
            assertTrue(d.properties().isEmpty());
            for (var s : d.symbols()) {
                assertTrue(seen.add(s.provenance()));
                assertTrue(form.children().stream().anyMatch(node -> node == s.sourceNode()));
                assertTrue(index.lookup(s.key()).stream().anyMatch(symbol -> symbol == s));
            }
        }
        assertEquals(10,seen.size());
        assertEquals(List.of("alpha.zil","shared.zil","zeta.zil"),
                result.semanticDiagnostics().stream().map(d -> d.span().sourcePath().value()).toList());
        assertTrue(result.semanticDiagnostics().stream().allMatch(d -> d.code() == SemanticDiagnosticCode.DUPLICATE_DECLARATION));
        for (var prior : src.diagnostics()) assertTrue(result.diagnostics().stream().anyMatch(d -> d == prior));
        assertThrows(UnsupportedOperationException.class,result.declarations()::clear);
        assertThrows(UnsupportedOperationException.class,result.unacceptedCandidates()::clear);
        assertThrows(UnsupportedOperationException.class,result.semanticDiagnostics()::clear);
    }

    @Test void noReacquisitionAfterResolution() throws Exception {
        var src = source(root,Map.of("test.zil","<INSERT-FILE \"part\"> <OBJECT A>","part.zil","<ROOM B>"));
        var pass = new DeclarationPass();
        var expected = pass.analyze(src);
        Files.delete(root.resolve("test.zil"));
        Files.writeString(root.resolve("part.zil"), "invalid changed data");
        assertEquals(expected,pass.analyze(src));
        assertSame(src,expected.source());
    }

    @Test void errorsDisallowIndexYetRetainIndependentSiblings() throws Exception {
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",
                "<DIRECTIONS A B 42> <ROOM X> <GLOBAL 42> <OBJECT X> <ROUTINE Y 3> <CONSTANT Z 1>")));
        assertFalse(result.successful());
        assertTrue(result.traversalComplete());
        assertTrue(result.symbolIndex().isEmpty());
        assertEquals(6,result.candidatesExamined());
        assertEquals(3,result.declarations().size());
        assertEquals(3,result.unacceptedCandidates().size());
        assertEquals(List.of(SemanticDiagnosticCode.INVALID_DECLARATION,SemanticDiagnosticCode.INVALID_DECLARATION,
                SemanticDiagnosticCode.DUPLICATE_DECLARATION,SemanticDiagnosticCode.INVALID_DECLARATION),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

    @Test void nonCandidatesDoNotInventDeclarations() throws Exception {
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",
                "A \"<ROOM A>\" (ROOM A) <room A> <UNKNOWN B> <>")));
        assertTrue(result.successful());
        assertEquals(0,result.candidatesExamined());
        assertTrue(result.symbolIndex().orElseThrow().entries().isEmpty());
        assertTrue(result.semanticDiagnostics().isEmpty());
    }

    @Test void invalidNullContractsAndUnsuccessfulPublication() throws Exception {
        var pass = new DeclarationPass();
        var src = source(root,Map.of("test.zil",""));
        assertThrows(NullPointerException.class,() -> pass.analyze(null));
        assertThrows(NullPointerException.class,() -> pass.analyze(src,null));
        var ok = pass.analyze(src);
        assertThrows(IllegalArgumentException.class,() -> new DeclarationPassResult(src,List.of(),List.of(),
                java.util.Optional.empty(),List.of(),0,true));
        assertThrows(IllegalArgumentException.class,() -> new DeclarationPassResult(src,List.of(),List.of(),
                ok.symbolIndex(),List.of(),0,false));
        assertThrows(IllegalArgumentException.class,() -> new DeclarationPassResult(src,List.of(),List.of(),
                ok.symbolIndex(),List.of(),1,true));
    }
}
