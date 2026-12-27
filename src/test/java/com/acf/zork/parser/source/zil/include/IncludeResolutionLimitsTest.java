package com.acf.zork.parser.source.zil.include;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static com.acf.zork.parser.source.zil.include.IncludeResolverTraversalTest.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeResolutionLimitsTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3})
    void negativeLimitsRejected(int field) {
        assertThrows(IllegalArgumentException.class, () -> new IncludeResolutionLimits(
                field == 0 ? -1 : 1, field == 1 ? -1 : 1, field == 2 ? -1 : 1, field == 3 ? -1 : 1));
    }

    @Test void defaultsAndExtremeValuesAreValid() {
        assertEquals(new IncludeResolutionLimits(1024, 1_048_576, 32768, 32768), IncludeResolutionLimits.DEFAULT);
        assertEquals(0, new IncludeResolutionLimits(0, 0, 0, 0).maxDocuments());
        var max = new IncludeResolutionLimits(Integer.MAX_VALUE, Long.MAX_VALUE, Integer.MAX_VALUE, Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, max.maxDecodedSourceUnits());
        assertEquals(Long.MAX_VALUE, max.maxCycleWitnessOccurrences());
    }

    private static IncludeDiagnostic limitFinding(IncludeResolutionResult result, String reason) {
        var findings = includeFindings(failure(result));
        var limits = findings.stream().filter(f -> f.code() == INCLUDE_RESOURCE_LIMIT_EXCEEDED).toList();
        assertEquals(1, limits.size());
        assertEquals(reason, limits.getFirst().message());
        assertTrue(limits.getFirst().cycle().isEmpty());
        assertTrue(limits.getFirst().missingTarget().isEmpty());
        return limits.getFirst();
    }

    @Test void zeroDocumentAllowanceRejectsRootBeforeAnyParsing() throws IOException {
        var source = verified(root, "entry.zil", Map.of("entry.zil", "<"));
        var spy = new ParseSpy();
        var finding = limitFinding(resolver.resolve(source, TOOL, new IncludeResolutionLimits(0, 0, 0, 0), spy),
                "Include document budget exhausted");
        assertEquals(span("entry.zil", 0, 0), finding.span());
        assertTrue(spy.order().isEmpty());
    }

    @Test void emptyEntryCanConsumeExactEmptyBudgets() throws IOException {
        var source = verified(root, "entry.zil", Map.of("entry.zil", ""));
        var spy = new ParseSpy();
        var graph = success(resolver.resolve(source, TOOL, new IncludeResolutionLimits(1, 0, 0, 0), spy));
        assertEquals(List.of(path("entry.zil")), paths(graph));
        assertEquals(paths(graph), spy.order());
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 4})
    void documentAdmissionBudgetCountsUniqueFailedAndSuccessfulDocuments(int docs) throws IOException {
        String text = "<INSERT-FILE \"BAD\"> <INSERT-FILE \"BAD\"> <INSERT-FILE \"A\"> <INSERT-FILE \"B\">";
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "bad.zil", "<", "a.zil", "", "b.zil", ""));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, new IncludeResolutionLimits(docs, 1000, 4, 0), spy));
        assertEquals(List.of(path("entry.zil"), path("bad.zil"), path("a.zil"), path("b.zil")).subList(0, docs),
                spy.order());
        if (docs < 4) {
            var diagnostic = limitFinding(result, "Include document budget exhausted");
            int index = switch (docs) {
                case 1 -> 0;
                case 2 -> 2;
                default -> 3;
            };
            String target = switch (docs) { case 1 -> "bad.zil"; case 2 -> "a.zil"; default -> "b.zil"; };
            assertEquals(occurrence(document(source, "entry.zil"), index, target).targetSpan(), diagnostic.span());
        } else {
            assertTrue(includeFindings(result).isEmpty());
        }
        assertEquals(docs >= 2 ? 1 : 0, result.diagnostics().stream()
                .filter(d -> d.span().sourcePath().equals(path("bad.zil"))).count());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5})
    void rootDecodedUtf16UnitBudget(int units) throws IOException {
        String text = "\"😀\""; // Four UTF-16 units, six UTF-8 bytes.
        var source = verified(root, "entry.zil", Map.of("entry.zil", text));
        var spy = new ParseSpy();
        var result = resolver.resolve(source, TOOL, new IncludeResolutionLimits(1, units, 0, 0), spy);
        if (units < text.length()) {
            assertEquals(span("entry.zil", 0, 0), limitFinding(result, "Include decoded source budget exhausted").span());
            assertTrue(spy.order().isEmpty());
        } else {
            assertEquals(1, success(result).documents().size());
            assertEquals(List.of(path("entry.zil")), spy.order());
        }
    }

    @ParameterizedTest @ValueSource(ints = {-2, -1, 0, 1, 2})
    void aggregateDecodedBudgetCountsEachUniqueTargetOnlyOnce(int delta) throws IOException {
        String entry = "<INSERT-FILE \"A\"> <INSERT-FILE \"A\"> <INSERT-FILE \"B\">";
        String a = "\"😀\"";
        String b = "XY";
        long exact = entry.length() + a.length() + b.length();
        var source = verified(root, "entry.zil", Map.of("entry.zil", entry, "a.zil", a, "b.zil", b,
                "unused.zil", "X".repeat(2000)));
        var spy = new ParseSpy();
        var result = resolver.resolve(source, TOOL, new IncludeResolutionLimits(3, exact + delta, 3, 0), spy);
        if (delta < 0) {
            assertEquals(List.of(path("entry.zil"), path("a.zil")), spy.order());
            assertEquals(occurrence(document(source, "entry.zil"), 2, "b.zil").targetSpan(),
                    limitFinding(result, "Include decoded source budget exhausted").span());
        } else {
            assertEquals(List.of(path("entry.zil"), path("a.zil"), path("b.zil")), spy.order());
            assertEquals(3, success(result).occurrences().size());
        }
    }

    @Test void failedSourceUnitsAreStillConsumed() throws IOException {
        String entry = "<INSERT-FILE \"BAD\"> <INSERT-FILE \"A\">";
        var source = verified(root, "entry.zil", Map.of("entry.zil", entry, "bad.zil", "<", "a.zil", "A"));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, new IncludeResolutionLimits(3, entry.length() + 1, 2, 0), spy));
        assertEquals(List.of(path("entry.zil"), path("bad.zil")), spy.order());
        assertEquals(2, result.diagnostics().size());
        assertEquals(occurrence(document(source, "entry.zil"), 1, "a.zil").targetSpan(),
                limitFinding(result, "Include decoded source budget exhausted").span());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8})
    void candidateBudgetAcrossDocumentsIncludingInertAndRepeatedReferences(int count) throws IOException {
        var source = verified(root, "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"A\"> ;<INSERT-FILE \"X\"> <INSERT-FILE \"A\"> <INSERT-FILE \"B\">",
                "a.zil", "'<INSERT-FILE \"X\"> <INSERT-FILE \"C\">",
                "b.zil", "<INSERT-FILE \"C\">", "c.zil", ""));
        var spy = new ParseSpy();
        var result = resolver.resolve(source, TOOL, new IncludeResolutionLimits(4, 1024, count, 0), spy);
        if (count < 7) {
            var finding = limitFinding(result, "Include candidate budget exhausted");
            var path = count < 4 ? path("entry.zil") : count < 6 ? path("a.zil") : path("b.zil");
            assertEquals(path, finding.span().sourcePath());
            assertEquals(count < 4 ? List.of(path("entry.zil")) : count < 6
                    ? List.of(path("entry.zil"), path("a.zil"))
                    : List.of(path("entry.zil"), path("a.zil"), path("c.zil"), path("b.zil")), spy.order());
            assertEquals(1, result.diagnostics().size());
        } else {
            assertEquals(5, success(result).occurrences().size());
            assertEquals(List.of(path("entry.zil"), path("a.zil"), path("c.zil"), path("b.zil")), spy.order());
        }
    }

    @Test void candidateExhaustionRetainsEarlierFindingsAndStopsBeforeOutgoingTraversal() throws IOException {
        var source = verified(root, "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"A\"> <INSERT-FILE \"MISSING\"> <INSERT-FILE \"B\">",
                "a.zil", "<", "b.zil", "<"));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, new IncludeResolutionLimits(3, 1000, 2, 0), spy));
        assertEquals(List.of(path("entry.zil")), spy.order());
        assertEquals(List.of(INCLUDE_TARGET_NOT_FOUND, INCLUDE_RESOURCE_LIMIT_EXCEEDED),
                includeFindings(result).stream().map(IncludeDiagnostic::code).toList());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    void cumulativeWitnessBudgetPreventsAmplification(int allowance) throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">",
                "b.zil", "<INSERT-FILE \"A\"> <INSERT-FILE \"A\"> <INSERT-FILE \"A\"> <INSERT-FILE \"C\">", "c.zil", ""));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, new IncludeResolutionLimits(3, 1000, 5, allowance), spy));
        int expectedCycles = Math.min(3, allowance / 2);
        var findings = includeFindings(result);
        assertEquals(expectedCycles, findings.stream().filter(f -> f.code() == INCLUDE_CYCLE).count());
        if (allowance < 6) {
            assertEquals(expectedCycles + 1, findings.size());
            var limited = limitFinding(result, "Include cycle witness budget exhausted");
            assertEquals(occurrence(document(source, "b.zil"), expectedCycles, "a.zil").directiveSpan(), limited.span());
            assertEquals(List.of(path("a.zil"), path("b.zil")), spy.order());
        } else {
            assertEquals(3, findings.size());
            assertEquals(List.of(path("a.zil"), path("b.zil"), path("c.zil")), spy.order());
        }
        for (var finding : findings) if (finding.cycle().isPresent())
            assertEquals(2, finding.cycle().get().occurrences().size());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2})
    void selfCycleCostsOneWitnessOccurrence(int allowance) throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"A\">"));
        var result = failure(resolver.resolve(source, TOOL, new IncludeResolutionLimits(1, 100, 1, allowance)));
        if (allowance == 0) {
            limitFinding(result, "Include cycle witness budget exhausted");
        } else {
            var diagnostic = includeFindings(result).getFirst();
            assertEquals(INCLUDE_CYCLE, diagnostic.code());
            assertEquals(1, diagnostic.cycle().orElseThrow().occurrences().size());
        }
    }


    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 4, 5})
    void candidateBudgetChargesInvalidMissingAndUnsupportedAcrossDocuments(int count) throws IOException {
        var source = verified(root, "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"A\"> <INSERT-FILE>",
                "a.zil", "<INSERT-FILE \"MISSING\"> %<INSERT-FILE \"A\"> <INSERT-FILE \"B\">",
                "b.zil", ""));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, new IncludeResolutionLimits(3, 1000, count, 0), spy));
        var findings = includeFindings(result);
        assertEquals(count < 5 ? 1 : 0, findings.stream()
                .filter(f -> f.code() == INCLUDE_RESOURCE_LIMIT_EXCEEDED).count());
        assertEquals(count >= 2 ? 1 : 0, findings.stream().filter(f -> f.code() == INVALID_INCLUDE_DIRECTIVE).count());
        assertEquals(count >= 3 ? 1 : 0, findings.stream().filter(f -> f.code() == INCLUDE_TARGET_NOT_FOUND).count());
        assertEquals(count >= 4 ? 1 : 0, findings.stream().filter(f -> f.code() == UNSUPPORTED_INCLUDE_CONTEXT).count());
        assertEquals(count == 1 ? List.of(path("entry.zil")) : count < 5
                ? List.of(path("entry.zil"), path("a.zil"))
                : List.of(path("entry.zil"), path("a.zil"), path("b.zil")), spy.order());
    }

    @Test void zeroWitnessBudgetDoesNotRejectSharedDependencies() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\"> <INSERT-FILE \"C\">",
                "b.zil", "<INSERT-FILE \"C\">", "c.zil", ""));
        assertEquals(3, success(resolver.resolve(source, TOOL, new IncludeResolutionLimits(3, 1000, 3, 0)))
                .occurrences().size());
    }

    @Test void maximumCustomLimitsDoNotOverflow() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">", "b.zil", ""));
        assertEquals(resolver.resolve(source, TOOL), resolver.resolve(source, TOOL,
                new IncludeResolutionLimits(Integer.MAX_VALUE, Long.MAX_VALUE, Integer.MAX_VALUE, Long.MAX_VALUE)));
    }
}
