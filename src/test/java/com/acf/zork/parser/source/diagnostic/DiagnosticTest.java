package com.acf.zork.parser.source.diagnostic;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class DiagnosticTest {
    private static final SourcePath PATH = new SourcePath("fixture.zil");
    private static final SourcePosition START = new SourcePosition(0, 1, 1);
    private static final SourceSpan SPAN = new SourceSpan(PATH, START, new SourcePosition(1, 1, 2));
    private static final DiagnosticCode CODE = DiagnosticCode.UNKNOWN_CHARACTER;
    private static final String MESSAGE = "Unknown character";

    @Test
    void preservesDiagnosticComponents() {
        Diagnostic diagnostic = new Diagnostic(CODE, MESSAGE, SPAN);
        assertEquals(CODE, diagnostic.code());
        assertEquals(MESSAGE, diagnostic.message());
        assertEquals(SPAN, diagnostic.span());
    }

    @ParameterizedTest
    @EnumSource(DiagnosticCode.class)
    void delegatesSeverityToDiagnosticCode(DiagnosticCode code) {
        assertEquals(code.severity(), new Diagnostic(code, MESSAGE, SPAN).severity());
    }

    @Test
    void assignsErrorSeverityToLexicalErrors() {
        assertEquals(DiagnosticSeverity.ERROR, DiagnosticCode.UNKNOWN_CHARACTER.severity());
        assertEquals(DiagnosticSeverity.ERROR, DiagnosticCode.UNTERMINATED_STRING.severity());
        assertEquals(DiagnosticSeverity.ERROR, DiagnosticCode.DANGLING_ESCAPE.severity());
        assertEquals(DiagnosticSeverity.ERROR, DiagnosticCode.INCOMPLETE_CHARACTER_LITERAL.severity());
        assertEquals(DiagnosticSeverity.ERROR, DiagnosticCode.INVALID_CHARACTER_LITERAL.severity());
    }

    @Test
    void rejectsNullCode() {
        assertThrows(NullPointerException.class,
                () -> new Diagnostic(null, MESSAGE, SPAN));
    }

    @Test
    void rejectsNullMessage() {
        assertThrows(NullPointerException.class,
                () -> new Diagnostic(CODE, null, SPAN));
    }

    @Test
    void rejectsNullSpan() {
        assertThrows(NullPointerException.class,
                () -> new Diagnostic(CODE, MESSAGE, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\n", " \t\r\n "})
    void rejectsBlankMessages(String message) {
        assertThrows(IllegalArgumentException.class,
                () -> new Diagnostic(CODE, message, SPAN));
    }

    @Test
    void acceptsZeroWidthSpan() {
        SourceSpan emptySpan = new SourceSpan(PATH, START, START);
        Diagnostic diagnostic = new Diagnostic(DiagnosticCode.UNTERMINATED_STRING,
                "Expected closing quotation mark", emptySpan);
        assertEquals(0, diagnostic.span().length());
    }

    @Test
    void preservesMessageFormatting() {
        String formatted = "  Unknown character\n";
        assertEquals(formatted, new Diagnostic(CODE, formatted, SPAN).message());
    }

    @Test
    void providesValueEquality() {
        Diagnostic first = new Diagnostic(CODE, MESSAGE, SPAN);
        Diagnostic second = new Diagnostic(CODE, MESSAGE, SPAN);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
