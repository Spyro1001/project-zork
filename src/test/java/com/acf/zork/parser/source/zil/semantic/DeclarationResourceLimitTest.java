package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;

class DeclarationResourceLimitTest {
    @TempDir Path root;

    static Stream<Arguments> negativeLimits() {
        return Stream.of(Arguments.of(-1L,0,0,0),Arguments.of(0L,-1,0,0),
                Arguments.of(0L,0,-1,0),Arguments.of(0L,0,0,-1));
    }

    @ParameterizedTest @MethodSource("negativeLimits")
    void negativeLimitRejected(long traversal,int candidates,int symbols,int diagnostics) {
        assertThrows(IllegalArgumentException.class,() -> new DeclarationLimits(traversal,candidates,symbols,diagnostics));
    }

    private void exhausted(DeclarationPassResult result, String message, int offset) {
        assertFalse(result.successful());
        assertTrue(result.symbolIndex().isEmpty());
        var failures = result.semanticDiagnostics().stream().filter(d -> d.code()==SEMANTIC_RESOURCE_LIMIT_EXCEEDED).toList();
        assertEquals(1,failures.size());
        assertEquals(message,failures.getFirst().message());
        assertEquals(offset,failures.getFirst().span().start().offset());
    }

    @ParameterizedTest @ValueSource(ints={0,1,2,3})
    void candidateBudgetIncludesInertAndMalformed(int limit) throws Exception {
        String text = ";<ROOM> '<OBJECT A> <GLOBAL>";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",text)),
                new DeclarationLimits(100,limit,10,10));
        assertEquals(Math.min(limit,3),result.candidatesExamined());
        if (limit < 3) {
            exhausted(result,"Declaration candidate budget exhausted",switch(limit){case 0 -> 1;case 1 -> text.indexOf("<OBJECT");default -> text.indexOf("<GLOBAL");});
            assertFalse(result.traversalComplete());
        } else {
            assertTrue(result.traversalComplete());
            assertEquals(1,result.semanticDiagnostics().size());
            assertEquals(INVALID_DECLARATION,result.semanticDiagnostics().getFirst().code());
        }
    }

    @ParameterizedTest @ValueSource(ints={0,1,2,3,4})
    void symbolBudgetIsAtomicAndCountsReviewRequired(int limit) throws Exception {
        String text = "<DIRECTIONS A B!-X C>";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",text)),
                new DeclarationLimits(100,10,limit,10));
        assertEquals(1,result.candidatesExamined());
        if (limit < 3) {
            exhausted(result,"Declared symbol budget exhausted",switch(limit){case 0 -> 12;case 1 -> 14;default -> 19;});
            assertTrue(result.declarations().isEmpty());
            assertEquals(1,result.unacceptedCandidates().size());
        } else {
            assertTrue(result.successful());
            assertEquals(3,result.declarations().getFirst().symbols().size());
            assertEquals(2,result.symbolIndex().orElseThrow().entries().size());
        }
    }

    @ParameterizedTest @ValueSource(ints={0,1,2,3})
    void diagnosticBudgetIncludesDuplicatePhase(int limit) throws Exception {
        String text = "<ROOM X> <ROOM X> <OBJECT X> <ROOM A!-B>";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",text)),
                new DeclarationLimits(100,10,10,limit));
        if (limit < 3) {
            exhausted(result,"Semantic diagnostic budget exhausted",switch(limit){case 0 -> text.indexOf("A!-B");case 1 -> 15;default -> 26;});
            assertEquals(limit+1,result.semanticDiagnostics().size());
            assertEquals(limit>0,result.traversalComplete());
        } else assertTrue(result.successful());
    }

    @ParameterizedTest @ValueSource(longs={0,8,9,10})
    void traversalChargeIncludesDocumentUnit(long limit) throws Exception {
        String text = "<ROOM A>";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",text)),
                new DeclarationLimits(limit,10,10,10));
        if (limit<text.length()+1) {
            exhausted(result,"Declaration traversal budget exhausted",0);
            assertEquals(0,result.candidatesExamined());
        } else assertTrue(result.successful());
    }

    @Test void zeroCandidateSymbolDiagnosticBudgetsAllowEmptyAndNoncandidateDocuments() throws Exception {
        var src = source(root,Map.of("test.zil","<INSERT-FILE \"empty\">", "empty.zil",""));
        long units = src.documents().stream().mapToLong(d -> (long)d.document().span().length()+1).sum();
        var pass = new DeclarationPass();
        assertTrue(pass.analyze(src,new DeclarationLimits(units,0,0,0)).successful());
        var failure = pass.analyze(src,new DeclarationLimits(units-1,0,0,0));
        exhausted(failure,"Declaration traversal budget exhausted",0);
        assertEquals("empty.zil",failure.semanticDiagnostics().getFirst().span().sourcePath().value());
    }

    @Test void defaultCandidateBudgetStopsAtFirstExcessInertCandidate() throws Exception {
        int limit = DeclarationLimits.DEFAULT.maxCandidates();
        String unit = ";<ROOM> ";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",unit.repeat(limit+1))));
        exhausted(result,"Declaration candidate budget exhausted",limit*unit.length()+1);
        assertEquals(limit,result.candidatesExamined());
        assertFalse(result.traversalComplete());
        assertTrue(result.declarations().isEmpty());
    }

    @Test void defaultSymbolBudgetRejectsEntireWideHeader() throws Exception {
        int limit = DeclarationLimits.DEFAULT.maxSymbols();
        String head = "<DIRECTIONS ";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",head+"A ".repeat(limit+1)+">")));
        exhausted(result,"Declared symbol budget exhausted",head.length()+limit*2);
        assertTrue(result.declarations().isEmpty());
        assertEquals(1,result.unacceptedCandidates().size());
    }

    @Test void defaultDiagnosticBudgetStopsDuplicateAnalysis() throws Exception {
        int limit = DeclarationLimits.DEFAULT.maxDiagnostics();
        String head = "<DIRECTIONS ";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",head+"A ".repeat(limit+2)+">")));
        exhausted(result,"Semantic diagnostic budget exhausted",head.length()+(limit+1)*2);
        assertEquals(limit+1,result.semanticDiagnostics().size());
        assertTrue(result.traversalComplete());
        assertEquals(limit+2,result.declarations().getFirst().symbols().size());
    }

    @Test void previousFatalFindingSurvivesDuplicatePhaseExhaustion() throws Exception {
        String text="<GLOBAL> <ROOM X> <OBJECT X>";
        var result=new DeclarationPass().analyze(source(root,Map.of("test.zil",text)),
                new DeclarationLimits(100,10,10,1));
        exhausted(result,"Semantic diagnostic budget exhausted",text.lastIndexOf("X"));
        assertTrue(result.traversalComplete());
        assertEquals(2,result.semanticDiagnostics().size());
        assertEquals(INVALID_DECLARATION,result.semanticDiagnostics().getFirst().code());
        assertEquals(3,result.candidatesExamined());
    }

    @Test void stressDuplicateHeavyDeclarationsAndWideDirections() throws Exception {
        int n=10_000;
        String text="<ROOM X> ".repeat(n) + "<DIRECTIONS " + "A ".repeat(n)+">";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",text)));
        assertTrue(result.successful());
        assertEquals(n+1,result.candidatesExamined());
        assertEquals(n,result.symbolIndex().orElseThrow().lookup(key(SymbolDomain.ENTITY,"X")).size());
        assertEquals(n,result.symbolIndex().orElseThrow().lookup(key(SymbolDomain.DIRECTION,"A")).size());
        assertEquals(2*(n-1),result.semanticDiagnostics().size());
    }

    @Test void depthAndSuppressionHeavyWidthAreVisited() throws Exception {
        String text = "<WRAP ".repeat(126) + "<ROOM X>" + ">".repeat(126)
                + " <" + ";X ".repeat(20_000) + "ROOM Y>";
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",text)));
        assertTrue(result.successful());
        assertEquals(2,result.candidatesExamined());
        assertEquals(DeclarationContext.UNSUPPORTED_NESTED,result.unacceptedCandidates().getFirst().context());
        assertEquals("Y",result.declarations().getFirst().symbols().getFirst().name().value());
    }
}
