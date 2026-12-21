package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class LexerAtomTest {
    private static final SourcePath PATH = new SourcePath("fixture.zil");
    private final Lexer lexer = new Lexer();

    @ParameterizedTest
    @ValueSource(strings = {"ROOM", "Camel-Case", "FOO-BAR", "OPEN?", "==?", "+", "-",
            "*", "=", "123ABC", "42-ROOM", "--42", "+42", "FOO.BAR", "FOO!-",
            "FOO!-OBLIST", "FOO!-BAR!-BAZ", "!-", "*10*", "1.2"})
    void preservesCompleteSymbols(String raw) {
        assertSingleAtom(raw, TokenType.SYMBOL);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "42", "-42", "00042", "-0",
            "999999999999999999999999999999999999999"})
    void classifiesCompleteIntegerSpellingsWithoutRangeChecking(String raw) {
        assertSingleAtom(raw, TokenType.INTEGER);
    }

    @ParameterizedTest
    @ValueSource(strings = {"FOO\\ BAR", "FOO\\<BAR", "FOO\\;BAR", "\\#", "\\.",
            "\\,", "\\\"", "\\42", "\\\\", "FOO\\%BAR", "FOO\\!BAR", "\\\uD83D\uDE00"})
    void consumesEscapesWithoutInterpretingTheirValues(String raw) {
        assertSingleAtom(raw, TokenType.SYMBOL);
    }

    private void assertSingleAtom(String raw, TokenType type) {
        LexResult result = lexer.lex(PATH, raw);
        var end = new SourcePosition(raw.length(), 1, raw.length() + 1);
        assertEquals(List.of(new Token(type, raw,
                new SourceSpan(PATH, new SourcePosition(0, 1, 1), end)),
                new Token(TokenType.EOF, "", new SourceSpan(PATH, end, end))), result.tokens());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void preservesEscapedPageBreakAndCrLf() {
        LexResult result = lexer.lex(PATH, "\\\f FOO\\\r\nBAR>");
        assertEquals(List.of("\\\f", "FOO\\\r\nBAR", ">", ""),
                result.tokens().stream().map(Token::lexeme).toList());
        assertEquals(new SourcePosition(3, 1, 4), result.tokens().get(1).span().start());
        assertEquals(new SourcePosition(12, 2, 4), result.tokens().get(1).span().end());
        assertFalse(result.hasErrors());
    }

    @Test
    void separatesAdjacentAtomsAndDelimiters() {
        LexResult result = lexer.lex(PATH, "<FOO(42)BAR>");
        assertEquals(List.of(TokenType.FORM_OPEN, TokenType.SYMBOL, TokenType.LIST_OPEN,
                TokenType.INTEGER, TokenType.LIST_CLOSE, TokenType.SYMBOL,
                TokenType.FORM_CLOSE, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertEquals(List.of("<", "FOO", "(", "42", ")", "BAR", ">", ""),
                result.tokens().stream().map(Token::lexeme).toList());
        assertFalse(result.hasErrors());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\\", "FOO\\", "42\\"})
    void preservesDanglingEscapeAndReportsError(String raw) {
        LexResult result = lexer.lex(PATH, raw);
        Token token = result.tokens().getFirst();
        assertEquals(TokenType.SYMBOL, token.type());
        assertEquals(raw, token.lexeme());
        assertEquals(2, result.tokens().size());
        assertEquals(TokenType.EOF, result.tokens().getLast().type());
        assertEquals(1, result.diagnostics().size());
        assertEquals(DiagnosticCode.DANGLING_ESCAPE, result.diagnostics().getFirst().code());
        assertEquals(token.span(), result.diagnostics().getFirst().span());
        assertTrue(result.hasErrors());
    }

    @Test
    void resumesAfterUnsupportedCharacterBetweenAtoms() {
        LexResult result = lexer.lex(PATH, "A\uD83D\uDE00B\0C");
        assertEquals(List.of(TokenType.SYMBOL, TokenType.UNKNOWN, TokenType.SYMBOL,
                TokenType.UNKNOWN, TokenType.SYMBOL, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertEquals(List.of("A", "\uD83D\uDE00", "B", "\0", "C", ""),
                result.tokens().stream().map(Token::lexeme).toList());
        assertEquals(List.of(result.tokens().get(1).span(), result.tokens().get(3).span()),
                result.diagnostics().stream().map(diagnostic -> diagnostic.span()).toList());
        assertTrue(result.hasErrors());
    }
}
