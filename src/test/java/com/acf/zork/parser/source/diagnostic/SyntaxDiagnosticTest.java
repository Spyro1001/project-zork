package com.acf.zork.parser.source.diagnostic;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class SyntaxDiagnosticTest {
    private static final SourcePath PATH = new SourcePath("sample.zil");
    private static final SourceSpan OPENING = new SourceSpan(PATH,
            new SourcePosition(0, 1, 1), new SourcePosition(1, 1, 2));
    private static final SourceSpan PRIMARY = new SourceSpan(PATH,
            new SourcePosition(4, 1, 5), new SourcePosition(5, 1, 6));
    private static final SyntaxDiagnosticCode CODE = SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER;

    @ParameterizedTest
    @EnumSource(SyntaxDiagnosticCode.class)
    void codeOwnsSeverity(SyntaxDiagnosticCode code) {
        SourceDiagnostic diagnostic = new SyntaxDiagnostic(code, "finding", PRIMARY);
        assertEquals(code.severity(), diagnostic.severity());
        assertEquals(DiagnosticSeverity.ERROR, diagnostic.severity());
        assertSame(PRIMARY, diagnostic.span());
        assertEquals("finding", diagnostic.message());
    }

    @Test
    void retainsPrimaryAndRelatedLocationsAndValueEquality() {
        var diagnostic = new SyntaxDiagnostic(CODE, "expected )", PRIMARY, Optional.of(OPENING));
        var equal = new SyntaxDiagnostic(CODE, "expected )", PRIMARY, Optional.of(OPENING));
        assertSame(PRIMARY, diagnostic.span());
        assertSame(OPENING, diagnostic.relatedSpan().orElseThrow());
        assertEquals(CODE, diagnostic.code());
        assertEquals(equal, diagnostic);
        assertEquals(equal.hashCode(), diagnostic.hashCode());
        assertNotEquals(diagnostic, new SyntaxDiagnostic(CODE, "expected )", PRIMARY));
    }

    @Test
    void convenienceConstructorUsesEmptyOptionalAndRetainsMessageFormatting() {
        var diagnostic = new SyntaxDiagnostic(CODE, "  message\n", PRIMARY);
        assertTrue(diagnostic.relatedSpan().isEmpty());
        assertEquals("  message\n", diagnostic.message());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\r\n", " \t\r\n "})
    void rejectsBlankMessages(String message) {
        assertThrows(IllegalArgumentException.class, () -> new SyntaxDiagnostic(CODE, message, PRIMARY));
    }

    @Test
    void rejectsNullCode() {
        assertThrows(NullPointerException.class, () -> new SyntaxDiagnostic(null, "finding", PRIMARY));
    }

    @Test
    void rejectsNullMessage() {
        assertThrows(NullPointerException.class, () -> new SyntaxDiagnostic(CODE, null, PRIMARY));
    }

    @Test
    void rejectsNullPrimarySpan() {
        assertThrows(NullPointerException.class, () -> new SyntaxDiagnostic(CODE, "finding", null));
    }

    @Test
    void rejectsNullRelatedOptional() {
        assertThrows(NullPointerException.class, () -> new SyntaxDiagnostic(CODE, "finding", PRIMARY, null));
    }

    @Test
    void rejectsCrossSourceRelatedSpan() {
        var foreign = new SourceSpan(new SourcePath("other.zil"), OPENING.start(), OPENING.end());
        assertThrows(IllegalArgumentException.class,
                () -> new SyntaxDiagnostic(CODE, "finding", PRIMARY, Optional.of(foreign)));
    }

    @Test
    void acceptsZeroWidthPrimaryAtEof() {
        var eof = new SourceSpan(PATH, PRIMARY.end(), PRIMARY.end());
        var diagnostic = new SyntaxDiagnostic(SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER,
                "missing delimiter", eof, Optional.of(OPENING));
        assertEquals(0, diagnostic.span().length());
        assertSame(OPENING, diagnostic.relatedSpan().orElseThrow());
    }

    @Test
    void lexicalDiagnosticAlsoImplementsSharedAbstraction() {
        SourceDiagnostic diagnostic = new Diagnostic(DiagnosticCode.DANGLING_ESCAPE, "escape", PRIMARY);
        assertEquals(DiagnosticSeverity.ERROR, diagnostic.severity());
        assertSame(PRIMARY, diagnostic.span());
        assertEquals("escape", diagnostic.message());
    }
}
