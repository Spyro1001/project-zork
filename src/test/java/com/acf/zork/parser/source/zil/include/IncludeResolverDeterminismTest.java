package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.location.SourcePath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static com.acf.zork.parser.source.zil.include.IncludeResolverTraversalTest.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeResolverDeterminismTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 42, 119, 12345, -1})
    void seededAcyclicGraphsAndIndependentRecursiveOracle(int seed) throws IOException {
        Random random = new Random(seed);
        int count = 32;
        var adjacency = new ArrayList<List<Integer>>();
        for (int i = 0; i < count; i++) {
            var targets = new ArrayList<Integer>();
            int degree = count - i > 1 ? random.nextInt(8) : 0;
            for (int j = 0; j < degree; j++)
                targets.add(i + 1 + random.nextInt(count - i - 1));
            adjacency.add(targets);
        }
        var discovery = new ArrayList<Integer>();
        discover(0, adjacency, new HashSet<>(), discovery);
        var expectedPaths = discovery.stream().map(i -> path("n" + i + ".zil")).toList();
        record ExpectedEdge(SourcePath from, SourcePath to, int index) {}
        var expectedEdges = new ArrayList<ExpectedEdge>();
        for (int i : discovery) {
            for (int j = 0; j < adjacency.get(i).size(); j++) {
                expectedEdges.add(new ExpectedEdge(path("n" + i + ".zil"),
                        path("n" + adjacency.get(i).get(j) + ".zil"), j * 2 + 1));
            }
        }
        var ordinals = new ArrayList<Integer>();
        for (int i = 0; i < count; i++) ordinals.add(i);
        IncludeResolutionResult baseline = null;
        for (int pass = 0; pass < 3; pass++) {
            Collections.shuffle(ordinals, random);
            var files = new LinkedHashMap<String, String>();
            for (int i : ordinals) {
                StringBuilder text = new StringBuilder();
                for (int target : adjacency.get(i)) text.append("X <INSERT-FILE \"N").append(target).append("\">\n");
                files.put("n" + i + ".zil", text.toString());
            }
            var source = verified(root.resolve("pass" + pass), "n0.zil", files);
            var spy = new ParseSpy();
            var result = resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy);
            var graph = success(result);
            assertEquals(expectedPaths, paths(graph));
            assertEquals(expectedPaths, spy.order());
            assertEquals(expectedEdges, graph.occurrences().stream()
                    .map(e -> new ExpectedEdge(e.includingPath(), e.targetPath(), e.expressionIndex())).toList());
            if (baseline == null) baseline = result;
            else assertEquals(baseline, result);
        }
    }

    /** Independent oracle uses small, bounded acyclic integer graphs only. */
    private static void discover(int vertex, List<List<Integer>> adjacency, Set<Integer> seen, List<Integer> order) {
        if (!seen.add(vertex)) return;
        order.add(vertex);
        for (int target : adjacency.get(vertex)) discover(target, adjacency, seen, order);
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 42, 119, -1})
    void deterministicFailureDiagnosticsAcrossPermutedInventories(int seed) throws IOException {
        Random random = new Random(seed);
        Map<String, String> text = Map.of("entry.zil", "<INSERT-FILE \"B\"> <INSERT-FILE \"A\"> <INSERT-FILE \"X\">",
                "b.zil", "<INSERT-FILE \"ENTRY\"> <INSERT-FILE \"C\">", "a.zil", "<INSERT-FILE>",
                "c.zil", "<", "unused.zil", "<");
        var names = new ArrayList<>(text.keySet());
        IncludeResolutionResult baseline = null;
        for (int pass = 0; pass < 4; pass++) {
            Collections.shuffle(names, random);
            var content = new LinkedHashMap<String, String>();
            names.forEach(n -> content.put(n, text.get(n)));
            var source = verified(root.resolve("pass" + pass), "entry.zil", content);
            var result = failure(resolver.resolve(source, TOOL));
            if (baseline == null) baseline = result;
            else assertEquals(baseline, result);
        }
    }

    @Test @Timeout(30) void concurrentSuccessFailureAndLimitsOnSameFacade() throws Exception {
        var good = verified(root.resolve("good"), "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"A\"> <INSERT-FILE \"A\">", "a.zil", ""));
        var bad = verified(root.resolve("bad"), "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"B\"> <INSERT-FILE \"MISSING\">", "b.zil", "<INSERT-FILE \"ENTRY\">"));
        var zero = new IncludeResolutionLimits(0, 0, 0, 0);
        var expected = List.of(resolver.resolve(good, TOOL), resolver.resolve(bad, TOOL),
                resolver.resolve(good, TOOL, zero), resolver.resolve(bad, TOOL, zero));
        var jobs = new ArrayList<Callable<Void>>();
        for (int i = 0; i < 32; i++) {
            int kind = i % expected.size();
            jobs.add(() -> {
                for (int iteration = 0; iteration < 20; iteration++) {
                    var result = switch (kind) {
                        case 0 -> resolver.resolve(good, TOOL);
                        case 1 -> resolver.resolve(bad, TOOL);
                        case 2 -> resolver.resolve(good, TOOL, zero);
                        default -> resolver.resolve(bad, TOOL, zero);
                    };
                    assertEquals(expected.get(kind), result);
                }
                return null;
            });
        }
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (var future : executor.invokeAll(jobs)) future.get(10, TimeUnit.SECONDS);
        }
    }
}
