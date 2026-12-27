package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.acf.zork.parser.source.zil.lexer.TokenType.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class TypedNodeTest {
    @Test
    void retainsOriginalComponentsAndDerivesSpanAndValueEquality() {
        var tokens = lex("#  T (A)");
        var operand = new ListNode(tokens.get(2), java.util.List.of(new AtomNode(tokens.get(3))), tokens.get(4));
        var node = new TypedNode(tokens.get(0), tokens.get(1), operand);
        assertSame(tokens.get(0), node.marker());
        assertSame(tokens.get(1), node.designator());
        assertSame(operand, node.operand());
        assertEquals(span(0, 8), node.span());
        var equal = new TypedNode(token(HASH, 0), token(SYMBOL, "T", 3), operand);
        assertEquals(equal, node);
        assertEquals(equal.hashCode(), node.hashCode());
        assertNotEquals(node, new TypedNode(token(HASH, 0), token(SYMBOL, "U", 3), operand));
    }

    @ParameterizedTest
    @EnumSource(value = TokenType.class, mode = EnumSource.Mode.EXCLUDE, names = "HASH")
    void rejectsEveryNonHashMarker(TokenType type) {
        assertThrows(IllegalArgumentException.class,
                () -> new TypedNode(token(type, 0), token(SYMBOL, 6), atom("A", 10)));
    }

    @ParameterizedTest
    @EnumSource(value = TokenType.class, mode = EnumSource.Mode.EXCLUDE, names = "SYMBOL")
    void rejectsEveryNonSymbolDesignator(TokenType type) {
        assertThrows(IllegalArgumentException.class,
                () -> new TypedNode(token(HASH, 0), token(type, 2), atom("A", 10)));
    }

    @Test
    void rejectsNullComponents() {
        var hash = token(HASH, 0);
        var type = token(SYMBOL, 1);
        var operand = atom("A", 3);
        assertThrows(NullPointerException.class, () -> new TypedNode(null, type, operand));
        assertThrows(NullPointerException.class, () -> new TypedNode(hash, null, operand));
        assertThrows(NullPointerException.class, () -> new TypedNode(hash, type, null));
    }

    @Test
    void rejectsOverlapReverseOrderAndForeignPaths() {
        var hash = token(HASH, 1);
        var type = token(SYMBOL, "TYPE", 2);
        assertThrows(IllegalArgumentException.class, () -> new TypedNode(hash, token(SYMBOL, 0), atom("A", 9)));
        assertThrows(IllegalArgumentException.class, () -> new TypedNode(hash, token(SYMBOL, 1), atom("A", 9)));
        assertThrows(IllegalArgumentException.class, () -> new TypedNode(hash, type, atom("A", 2)));
        assertThrows(IllegalArgumentException.class, () -> new TypedNode(hash, type, atom("A", 5)));
        assertThrows(IllegalArgumentException.class, () -> new TypedNode(hash,
                token(OTHER, SYMBOL, "TYPE", 2), atom("A", 7)));
        assertThrows(IllegalArgumentException.class, () -> new TypedNode(hash, type,
                new AtomNode(token(OTHER, SYMBOL, "A", 7))));
        assertThrows(IllegalArgumentException.class, () -> new TypedNode(token(OTHER, HASH, "#", 1), type, atom("A", 7)));
    }

    @Test
    void rejectsInconsistentBoundaryCoordinatesAndDirectSuppression() {
        var misplaced = new Token(SYMBOL, "T",
                new SourceSpan(PATH, new SourcePosition(1, 2, 1), new SourcePosition(2, 2, 2)));
        assertThrows(IllegalArgumentException.class, () -> new TypedNode(token(HASH, 0), misplaced, atom("A", 4)));
        var suppressed = new PrefixNode(token(SEMICOLON, 3), atom("A", 4));
        assertThrows(IllegalArgumentException.class,
                () -> new TypedNode(token(HASH, 0), token(SYMBOL, 1), suppressed));
    }

    @Test
    void mixedWrapperSpanDoesNotRecurseThroughTenThousandReaders() {
        int pairs = 5_000;
        SyntaxNode node = atom("A", pairs * 3);
        for (int i = pairs - 1; i >= 0; i--) {
            int start = i * 3;
            node = new TypedNode(token(HASH, start + 1), token(SYMBOL, start + 2), node);
            node = new PrefixNode(token(QUOTE, start), node);
        }
        assertEquals(span(0, pairs * 3 + 1), node.span());
        assertEquals(span(1, pairs * 3 + 1), ((PrefixNode) node).operand().span());
    }
}
