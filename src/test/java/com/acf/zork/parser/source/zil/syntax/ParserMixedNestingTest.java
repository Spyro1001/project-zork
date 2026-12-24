package com.acf.zork.parser.source.zil.syntax;

import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.NESTING_DEPTH_EXCEEDED;
import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static com.acf.zork.parser.source.zil.syntax.ParserTreeAssertions.assertTokenIdentity;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserMixedNestingTest {
    private final Parser parser = new Parser();

    private enum Style {
        PREFIX_ONLY, PREFIX_OUTSIDE, PREFIX_INSIDE, MIXED, SUPPRESSION_MIXED, SEGMENT_MIXED;

        String source(int depth) {
            StringBuilder opening = new StringBuilder();
            StringBuilder closing = new StringBuilder();
            for (int i = 0; i < depth; i++) {
                char marker = switch (this) {
                    case PREFIX_ONLY -> '\'';
                    case PREFIX_OUTSIDE -> i < depth / 2 ? '\'' : '<';
                    case PREFIX_INSIDE -> i < depth / 2 ? '(' : ',';
                    case MIXED -> switch (i % 4) {
                        case 0 -> '<';
                        case 1 -> '\'';
                        case 2 -> '(';
                        default -> '%';
                    };
                    case SUPPRESSION_MIXED -> i % 2 == 0 ? ';' : '<';
                    // A trailing segment marker needs its verified adjacent form.
                    case SEGMENT_MIXED -> i % 2 == 0 && i + 1 < depth ? '!' : '<';
                };
                opening.append(marker);
                if (marker == '<') closing.append('>');
                if (marker == '(') closing.append(')');
            }
            return opening + "X" + closing.reverse();
        }
    }

    static Stream<Arguments> depths() {
        return Stream.of(Style.values())
                .flatMap(style -> IntStream.of(0, 1, 2, 63, 126, 127, 128, 129, 256)
                        .mapToObj(depth -> Arguments.of(style, depth)));
    }

    @ParameterizedTest
    @MethodSource("depths")
    void appliesOneCombinedDepthBudget(Style style, int depth) {
        var lexical = input(style.source(depth) + " TAIL");
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertFalse(result.hasLexicalErrors());
        if (depth <= 128) {
            assertFalse(result.hasErrors());
            var document = result.document().orElseThrow();
            SyntaxNode node = document.expressions().getFirst();
            for (int i = 0; i < depth; i++) {
                switch (node) {
                    case PrefixNode prefix -> {
                        assertSame(lexical.tokens().get(i), prefix.prefix());
                        node = prefix.operand();
                    }
                    case CompoundNode compound -> {
                        assertSame(lexical.tokens().get(i), compound.opening());
                        assertEquals(1, compound.children().size());
                        node = compound.children().getFirst();
                    }
                    default -> throw new AssertionError("Missing wrapper at " + i);
                }
            }
            assertEquals("X", ((AtomNode) node).token().lexeme());
            assertTokenIdentity(lexical, document);
        } else {
            assertTrue(result.document().isEmpty());
            assertEquals(1, result.syntaxDiagnostics().size());
            var finding = result.syntaxDiagnostics().getFirst();
            assertEquals(NESTING_DEPTH_EXCEEDED, finding.code());
            assertEquals(lexical.tokens().get(128).span(), finding.span());
            assertTrue(finding.relatedSpan().isEmpty());
        }
    }

    @Test
    void releasesBudgetAcrossDeepSiblingsAndAfterUnwinding() {
        String sibling = Style.MIXED.source(127);
        var lexical = input("<" + sibling + " " + sibling + "> " + Style.PREFIX_ONLY.source(128));
        var document = parser.parse(lexical).document().orElseThrow();
        assertEquals(2, document.expressions().size());
        assertEquals(2, ((FormNode) document.expressions().getFirst()).children().size());
        assertTokenIdentity(lexical, document);
    }

    @Test
    void handlesTenThousandConsecutivePrefixesAndDrainsTail() {
        var lexical = input("'".repeat(10_000) + "<".repeat(100_000));
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertTrue(result.document().isEmpty());
        assertEquals(1, result.syntaxDiagnostics().size());
        assertEquals(NESTING_DEPTH_EXCEEDED, result.syntaxDiagnostics().getFirst().code());
        assertEquals(128, result.syntaxDiagnostics().getFirst().span().start().offset());
    }
}
