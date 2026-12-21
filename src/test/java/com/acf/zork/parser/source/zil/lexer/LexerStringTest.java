package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class LexerStringTest {
    private static final SourcePath PATH = new SourcePath("fixture.zil");
    private final Lexer lexer = new Lexer();

    @ParameterizedTest
    @ValueSource(strings = {"\"\"", "\"hello\"", "\"<()>,.!#;%'\"", "\"a\\\"b\"",
            "\"a\\\\b\"", "\"\\n\\t\\r\"", "\"\uD83D\uDE00\"", "\"a\\\\\""})
    void preservesRawStringsAndEscapes(String raw) {
        LexResult result = lexer.lex(PATH, raw + ">");
        assertEquals(List.of(TokenType.STRING, TokenType.FORM_CLOSE, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertEquals(raw, result.tokens().getFirst().lexeme());
        assertEquals(new SourcePosition(0, 1, 1), result.tokens().getFirst().span().start());
        assertEquals(new SourcePosition(raw.length(), 1, raw.length() + 1),
                result.tokens().getFirst().span().end());
        assertFalse(result.hasErrors());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\n", "\r", "\r\n"})
    void preservesPhysicalNewlinesAndFollowingTokenCoordinates(String newline) {
        String raw = "\"A" + newline + "B\"";
        LexResult result = lexer.lex(PATH, raw + "Z");
        assertEquals(List.of(raw, "Z", ""), result.tokens().stream().map(Token::lexeme).toList());
        assertEquals(new SourcePosition(raw.length(), 2, 3), result.tokens().getFirst().span().end());
        assertEquals(new SourcePosition(raw.length(), 2, 3), result.tokens().get(1).span().start());
        assertFalse(result.hasErrors());
    }

    @Test
    void preservesEscapedCrLfAndSupplementaryCodePoint() {
        String raw = "\"A\\\r\n\\\uD83D\uDE00\"";
        LexResult result = lexer.lex(PATH, raw);
        assertEquals(raw, result.tokens().getFirst().lexeme());
        assertEquals(new SourcePosition(raw.length(), 2, 5), result.tokens().getFirst().span().end());
        assertFalse(result.hasErrors());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"", "\"A", "\"A\\", "\"A\\\"", "\"A\r\nB"})
    void preservesUnterminatedStringWithOneDiagnostic(String raw) {
        LexResult result = lexer.lex(PATH, raw);
        Token token = result.tokens().getFirst();
        assertEquals(TokenType.STRING, token.type());
        assertEquals(raw, token.lexeme());
        assertEquals(List.of(TokenType.STRING, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertEquals(1, result.diagnostics().size());
        assertEquals(DiagnosticCode.UNTERMINATED_STRING, result.diagnostics().getFirst().code());
        assertEquals(token.span(), result.diagnostics().getFirst().span());
        assertEquals(token.span().end(), result.tokens().getLast().span().start());
        assertTrue(result.hasErrors());
    }
}
