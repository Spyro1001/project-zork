package com.acf.zork.parser.source.zil.include.acceptance;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.include.IncludeLoadMode;
import com.acf.zork.parser.source.zil.include.IncludeResolver;
import com.acf.zork.parser.source.zil.include.ResolvedSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.include.acceptance.AcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class ResolverMetamorphicAcceptanceTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();
    private static final Map<String, String> BASE = Map.of(
            "pkg/entry.zil", "<INSERT-FILE \"B\"> <INSERT-FILE \"A\" T>",
            "pkg/b.zil", "<INSERT-FILE \"C\" <>>",
            "pkg/a.zil", "<INSERT-FILE \"C\">",
            "pkg/c.zil", "OTHER");
    private record Edge(SourcePath from, SourcePath to, IncludeLoadMode mode) {}

    private static List<Edge> topology(ResolvedSource graph) {
        return graph.occurrences().stream().map(o -> new Edge(o.includingPath(), o.targetPath(), o.loadMode())).toList();
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 42, 119, 12345, -1})
    void independentlyPermuteManifestAndPhysicalCreationOrder(int seed) throws IOException {
        var names = new ArrayList<>(BASE.keySet());
        Collections.sort(names);
        var physical = new ArrayList<>(names);
        var logical = new ArrayList<>(names);
        Random random = new Random(seed);
        var baseline = resolver.resolve(verify(root.resolve("baseline"), "pkg/entry.zil", BASE, names, names), TOOL);
        for (int pass = 0; pass < 4; pass++) {
            Collections.shuffle(physical, random);
            Collections.shuffle(logical, random);
            var result = resolver.resolve(verify(root.resolve("pass" + pass), "pkg/entry.zil", BASE, logical, physical), TOOL);
            assertEquals(baseline, result);
        }
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5})
    void sourceVariantsPreserveTopologyButNotNecessarilyStructuralEquality(int kind) throws IOException {
        var changed = new LinkedHashMap<>(BASE);
        changed.replaceAll((name, text) -> switch (kind) {
            case 0 -> "\t\r\n" + text.replace("> <", ">\r\n  <") + "\n ";
            case 1 -> " ;<INSERT-FILE \"ghost\"> " + text + " ;NOTE ";
            case 2 -> text.replace("<INSERT-FILE", "<;NOTE INSERT-FILE ;X");
            case 3 -> text.replace("\"B\"", "\"b\"").replace("\"A\"", "\"a\"").replace("\"C\"", "\"c\"");
            case 4 -> text.replace("<>", "<;COMMENT>") + " ;\"tail\"";
            default -> "'<INSERT-FILE \"ghost\"> " + text + " <QUOTE <INSERT-FILE \"ghost\">>";
        });
        var baseline = success(resolver.resolve(verify(root.resolve("base"), "pkg/entry.zil", BASE), TOOL));
        var actual = success(resolver.resolve(verify(root.resolve("changed"), "pkg/entry.zil", changed), TOOL));
        assertEquals(topology(baseline), topology(actual));
        assertEquals(baseline.documents().stream().map(d -> d.path()).toList(),
                actual.documents().stream().map(d -> d.path()).toList());
        assertNotEquals(baseline, actual);
        assertNotEquals(baseline.manifest(), actual.manifest());
        assertTrue(actual.diagnostics().isEmpty());
    }

    @ParameterizedTest @ValueSource(strings = {"", "<", "<INSERT-FILE \"EXTRA\">", "<INSERT-FILE \"MISSING\">"})
    void addingUnreferencedInventoryChangesOnlyInventoryProjection(String extra) throws IOException {
        var baseline = success(resolver.resolve(verify(root.resolve("base"), "pkg/entry.zil", BASE), TOOL));
        var contents = new LinkedHashMap<>(BASE);
        contents.put("pkg/extra.zil", extra);
        var actual = success(resolver.resolve(verify(root.resolve("extra"), "pkg/entry.zil", contents), TOOL));
        assertEquals(baseline.documents(), actual.documents());
        assertEquals(baseline.occurrences(), actual.occurrences());
        assertEquals(List.of(entry("pkg/extra.zil", extra)), actual.unreferencedFiles());
        assertNotEquals(baseline.manifest(), actual.manifest());
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 4, 16})
    void duplicateActiveDirectiveAddsOccurrencesWithoutNewVertices(int duplicates) throws IOException {
        var baseline = success(resolver.resolve(verify(root.resolve("base"), "pkg/entry.zil", BASE), TOOL));
        var contents = new LinkedHashMap<>(BASE);
        contents.put("pkg/entry.zil", BASE.get("pkg/entry.zil") + " <INSERT-FILE \"B\">".repeat(duplicates));
        var actual = success(resolver.resolve(verify(root.resolve("extra"), "pkg/entry.zil", contents), TOOL));
        var expectedEdges = new ArrayList<>(topology(baseline));
        for (int i = 0; i < duplicates; i++)
            expectedEdges.add(2 + i, new Edge(path("pkg/entry.zil"), path("pkg/b.zil"), IncludeLoadMode.OMITTED));
        assertEquals(expectedEdges, topology(actual));
        assertEquals(baseline.documents().stream().map(d -> d.path()).toList(),
                actual.documents().stream().map(d -> d.path()).toList());
    }

    @ParameterizedTest @ValueSource(strings = {"ENTRY", "A", "B", "C"})
    void addingOneReachableBackEdgeChangesSuccessToCycleFailure(String target) throws IOException {
        assertTrue(success(resolver.resolve(verify(root.resolve("base"), "pkg/entry.zil", BASE), TOOL)).diagnostics().isEmpty());
        var contents = new LinkedHashMap<>(BASE);
        String newEdge = "<INSERT-FILE \"" + target + "\">";
        contents.put("pkg/c.zil", BASE.get("pkg/c.zil") + " " + newEdge);
        var failed = failure(resolver.resolve(verify(root.resolve("cycle"), "pkg/entry.zil", contents), TOOL));
        // With DFS B -> C, an edge back to A discovers A and closes the C cycle
        // from A -> C, while the other variants close directly in C.
        var diagnostic = assertInstanceOf(IncludeDiagnostic.class, failed.diagnostics().getFirst());
        assertEquals(INCLUDE_CYCLE, diagnostic.code());
        assertTrue(diagnostic.cycle().orElseThrow().occurrences().stream()
                .anyMatch(o -> o.includingPath().equals(path("pkg/c.zil"))
                        && o.directiveSpan().equals(spanOf("pkg/c.zil", contents.get("pkg/c.zil"), newEdge))));
    }

    @Test void snapshotIsolationEvenWhenPhysicalFilesAreReplacedOrAdded() throws IOException {
        var source = verify(root, "pkg/entry.zil", BASE);
        var expected = resolver.resolve(source, TOOL);
        for (String filename : BASE.keySet()) Files.delete(root.resolve(filename));
        Files.writeString(root.resolve("pkg/entry.zil"), "<INSERT-FILE \"NEW\">");
        Files.writeString(root.resolve("pkg/new.zil"), "");
        assertEquals(expected, resolver.resolve(source, TOOL));
    }
}
