package com.acf.zork.parser.source.zil.include;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeCycleTest {
    @Test void singleEdgeCycle() {
        var edge = edge("a.zil", "a.zil", 0);
        var cycle = new IncludeCycle(List.of(edge));
        assertSame(edge, cycle.closingOccurrence());
    }

    @Test void orderedIndirectCycle() {
        var ab = edge("a.zil", "b.zil", 2);
        var bc = edge("b.zil", "c.zil", 7);
        var ca = edge("c.zil", "a.zil", 4);
        var cycle = new IncludeCycle(List.of(ab, bc, ca));
        assertEquals(List.of(ab, bc, ca), cycle.occurrences());
        assertSame(ca, cycle.closingOccurrence());
    }

    static Stream<List<IncludeOccurrence>> invalidCycles() {
        return Stream.of(
                List.of(),
                List.of(edge("a.zil", "b.zil", 0)),
                List.of(edge("a.zil", "b.zil", 0), edge("c.zil", "a.zil", 0)),
                List.of(edge("a.zil", "b.zil", 0), edge("b.zil", "c.zil", 0)),
                List.of(edge("a.zil", "b.zil", 0), edge("b.zil", "a.zil", 0),
                        edge("a.zil", "c.zil", 1), edge("c.zil", "a.zil", 0)),
                List.of(edge("a.zil", "a.zil", 0), edge("a.zil", "a.zil", 1)));
    }

    @ParameterizedTest @MethodSource("invalidCycles")
    void rejectsNonSimpleOrOpenChains(List<IncludeOccurrence> edges) {
        assertThrows(IllegalArgumentException.class, () -> new IncludeCycle(edges));
    }

    @Test void snapshotsInput() {
        var edges = new ArrayList<>(List.of(edge("a.zil", "a.zil", 0)));
        var cycle = new IncludeCycle(edges);
        edges.clear();
        assertEquals(1, cycle.occurrences().size());
        assertThrows(UnsupportedOperationException.class, () -> cycle.occurrences().clear());
    }

    @Test void rejectsNullList() {
        assertThrows(NullPointerException.class, () -> new IncludeCycle(null));
    }

    @Test void rejectsNullEdge() {
        assertThrows(NullPointerException.class, () -> new IncludeCycle(Arrays.asList((IncludeOccurrence) null)));
    }
}
