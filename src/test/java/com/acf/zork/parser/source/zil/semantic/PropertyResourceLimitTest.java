package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.nio.file.Path;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.semantic.PropertyFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static org.junit.jupiter.api.Assertions.*;

class PropertyResourceLimitTest {
    @TempDir Path root;

    static Stream<Arguments> negative() {
        return Stream.of(Arguments.of(-1L,0,0,0),Arguments.of(0L,-1,0,0),
                Arguments.of(0L,0,-1,0),Arguments.of(0L,0,0,-1));
    }

    @ParameterizedTest @MethodSource("negative")
    void negativeLimitsRejected(long traversal,int properties,int expressions,int diagnostics) {
        assertThrows(IllegalArgumentException.class,() -> new PropertyLimits(traversal,properties,expressions,diagnostics));
    }

    private void exhausted(PropertyPassResult result,String message,int offset) {
        assertFalse(result.successful());
        assertFalse(result.traversalComplete());
        assertTrue(result.symbolIndex().isEmpty());
        var resource=result.semanticDiagnostics().stream().filter(f -> f.code()==SEMANTIC_RESOURCE_LIMIT_EXCEEDED).toList();
        assertEquals(1,resource.size());
        assertEquals(message,resource.getFirst().message());
        assertEquals(offset,resource.getFirst().span().start().offset());
    }

    @ParameterizedTest @ValueSource(ints={0,1,2,3,4})
    void candidatesChargeMalformedAndExcludeSuppressed(int limit) throws Exception {
        String text="<OBJECT A ;(SIZE 0) (SIZE 1) () (UNKNOWN)>";
        var result=new PropertyPass().analyze(input(root,text),new PropertyLimits(100,limit,10,10));
        assertEquals(Math.min(limit,3),result.propertyCandidatesExamined());
        assertEquals(limit>=2?1:0,result.malformedProperties());
        if (limit<3) {
            exhausted(result,"Property candidate budget exhausted",switch(limit){
                case 0 -> text.indexOf("(SIZE 1)"); case 1 -> text.indexOf("()"); default -> text.indexOf("(UNKNOWN)");
            });
        } else {
            assertTrue(result.traversalComplete());
            assertFalse(result.successful());
        }
    }

    @ParameterizedTest @ValueSource(ints={0,1,2,3,4})
    void expressionChargeIncludesEveryEffectiveOperandButNoSuppressedOperand(int limit) throws Exception {
        String text="<OBJECT A (SIZE 1) (FLAGS B ;IGNORED C)>";
        var result=new PropertyPass().analyze(input(root,text),new PropertyLimits(100,10,limit,10));
        assertEquals(Math.min(limit,3),result.expressionsAnnotated());
        if (limit<3) {
            exhausted(result,"Property expression budget exhausted",switch(limit){
                case 0 -> text.indexOf("1"); case 1 -> text.indexOf("B",text.indexOf("(FLAGS")); default -> text.lastIndexOf("C");
            });
            assertEquals(limit==0?0:1,properties(result).size());
        } else assertTrue(result.successful());
    }

    @ParameterizedTest @ValueSource(ints={0,1,2,3})
    void diagnosticAllowanceIsNewStageOnlyAndStopsOnFirstExcess(int limit) throws Exception {
        String text="<DIRECTIONS CROSS CROSS> <OBJECT A (UNKNOWN) (SIZE) (SIZE 2)>";
        var first=input(root,text);
        var result=new PropertyPass().analyze(first,new PropertyLimits(100,10,10,limit));
        assertTrue(result.semanticDiagnostics().stream().anyMatch(f -> f==first.semanticDiagnostics().getFirst()));
        if(limit<2) {
            exhausted(result,"Property diagnostic budget exhausted",limit==0?text.indexOf("UNKNOWN"):text.indexOf("(SIZE)"));
            assertEquals(limit+2,result.semanticDiagnostics().size());
            assertEquals(limit+1,result.propertyCandidatesExamined());
        } else {
            assertTrue(result.traversalComplete());
            assertFalse(result.successful());
            assertEquals(3,result.semanticDiagnostics().size());
            assertEquals(3,result.propertyCandidatesExamined());
        }
    }

    @ParameterizedTest @ValueSource(ints={0,1,2})
    void readerFindingAndRoleFindingAreIndependentlyCharged(int limit) throws Exception {
        String text="<OBJECT A (UNKNOWN %X) (SIZE 1)>";
        var result=new PropertyPass().analyze(input(root,text),new PropertyLimits(100,10,10,limit));
        if(limit<2) {
            exhausted(result,"Property diagnostic budget exhausted",limit==0?text.indexOf("%X"):text.indexOf("UNKNOWN"));
            assertEquals(1,result.expressionsAnnotated());
            assertEquals(1,result.propertyCandidatesExamined());
            assertEquals(limit,properties(result).size());
        } else {
            assertTrue(result.successful());
            assertEquals(2,result.semanticDiagnostics().size());
        }
    }

