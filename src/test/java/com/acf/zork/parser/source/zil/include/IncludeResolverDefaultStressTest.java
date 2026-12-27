package com.acf.zork.parser.source.zil.include;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static com.acf.zork.parser.source.zil.include.IncludeResolverTraversalTest.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeResolverDefaultStressTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();
    private static final IncludeResolutionLimits LIMITS = IncludeResolutionLimits.DEFAULT;

    @ParameterizedTest @ValueSource(ints = {-1, 0, 1})
    void defaultDocumentBudgetAtDeepChainBoundary(int delta) throws IOException {
        int count = LIMITS.maxDocuments() + delta;
        Map<String, String> files = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            files.put("n" + i + ".zil", i + 1 == count ? "" : "<INSERT-FILE \"N" + (i + 1) + "\">");
        }
        var source = verified(root, "n0.zil", files);
        var spy = new ParseSpy();
        var result = resolver.resolve(source, TOOL, LIMITS, spy);
        if (delta <= 0) {
            assertEquals(count, success(result).documents().size());
            assertEquals(count - 1, success(result).occurrences().size());
        } else {
            var finding = includeFindings(failure(result)).getFirst();
            assertEquals(INCLUDE_RESOURCE_LIMIT_EXCEEDED, finding.code());
            assertEquals("Include document budget exhausted", finding.message());
            assertEquals(path("n" + (LIMITS.maxDocuments() - 1) + ".zil"), finding.span().sourcePath());
        }
        assertEquals(Math.min(count, LIMITS.maxDocuments()), spy.order().size());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1})
    void defaultCandidateBudgetAtParallelEdgeBoundary(int delta) throws IOException {
        int count = LIMITS.maxDirectiveCandidates() + delta;
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">".repeat(count), "b.zil", ""));
        var spy = new ParseSpy();
        var result = resolver.resolve(source, TOOL, LIMITS, spy);
        if (delta == 0) {
            var graph = success(result);
            assertEquals(count, graph.occurrences().size());
            assertEquals(2, graph.documents().size());
            assertEquals(count - 1, graph.occurrences().getLast().expressionIndex());
        } else {
            var finding = includeFindings(failure(result)).getFirst();
            assertEquals(INCLUDE_RESOURCE_LIMIT_EXCEEDED, finding.code());
            assertEquals("Include candidate budget exhausted", finding.message());
            assertEquals((count - 1) * "<INSERT-FILE \"B\">".length(), finding.span().start().offset());
        }
        assertEquals(delta == 0 ? 2 : 1, spy.order().size());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1})
    void defaultDecodedSourceBoundary(int delta) throws IOException {
        int count = Math.toIntExact(LIMITS.maxDecodedSourceUnits());
        // Many tokens plus exact decoded-source allowance, not just whitespace.
        String text = "<>".repeat(count / 8) + " ".repeat(count - count / 4 + delta);
        assertEquals(count + delta, text.length());
        var source = verified(root, "entry.zil", Map.of("entry.zil", text));
        var spy = new ParseSpy();
        var result = resolver.resolve(source, TOOL, LIMITS, spy);
        if (delta == 0) {
            assertEquals(count / 8, success(result).entryPoint().document().expressions().size());
        } else {
            var finding = includeFindings(failure(result)).getFirst();
            assertEquals(INCLUDE_RESOURCE_LIMIT_EXCEEDED, finding.code());
            assertEquals("Include decoded source budget exhausted", finding.message());
        }
        assertEquals(delta == 0 ? 1 : 0, spy.order().size());
    }


    @Test void denseSourceAtFullDefaultDecodedBudget() throws IOException {
        int count = Math.toIntExact(LIMITS.maxDecodedSourceUnits());
        // Every source unit is a token, representing the dense syntax boundary.
        String text = "<>".repeat(count / 2);
        var source = verified(root, "entry.zil", Map.of("entry.zil", text));
        var graph = success(resolver.resolve(source, TOOL));
        assertEquals(count / 2, graph.entryPoint().document().expressions().size());
        assertEquals(count + 1, graph.entryPoint().parseResult().lexResult().tokens().size());
        assertTrue(graph.occurrences().isEmpty());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1})
    void defaultCycleWitnessBudgetAtAmplificationBoundary(int delta) throws IOException {
        int depth = 512;
        int backEdges = Math.toIntExact(LIMITS.maxCycleWitnessOccurrences() / depth) + delta;
        Map<String, String> files = new LinkedHashMap<>();
        for (int i = 0; i < depth; i++) {
            files.put("n" + i + ".zil", i + 1 == depth ? "<INSERT-FILE \"N0\">".repeat(backEdges)
                    : "<INSERT-FILE \"N" + (i + 1) + "\">");
        }
        var source = verified(root, "n0.zil", files);
        var result = failure(resolver.resolve(source, TOOL));
        var findings = includeFindings(result);
        assertEquals(backEdges, findings.size());
        assertEquals(LIMITS.maxCycleWitnessOccurrences(), findings.stream().flatMap(f -> f.cycle().stream())
                .mapToLong(w -> w.occurrences().size()).sum());
        if (delta == 1) {
            assertEquals(INCLUDE_RESOURCE_LIMIT_EXCEEDED, findings.getLast().code());
            assertEquals("Include cycle witness budget exhausted", findings.getLast().message());
        } else {
            assertEquals(INCLUDE_CYCLE, findings.getLast().code());
        }
    }
}
