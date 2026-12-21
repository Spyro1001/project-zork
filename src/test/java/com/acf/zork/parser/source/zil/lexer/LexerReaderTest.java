package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class LexerReaderTest {
    private static final SourcePath PATH = new SourcePath("fixture.zil");
    private final Lexer lexer = new Lexer();

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
        ",|COMMA", ".|DOT", "'|QUOTE", "!|EXCLAMATION", "#|HASH", ";|SEMICOLON", "%|PERCENT"
    })
    void preservesReaderPrefix(String raw, TokenType type) {
        LexResult result = lexer.lex(PATH, raw + "FOO");
        assertEquals(List.of(type, TokenType.SYMBOL, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertEquals(List.of(raw, "FOO", ""), result.tokens().stream().map(Token::lexeme).toList());
        assertFalse(result.hasErrors());
    }

    @Test
    void preservesReaderCombinationsAndSuppressedNestedFormsWithoutExecutingThem() {
        LexResult result = lexer.lex(PATH, "!,X !.Y !<F> ;<(A)\n(B)> %%<G> #TYPE 'Z");
        assertEquals(List.of(TokenType.EXCLAMATION, TokenType.COMMA, TokenType.SYMBOL,
                TokenType.EXCLAMATION, TokenType.DOT, TokenType.SYMBOL,
                TokenType.EXCLAMATION, TokenType.FORM_OPEN, TokenType.SYMBOL, TokenType.FORM_CLOSE,
                TokenType.SEMICOLON, TokenType.FORM_OPEN, TokenType.LIST_OPEN, TokenType.SYMBOL,
                TokenType.LIST_CLOSE, TokenType.LIST_OPEN, TokenType.SYMBOL, TokenType.LIST_CLOSE,
                TokenType.FORM_CLOSE, TokenType.PERCENT, TokenType.PERCENT, TokenType.FORM_OPEN,
                TokenType.SYMBOL, TokenType.FORM_CLOSE, TokenType.HASH, TokenType.SYMBOL,
                TokenType.QUOTE, TokenType.SYMBOL, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertFalse(result.hasErrors());
    }

    @ParameterizedTest
    @ValueSource(strings = {"!\\A", "!\\\"", "!\\<", "!\\>", "!\\;", "!\\,", "!\\.",
            "!\\!", "!\\\\", "!\\ ", "!\\\t", "!\"A"})
    void characterLiteralTakesPrecedenceOverReaderAndStructuralPunctuation(String raw) {
        LexResult result = lexer.lex(PATH, raw + "X>");
        assertEquals(List.of(TokenType.CHARACTER, TokenType.SYMBOL, TokenType.FORM_CLOSE, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertEquals(List.of(raw, "X", ">", ""), result.tokens().stream().map(Token::lexeme).toList());
        assertEquals(new SourcePosition(raw.length(), 1, raw.length() + 1),
                result.tokens().getFirst().span().end());
        assertFalse(result.hasErrors());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\n", "\r", "\r\n"})
    void consumesPhysicalLineBreakAsOneLogicalCharacter(String newline) {
        String raw = "!\\" + newline;
        LexResult result = lexer.lex(PATH, raw + ">");
        assertEquals(List.of(TokenType.CHARACTER, TokenType.FORM_CLOSE, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertEquals(raw, result.tokens().getFirst().lexeme());
        assertEquals(new SourcePosition(raw.length(), 2, 1), result.tokens().getFirst().span().end());
        assertFalse(result.hasErrors());
    }

    @ParameterizedTest
    @ValueSource(strings = {"!\\", "!\""})
    void preservesIncompleteCharacterLiteral(String raw) {
        LexResult result = lexer.lex(PATH, raw);
        Token token = result.tokens().getFirst();
        assertEquals(TokenType.CHARACTER, token.type());
        assertEquals(raw, token.lexeme());
        assertEquals(2, result.tokens().size());
        assertEquals(1, result.diagnostics().size());
        assertEquals(DiagnosticCode.INCOMPLETE_CHARACTER_LITERAL, result.diagnostics().getFirst().code());
        assertEquals(token.span(), result.diagnostics().getFirst().span());
        assertTrue(result.hasErrors());
    }

    @ParameterizedTest
    @ValueSource(strings = {"!\\\u00E9", "!\\\uD83D\uDE00"})
    void preservesInvalidCharacterLiteralAndRecovers(String raw) {
        LexResult result = lexer.lex(PATH, raw + ">");
        assertEquals(List.of(TokenType.CHARACTER, TokenType.FORM_CLOSE, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        Token token = result.tokens().getFirst();
        assertEquals(raw, token.lexeme());
        assertEquals(1, result.diagnostics().size());
        assertEquals(DiagnosticCode.INVALID_CHARACTER_LITERAL, result.diagnostics().getFirst().code());
        assertEquals(token.span(), result.diagnostics().getFirst().span());
        assertTrue(result.hasErrors());
    }
}
