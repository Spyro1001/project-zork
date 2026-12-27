package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class ResolvedSourceTest {
    @TempDir Path root;

    @Test void rootOnlyAndUnreferencedInventory() throws IOException {
        var source = verified(root, "Z.zil", Map.of("Z.zil", "", "other.zil", "", "a.zil", ""));
        var doc = document(source, "Z.zil");
        var graph = new ResolvedSource(source, TOOL, List.of(doc), List.of());
        assertSame(source.manifest(), graph.manifest());
        assertEquals(new ImportIdentity(source.manifest().source(), TOOL), graph.identity());
        assertSame(doc, graph.entryPoint());
        assertSame(doc, graph.document(path("Z.zil")).orElseThrow());
        assertTrue(graph.document(path("z.zil")).isEmpty());
        assertTrue(graph.document(path("other.zil")).isEmpty());
        assertTrue(graph.outgoing(path("Z.zil")).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> graph.outgoing(path("other.zil")));
        assertEquals(List.of(path("a.zil"), path("other.zil")),
                graph.unreferencedFiles().stream().map(SourceFileEntry::path).toList());
        assertTrue(graph.diagnostics().isEmpty());
        assertTrue(graph.occurrences().isEmpty());
    }

    @Test void diamondPreservesProducerDiscoveryOrderAndGroupedEdges() throws IOException {
        var graph = diamond(root);
        assertEquals(List.of(path("a.zil"), path("b.zil"), path("d.zil"), path("c.zil")),
                graph.documents().stream().map(ResolvedDocument::path).toList());
        assertEquals(List.of(path("a.zil"), path("a.zil"), path("b.zil"), path("c.zil")),
                graph.occurrences().stream().map(IncludeOccurrence::includingPath).toList());
        assertEquals(List.of(0, 2, 0, 0), graph.occurrences().stream().map(IncludeOccurrence::expressionIndex).toList());
        assertEquals(List.of(path("b.zil"), path("c.zil"), path("d.zil"), path("d.zil")),
                graph.occurrences().stream().map(IncludeOccurrence::targetPath).toList());
        assertEquals(List.of(IncludeLoadMode.OMITTED, IncludeLoadMode.EXPLICIT_TRUE,
                IncludeLoadMode.EXPLICIT_FALSE, IncludeLoadMode.OMITTED),
                graph.occurrences().stream().map(IncludeOccurrence::loadMode).toList());
        assertEquals(graph.occurrences().subList(0, 2), graph.outgoing(path("a.zil")));
        assertTrue(graph.outgoing(path("d.zil")).isEmpty());
        var original = graph.entryPoint().document().expressions().get(2);
        assertEquals(original.span(), graph.occurrences().get(1).directiveSpan());
        assertEquals(List.of(path("unused.zil")), graph.unreferencedFiles().stream().map(SourceFileEntry::path).toList());
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 16, 200})
    void parallelEdgesCountSeparately(int count) throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">\n".repeat(count), "b.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        List<IncludeOccurrence> edges = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            edges.add(occurrence(a, i, "b.zil"));
        }
        var graph = new ResolvedSource(source, TOOL, List.of(a, b), edges);
        assertEquals(count, graph.occurrences().size());
        assertEquals(edges, graph.outgoing(path("a.zil")));
        assertEquals(2, graph.documents().size());
    }

    @ParameterizedTest @ValueSource(ints = {2, 10, 100, 512})
    void iterativeTopologyGuardAcceptsDeepChains(int count) throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            files.put("n" + i + ".zil", i + 1 == count ? "" : "<INSERT-FILE \"N" + (i + 1) + "\">");
        }
        var source = verified(root, "n0.zil", files);
        List<ResolvedDocument> docs = new ArrayList<>();
        List<IncludeOccurrence> edges = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            var doc = document(source, "n" + i + ".zil");
            docs.add(doc);
            if (i + 1 < count) edges.add(occurrence(doc, 0, "n" + (i + 1) + ".zil"));
        }
        var graph = new ResolvedSource(source, TOOL, docs, edges);
        assertEquals(count, graph.documents().size());
        assertEquals(count - 1, graph.occurrences().size());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    void rejectsInvalidDocumentCollection(int kind) throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">", "b.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        var external = verified(root.resolve("external"), "a.zil", Map.of("a.zil", "<OTHER>", "c.zil", ""));
        var wrongA = document(external, "a.zil");
        var c = document(external, "c.zil");
        List<ResolvedDocument> docs = switch (kind) {
            case 0 -> List.of();
            case 1 -> List.of(b, a);
            case 2 -> List.of(a, a);
            case 3 -> List.of(a, b, b);
            case 4 -> List.of(a, c);
            case 5 -> List.of(wrongA, b);
            case 6 -> List.of(a, b); // unreachable b
            default -> List.of(b);
        };
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, docs, List.of()));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9})
    void rejectsInvalidOccurrenceIdentityOrOrdering(int kind) throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil",
                "<INSERT-FILE \"B\">\n<OTHER>\n<INSERT-FILE \"B\" T>", "b.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        var first = occurrence(a, 0, "b.zil");
        var second = occurrence(a, 2, "b.zil", IncludeLoadMode.EXPLICIT_TRUE);
        List<IncludeOccurrence> edges = switch (kind) {
            case 0 -> List.of(first, first);
            case 1 -> List.of(second, first);
            case 2 -> List.of(edge("unknown.zil", "b.zil", 0));
            case 3 -> List.of(occurrence(a, 0, "unknown.zil"));
            case 4 -> List.of(new IncludeOccurrence(3, first.directiveSpan(), first.targetSpan(),
                    first.targetPath(), first.loadMode(), first.modeSpan()));
            case 5 -> List.of(new IncludeOccurrence(1, first.directiveSpan(), first.targetSpan(),
                    first.targetPath(), first.loadMode(), first.modeSpan()));
            case 6 -> List.of(new IncludeOccurrence(2, first.directiveSpan(), first.targetSpan(),
                    first.targetPath(), first.loadMode(), first.modeSpan()));
            case 7 -> List.of(new IncludeOccurrence(0, first.directiveSpan(), span("a.zil", 1, 12),
                    first.targetPath(), first.loadMode(), first.modeSpan()));
            case 8 -> List.of(first, new IncludeOccurrence(2, second.directiveSpan(), second.targetSpan(),
                    second.targetPath(), IncludeLoadMode.EXPLICIT_FALSE, second.modeSpan()));
            default -> List.of(edge("b.zil", "a.zil", 0), first);
        };
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(a,b), edges));
    }

    @Test void rejectsTopologicalOrderWhenItIsNotFirstDiscoveryOrder() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\"> <INSERT-FILE \"C\">",
                "b.zil", "<INSERT-FILE \"D\">", "c.zil", "", "d.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        var c = document(source, "c.zil");
        var d = document(source, "d.zil");
        var edges = List.of(occurrence(a, 0, "b.zil"), occurrence(a, 1, "c.zil"), occurrence(b, 0, "d.zil"));
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(a, b, c, d), edges));
        assertEquals(List.of(a, b, d, c), new ResolvedSource(source, TOOL, List.of(a, b, d, c), edges).documents());
    }

    @Test void rejectsInterleavedOccurrenceGroupsWithValidProvenance() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\"> <INSERT-FILE \"C\">",
                "b.zil", "<INSERT-FILE \"D\">", "c.zil", "", "d.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        var c = document(source, "c.zil");
        var d = document(source, "d.zil");
        var ab = occurrence(a, 0, "b.zil");
        var ac = occurrence(a, 1, "c.zil");
        var bd = occurrence(b, 0, "d.zil");
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL,
                List.of(a, b, d, c), List.of(ab, bd, ac)));
    }

    @Test void rejectsSpanOfNestedStringAsDirectTarget() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE <OTHER \"B\">>", "b.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        var outer = assertInstanceOf(com.acf.zork.parser.source.zil.syntax.FormNode.class, a.document().expressions().getFirst());
        var nested = assertInstanceOf(com.acf.zork.parser.source.zil.syntax.FormNode.class, outer.children().get(1));
        var edge = new IncludeOccurrence(0, outer.span(), nested.children().get(1).span(),
                path("b.zil"), IncludeLoadMode.OMITTED, Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(a, b), List.of(edge)));
    }

    @Test void rejectsNonDirectiveFormEvenWithMatchingSpan() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<OTHER \"B\">", "b.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(a, b),
                List.of(occurrence(a, 0, "b.zil"))));
    }

    @Test void selfCycleCannotBePublished() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"A\">"));
        var a = document(source, "a.zil");
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(a),
                List.of(occurrence(a, 0, "a.zil"))));
    }

    @Test void rootCycleCannotBePublished() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">", "b.zil", "<INSERT-FILE \"A\">"));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(a, b),
                List.of(occurrence(a, 0, "b.zil"), occurrence(b, 0, "a.zil"))));
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void rejectsIndirectCycleWhetherReachableOrDisconnected(boolean reachable) throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">",
                "b.zil", "<INSERT-FILE \"C\">", "c.zil", "<INSERT-FILE \"B\">"));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        var c = document(source, "c.zil");
        List<IncludeOccurrence> edges = new ArrayList<>();
        if (reachable) edges.add(occurrence(a, 0, "b.zil"));
        edges.add(occurrence(b, 0, "c.zil"));
        edges.add(occurrence(c, 0, "b.zil"));
        assertThrows(IllegalArgumentException.class, () -> new ResolvedSource(source, TOOL, List.of(a, b, c), edges));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5})
    void rejectsNullModelInputs(int kind) throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", ""));
        var a = document(source, "a.zil");
        assertThrows(NullPointerException.class, () -> new ResolvedSource(kind == 0 ? null : source,
                kind == 1 ? null : TOOL,
                kind == 2 ? null : kind == 3 ? Arrays.asList((ResolvedDocument) null) : List.of(a),
                kind == 4 ? null : kind == 5 ? Arrays.asList((IncludeOccurrence) null) : List.of()));
    }

    @Test void lookupRejectsNull() throws IOException {
        var graph = diamond(root);
        assertThrows(NullPointerException.class, () -> graph.document(null));
        assertThrows(NullPointerException.class, () -> graph.outgoing(null));
    }
}
