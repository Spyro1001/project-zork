package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class LexResultTest {
    private static final SourcePath PATH = new SourcePath("fixture.zil");

    private static SourceSpan span(int start, int end) {
        return new SourceSpan(PATH, new SourcePosition(start, 1, start + 1),
                new SourcePosition(end, 1, end + 1));
    }

    private static final Token OPEN = new Token(TokenType.FORM_OPEN, "<", span(0, 1));
    private static final Token CLOSE = new Token(TokenType.FORM_CLOSE, ">", span(1, 2));
    private static final Token EOF = new Token(TokenType.EOF, "", span(2, 2));
    private static final Diagnostic FIRST_ERROR = new Diagnostic(
            DiagnosticCode.UNKNOWN_CHARACTER, "Unknown character", span(0, 1));
    private static final Diagnostic SECOND_ERROR = new Diagnostic(
            DiagnosticCode.UNTERMINATED_STRING, "Unterminated string", span(1, 2));

    @Test
    void acceptsValidTokenStream() {
        List<Token> tokens = List.of(OPEN, CLOSE, EOF);
        LexResult result = new LexResult(tokens, List.of());
        assertEquals(tokens, result.tokens());
        assertTrue(result.diagnostics().isEmpty());
        assertFalse(result.hasErrors());
    }

    @Test
    void acceptsEmptySource() {
        Token emptyEof = new Token(TokenType.EOF, "", span(0, 0));
        LexResult result = new LexResult(List.of(emptyEof), List.of());
        assertEquals(List.of(emptyEof), result.tokens());
        assertFalse(result.hasErrors());
    }

    @Test
    void rejectsNullTokenList() {
        assertThrows(NullPointerException.class,
                () -> new LexResult(null, List.of()));
    }

    @Test
    void rejectsNullDiagnosticList() {
        assertThrows(NullPointerException.class,
                () -> new LexResult(List.of(EOF), null));
    }

    @Test
    void rejectsNullTokenElements() {
        List<Token> tokens = Arrays.asList(OPEN, null, EOF);
        assertThrows(NullPointerException.class,
                () -> new LexResult(tokens, List.of()));
    }

    @Test
    void rejectsNullDiagnosticElements() {
        List<Diagnostic> diagnostics = Arrays.asList(FIRST_ERROR, null);
        assertThrows(NullPointerException.class,
                () -> new LexResult(List.of(EOF), diagnostics));
    }

    @Test
    void rejectsEmptyTokenStream() {
        assertThrows(IllegalArgumentException.class,
                () -> new LexResult(List.of(), List.of()));
    }

    @Test
    void rejectsMissingEof() {
        assertThrows(IllegalArgumentException.class,
                () -> new LexResult(List.of(OPEN, CLOSE), List.of()));
    }

    @Test
    void rejectsNonterminalEof() {
        assertThrows(IllegalArgumentException.class,
                () -> new LexResult(List.of(OPEN, EOF, CLOSE), List.of()));
    }

    @Test
    void rejectsDuplicateEof() {
        assertThrows(IllegalArgumentException.class,
                () -> new LexResult(List.of(OPEN, EOF, EOF), List.of()));
    }

    @Test
    void defensivelyCopiesTokens() {
        List<Token> tokens = new ArrayList<>(List.of(OPEN, CLOSE, EOF));
        LexResult result = new LexResult(tokens, List.of());
        tokens.clear();
        assertEquals(List.of(OPEN, CLOSE, EOF), result.tokens());
    }

    @Test
    void defensivelyCopiesDiagnostics() {
        List<Diagnostic> diagnostics = new ArrayList<>(List.of(FIRST_ERROR));
        LexResult result = new LexResult(List.of(EOF), diagnostics);
        diagnostics.clear();
        assertEquals(List.of(FIRST_ERROR), result.diagnostics());
        assertTrue(result.hasErrors());
    }

    @Test
    void exposesUnmodifiableTokens() {
        LexResult result = new LexResult(List.of(OPEN, EOF), List.of());
        assertThrows(UnsupportedOperationException.class, () -> result.tokens().clear());
    }

    @Test
    void exposesUnmodifiableDiagnostics() {
        LexResult result = new LexResult(List.of(EOF), List.of(FIRST_ERROR));
        assertThrows(UnsupportedOperationException.class, () -> result.diagnostics().clear());
    }

    @Test
    void preservesDiagnosticEmissionOrder() {
        List<Diagnostic> diagnostics = List.of(SECOND_ERROR, FIRST_ERROR);
        LexResult result = new LexResult(List.of(EOF), diagnostics);
        assertEquals(diagnostics, result.diagnostics());
    }

    @Test
    void preservesTokensWhenErrorsExist() {
        Token unknown = new Token(TokenType.UNKNOWN, "\0", span(1, 2));
        List<Token> tokens = List.of(OPEN, unknown, EOF);
        Diagnostic error = new Diagnostic(
                DiagnosticCode.UNKNOWN_CHARACTER, "Unknown character", unknown.span());
        LexResult result = new LexResult(tokens, List.of(error));
        assertTrue(result.hasErrors());
        assertEquals(tokens, result.tokens());
        assertEquals(List.of(error), result.diagnostics());
    }

    // Automatically exercises warning-only and mixed diagnostic results when
    // the first real warning code is introduced; no synthetic production code.
    @ParameterizedTest
    @EnumSource(DiagnosticCode.class)
    void classifiesResultByDiagnosticSeverity(DiagnosticCode code) {
        Diagnostic finding = new Diagnostic(code, "Finding", span(0, 1));
        boolean expectedError = code.severity() == DiagnosticSeverity.ERROR;
        assertEquals(expectedError, new LexResult(List.of(OPEN, EOF), List.of(finding)).hasErrors());
        assertEquals(expectedError, new LexResult(List.of(OPEN, EOF), List.of(finding, finding)).hasErrors());
        assertTrue(new LexResult(List.of(OPEN, EOF), List.of(finding, FIRST_ERROR)).hasErrors());
    }

    @Test
    void providesValueEquality() {
        LexResult first = new LexResult(List.of(OPEN, EOF), List.of(FIRST_ERROR));
        LexResult second = new LexResult(List.of(OPEN, EOF), List.of(FIRST_ERROR));
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
