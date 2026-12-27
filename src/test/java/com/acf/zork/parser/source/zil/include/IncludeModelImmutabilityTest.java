package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeModelImmutabilityTest {
    @TempDir Path root;

    @Test void graphsSnapshotAllCallerCollections() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">", "b.zil", "", "unused.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        var edge = occurrence(a, 0, "b.zil");
        var docs = new ArrayList<>(List.of(a, b));
        var edges = new ArrayList<>(List.of(edge));
        var graph = new ResolvedSource(source, TOOL, docs, edges);
        docs.clear();
        edges.clear();
        assertEquals(List.of(a, b), graph.documents());
        assertEquals(List.of(edge), graph.occurrences());
        assertSame(edge, graph.outgoing(path("a.zil")).getFirst());
        assertThrows(UnsupportedOperationException.class, () -> graph.documents().clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.occurrences().clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.outgoing(path("a.zil")).clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.outgoing(path("b.zil")).add(edge));
        assertThrows(UnsupportedOperationException.class, () -> graph.unreferencedFiles().clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.diagnostics().add(
                new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_PATH, "Finding", span("a.zil", 0, 0))));
    }

    @Test void failureSnapshotsFindings() {
        var finding = new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_PATH, "Finding", span("a.zil", 0, 0));
        var findings = new ArrayList<SourceDiagnostic>(List.of(finding));
        var failure = new IncludeResolutionResult.Failure(manifest("a.zil", Map.of("a.zil", "")), TOOL, findings);
        findings.clear();
        assertSame(finding, failure.diagnostics().getFirst());
        assertThrows(UnsupportedOperationException.class, () -> failure.diagnostics().clear());
    }
}
