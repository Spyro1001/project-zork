package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class SyntaxNodeImmutabilityTest {
    @ParameterizedTest
    @EnumSource(Kind.class)
    void compoundSnapshotsCallerList(Kind kind) {
        var atom = atom("X", 2);
        List<SyntaxNode> input = new ArrayList<>(List.of(atom));
        var node = kind.build(input);
        input.clear();
        assertEquals(List.of(atom), node.children());
        assertThrows(UnsupportedOperationException.class, () -> node.children().clear());
        assertThrows(UnsupportedOperationException.class, () -> node.children().set(0, atom("Y", 2)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void compoundRejectsNullListAndNullChild(Kind kind) {
        assertThrows(NullPointerException.class, () -> kind.build(null));
        assertThrows(NullPointerException.class, () -> kind.build(Arrays.asList(atom("X", 2), null)));
    }

    @Test
    void documentSnapshotsExpressionsAndNestedChildren() {
        var child = atom("X", 2);
        List<SyntaxNode> inner = new ArrayList<>(List.of(child));
        var compound = Kind.FORM.build(inner);
        List<SyntaxNode> expressions = new ArrayList<>(List.of(compound));
        var document = new SyntaxDocument(expressions, token(TokenType.EOF, 14));
        inner.clear();
        expressions.clear();
        assertEquals(List.of(compound), document.expressions());
        assertEquals(List.of(child), compound.children());
        assertThrows(UnsupportedOperationException.class, () -> document.expressions().clear());
        assertThrows(UnsupportedOperationException.class, () -> compound.children().clear());
    }

    @Test
    void documentRejectsNullExpression() {
        assertThrows(NullPointerException.class,
                () -> new SyntaxDocument(Arrays.asList(atom("X", 0), null), token(TokenType.EOF, 2)));
    }
}
