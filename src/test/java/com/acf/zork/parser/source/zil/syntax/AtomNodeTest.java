package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class AtomNodeTest {
    @ParameterizedTest
    @EnumSource(names = {"SYMBOL", "INTEGER", "STRING", "CHARACTER"})
    void retainsOriginalAtomicToken(TokenType type) {
        var original = token(type, 0);
        var node = new AtomNode(original);
        assertSame(original, node.token());
        assertSame(original.span(), node.span());
        assertEquals(new AtomNode(token(type, 0)), node);
        assertEquals(new AtomNode(token(type, 0)).hashCode(), node.hashCode());
    }

    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = {"SYMBOL", "INTEGER", "STRING", "CHARACTER"})
    void rejectsNonAtomicTokens(TokenType type) {
        assertThrows(IllegalArgumentException.class, () -> new AtomNode(token(type, 0)));
    }

    @Test
    void preservesRawEscapeAndUnboundedIntegerSpelling() {
        var tokens = lex("\"A\\\"B\" 00000000000000000000000000000000000000042");
        assertEquals("\"A\\\"B\"", new AtomNode(tokens.get(0)).token().lexeme());
        assertEquals("00000000000000000000000000000000000000042",
                new AtomNode(tokens.get(1)).token().lexeme());
    }

    @Test
    void equalityIncludesLocationAndSourcePath() {
        assertNotEquals(atom("X", 0), atom("X", 1));
        assertNotEquals(atom("X", 0), new AtomNode(token(OTHER, TokenType.SYMBOL, "X", 0)));
    }

    @Test
    void rejectsNullToken() {
        assertThrows(NullPointerException.class, () -> new AtomNode(null));
    }
}
