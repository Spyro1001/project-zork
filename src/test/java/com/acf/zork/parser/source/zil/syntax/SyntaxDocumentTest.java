package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class SyntaxDocumentTest {
    @ParameterizedTest
    @ValueSource(strings = {"", " \t", "\r\n  "})
    void allowsEmptyAndWhitespaceOnlyDocuments(String source) {
        var tokens = lex(source);
        var eof = tokens.getFirst();
        var document = new SyntaxDocument(List.of(), eof);
        assertSame(eof, document.eof());
        assertEquals(new SourceSpan(PATH, position(0), eof.span().end()), document.span());
        assertEquals(source.length(), document.span().length());
        assertTrue(document.expressions().isEmpty());
    }

    @Test
    void includesLeadingAndTrailingWhitespaceInFullExtent() {
        var t = lex("  A ()   ");
        var list = new ListNode(t.get(1), List.of(), t.get(2));
        var document = new SyntaxDocument(List.of(new AtomNode(t.getFirst()), list), t.getLast());
        assertEquals(span(0, 9), document.span());
        assertEquals(span(2, 3), document.expressions().getFirst().span());
        var equal = new SyntaxDocument(List.of(new AtomNode(t.getFirst()), list), t.getLast());
        assertEquals(equal, document);
        assertEquals(equal.hashCode(), document.hashCode());
        assertNotEquals(document, new SyntaxDocument(document.expressions(), token(TokenType.EOF, 10)));
    }

    @Test
    void rejectsNonEofAndMissingMembers() {
        var eof = token(TokenType.EOF, 1);
        assertThrows(IllegalArgumentException.class, () -> new SyntaxDocument(List.of(), token(TokenType.SYMBOL, 1)));
        assertThrows(NullPointerException.class, () -> new SyntaxDocument(null, eof));
        assertThrows(NullPointerException.class, () -> new SyntaxDocument(List.of(), null));
    }

    @Test
    void rejectsMixedPathsAndExpressionsPastEof() {
        var eof = token(TokenType.EOF, 2);
        var foreign = new AtomNode(token(OTHER, TokenType.SYMBOL, "X", 0));
        assertThrows(IllegalArgumentException.class, () -> new SyntaxDocument(List.of(foreign), eof));
        assertThrows(IllegalArgumentException.class, () -> new SyntaxDocument(List.of(atom("ABC", 0)), eof));
    }

    @Test
    void rejectsReversedAndOverlappingExpressions() {
        var eof = token(TokenType.EOF, 10);
        assertThrows(IllegalArgumentException.class,
                () -> new SyntaxDocument(List.of(atom("X", 3), atom("Y", 1)), eof));
        assertThrows(IllegalArgumentException.class,
                () -> new SyntaxDocument(List.of(atom("XY", 1), atom("Z", 2)), eof));
    }

    @Test
    void rejectsImpossibleCoordinatesRelativeToDocumentOrigin() {
        var impossible = new SourcePosition(0, 2, 1);
        var eof = new Token(TokenType.EOF, "", new SourceSpan(PATH, impossible, impossible));
        assertThrows(IllegalArgumentException.class, () -> new SyntaxDocument(List.of(), eof));
    }

    @Test
    void distinguishesOrderOfDifferentExpressionsAtValidPositions() {
        var eof = token(TokenType.EOF, 2);
        var xy = new SyntaxDocument(List.of(atom("X", 0), atom("Y", 1)), eof);
        var yx = new SyntaxDocument(List.of(atom("Y", 0), atom("X", 1)), eof);
        assertNotEquals(xy, yx);
    }
}
