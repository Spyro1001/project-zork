package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.ImportIdentity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeResolutionResultTest {
    @TempDir Path root;

    @Test void successDelegatesReadOnlyContract() throws IOException {
        var graph = diamond(root);
        IncludeResolutionResult result = new IncludeResolutionResult.Success(graph);
        assertSame(graph, assertInstanceOf(IncludeResolutionResult.Success.class, result).source());
        assertSame(graph.manifest(), result.manifest());
        assertSame(graph.identity(), result.identity());
        assertSame(graph.diagnostics(), result.diagnostics());
    }

    @Test void failureRetainsOriginalFindingAndIdentity() {
        var manifest = manifest("a.zil", Map.of("a.zil", ""));
        var finding = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "Finding", span("a.zil", 0, 0));
        IncludeResolutionResult result = new IncludeResolutionResult.Failure(manifest, TOOL, List.of(finding));
        assertInstanceOf(IncludeResolutionResult.Failure.class, result);
        assertSame(manifest, result.manifest());
        assertEquals(new ImportIdentity(manifest.source(), TOOL), result.identity());
        assertSame(finding, result.diagnostics().getFirst());
    }

    @Test void failureCanPublishCycleEvidenceWithoutGraph() {
        var manifest = manifest("a.zil", Map.of("a.zil", "", "b.zil", ""));
        var cycle = new IncludeCycle(List.of(edge("a.zil", "b.zil", 0), edge("b.zil", "a.zil", 0)));
        var finding = new IncludeDiagnostic(IncludeDiagnosticCode.INCLUDE_CYCLE, "Cycle",
                cycle.closingOccurrence().directiveSpan(), Optional.empty(), Optional.of(cycle));
        var failure = new IncludeResolutionResult.Failure(manifest, TOOL, List.of(finding));
        assertSame(finding, failure.diagnostics().getFirst());
        assertSame(cycle, assertInstanceOf(IncludeDiagnostic.class, failure.diagnostics().getFirst()).cycle().orElseThrow());
    }

    @Test void failureRequiresErrorEvidence() {
        assertThrows(IllegalArgumentException.class, () -> new IncludeResolutionResult.Failure(
                manifest("a.zil", Map.of("a.zil", "")), TOOL, List.of()));
    }

    @Test void rejectsNonManifestDiagnostic() {
        var manifest = manifest("a.zil", Map.of("a.zil", ""));
        var finding = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "Finding", span("b.zil", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new IncludeResolutionResult.Failure(manifest, TOOL, List.of(finding)));
    }

    @Test void rejectsMissingTargetAlreadyInManifest() {
        var manifest = manifest("a.zil", Map.of("a.zil", "", "b.zil", ""));
        var finding = new IncludeDiagnostic(IncludeDiagnosticCode.INCLUDE_TARGET_NOT_FOUND, "Missing",
                span("a.zil", 0, 0), Optional.of(path("b.zil")), Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> new IncludeResolutionResult.Failure(manifest, TOOL, List.of(finding)));
    }

    @Test void missingTargetMayBeOutsideManifest() {
        var manifest = manifest("a.zil", Map.of("a.zil", ""));
        var finding = new IncludeDiagnostic(IncludeDiagnosticCode.INCLUDE_TARGET_NOT_FOUND, "Missing",
                span("a.zil", 0, 0), Optional.of(path("absent.zil")), Optional.empty());
        assertSame(finding, new IncludeResolutionResult.Failure(manifest, TOOL, List.of(finding)).diagnostics().getFirst());
    }

    @Test void rejectsCycleWithUnknownParticipant() {
        var manifest = manifest("a.zil", Map.of("a.zil", ""));
        var cycle = new IncludeCycle(List.of(edge("b.zil", "a.zil", 0), edge("a.zil", "b.zil", 0)));
        var finding = new IncludeDiagnostic(IncludeDiagnosticCode.INCLUDE_CYCLE, "Cycle",
                cycle.closingOccurrence().directiveSpan(), Optional.empty(), Optional.of(cycle));
        assertThrows(IllegalArgumentException.class, () -> new IncludeResolutionResult.Failure(manifest, TOOL, List.of(finding)));
    }

    @Test void rejectsUnrecognizedDiagnosticImplementations() {
        SourceDiagnostic diagnostic = new SourceDiagnostic() {
            @Override public SourceSpan span() { return IncludeFixtures.span("a.zil", 0, 0); }
            @Override public String message() { return "Unknown"; }
            @Override public DiagnosticSeverity severity() { return DiagnosticSeverity.WARNING; }
        };
        assertThrows(IllegalArgumentException.class, () -> new IncludeResolutionResult.Failure(
                manifest("a.zil", Map.of("a.zil", "")), TOOL, List.of(diagnostic)));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3})
    void rejectsNullFailureArguments(int kind) {
        var m = manifest("a.zil", Map.of("a.zil", ""));
        var d = new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_PATH, "Finding", span("a.zil", 0, 0));
        assertThrows(NullPointerException.class, () -> new IncludeResolutionResult.Failure(
                kind == 0 ? null : m, kind == 1 ? null : TOOL,
                kind == 2 ? null : kind == 3 ? Arrays.asList((SourceDiagnostic) null) : List.of(d)));
    }

    @Test void rejectsNullSuccess() {
        assertThrows(NullPointerException.class, () -> new IncludeResolutionResult.Success(null));
    }
}
