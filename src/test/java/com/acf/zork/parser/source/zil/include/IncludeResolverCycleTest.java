package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.location.SourcePath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static com.acf.zork.parser.source.zil.include.IncludeResolverTraversalTest.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeResolverCycleTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();

    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 4, 8, 16, 100, 512})
    void cyclesClosingAtRoot(int count) throws IOException {
        verifyCycle(count, 0);
    }

    @ParameterizedTest @ValueSource(ints = {2, 3, 4, 8, 16, 100, 512})
    void cyclesClosingAtNonRootAncestor(int count) throws IOException {
        verifyCycle(count, count / 2);
    }

    private void verifyCycle(int count, int ancestor) throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        List<SourcePath> expectedVisits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String name = "n" + i + ".zil";
            expectedVisits.add(path(name));
            int target = i == count - 1 ? ancestor : i + 1;
            files.put(name, "<INSERT-FILE \"N" + target + "\">");
        }
        var source = verified(root, "n0.zil", files);
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(expectedVisits, spy.order());
        assertEquals(1, result.diagnostics().size());
        var diagnostic = includeFindings(result).getFirst();
        assertEquals(INCLUDE_CYCLE, diagnostic.code());
        var chain = diagnostic.cycle().orElseThrow().occurrences();
        assertEquals(count - ancestor, chain.size());
        assertEquals(expectedVisits.subList(ancestor, count), chain.stream().map(IncludeOccurrence::includingPath).toList());
        for (int i = 0; i < chain.size(); i++) {
            var edge = chain.get(i);
            assertEquals(chain.get((i + 1) % chain.size()).includingPath(), edge.targetPath());
            var parsed = spy.parsed.get(edge.includingPath());
            assertEquals(parsed.document().orElseThrow().expressions().getFirst().span(), edge.directiveSpan());
        }
        assertEquals(chain.getLast().directiveSpan(), diagnostic.span());
    }

    @Test void repeatedBackEdgesHaveSeparateWitnessesAndShareOriginalIncomingOccurrence() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">",
                "b.zil", "<INSERT-FILE \"A\"> <INSERT-FILE \"A\" T> <INSERT-FILE \"A\" <>>"));
        var result = failure(resolver.resolve(source, TOOL));
        var diagnostics = includeFindings(result);
        assertEquals(3, diagnostics.size());
        var chains = diagnostics.stream().map(d -> d.cycle().orElseThrow().occurrences()).toList();
        assertEquals(List.of(0, 1, 2), chains.stream().map(c -> c.getLast().expressionIndex()).toList());
        assertSame(chains.get(0).getFirst(), chains.get(1).getFirst());
        assertSame(chains.get(1).getFirst(), chains.get(2).getFirst());
        assertEquals(List.of(IncludeLoadMode.OMITTED, IncludeLoadMode.EXPLICIT_TRUE, IncludeLoadMode.EXPLICIT_FALSE),
                chains.stream().map(c -> c.getLast().loadMode()).toList());
    }

    @Test void reportsOnlyBackEdgesAndContinuesIndependentBranches() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\"> <INSERT-FILE \"C\">",
                "b.zil", "<INSERT-FILE \"A\"> <INSERT-FILE \"D\">",
                "c.zil", "<INSERT-FILE \"D\"> <INSERT-FILE \"C\"> <INSERT-FILE \"MISSING\">",
                "d.zil", "", "unused.zil", "<INSERT-FILE \"UNUSED\">"));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(List.of(path("a.zil"), path("b.zil"), path("d.zil"), path("c.zil")), spy.order());
        var diagnostics = includeFindings(result);
        assertEquals(List.of(INCLUDE_CYCLE, INCLUDE_CYCLE, INCLUDE_TARGET_NOT_FOUND),
                diagnostics.stream().map(IncludeDiagnostic::code).toList());
        assertEquals(2, diagnostics.get(0).cycle().orElseThrow().occurrences().size());
        assertEquals(1, diagnostics.get(1).cycle().orElseThrow().occurrences().size());
    }

    @Test void cycleWitnessStartsAtActualAncestorNotEntry() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">",
                "b.zil", "<INSERT-FILE \"C\">", "c.zil", "<INSERT-FILE \"D\">",
                "d.zil", "<INSERT-FILE \"B\">"));
        var result = failure(resolver.resolve(source, TOOL));
        var witness = includeFindings(result).getFirst().cycle().orElseThrow();
        assertEquals(List.of(path("b.zil"), path("c.zil"), path("d.zil")),
                witness.occurrences().stream().map(IncludeOccurrence::includingPath).toList());
        assertEquals(path("b.zil"), witness.closingOccurrence().targetPath());
    }
}
