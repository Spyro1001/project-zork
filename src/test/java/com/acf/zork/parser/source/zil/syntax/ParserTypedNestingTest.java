package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 15, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserTypedNestingTest {
    enum Style { TYPED, READER_MIX, COMPOUND_MIX, COMPOUND_INSIDE, COMPOUND_OUTSIDE }

    private static String opening(Style style, int index, int depth) {
        return switch (style) {
            case TYPED -> "#T ";
            case READER_MIX -> index % 2 == 0 ? "'" : "#T ";
            case COMPOUND_MIX -> switch (index % 4) {
                case 0 -> "#T "; case 1 -> "<"; case 2 -> "%"; default -> "(";
            };
            case COMPOUND_INSIDE -> index < depth / 2 ? "#T " : "<";
            case COMPOUND_OUTSIDE -> index < depth / 2 ? "(" : "#T ";
        };
    }

    static Stream<Arguments> cases() {
        return Stream.of(Style.values()).flatMap(style ->
                IntStream.of(0, 1, 2, 64, 127, 128, 129, 256).mapToObj(depth -> Arguments.of(style, depth)));
    }

    @ParameterizedTest
    @MethodSource("cases")
    void combinedBudgetCountsEachHashButNotDesignator(Style style, int depth) {
        var open = new StringBuilder();
        var close = new StringBuilder();
        int excessOffset = -1;
        for (int i = 0; i < depth; i++) {
            if (i == 128) excessOffset = open.length();
            String marker = opening(style, i, depth);
            open.append(marker);
            if (marker.equals("<")) close.append(">");
            if (marker.equals("(")) close.append(")");
        }
        var input = synthetic("typed-depth", open + "A" + close.reverse() + " TAIL");
        var lexical = input.lex();
        var result = new Parser().parse(lexical);
        if (depth <= 128) {
            var document = assertSuccess(input, lexical, result);
            assertEquals(2, document.expressions().size());
            SyntaxNode node = document.expressions().getFirst();
            for (int i = 0; i < depth; i++) {
                node = switch (node) {
                    case TypedNode t -> t.operand();
                    case PrefixNode p -> p.operand();
                    case CompoundNode c -> c.children().getFirst();
                    case AtomNode a -> throw new AssertionError("Missing wrapper at " + i);
                };
            }
            assertEquals("A", assertInstanceOf(AtomNode.class, node).token().lexeme());
        } else {
            assertFailure(input, lexical, List.copyOf(lexical.tokens()), result);
            assertFindings(input, result, List.of(new Finding(NESTING_DEPTH_EXCEEDED, excessOffset, 1)));
        }
    }

    @Test
    void depthBudgetResetsBetweenTypedSiblingsAndFollowingExpressions() {
        String typed = "#T ".repeat(127) + "A";
        var document = parseSuccess(synthetic("typed-siblings", "<" + typed + " " + typed + "> " + "#T ".repeat(128) + "B"));
        assertEquals(2, document.expressions().size());
        assertEquals(2, assertInstanceOf(FormNode.class, document.expressions().getFirst()).children().size());
    }
}
