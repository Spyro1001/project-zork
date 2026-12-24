package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static com.acf.zork.parser.source.zil.syntax.ParserTreeAssertions.assertTokenIdentity;
import static org.junit.jupiter.api.Assertions.*;

class ParserReaderPrefixTest {
    private final Parser parser = new Parser();

    private enum Container {
        DOCUMENT("", ""), FORM("<", ">"), LIST("(", ")");

        final String open;
        final String close;

        Container(String open, String close) {
            this.open = open;
            this.close = close;
        }

        List<SyntaxNode> children(SyntaxDocument document) {
            return this == DOCUMENT ? document.expressions()
                    : ((CompoundNode) document.expressions().getFirst()).children();
        }
    }

    static Stream<Arguments> operands() {
        // Full cross-product of marker, operand category, and container.
        return Stream.of(TokenType.COMMA, TokenType.DOT, TokenType.QUOTE,
                        TokenType.SEMICOLON, TokenType.PERCENT)
                .flatMap(marker -> Stream.of("VALUE", "-42", "\";string\"", "!\\>",
                                "<A (B)>", "(<A> B)", "<>", "()")
                        .flatMap(operand -> Stream.of(Container.values())
                                .map(container -> Arguments.of(marker, operand, container))));
    }

    private static String spelling(TokenType marker) {
        return switch (marker) {
            case COMMA -> ",";
            case DOT -> ".";
            case QUOTE -> "'";
            case SEMICOLON -> ";";
            case PERCENT -> "%";
            default -> throw new AssertionError(marker);
        };
    }

    @ParameterizedTest
    @MethodSource("operands")
    void bindsOneCompleteExpressionAndRetainsFollowingSibling(
            TokenType marker, String rawOperand, Container container) {
        String source = container.open + spelling(marker) + rawOperand + " AFTER" + container.close;
        var lexical = input(source);
        var result = parser.parse(lexical);
        assertFalse(result.hasErrors());
        var document = result.document().orElseThrow();
        var children = container.children(document);
        assertEquals(2, children.size());
        var prefix = (PrefixNode) children.getFirst();
        assertEquals(marker, prefix.prefix().type());
        Class<?> expectedType = switch (rawOperand.charAt(0)) {
            case '<' -> FormNode.class;
            case '(' -> ListNode.class;
            default -> AtomNode.class;
        };
        assertEquals(expectedType, prefix.operand().getClass());
        int start = container.open.length();
        assertEquals(start, prefix.span().start().offset());
        assertEquals(start + 1 + rawOperand.length(), prefix.span().end().offset());
        assertEquals("AFTER", ((AtomNode) children.getLast()).token().lexeme());
        if (prefix.operand() instanceof CompoundNode compound) {
            assertEquals(rawOperand.length() == 2 ? 0 : 2, compound.children().size());
        } else {
            assertEquals(rawOperand, ((AtomNode) prefix.operand()).token().lexeme());
        }
        assertTokenIdentity(lexical, document);
    }

    static Stream<Arguments> spacing() {
        return Stream.of(TokenType.COMMA, TokenType.DOT, TokenType.QUOTE,
                        TokenType.SEMICOLON, TokenType.PERCENT)
                .flatMap(marker -> Stream.of("", " ", "\t", "\n", "\r\n", "\f")
                        .map(gap -> Arguments.of(marker, gap)));
    }

    @ParameterizedTest
    @MethodSource("spacing")
    void recognizesOperandAcrossSupportedWhitespace(TokenType marker, String gap) {
        var lexical = input(spelling(marker) + gap + "X Y");
        var document = parser.parse(lexical).document().orElseThrow();
        var node = (PrefixNode) document.expressions().getFirst();
        assertEquals(marker, node.prefix().type());
        assertEquals(1 + gap.length(), node.operand().span().start().offset());
        assertEquals(2, document.expressions().size());
        assertTokenIdentity(lexical, document);
    }

    static Stream<Arguments> chains() {
        return Stream.of("'", ".", ",", "%", ";")
                .flatMap(outer -> Stream.of("'", ".", ",", "%", "!,", "!.")
                        .map(inner -> Arguments.of(outer + inner)));
    }

    @ParameterizedTest
    @MethodSource("chains")
    void buildsRightAssociatedWrappersInOriginalTokenOrder(String chain) {
        var lexical = input(chain + "X Y");
        var document = parser.parse(lexical).document().orElseThrow();
        SyntaxNode node = document.expressions().getFirst();
        for (int i = 0; i < chain.length(); i++) {
            var prefix = (PrefixNode) node;
            assertSame(lexical.tokens().get(i), prefix.prefix());
            assertEquals(chain.length() + 1, prefix.span().end().offset());
            node = prefix.operand();
        }
        assertEquals("X", ((AtomNode) node).token().lexeme());
        assertEquals(2, document.expressions().size());
        assertTokenIdentity(lexical, document);
    }
}
