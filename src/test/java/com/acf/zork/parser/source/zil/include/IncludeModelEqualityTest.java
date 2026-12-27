package com.acf.zork.parser.source.zil.include;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeModelEqualityTest {
    @TempDir Path root;

    @Test void independentlyVerifiedAndParsedGraphsHaveValueEquality() throws IOException {
        var first = diamond(root.resolve("one"));
        var second = diamond(root.resolve("two"));
        assertNotSame(first, second);
        assertNotSame(first.entryPoint().document(), second.entryPoint().document());
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals(new IncludeResolutionResult.Success(first), new IncludeResolutionResult.Success(second));
    }

    @Test void differentImporterIdentityChangesGraphEquality() throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", ""));
        var doc = document(source, "a.zil");
        var alternate = new com.acf.zork.parser.source.zil.ToolIdentity(TOOL.name(), "1.1.0", TOOL.implementationRevision());
        assertNotEquals(new ResolvedSource(source, TOOL, List.of(doc), List.of()),
                new ResolvedSource(source, alternate, List.of(doc), List.of()));
    }

    @Test void occurrenceEqualityIncludesOriginalPosition() {
        var first = edge("a.zil", "b.zil", 1);
        assertEquals(first, edge("a.zil", "b.zil", 1));
        assertEquals(first.hashCode(), edge("a.zil", "b.zil", 1).hashCode());
        assertNotEquals(first, edge("a.zil", "b.zil", 2));
        assertNotEquals(first, edge("a.zil", "c.zil", 1));
    }

    @Test void cycleEqualityIncludesWitnessOrder() {
        var a = edge("a.zil", "b.zil", 0);
        var b = edge("b.zil", "a.zil", 0);
        var first = new IncludeCycle(List.of(a, b));
        var equal = new IncludeCycle(List.of(edge("a.zil", "b.zil", 0), edge("b.zil", "a.zil", 0)));
        assertEquals(first, equal);
        assertEquals(first.hashCode(), equal.hashCode());
        assertNotEquals(first, new IncludeCycle(List.of(b, a)));
    }
}
