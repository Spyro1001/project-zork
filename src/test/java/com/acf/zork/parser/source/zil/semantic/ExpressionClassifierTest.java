package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.util.stream.Stream;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.ExpressionKind.*;
import static org.junit.jupiter.api.Assertions.*;

class ExpressionClassifierTest {
    static Stream<Arguments> categories() {
        return Stream.of(
                Arguments.of("\"literal\\\" string\"",STRING_LITERAL), Arguments.of("\"\"",STRING_LITERAL),
                Arguments.of("42",INTEGER_LITERAL), Arguments.of("-12345678901234567890123456",INTEGER_LITERAL),
                Arguments.of("!\\A",CHARACTER_LITERAL), Arguments.of("!\\ ",CHARACTER_LITERAL),
                Arguments.of("ALPHA",SYMBOLIC_IDENTIFIER), Arguments.of("Alpha",SYMBOLIC_IDENTIFIER),
                Arguments.of("X!-OBLIST",SYMBOLIC_IDENTIFIER), Arguments.of("A\\ B",SYMBOLIC_IDENTIFIER),
                Arguments.of(",X",GLOBAL_VALUE), Arguments.of(",<COMPUTE>",GLOBAL_VALUE),
                Arguments.of(".X",LOCAL_VALUE), Arguments.of(".(A B)",LOCAL_VALUE),
                Arguments.of("'X",QUOTED_DATA), Arguments.of("<QUOTE X>",QUOTED_DATA),
                Arguments.of("<;IGNORED QUOTE ;A B ;C>",QUOTED_DATA), Arguments.of("'<COMPUTE>",QUOTED_DATA),
                Arguments.of("<+ 2 3>",COMPUTED), Arguments.of("<>",COMPUTED),
                Arguments.of("<quote A>",COMPUTED), Arguments.of("(A B)",STRUCTURED), Arguments.of("()",STRUCTURED),
                Arguments.of("#BYTE 7",TYPE_DESIGNATED), Arguments.of("#TYPE (A B)",TYPE_DESIGNATED),
                Arguments.of("%<COMPUTE>",REQUIRES_REVIEW), Arguments.of("%%<COMPUTE>",REQUIRES_REVIEW),
                Arguments.of("!,X",REQUIRES_REVIEW), Arguments.of("!<COMPUTE>",REQUIRES_REVIEW),
                Arguments.of("!.X",REQUIRES_REVIEW), Arguments.of("<QUOTE>",REQUIRES_REVIEW),
                Arguments.of("<QUOTE A B>",REQUIRES_REVIEW), Arguments.of("<QUOTE ;A>",REQUIRES_REVIEW),
                Arguments.of("'%X",REQUIRES_REVIEW), Arguments.of("<QUOTE (%X)>",REQUIRES_REVIEW),
                Arguments.of("(;(%X) A)",REQUIRES_REVIEW), Arguments.of("#TYPE %X",REQUIRES_REVIEW),
                Arguments.of(",%X",REQUIRES_REVIEW), Arguments.of(".%X",REQUIRES_REVIEW),
                Arguments.of("(A !,X)",REQUIRES_REVIEW), Arguments.of("'<COMPUTE !,X>",QUOTED_DATA));
    }

    @ParameterizedTest @MethodSource("categories")
    void classifiesOriginalNodeWithoutConversion(String source, ExpressionKind expected) {
        var node = node(source);
        var classifier = new ExpressionClassifier();
        var annotated = classifier.classify(7,node);
        assertEquals(expected,annotated.kind());
        assertSame(node,annotated.sourceNode());
        assertEquals(SourceProvenance.of(7,node),annotated.provenance());
        assertEquals(annotated,classifier.classify(7,node));
        assertEquals(annotated,classifier.classify(7,node(source)));
    }

    @Test void complexAndQualifiedSymbolsRetainTheirSyntaxNotAnInventedName() {
        var classifier = new ExpressionClassifier();
        var complex = (SymbolicExpression) classifier.classify(0,node(",<COMPUTE>"));
        var qualified = (SymbolicExpression) classifier.classify(0,node("X!-OBLIST"));
        assertTrue(complex.exactName().isEmpty());
        assertEquals(Optional.of(new SymbolName("X!-OBLIST")),qualified.exactName());
    }

    @Test void percentTakesPrecedenceOverEarlierUnsupportedSegment() {
        var result = (ReviewRequiredExpression)new ExpressionClassifier().classify(0,node("(!,X '%Y)"));
        assertEquals("Reader evaluation requires review",result.reason());
    }
}
