package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserNestingDepthTest {
    private final Parser parser = new Parser();

    private enum Style {
        FORM, LIST, MIXED;

        char opening(int index) {
            return this == FORM || (this == MIXED && index % 2 == 0) ? '<' : '(';
        }

        String nested(int depth, String leaf) {
            var source = new StringBuilder();
            for (int i = 0; i < depth; i++) {
                source.append(opening(i));
            }
            source.append(leaf);
            for (int i = depth - 1; i >= 0; i--) {
                source.append(opening(i) == '<' ? '>' : ')');
            }
            return source.toString();
        }
    }

    static Stream<Arguments> acceptedDepths() {
        return Stream.of(Style.values()).flatMap(style ->
                IntStream.of(0, 1, 2, 64, 127, 128).mapToObj(depth -> Arguments.of(style, depth)));
    }

    @ParameterizedTest
    @MethodSource("acceptedDepths")
    void recognizesDepthAtOrBelowLimit(Style style, int depth) {
        var lexical = input(style.nested(depth, "A"));
        var result = parser.parse(lexical);
        assertFalse(result.hasErrors());
        SyntaxNode node = result.document().orElseThrow().expressions().getFirst();
        for (int i = 0; i < depth; i++) {
            var compound = (CompoundNode) node;
            assertEquals(style.opening(i) == '<', compound instanceof FormNode);
            assertSame(lexical.tokens().get(i), compound.opening());
            assertSame(lexical.tokens().get(2 * depth - i), compound.closing());
            assertEquals(1, compound.children().size());
            node = compound.children().getFirst();
        }
        assertSame(lexical.tokens().get(depth), ((AtomNode) node).token());
    }

    static Stream<Arguments> rejectedDepths() {
        return Stream.of(Style.values()).flatMap(style ->
                IntStream.of(129, 256, 10_000).mapToObj(depth -> Arguments.of(style, depth)));
    }

    @ParameterizedTest
    @MethodSource("rejectedDepths")
    void diagnosesFirstOpeningBeyondLimit(Style style, int depth) {
        var lexical = input(style.nested(depth, "A") + " <AFTER>");
        var result = parser.parse(lexical);
        assertTrue(result.hasSyntaxErrors());
        assertFalse(result.hasLexicalErrors());
        assertTrue(result.document().isEmpty());
        assertSame(lexical, result.lexResult());
        assertEquals(1, result.syntaxDiagnostics().size());
        var diagnostic = result.syntaxDiagnostics().getFirst();
        assertEquals(SyntaxDiagnosticCode.NESTING_DEPTH_EXCEEDED, diagnostic.code());
        assertEquals(lexical.tokens().get(128).span(), diagnostic.span());
        assertTrue(diagnostic.message().contains("128"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"<", "("})
    void handlesTenThousandUnbalancedOpenersWithoutStackOverflow(String opening) {
        var lexical = input(opening.repeat(10_000));
        var result = parser.parse(lexical);
        assertEquals(1, result.syntaxDiagnostics().size());
        assertEquals(SyntaxDiagnosticCode.NESTING_DEPTH_EXCEEDED, result.syntaxDiagnostics().getFirst().code());
        assertEquals(128, result.syntaxDiagnostics().getFirst().span().start().offset());
        assertTrue(result.document().isEmpty());
    }

    @Test
    void permitsEmptyInnermostCompoundAtLimit() {
        assertEquals(128, RecursiveDescentParser.MAX_NESTING_DEPTH);
        var source = Style.MIXED.nested(128, "");
        assertFalse(parser.parse(input(source)).hasErrors());
    }

    @Test
    void resetsDepthForSiblingsAndFollowingTopLevelExpressions() {
        String deep = Style.MIXED.nested(128, "A");
        String inner = Style.MIXED.nested(127, "B");
        var result = parser.parse(input(deep + " <" + inner + " " + inner + "> " + deep));
        assertFalse(result.hasErrors());
        assertEquals(3, result.document().orElseThrow().expressions().size());
        assertEquals(2, ((FormNode) result.document().orElseThrow().expressions().get(1)).children().size());
    }
}
