package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeDiagnosticOrderingTest {
    @ParameterizedTest @ValueSource(longs = {0L, 1L, 42L, 99L, Long.MAX_VALUE})
    void ordersByPathOffsetEndAndStage(long seed) {
        var manifest = manifest("a.zil", Map.of("a.zil", "", "b.zil", ""));
        var lex = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "Lex", span("a.zil", 1, 2));
        var syntax = new SyntaxDiagnostic(SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER, "Syntax", span("a.zil", 1, 2));
        var include = new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_PATH, "Include", span("a.zil", 1, 2));
        var early = new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_PATH, "Early", span("a.zil", 0, 3));
        var shorter = new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_PATH, "Shorter", span("a.zil", 1, 1));
        var longer = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "Longer", span("a.zil", 1, 3));
        var laterPath = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "Other", span("b.zil", 0, 0));
        var expected = List.<SourceDiagnostic>of(early, shorter, lex, syntax, include, longer, laterPath);
        var shuffled = new ArrayList<>(expected);
        Collections.shuffle(shuffled, new Random(seed));
        var ordered = new IncludeResolutionResult.Failure(manifest, TOOL, shuffled).diagnostics();
        assertEquals(expected, ordered);
        for (int i = 0; i < expected.size(); i++) assertSame(expected.get(i), ordered.get(i));
    }

    @Test void equalSameStageSpansRetainEmissionOrder() {
        var m = manifest("a.zil", Map.of("a.zil", ""));
        var a = new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_PATH, "Z", span("a.zil", 0, 0));
        var b = new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_DIRECTIVE, "A", span("a.zil", 0, 0));
        assertEquals(List.of(a, b), new IncludeResolutionResult.Failure(m, TOOL, List.of(a, b)).diagnostics());
        assertEquals(List.of(b, a), new IncludeResolutionResult.Failure(m, TOOL, List.of(b, a)).diagnostics());
    }
}
