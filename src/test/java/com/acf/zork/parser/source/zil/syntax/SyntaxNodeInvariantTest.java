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

class SyntaxNodeInvariantTest {
    @ParameterizedTest
    @EnumSource(Kind.class)
    void rejectsWrongDelimiterTypes(Kind kind) {
        Kind other = kind == Kind.FORM ? Kind.LIST : Kind.FORM;
        assertThrows(IllegalArgumentException.class,
                () -> kind.build(token(other.openType, 0), List.of(), token(kind.closeType, 2)));
        assertThrows(IllegalArgumentException.class,
                () -> kind.build(token(kind.openType, 0), List.of(), token(other.closeType, 2)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void rejectsReversedAndOverlappingDelimiters(Kind kind) {
        assertThrows(IllegalArgumentException.class,
                () -> kind.build(token(kind.openType, 2), List.of(), token(kind.closeType, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> kind.build(token(kind.openType, 0), List.of(), token(kind.closeType, 0)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void rejectsOutOfBoundsChildren(Kind kind) {
        assertThrows(IllegalArgumentException.class, () -> kind.build(List.of(atom("X", 0))));
        assertThrows(IllegalArgumentException.class, () -> kind.build(List.of(atom("XYZ", 11))));
        var nested = new ListNode(token(TokenType.LIST_OPEN, 10), List.of(), token(TokenType.LIST_CLOSE, 13));
        assertThrows(IllegalArgumentException.class, () -> kind.build(List.of(nested)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void rejectsReversedOverlappingAndRepeatedChildren(Kind kind) {
        var atom = atom("X", 2);
        assertThrows(IllegalArgumentException.class, () -> kind.build(List.of(atom("Y", 4), atom)));
        assertThrows(IllegalArgumentException.class, () -> kind.build(List.of(atom("AB", 2), atom("C", 3))));
        assertThrows(IllegalArgumentException.class, () -> kind.build(List.of(atom, atom)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void rejectsForeignChildAndDelimiter(Kind kind) {
        var foreign = new AtomNode(token(OTHER, TokenType.SYMBOL, "X", 2));
        assertThrows(IllegalArgumentException.class, () -> kind.build(List.of(foreign)));
        var close = token(OTHER, kind.closeType, token(kind.closeType, 4).lexeme(), 4);
        assertThrows(IllegalArgumentException.class,
                () -> kind.build(token(kind.openType, 0), List.of(), close));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void rejectsIncompatibleCoordinatesInSourceGaps(Kind kind) {
        var inconsistent = new AtomNode(new Token(TokenType.SYMBOL, "X",
                new SourceSpan(PATH, new SourcePosition(2, 1, 6), new SourcePosition(3, 1, 7))));
        assertThrows(IllegalArgumentException.class, () -> kind.build(List.of(inconsistent)));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void allowsAdjacentChildrenAndWhitespaceGaps(Kind kind) {
        var children = List.<SyntaxNode>of(atom("A", 1), atom("B", 2), atom("C", 10));
        var node = kind.build(children);
        assertEquals(children, node.children());
        assertEquals(span(0, 13), node.span());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void rejectsNullDelimiters(Kind kind) {
        assertThrows(NullPointerException.class,
                () -> kind.build(null, List.of(), token(kind.closeType, 1)));
        assertThrows(NullPointerException.class,
                () -> kind.build(token(kind.openType, 0), List.of(), null));
    }

    @Test
    void manuallyBuildsMultilineTreeFromRealLexerOutput() {
        var t = lex(" \r\n<TEST (42\r\n\"😀\")>\n");
        var number = new AtomNode(t.get(3));
        var string = new AtomNode(t.get(4));
        var list = new ListNode(t.get(2), List.of(number, string), t.get(5));
        var form = new FormNode(t.get(0), List.of(new AtomNode(t.get(1)), list), t.get(6));
        var document = new SyntaxDocument(List.of(form), t.get(7));
        assertEquals(new SourceSpan(PATH, new SourcePosition(3, 2, 1),
                new SourcePosition(20, 3, 7)), form.span());
        assertEquals(new SourceSpan(PATH, new SourcePosition(9, 2, 7),
                new SourcePosition(19, 3, 6)), list.span());
        assertEquals(new SourceSpan(PATH, position(0), new SourcePosition(21, 4, 1)), document.span());
        assertSame(t.get(4), string.token());
        assertSame(t.get(7), document.eof());
    }
}
