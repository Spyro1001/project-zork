package com.acf.zork.parser.source.zil.syntax;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserDocumentBoundaryTest {
    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\r\n", "\f\t", "A", "-42", "()", "<>", ";A"})
    void minimalDocumentsConserveExtentIncludingEof(String source) {
        var input = synthetic("minimal", source);
        var doc = parseSuccess(input);
        assertEquals(source.isBlank() ? 0 : 1, doc.expressions().size());
    }

    static Stream<Arguments> depthCases() {
        return IntStream.of(127, 128, 129).boxed().flatMap(depth ->
                IntStream.of(0, 1, 2, 3).mapToObj(style -> Arguments.of(depth, style)));
    }

    /** Make exactly depth active compound/reader tokens, including the segment's two markers. */
    private static String deep(int depth, int style) {
        return switch (style) {
            case 0 -> "<".repeat(depth) + "A" + ">".repeat(depth);
            case 1 -> "(".repeat(depth) + "A" + ")".repeat(depth);
            case 2 -> "'(".repeat(depth / 2) + "'".repeat(depth % 2)
                    + "A" + ")".repeat(depth / 2);
            default -> "!,".repeat(depth / 2) + ".".repeat(depth % 2) + "A";
        };
    }

    @ParameterizedTest
    @MethodSource("depthCases")
    void depthLimitWithinIndependentDeclarations(int depth, int style) {
        String boundary = deep(depth, style);
        String leading = "<LEAD (A)>\n";
        var input = synthetic("depth-" + depth + "-" + style,
                leading + boundary + "\n<TAIL B>\n" + boundary + "\n");
        var lexical = input.lex();
        var parser = new Parser();
        var result = parser.parse(lexical);
        if (depth <= 128) {
            var doc = assertSuccess(input, lexical, result);
            assertEquals(4, doc.expressions().size());
            assertEquals(SyntaxShape.of(doc.expressions().get(1)), SyntaxShape.of(doc.expressions().get(3)));
        } else {
            assertFailure(input, lexical, new ArrayList<>(lexical.tokens()), result);
            assertFindings(input, result, List.of(new Finding(NESTING_DEPTH_EXCEEDED, leading.length() + 128, 1)));
        }
        assertEquals(result, new Parser().parse(input.lex()));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100, 1000, 5000})
    void wideDocumentWithNestedDeclarationsAndLateError(int count) {
        String declaration = "<ENTRY (A B) ;<NOTE C> !,D>\n";
        String clean = declaration.repeat(count);
        var input = synthetic("wide", clean);
        assertEquals(count, parseSuccess(input).expressions().size());
        var erroneous = input.withSource(clean + "<END ,>");
        var lexical = erroneous.lex();
        var result = new Parser().parse(lexical);
        assertFailure(erroneous, lexical, new ArrayList<>(lexical.tokens()), result);
        assertFindings(erroneous, result, List.of(new Finding(MISSING_PREFIX_OPERAND,
                clean.length() + 6, 1, clean.length() + 5, 1)));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100, 1000, 5000})
    void wideCompoundAfterIndependentErrorStillReportsLateFinding(int count) {
        String children = "A (B) ;<C> ".repeat(count);
        var input = synthetic("wide-compound", "<" + children + ">");
        var doc = parseSuccess(input);
        assertEquals(3 * count, ((FormNode) doc.expressions().getFirst()).children().size());
        var erroneous = input.withSource(">\n<" + children + ".>");
        var lexical = erroneous.lex();
        var result = new Parser().parse(lexical);
        assertFailure(erroneous, lexical, new ArrayList<>(lexical.tokens()), result);
        int closer = erroneous.source().length() - 1;
        assertFindings(erroneous, result, List.of(new Finding(UNEXPECTED_CLOSING_DELIMITER, 0, 1),
                new Finding(MISSING_PREFIX_OPERAND, closer, 1, closer - 1, 1)));
    }
}
