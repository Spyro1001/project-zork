package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeDiagnosticTest {
    private static final IncludeCycle CYCLE = new IncludeCycle(List.of(edge("a.zil", "a.zil", 0)));

    @ParameterizedTest @EnumSource(IncludeDiagnosticCode.class)
    void severityIsAlwaysDerived(IncludeDiagnosticCode code) {
        assertEquals(DiagnosticSeverity.ERROR, code.severity());
        var diagnostic = new IncludeDiagnostic(code, "Finding", CYCLE.closingOccurrence().directiveSpan(),
                code == IncludeDiagnosticCode.INCLUDE_TARGET_NOT_FOUND ? Optional.of(path("absent.zil")) : Optional.empty(),
                code == IncludeDiagnosticCode.INCLUDE_CYCLE ? Optional.of(CYCLE) : Optional.empty());
        assertInstanceOf(SourceDiagnostic.class, diagnostic);
        assertSame(code, diagnostic.code());
        assertEquals(code.severity(), diagnostic.severity());
    }

    @ParameterizedTest @EnumSource(value = IncludeDiagnosticCode.class, names = {
            "INCLUDE_TARGET_NOT_FOUND", "INCLUDE_CYCLE"}, mode = EnumSource.Mode.EXCLUDE)
    void plainFindingRejectsPayloads(IncludeDiagnosticCode code) {
        assertThrows(IllegalArgumentException.class, () -> new IncludeDiagnostic(code, "Finding",
                span("a.zil", 0, 20), Optional.of(path("missing.zil")), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> new IncludeDiagnostic(code, "Finding",
                span("a.zil", 0, 20), Optional.empty(), Optional.of(CYCLE)));
    }

    @ParameterizedTest @EnumSource(value = IncludeDiagnosticCode.class, names = {
            "INCLUDE_TARGET_NOT_FOUND", "INCLUDE_CYCLE"})
    void specialCodeRequiresItsPayload(IncludeDiagnosticCode code) {
        assertThrows(IllegalArgumentException.class, () -> new IncludeDiagnostic(code, "Finding", span("a.zil", 0, 20)));
    }

    @Test void cycleMustLocateClosingDirective() {
        assertThrows(IllegalArgumentException.class, () -> new IncludeDiagnostic(
                IncludeDiagnosticCode.INCLUDE_CYCLE, "Cycle", span("a.zil", 1, 20),
                Optional.empty(), Optional.of(CYCLE)));
    }

    @Test void cycleCannotCarryMissingTarget() {
        assertThrows(IllegalArgumentException.class, () -> new IncludeDiagnostic(
                IncludeDiagnosticCode.INCLUDE_CYCLE, "Cycle", span("a.zil", 0, 20),
                Optional.of(path("absent.zil")), Optional.of(CYCLE)));
    }

    @ParameterizedTest @ValueSource(strings = {"", " ", "\t\n"})
    void rejectsBlankMessage(String message) {
        assertThrows(IllegalArgumentException.class, () -> new IncludeDiagnostic(
                IncludeDiagnosticCode.INVALID_INCLUDE_DIRECTIVE, message, span("a.zil", 0, 0)));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4})
    void rejectsNullFields(int which) {
        assertThrows(NullPointerException.class, () -> new IncludeDiagnostic(
                which == 0 ? null : IncludeDiagnosticCode.INVALID_INCLUDE_PATH,
                which == 1 ? null : "Finding", which == 2 ? null : span("a.zil", 0, 1),
                which == 3 ? null : Optional.empty(), which == 4 ? null : Optional.empty()));
    }
}
