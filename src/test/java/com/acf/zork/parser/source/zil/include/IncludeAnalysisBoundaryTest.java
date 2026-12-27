package com.acf.zork.parser.source.zil.include;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeAnalysisBoundaryTest {
    @TempDir Path root;
    private final IncludeDocumentAnalyzer analyzer = new IncludeDocumentAnalyzer();

    @Test void exactEntryNamespaceNotIncludingDirectoryOrRoot() throws Exception {
        var source = verified(root, "Namespace/entry.zil", Map.of(
                "Namespace/entry.zil", "", "Namespace/sub/child.zil", "<INSERT-FILE \"INDEX-I\">",
                "Namespace/index-i.zil", "<", "Namespace/sub/index-i.zil", "", "index-i.zil", ""));
        var child = document(source, "Namespace/sub/child.zil");
        var result = analyzer.analyze(source, child, 1);
        assertEquals(path("Namespace/index-i.zil"), result.occurrences().getFirst().targetPath());
        assertTrue(result.diagnostics().isEmpty()); // Malformed target must not be parsed here.
    }

    @ParameterizedTest @ValueSource(strings = {"A.zil", "a.ZIL", "Elsewhere/a.zil", "Nested/a.zil"})
    void noCaseExtensionOrDirectoryFallback(String actualPath) throws Exception {
        var source = verified(root, "entry.zil", Map.of("entry.zil", "<INSERT-FILE \"A\">", actualPath, ""));
        var result = analyzer.analyze(source, document(source, "entry.zil"), 1);
        assertTrue(result.occurrences().isEmpty());
        var finding = result.diagnostics().getFirst();
        assertEquals(INCLUDE_TARGET_NOT_FOUND, finding.code());
        assertEquals(path("a.zil"), finding.missingTarget().orElseThrow());
    }

    @Test void snapshotRemainsAuthoritativeAfterPhysicalFilesChange() throws Exception {
        var source = verified(root, "entry.zil", Map.of("entry.zil",
                "<INSERT-FILE \"A\"> <INSERT-FILE \"B\">", "a.zil", ""));
        var doc = document(source, "entry.zil");
        var expected = analyzer.analyze(source, doc, 2);
        Files.delete(root.resolve("a.zil"));
        Files.writeString(root.resolve("b.zil"), "");
        Files.delete(root.resolve("entry.zil"));
        assertEquals(expected, analyzer.analyze(source, doc, 2));
        assertEquals(path("a.zil"), expected.occurrences().getFirst().targetPath());
        assertEquals(path("b.zil"), expected.diagnostics().getFirst().missingTarget().orElseThrow());
    }

    @Test void originalIndexAndRepeatedOccurrencesRemainDistinct() throws Exception {
        var source = verified(root, "entry.zil", Map.of("entry.zil",
                "X <INSERT-FILE \"A\"> ;X <INSERT-FILE \"a\" T> <OTHER> <INSERT-FILE \"A\" <>>", "a.zil", ""));
        var doc = document(source, "entry.zil");
        var result = analyzer.analyze(source, doc, 3);
        assertEquals(3, result.candidatesExamined());
        assertEquals(List.of(1, 3, 5), result.occurrences().stream().map(IncludeOccurrence::expressionIndex).toList());
        assertEquals(List.of(path("a.zil"), path("a.zil"), path("a.zil")),
                result.occurrences().stream().map(IncludeOccurrence::targetPath).toList());
        assertEquals(List.of(IncludeLoadMode.OMITTED, IncludeLoadMode.EXPLICIT_TRUE, IncludeLoadMode.EXPLICIT_FALSE),
                result.occurrences().stream().map(IncludeOccurrence::loadMode).toList());
        assertTrue(result.diagnostics().isEmpty());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, Integer.MAX_VALUE})
    void candidateBudgetCountsInertUnsupportedInvalidAndRepeatedCandidates(int budget) throws Exception {
        List<String> parts = List.of("<INSERT-FILE \"A\">", ";<INSERT-FILE \"A\">", "'<INSERT-FILE \"A\">",
                "%<INSERT-FILE \"A\">", "<INSERT-FILE>", "<INSERT-FILE \"B\">",
                "<OTHER <INSERT-FILE \"A\">>", "<INSERT-FILE \"A\" T>");
        String text = String.join("\n", parts);
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
        var result = analyzer.analyze(source, document(source, "entry.zil"), budget);
        int accepted = Math.min(budget, 8);
        assertEquals(accepted, result.candidatesExamined());
        assertEquals((accepted >= 1 ? 1 : 0) + (accepted >= 8 ? 1 : 0), result.occurrences().size());
        var expected = new ArrayList<IncludeDiagnosticCode>();
        if (accepted >= 4) expected.add(UNSUPPORTED_INCLUDE_CONTEXT);
        if (accepted >= 5) expected.add(INVALID_INCLUDE_DIRECTIVE);
        if (accepted >= 6) expected.add(INCLUDE_TARGET_NOT_FOUND);
        if (accepted >= 7) expected.add(UNSUPPORTED_INCLUDE_CONTEXT);
        if (budget < 8) expected.add(INCLUDE_RESOURCE_LIMIT_EXCEEDED);
        assertEquals(expected, result.diagnostics().stream().map(IncludeDiagnostic::code).toList());
        if (budget < 8) {
            int offset = 0;
            for (int i = 0; i < budget; i++) offset += parts.get(i).length() + 1;
            offset += parts.get(budget).indexOf("<INSERT-FILE");
            assertEquals(offset, result.diagnostics().getLast().span().start().offset());
        }
    }

    @Test void zeroBudgetWithoutCandidatesIsNotExhaustion() throws Exception {
        var source = verified(root, "entry.zil", Map.of("entry.zil", "<OTHER> (INSERT-FILE)"));
        var result = analyzer.analyze(source, document(source, "entry.zil"), 0);
        assertEquals(new DocumentIncludeAnalysis(List.of(), List.of(), 0), result);
    }

    @Test void canonicalDiagnosticOrderUsesPrimarySpanNotCandidateVisitOrder() throws Exception {
        String text = "<INSERT-FILE ;%<INSERT-FILE \"A\"> \"missing\">";
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
        var doc = document(source, "entry.zil");
        var result = analyzer.analyze(source, doc, 2);
        assertEquals(List.of(UNSUPPORTED_INCLUDE_CONTEXT, INCLUDE_TARGET_NOT_FOUND),
                result.diagnostics().stream().map(IncludeDiagnostic::code).toList());
        assertTrue(result.diagnostics().get(0).span().start().offset() < result.diagnostics().get(1).span().start().offset());
        var limited = analyzer.analyze(source, doc, 1);
        assertEquals(List.of(INCLUDE_RESOURCE_LIMIT_EXCEEDED, INCLUDE_TARGET_NOT_FOUND),
                limited.diagnostics().stream().map(IncludeDiagnostic::code).toList());
    }

    @ParameterizedTest @ValueSource(ints = {1, 8, 64, 120, 127})
    void iterativeWalkReachesDeepCandidate(int depth) throws Exception {
        String text = "<X ".repeat(depth) + "<INSERT-FILE \"A\">" + ">".repeat(depth);
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
        var result = analyzer.analyze(source, document(source, "entry.zil"), 1);
        assertEquals(1, result.candidatesExamined());
        assertEquals(UNSUPPORTED_INCLUDE_CONTEXT, result.diagnostics().getFirst().code());
        assertEquals(3 * depth, result.diagnostics().getFirst().span().start().offset());
    }

    @ParameterizedTest @ValueSource(ints = {1, 16, 128, 2048})
    void wideSuppressedChildrenKeepCorrectEffectiveArity(int count) throws Exception {
        String text = "<" + ";X ".repeat(count) + "INSERT-FILE " + ";X ".repeat(count) + "\"A\" <"
                + ";X ".repeat(count) + ">>";
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
        var result = analyzer.analyze(source, document(source, "entry.zil"), 1);
        assertEquals(1, result.candidatesExamined());
        assertEquals(IncludeLoadMode.EXPLICIT_FALSE, result.occurrences().getFirst().loadMode());
        assertTrue(result.diagnostics().isEmpty());
    }

    @ParameterizedTest @ValueSource(ints = {1, 42, 119, -1})
    void deterministicAcrossWhitespaceSuppressionAndCaseVariants(int seed) throws Exception {
        var rng = new Random(seed);
        var original = List.of("<INSERT-FILE \"A\">", "<INSERT-FILE \"B\">", "<INSERT-FILE \"A\" T>",
                "<INSERT-FILE \"A\" <>>");
        var contents = new ArrayList<>(original);
        for (int iteration = 0; iteration < 10; iteration++) {
            Collections.shuffle(contents, rng);
            var text = String.join("\r\n", contents);
            var changed = text.replace("<INSERT-FILE ", "<;NOTE INSERT-FILE ;OTHER\t")
                    .replace("\"A\"", "\"a\"").replace("<>", "<;NOTE>");
            var base = verified(root.resolve("original"), "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
            var variant = verified(root.resolve("variant"), "entry.zil", Map.of("entry.zil", changed, "a.zil", ""));
            var before = analyzer.analyze(base, document(base, "entry.zil"), 4);
            var after = analyzer.analyze(variant, document(variant, "entry.zil"), 4);
            assertEquals(before.candidatesExamined(), after.candidatesExamined());
            assertEquals(before.occurrences().stream().map(IncludeOccurrence::expressionIndex).toList(),
                    after.occurrences().stream().map(IncludeOccurrence::expressionIndex).toList());
            assertEquals(before.occurrences().stream().map(IncludeOccurrence::targetPath).toList(),
                    after.occurrences().stream().map(IncludeOccurrence::targetPath).toList());
            assertEquals(before.occurrences().stream().map(IncludeOccurrence::loadMode).toList(),
                    after.occurrences().stream().map(IncludeOccurrence::loadMode).toList());
            assertEquals(before.diagnostics().stream().map(IncludeDiagnostic::code).toList(),
                    after.diagnostics().stream().map(IncludeDiagnostic::code).toList());
            assertEquals(before.diagnostics().getFirst().missingTarget(), after.diagnostics().getFirst().missingTarget());
        }
    }

    @Test @Timeout(30) void concurrentReuseDoesNotLeakBudgetOrFindings() throws Exception {
        var source = verified(root, "entry.zil", Map.of("entry.zil",
                "<INSERT-FILE \"A\"> <INSERT-FILE \"B\"> %<INSERT-FILE \"A\">", "a.zil", ""));
        var doc = document(source, "entry.zil");
        var expected = List.of(analyzer.analyze(source, doc, 0), analyzer.analyze(source, doc, 1),
                analyzer.analyze(source, doc, 2), analyzer.analyze(source, doc, 3));
        var jobs = new ArrayList<Callable<Void>>();
        for (int i = 0; i < 32; i++) {
            int budget = i % 4;
            jobs.add(() -> {
                for (int repeat = 0; repeat < 20; repeat++)
                    assertEquals(expected.get(budget), analyzer.analyze(source, doc, budget));
                return null;
            });
        }
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (var future : executor.invokeAll(jobs)) future.get(10, TimeUnit.SECONDS);
        }
    }

    @Test void rejectsCallerErrorsAndMismatchedVerifiedDocument() throws Exception {
        var source = verified(root.resolve("source"), "entry.zil", Map.of("entry.zil", "<INSERT-FILE \"A\">", "a.zil", ""));
        var other = verified(root.resolve("other"), "entry.zil", Map.of("entry.zil", "<INSERT-FILE \"B\">", "foreign.zil", ""));
        var doc = document(source, "entry.zil");
        assertThrows(NullPointerException.class, () -> analyzer.analyze(null, doc, 1));
        assertThrows(NullPointerException.class, () -> analyzer.analyze(source, null, 1));
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(source, doc, -1));
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(source, document(other, "entry.zil"), 1));
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(source, document(other, "foreign.zil"), 1));
        assertEquals(1, analyzer.analyze(source, doc, 1).occurrences().size());
    }

    @Test void immutableInternalResultAndDefensiveSnapshots() throws Exception {
        var source = verified(root, "entry.zil", Map.of("entry.zil", "<INSERT-FILE \"A\"> <INSERT-FILE \"B\">", "a.zil", ""));
        var result = analyzer.analyze(source, document(source, "entry.zil"), 2);
        var edges = new ArrayList<>(result.occurrences());
        var findings = new ArrayList<>(result.diagnostics());
        var copy = new DocumentIncludeAnalysis(edges, findings, 2);
        edges.clear();
        findings.clear();
        assertEquals(result, copy);
        assertThrows(UnsupportedOperationException.class, () -> copy.occurrences().clear());
        assertThrows(UnsupportedOperationException.class, () -> copy.diagnostics().clear());
        assertThrows(IllegalArgumentException.class, () -> new DocumentIncludeAnalysis(List.of(), List.of(), -1));
        assertThrows(IllegalArgumentException.class, () -> new DocumentIncludeAnalysis(result.occurrences(), List.of(), 0));
    }

    @Test void graphRejectsClaimedWrongTargetEvenWhenBothPathsVerified() throws Exception {
        var source = verified(root, "entry.zil", Map.of("entry.zil", "<INSERT-FILE \"A\">", "a.zil", "", "b.zil", ""));
        var doc = document(source, "entry.zil");
        var b = document(source, "b.zil");
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(doc, b),
                List.of(occurrence(doc, 0, "b.zil"))));
    }

    @ParameterizedTest @ValueSource(strings = {"<INSERT-FILE \"A\" T>", "<INSERT-FILE \"A\" F>",
            "<INSERT-FILE \"A\" T EXTRA>", "<INSERT-FILE \"A.zil\">", "<INSERT-FILE \"A\" \"B\">"})
    void graphRejectsClaimedOmittedModeOrIncompleteGrammar(String text) throws Exception {
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
        var doc = document(source, "entry.zil");
        var a = document(source, "a.zil");
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(doc, a),
                List.of(occurrence(doc, 0, "a.zil"))));
    }
}
