package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class TokenStreamInvariantTest {
    @ParameterizedTest
    @ValueSource(strings = {"<", ">", "(>", ",", "#", "[", "\"unclosed", " \r\n< A\r\"😀\" >\n"})
    void acceptsSourceRegardlessOfGrammarOrLexicalErrors(String source) {
        var input = input(source);
        var cursor = new TokenCursor(input);
        assertSame(input.tokens().getFirst(), cursor.peek());
        assertEquals(input.tokens().getLast().span().end(), cursor.extent().end());
        assertEquals(source.length(), cursor.extent().length());
    }

    private enum InvalidStream {
        FOREIGN_TOKEN, FOREIGN_EOF, REVERSED, OVERLAP, TOKEN_PAST_EOF,
        BAD_ORIGIN, INCONSISTENT_ADJACENCY, INCONSISTENT_GAP,
        FOREIGN_DIAGNOSTIC, DIAGNOSTIC_PAST_EOF, BAD_DIAGNOSTIC_COORDINATES;

        LexResult input() {
            var a = token(TokenType.SYMBOL, "X", 0);
            var b = token(TokenType.SYMBOL, "Y", 1);
            var eof = token(TokenType.EOF, 2);
            return switch (this) {
                case FOREIGN_TOKEN -> stream(token(OTHER, TokenType.SYMBOL, "X", 0), b, eof);
                case FOREIGN_EOF -> stream(a, b, token(OTHER, TokenType.EOF, "", 2));
                case REVERSED -> stream(b, a, eof);
                case OVERLAP -> stream(token(TokenType.SYMBOL, "XX", 0), b, eof);
                case TOKEN_PAST_EOF -> stream(token(TokenType.SYMBOL, "X", 3), eof);
                case BAD_ORIGIN -> stream(positioned(TokenType.EOF, "", 0, 2, 1, 0, 2, 1));
                case INCONSISTENT_ADJACENCY -> stream(a,
                        positioned(TokenType.SYMBOL, "Y", 1, 2, 1, 2, 2, 2),
                        positioned(TokenType.EOF, "", 2, 2, 2, 2, 2, 2));
                case INCONSISTENT_GAP -> stream(a,
                        positioned(TokenType.SYMBOL, "Y", 2, 1, 5, 3, 1, 6),
                        positioned(TokenType.EOF, "", 3, 1, 6, 3, 1, 6));
                case FOREIGN_DIAGNOSTIC -> new LexResult(List.of(a, b, eof), List.of(
                        new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "foreign",
                                new SourceSpan(OTHER, position(0), position(1)))));
                case DIAGNOSTIC_PAST_EOF -> new LexResult(List.of(a, b, eof), List.of(lexical("late", 2, 3)));
                case BAD_DIAGNOSTIC_COORDINATES -> new LexResult(List.of(a, b, eof), List.of(
                        new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "bad coordinates",
                                new SourceSpan(PATH, new SourcePosition(0, 2, 1), new SourcePosition(1, 2, 2)))));
            };
        }
    }

    @ParameterizedTest
    @EnumSource(InvalidStream.class)
    void rejectsStructurallyInvalidCallerInput(InvalidStream kind) {
        var input = kind.input();
        assertThrows(IllegalArgumentException.class, () -> new TokenCursor(input));
        assertThrows(IllegalArgumentException.class, () -> new ParseSession(input));
        var finding = new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX,
                "finding", input.tokens().getLast().span());
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input, Optional.empty(), List.of(finding)));
    }

    @Test
    void acceptsGapsAndZeroWidthEofDiagnostic() {
        var input = new LexResult(List.of(token(TokenType.SYMBOL, "X", 3), token(TokenType.EOF, 10)),
                List.of(lexical("at EOF", 10, 10)));
        var cursor = new TokenCursor(input);
        assertEquals(span(0, 10), cursor.extent());
        assertSame(input.tokens().getFirst(), cursor.advance());
        assertTrue(cursor.isAtEnd());
    }

    private static Token positioned(TokenType type, String raw, int start, int startLine, int startColumn,
                                    int end, int endLine, int endColumn) {
        return new Token(type, raw, new SourceSpan(PATH,
                new SourcePosition(start, startLine, startColumn), new SourcePosition(end, endLine, endColumn)));
    }
}
