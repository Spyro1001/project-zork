package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class LexerTest {
    private static final SourcePath PATH = new SourcePath("fixture.zil");
    private final Lexer lexer = new Lexer();

    private static SourcePosition position(int offset, int line, int column) {
        return new SourcePosition(offset, line, column);
    }

    private static Token token(TokenType type, String lexeme,
                               SourcePosition start, SourcePosition end) {
        return new Token(type, lexeme, new SourceSpan(PATH, start, end));
    }

    private static Token eof(SourcePosition position) {
        return token(TokenType.EOF, "", position, position);
    }

    private static Stream<Arguments> emptyAndWhitespaceInputs() {
        return Stream.of(
                Arguments.of("", position(0, 1, 1)),
                Arguments.of(" ", position(1, 1, 2)),
                Arguments.of("\t", position(1, 1, 2)),
                Arguments.of("\f", position(1, 1, 2)),
                Arguments.of("\n", position(1, 2, 1)),
                Arguments.of("\r", position(1, 2, 1)),
                Arguments.of("\r\n", position(2, 2, 1)),
                Arguments.of(" \t\r\n\n\r\f ", position(8, 4, 3))
        );
    }

    @ParameterizedTest
    @MethodSource("emptyAndWhitespaceInputs")
    void emptyAndWhitespaceSourcesHaveOnlyEof(String source, SourcePosition end) {
        LexResult result = lexer.lex(PATH, source);
        assertEquals(List.of(eof(end)), result.tokens());
        assertTrue(result.diagnostics().isEmpty());
        assertFalse(result.hasErrors());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
        "<|FORM_OPEN", ">|FORM_CLOSE", "(|LIST_OPEN", ")|LIST_CLOSE"
    })
    void recognizesIndividualDelimiters(String spelling, TokenType type) {
        LexResult result = lexer.lex(PATH, spelling);
        assertEquals(List.of(
                token(type, spelling, position(0, 1, 1), position(1, 1, 2)),
                eof(position(1, 1, 2))
        ), result.tokens());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void preservesAdjacentDelimitersInSourceOrder() {
        LexResult result = lexer.lex(PATH, "<()>");
        assertEquals(List.of(
                token(TokenType.FORM_OPEN, "<", position(0, 1, 1), position(1, 1, 2)),
                token(TokenType.LIST_OPEN, "(", position(1, 1, 2), position(2, 1, 3)),
                token(TokenType.LIST_CLOSE, ")", position(2, 1, 3), position(3, 1, 4)),
                token(TokenType.FORM_CLOSE, ">", position(3, 1, 4), position(4, 1, 5)),
                eof(position(4, 1, 5))
        ), result.tokens());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void doesNotValidateDelimiterBalance() {
        LexResult result = lexer.lex(PATH, ">))<((>");
        assertEquals(List.of(TokenType.FORM_CLOSE, TokenType.LIST_CLOSE,
                TokenType.LIST_CLOSE, TokenType.FORM_OPEN, TokenType.LIST_OPEN,
                TokenType.LIST_OPEN, TokenType.FORM_CLOSE, TokenType.EOF),
                result.tokens().stream().map(Token::type).toList());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void preservesSpansAcrossLeadingEmbeddedAndTrailingWhitespace() {
        LexResult result = lexer.lex(PATH, " \t<\r\n(\f)\r>\n ");
        assertEquals(List.of(
                token(TokenType.FORM_OPEN, "<", position(2, 1, 3), position(3, 1, 4)),
                token(TokenType.LIST_OPEN, "(", position(5, 2, 1), position(6, 2, 2)),
                token(TokenType.LIST_CLOSE, ")", position(7, 2, 3), position(8, 2, 4)),
                token(TokenType.FORM_CLOSE, ">", position(9, 3, 1), position(10, 3, 2)),
                eof(position(12, 4, 2))
        ), result.tokens());
        assertTrue(result.diagnostics().isEmpty());
    }

    // These exercise the task 3c fallback, not a permanent ZIL validity rule.
    @ParameterizedTest
    @ValueSource(strings = {"\0", "\u00A0", "\u2003", "\u200B", "\u000B"})
    void recoversFromUnrecognizedCharactersWithoutSkippingThem(String raw) {
        LexResult result = lexer.lex(PATH, raw + ">");
        Token unknown = token(TokenType.UNKNOWN, raw, position(0, 1, 1), position(1, 1, 2));
        assertEquals(List.of(unknown,
                token(TokenType.FORM_CLOSE, ">", position(1, 1, 2), position(2, 1, 3)),
                eof(position(2, 1, 3))), result.tokens());
        assertTrue(result.hasErrors());
        assertEquals(1, result.diagnostics().size());
        var diagnostic = result.diagnostics().getFirst();
        assertEquals(DiagnosticCode.UNKNOWN_CHARACTER, diagnostic.code());
        assertEquals(DiagnosticSeverity.ERROR, diagnostic.severity());
        assertEquals(unknown.span(), diagnostic.span());
    }

    @Test
    void recoversOneCodePointAtATimeWithoutSplittingSurrogatePairs() {
        String supplementary = "\uD83D\uDE00";
        LexResult result = lexer.lex(PATH, "<" + supplementary + "\0>");
        Token first = token(TokenType.UNKNOWN, supplementary,
                position(1, 1, 2), position(3, 1, 4));
        Token second = token(TokenType.UNKNOWN, "\0",
                position(3, 1, 4), position(4, 1, 5));
        assertEquals(List.of(
                token(TokenType.FORM_OPEN, "<", position(0, 1, 1), position(1, 1, 2)),
                first, second,
                token(TokenType.FORM_CLOSE, ">", position(4, 1, 5), position(5, 1, 6)),
                eof(position(5, 1, 6))), result.tokens());
        assertEquals(List.of(first.span(), second.span()),
                result.diagnostics().stream().map(diagnostic -> diagnostic.span()).toList());
        assertTrue(result.diagnostics().stream()
                .allMatch(diagnostic -> diagnostic.code() == DiagnosticCode.UNKNOWN_CHARACTER));
        assertEquals("Unrecognized character U+1F600", result.diagnostics().getFirst().message());
        assertTrue(result.hasErrors());
    }

    @Test
    void repeatedInvocationsProduceEqualResultsWithoutLeakingState() {
        LexResult first = lexer.lex(PATH, "<\0>");
        LexResult second = lexer.lex(new SourcePath("other.zil"), "()");
        assertEquals(first, lexer.lex(PATH, "<\0>"));
        assertTrue(first.hasErrors());
        assertFalse(second.hasErrors());
        assertEquals(List.of(TokenType.LIST_OPEN, TokenType.LIST_CLOSE, TokenType.EOF),
                second.tokens().stream().map(Token::type).toList());
        assertTrue(second.tokens().stream()
                .allMatch(token -> token.span().sourcePath().equals(new SourcePath("other.zil"))));
        assertEquals(1, first.diagnostics().size());
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> lexer.lex(null, ""));
        assertThrows(NullPointerException.class, () -> lexer.lex(PATH, null));
    }
}