    @ParameterizedTest @ValueSource(longs={0,18,19,20,36,37,38})
    void traversalBudgetChargesNonOverlappingFullDeclarationSpans(long limit) throws Exception {
        String a="<OBJECT A (SIZE 1)>", b="<ROOM B (SIZE 2)>";
        String text=a+" <GLOBAL UNRELATED 42> "+b;
        var result=new PropertyPass().analyze(input(root,text),new PropertyLimits(limit,10,10,10));
        long need=a.length()+b.length();
        if (limit<a.length()) {
            exhausted(result,"Property traversal budget exhausted",0);
            assertEquals(0,result.propertyCandidatesExamined());
        } else if (limit<need) {
            exhausted(result,"Property traversal budget exhausted",text.indexOf(b));
            assertEquals(1,result.propertyCandidatesExamined());
        } else {
            assertTrue(result.successful());
            assertEquals(2,result.propertyCandidatesExamined());
        }
    }

    @Test void zeroLimitsWithNoApplicableDeclarations() throws Exception {
        var result=new PropertyPass().analyze(input(root,"<GLOBAL G 1> ;<ROOM A>"),
                new PropertyLimits(0,0,0,0));
        assertTrue(result.successful());
        assertEquals(1,result.declarations().size());
        assertEquals(0,result.propertyCandidatesExamined());
    }

    @Test void defaultPropertyLimitStopsAtFirstExcess() throws Exception {
        int limit=PropertyLimits.DEFAULT.maxProperties();
        String head="<OBJECT A ", unit="(SIZE 1) ";
        var result=new PropertyPass().analyze(input(root,head+unit.repeat(limit+1)+">"));
        exhausted(result,"Property candidate budget exhausted",head.length()+unit.length()*limit);
        assertEquals(limit,result.propertyCandidatesExamined());
        assertEquals(limit,result.expressionsAnnotated());
        assertEquals(limit,properties(result).size());
    }

    @Test void defaultExpressionLimitStopsWidePropertyWithoutPartialPublication() throws Exception {
        int limit=PropertyLimits.DEFAULT.maxExpressions();
        String head="<OBJECT A (FLAGS ";
        var result=new PropertyPass().analyze(input(root,head+"X ".repeat(limit+1)+")>"));
        exhausted(result,"Property expression budget exhausted",head.length()+2*limit);
        assertEquals(limit,result.expressionsAnnotated());
        assertEquals(1,result.propertyCandidatesExamined());
        assertTrue(properties(result).isEmpty());
    }

    @Test void defaultDiagnosticLimitStopsAtFirstExcessReaderExpression() throws Exception {
        int limit=PropertyLimits.DEFAULT.maxDiagnostics();
        String head="<OBJECT A (UNKNOWN ";
        var result=new PropertyPass().analyze(input(root,head+"%X ".repeat(limit+1)+")>"));
        exhausted(result,"Property diagnostic budget exhausted",head.length()+3*limit);
        assertEquals(limit+1,result.semanticDiagnostics().size());
        assertEquals(limit+1,result.expressionsAnnotated());
        assertTrue(properties(result).isEmpty());
    }

    @Test void wideDuplicateAndDeepSuppressedPropertiesRemainBounded() throws Exception {
        int n=10_000;
        String text="<OBJECT A "+"(SIZE 1) ".repeat(n)+"(FLAGS "+"X ".repeat(n)+") "
                +"(UNKNOWN "+"<WRAP ".repeat(124)+"X"+">".repeat(124)+") "
                +";(IGNORED "+"X ".repeat(n)+")>";
        var result=analyze(root,text);
        assertTrue(result.successful());
        assertEquals(n+2,result.propertyCandidatesExamined());
        assertEquals(2*n+1,result.expressionsAnnotated());
        assertEquals(n+2,properties(result).size());
        assertEquals(1,result.semanticDiagnostics().size());
    }

    @Test void priorErrorSurvivesLaterResourceExhaustionAndStopsSiblings() throws Exception {
        String text="<OBJECT A () (SIZE 2)> <ROOM B (SIZE 3)>";
        var result=new PropertyPass().analyze(input(root,text),new PropertyLimits(100,1,10,10));
        exhausted(result,"Property candidate budget exhausted",text.indexOf("(SIZE 2)"));
        assertEquals(1,result.malformedProperties());
        assertEquals(2,result.semanticDiagnostics().size());
        assertEquals(INVALID_PROPERTY_DECLARATION,result.semanticDiagnostics().getFirst().code());
        assertEquals(1,result.declarations().size());
    }
}
