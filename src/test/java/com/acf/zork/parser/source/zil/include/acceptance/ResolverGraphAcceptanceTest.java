package com.acf.zork.parser.source.zil.include.acceptance;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.include.IncludeLoadMode;
import com.acf.zork.parser.source.zil.include.IncludeOccurrence;
import com.acf.zork.parser.source.zil.include.IncludeResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.INCLUDE_CYCLE;
import static com.acf.zork.parser.source.zil.include.acceptance.AcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class ResolverGraphAcceptanceTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();

    private record Corpus(Map<String, String> text, List<List<IncludeOccurrence>> expected) {}

    /** The adjacency specification is independent of the source parser and resolver. */
    private static Corpus render(List<List<Integer>> adjacency) {
        var text = new LinkedHashMap<String, String>();
        var expected = new ArrayList<List<IncludeOccurrence>>();
        for (int from = 0; from < adjacency.size(); from++) {
            String file = filename(from);
            StringBuilder builder = new StringBuilder("ATOM\r\n;<INSERT-FILE \"ignored\">\n'<INSERT-FILE \"ignored\">\n");
            var occurrences = new ArrayList<IncludeOccurrence>();
            for (int j = 0; j < adjacency.get(from).size(); j++) {
                int to = adjacency.get(from).get(j);
                IncludeLoadMode mode = IncludeLoadMode.values()[(from + j) % 3];
                builder.append("OTHER\n");
                int start = builder.length();
                builder.append("<;NOTE INSERT-FILE ;SKIP ");
                int targetStart = builder.length();
                builder.append("\"N").append(to).append('"');
                int targetEnd = builder.length();
                int modeStart = targetEnd;
                int modeEnd = targetEnd;
                if (mode != IncludeLoadMode.OMITTED) {
                    builder.append(" ;TRIVIA ");
                    modeStart = builder.length();
                    builder.append(mode == IncludeLoadMode.EXPLICIT_TRUE ? "T" : "<;NOTE>");
                    modeEnd = builder.length();
                }
                builder.append('>');
                String current = builder.toString();
                occurrences.add(new IncludeOccurrence(4 + j * 2, span(file, current, start, current.length()),
                        span(file, current, targetStart, targetEnd), path(filename(to)), mode,
                        mode == IncludeLoadMode.OMITTED ? Optional.empty()
                                : Optional.of(span(file, current, modeStart, modeEnd))));
                builder.append("\r\n");
            }
            text.put(file, builder.toString());
            expected.add(List.copyOf(occurrences));
        }
        return new Corpus(text, expected);
    }

    private static String filename(int vertex) { return "unit/n" + vertex + ".zil"; }

    /** Warshall closure intentionally does not initialize the diagonal;
     * a diagonal entry is evidence of a nonempty directed closed walk. */
    private static boolean[][] closure(List<List<Integer>> adjacency) {
        int n = adjacency.size();
        boolean[][] reach = new boolean[n][n];
        for (int i = 0; i < n; i++) for (int j : adjacency.get(i)) reach[i][j] = true;
        for (int k = 0; k < n; k++)
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    reach[i][j] |= reach[i][k] && reach[k][j];
        return reach;
    }

    private static void preorder(int vertex, List<List<Integer>> adjacency, Set<Integer> seen, List<Integer> order) {
        if (seen.add(vertex)) {
            order.add(vertex);
            for (int target : adjacency.get(vertex)) preorder(target, adjacency, seen, order);
        }
    }

    private void verifyGraph(List<List<Integer>> adjacency, int start, Path directory) throws IOException {
        var corpus = render(adjacency);
        boolean[][] reach = closure(adjacency);
        var expectedReachable = new HashSet<SourcePath>();
        boolean cyclic = false;
        for (int i = 0; i < adjacency.size(); i++) {
            if (i == start || reach[start][i]) {
                expectedReachable.add(path(filename(i)));
                cyclic |= reach[i][i];
            }
        }
        var source = verify(directory, filename(start), corpus.text());
        var result = resolver.resolve(source, TOOL);
        assertSame(source.manifest(), result.manifest());
        assertEquals(new ImportIdentity(source.manifest().source(), TOOL), result.identity());
        if (cyclic) {
            var fail = failure(result);
            assertFalse(fail.diagnostics().isEmpty());
            // Do not assume DFS enumerates every mathematical cycle; check every
            // published witness independently against the original generated graph.
            var allEdges = corpus.expected().stream().flatMap(List::stream).toList();
            var closingEdges = new HashSet<IncludeOccurrence>();
            for (var finding : fail.diagnostics()) {
                var diagnostic = assertInstanceOf(IncludeDiagnostic.class, finding);
                assertEquals(INCLUDE_CYCLE, diagnostic.code());
                var witness = diagnostic.cycle().orElseThrow().occurrences();
                assertFalse(witness.isEmpty());
                assertEquals(witness.getLast().directiveSpan(), diagnostic.span());
                assertTrue(closingEdges.add(witness.getLast()), "Duplicate back-edge finding");
                var seen = new HashSet<SourcePath>();
                for (int i = 0; i < witness.size(); i++) {
                    var edge = witness.get(i);
                    assertTrue(allEdges.contains(edge), "Nonexistent or altered occurrence");
                    assertTrue(expectedReachable.contains(edge.includingPath()));
                    assertTrue(seen.add(edge.includingPath()));
                    assertEquals(witness.get((i + 1) % witness.size()).includingPath(), edge.targetPath());
                }
            }
        } else {
            var graph = success(result);
            assertTrue(graph.diagnostics().isEmpty());
            var actual = graph.documents().stream().map(d -> d.path()).toList();
            assertEquals(expectedReachable, new HashSet<>(actual));
            assertEquals(expectedReachable.size(), actual.size());
            var expectedDiscovery = new ArrayList<Integer>();
            preorder(start, adjacency, new HashSet<>(), expectedDiscovery);
            assertEquals(expectedDiscovery.stream().map(i -> path(filename(i))).toList(), actual);
            assertEquals(expectedDiscovery.stream().flatMap(i -> corpus.expected().get(i).stream()).toList(),
                    graph.occurrences());
            for (int vertex : expectedDiscovery) {
                var path = path(filename(vertex));
                assertEquals(corpus.expected().get(vertex), graph.outgoing(path));
                var document = graph.document(path).orElseThrow();
                assertEquals(source.file(path).orElseThrow().entry(), document.entry());
                assertEquals(path, document.document().span().sourcePath());
            }
            assertEquals(source.manifest().files().stream().filter(e -> !expectedReachable.contains(e.path())).toList(),
                    graph.unreferencedFiles());
            assertEquals(graph.entryPoint().path(), path(filename(start)));
        }
        assertEquals(result, resolver.resolve(source, TOOL));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15})
    void exhaustiveTwoVertexDirectedGraphsBothEntryChoices(int mask) throws IOException {
        var adjacency = new ArrayList<List<Integer>>();
        for (int i = 0; i < 2; i++) {
            var targets = new ArrayList<Integer>();
            for (int j = 0; j < 2; j++) if ((mask & (1 << (i * 2 + j))) != 0) targets.add(j);
            adjacency.add(targets);
        }
        verifyGraph(adjacency, 0, root.resolve("zero"));
        verifyGraph(adjacency, 1, root.resolve("one"));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 7, 11, 17, 23, 42, 99, 119, 12345, -1, -42})
    void seededAcyclicMultigraphs(int seed) throws IOException {
        Random random = new Random(seed);
        int n = 8 + random.nextInt(8);
        var adjacency = new ArrayList<List<Integer>>();
        for (int i = 0; i < n; i++) {
            var targets = new ArrayList<Integer>();
            int degree = i < n - 1 ? random.nextInt(6) : 0;
            for (int j = 0; j < degree; j++) targets.add(i + 1 + random.nextInt(n - i - 1));
            adjacency.add(targets);
        }
        // Entry has repeated edges, so occurrence conservation is tested in every case.
        adjacency.getFirst().addAll(List.of(1, 1));
        verifyGraph(adjacency, 0, root);
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 7, 11, 17, 23, 42, 99, 119, 12345, -1, -42})
    void seededGeneralMultigraphs(int seed) throws IOException {
        Random random = new Random(seed);
        int n = 6 + random.nextInt(9);
        var adjacency = new ArrayList<List<Integer>>();
        for (int i = 0; i < n; i++) {
            var targets = new ArrayList<Integer>();
            int degree = random.nextInt(6);
            for (int j = 0; j < degree; j++) targets.add(random.nextInt(n));
            adjacency.add(targets);
        }
        adjacency.getFirst().add(1);
        adjacency.get(1).add(0); // Ensure a reachable cycle independently of random edges.
        verifyGraph(adjacency, 0, root);
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 4, 5, 8, 16, 32})
    void reachableAcyclicGraphIgnoresUnreachableCycles(int count) throws IOException {
        var adjacency = new ArrayList<List<Integer>>();
        for (int i = 0; i < count; i++) adjacency.add(i + 1 == count ? List.of() : List.of(i + 1));
        adjacency.add(List.of(count, count + 1));
        adjacency.add(List.of(count));
        verifyGraph(adjacency, 0, root);
    }

    @Test void cycleWitnessesForMultipleBackEdgesHaveIndependentExpectedPaths() throws IOException {
        var source = verify(root, "unit/n0.zil", render(List.of(List.of(1), List.of(2, 0), List.of(1, 0, 1))).text());
        var result = failure(resolver.resolve(source, TOOL));
        var witnesses = result.diagnostics().stream().map(d -> assertInstanceOf(IncludeDiagnostic.class, d))
                .map(d -> d.cycle().orElseThrow().occurrences().stream().map(IncludeOccurrence::includingPath).toList())
                .toList();
        assertEquals(List.of(List.of(path(filename(0)), path(filename(1))),
                List.of(path(filename(1)), path(filename(2))),
                List.of(path(filename(0)), path(filename(1)), path(filename(2))),
                List.of(path(filename(1)), path(filename(2)))), witnesses);
    }
}
