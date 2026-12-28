package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.semantic.PropertyFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.PropertyDisposition.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static org.junit.jupiter.api.Assertions.*;

class PropertyContextTest {
    @TempDir Path root;

    @ParameterizedTest @ValueSource(strings={"%X", "%%X", "'%X", "<QUOTE %X>", "<QUOTE ;%X A>",
            "(A ;(%X))", "#TYPE %X", "<COMPUTE %X>", ",%X", ".%X", "!<COMPUTE %X>", "(%,X)"})
    void readerRiskDominatesOuterKindAndDoesNotInventReferences(String operand) throws Exception {
        var result = analyze(root,"<OBJECT A (SIZE "+operand+")>");
        expect(result,PropertyRole.NUMERIC,REVIEW_REQUIRED);
        assertEquals(ExpressionKind.REQUIRES_REVIEW,properties(result).getFirst().expressions().getFirst().kind());
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(UNSUPPORTED_PROPERTY_FORM,result.semanticDiagnostics().getFirst().code());
        assertEquals(properties(result).getFirst().expressions().getFirst().provenance().span(),
                result.semanticDiagnostics().getFirst().span());
    }

    @ParameterizedTest @ValueSource(strings={"<QUOTE>", "<QUOTE A B>", "<QUOTE ;A>", "!,X", "!<COMPUTE>", "!.X"})
    void malformedQuoteAndUnsupportedSplicingRemainReviewable(String operand) throws Exception {
        var result = analyze(root,"<OBJECT A (SIZE "+operand+")>");
        expect(result,PropertyRole.NUMERIC,REVIEW_REQUIRED);
        assertEquals(ExpressionKind.REQUIRES_REVIEW,properties(result).getFirst().expressions().getFirst().kind());
        assertEquals(1,result.semanticDiagnostics().size());
    }

    @ParameterizedTest @ValueSource(strings={"%X", "%%X", "'%X", "(;(%X))", "#TYPE %X", "<QUOTE %X>"})
    void suppressedPropertyOperandsStillExposePercentWithoutAnAnnotation(String operand) throws Exception {
        String text = "<OBJECT A (SIZE ;"+operand+" 1)>";
        var result = analyze(root,text);
        expect(result,PropertyRole.NUMERIC,REVIEW_REQUIRED);
        assertEquals(1,result.expressionsAnnotated());
        assertEquals(ExpressionKind.INTEGER_LITERAL,properties(result).getFirst().expressions().getFirst().kind());
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(text.indexOf('%'),result.semanticDiagnostics().getFirst().span().start().offset());
    }

    @Test void directlySuppressedPropertyReaderEvaluationProducesFindingButNoOccurrence() throws Exception {
        String text = "<OBJECT A ;(SIZE ;(%X) %Y) (SIZE 1)>";
        var result = analyze(root,text);
        expect(result,PropertyRole.NUMERIC,SUPPORTED);
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(text.indexOf('%'),result.semanticDiagnostics().getFirst().span().start().offset());
        assertEquals(1,result.expressionsAnnotated());
    }

    @Test void inertSegmentDoesNotCauseSpeculativeWarning() throws Exception {
        var result = analyze(root,"<OBJECT A ;(SIZE !,X) (SIZE ;!,X 1)>");
        expect(result,PropertyRole.NUMERIC,SUPPORTED);
        assertTrue(result.semanticDiagnostics().isEmpty());
    }

    @Test void suppressedReaderBeforeHeadIsNotAPropertyOrOperand() throws Exception {
        String text = "<OBJECT A (;%X SIZE 1)>";
        var result = analyze(root,text);
        expect(result,PropertyRole.NUMERIC,REVIEW_REQUIRED);
        assertEquals(1,result.expressionsAnnotated());
        assertEquals(text.indexOf('%'),result.semanticDiagnostics().getFirst().span().start().offset());
    }

    @Test void invalidHeadDoesNotClassifyOperandsEvenWhenSuppressionContainsReaderEvaluation() throws Exception {
        String text = "<OBJECT A (;%X 42 <QUOTE> 3) (SIZE 1)>";
        var result = analyze(root,text);
        assertFalse(result.successful());
        assertEquals(1,result.malformedProperties());
        assertEquals(2,result.propertyCandidatesExamined());
        assertEquals(1,result.expressionsAnnotated());
        assertEquals(List.of(UNSUPPORTED_PROPERTY_FORM,INVALID_PROPERTY_DECLARATION),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

    @Test void expansionDependentArityIsNotGuessed() throws Exception {
        var result = analyze(root,"<OBJECT A (SIZE !,X 1)>");
        expect(result,PropertyRole.NUMERIC,REVIEW_REQUIRED);
        assertEquals(2,result.expressionsAnnotated());
        assertEquals(1,result.semanticDiagnostics().size());
    }
}
