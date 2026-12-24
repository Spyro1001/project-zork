package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Token;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Test-only ordered traversal; uses node accessors, never parser grammar helpers. */
final class ParserTreeAssertions {
    private ParserTreeAssertions() {
    }

    static void assertTokenIdentity(LexResult lexical, SyntaxDocument document) {
        List<Token> actual = new ArrayList<>();
        document.expressions().forEach(node -> flatten(node, actual));
        actual.add(document.eof());
        assertEquals(lexical.tokens().size(), actual.size());
        for (int i = 0; i < actual.size(); i++) {
            assertSame(lexical.tokens().get(i), actual.get(i), "token index " + i);
        }
    }

    private static void flatten(SyntaxNode node, List<Token> tokens) {
        switch (node) {
            case AtomNode atom -> tokens.add(atom.token());
            case PrefixNode prefix -> {
                tokens.add(prefix.prefix());
                flatten(prefix.operand(), tokens);
            }
            case CompoundNode compound -> {
                tokens.add(compound.opening());
                compound.children().forEach(child -> flatten(child, tokens));
                tokens.add(compound.closing());
            }
        }
    }
}
