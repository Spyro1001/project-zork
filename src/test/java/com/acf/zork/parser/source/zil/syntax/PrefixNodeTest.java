package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class PrefixNodeTest {
    @ParameterizedTest
    @EnumSource(names = {"COMMA", "DOT", "QUOTE", "SEMICOLON", "PERCENT", "EXCLAMATION"})
    void retainsSupportedPrefixAndOperand(TokenType type) {
        var prefix = token(type, 0);
        SyntaxNode operand = type == TokenType.EXCLAMATION
                ? new PrefixNode(token(TokenType.COMMA, 1), atom("X", 2))
                : atom("X", 2);
        var node = new PrefixNode(prefix, operand);
        assertSame(prefix, node.prefix());
        assertSame(operand, node.operand());
        assertEquals(span(0, 3), node.span());
        SyntaxNode equalOperand = type == TokenType.EXCLAMATION
                ? new PrefixNode(token(TokenType.COMMA, 1), atom("X", 2))
                : atom("X", 2);
        var equal = new PrefixNode(token(type, 0), equalOperand);
        assertEquals(equal, node);
        assertEquals(equal.hashCode(), node.hashCode());
    }

    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = {"COMMA", "DOT", "QUOTE", "SEMICOLON", "PERCENT", "EXCLAMATION"})
    void rejectsNonUnaryTokenTypes(TokenType type) {
        assertThrows(IllegalArgumentException.class, () -> new PrefixNode(token(type, 0), atom("X", 4)));
    }

    @Test
    void preservesSuppressionAndNestedCompoundOperand() {
        var t = lex(";'<A>");
        var form = new FormNode(t.get(2), List.of(new AtomNode(t.get(3))), t.get(4));
        var quote = new PrefixNode(t.get(1), form);
        var suppressed = new PrefixNode(t.get(0), quote);
        assertSame(quote, suppressed.operand());
        assertSame(form, quote.operand());
        assertEquals(span(0, 5), suppressed.span());
        assertEquals(span(1, 5), quote.span());
    }

    @Test
    void rejectsReversedOverlappingAndForeignOperands() {
        var prefix = token(TokenType.COMMA, 3);
        assertThrows(IllegalArgumentException.class, () -> new PrefixNode(prefix, atom("X", 0)));
        assertThrows(IllegalArgumentException.class, () -> new PrefixNode(prefix, atom("X", 3)));
        var foreign = new AtomNode(token(OTHER, TokenType.SYMBOL, "X", 4));
        assertThrows(IllegalArgumentException.class, () -> new PrefixNode(prefix, foreign));
    }

    @Test
    void rejectsIncompatibleCoordinatesEvenAtAdjacentOffsets() {
        var misplaced = new AtomNode(new Token(TokenType.SYMBOL, "X",
                new SourceSpan(PATH, new SourcePosition(1, 2, 1), new SourcePosition(2, 2, 2))));
        assertThrows(IllegalArgumentException.class,
                () -> new PrefixNode(token(TokenType.COMMA, 0), misplaced));
    }

    @Test
    void rejectsNullComponents() {
        var prefix = token(TokenType.DOT, 0);
        var operand = atom("X", 1);
        assertThrows(NullPointerException.class, () -> new PrefixNode(null, operand));
        assertThrows(NullPointerException.class, () -> new PrefixNode(prefix, null));
    }

    @Test
    void derivesSpanOfLongPrefixChainWithoutRecursiveSpanCalls() {
        int depth = 10_000;
        SyntaxNode node = atom("X", depth);
        for (int i = depth - 1; i >= 0; i--) {
            node = new PrefixNode(token(TokenType.QUOTE, i), node);
        }
        assertEquals(span(0, depth + 1), node.span());
    }
}
