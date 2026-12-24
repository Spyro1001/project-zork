package com.acf.zork.parser.source.zil;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ZilBuildOptionsTest {
    @Test
    void emptyDefinitionsAreExplicit() {
        assertTrue(new ZilBuildOptions(Map.of()).definitions().isEmpty());
    }

    @Test
    void preservesCaseAndValuesExactly() {
        var original = Map.of("A", "", "a", "  Yes\r\n", "Z", "0", "FLAG?", "true");
        assertEquals(original, new ZilBuildOptions(original).definitions());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\r\n", "\f", "\u2003", "\t \n"})
    void rejectsBlankKeys(String key) {
        assertThrows(IllegalArgumentException.class, () -> new ZilBuildOptions(Map.of(key, "value")));
    }

    @Test
    void rejectsNullMap() {
        assertThrows(NullPointerException.class, () -> new ZilBuildOptions(null));
    }

    @Test
    void rejectsNullKey() {
        var input = new HashMap<String, String>();
        input.put(null, "value");
        assertThrows(NullPointerException.class, () -> new ZilBuildOptions(input));
    }

    @Test
    void rejectsNullValue() {
        var input = new HashMap<String, String>();
        input.put("KEY", null);
        assertThrows(NullPointerException.class, () -> new ZilBuildOptions(input));
    }

    static Stream<Map<String, String>> equivalentMaps() {
        var hash = new HashMap<>(Map.of("a", "", "Z", "2", "A", "1"));
        var linked = new LinkedHashMap<String, String>();
        linked.put("a", "");
        linked.put("Z", "2");
        linked.put("A", "1");
        var reverse = new TreeMap<String, String>(Comparator.reverseOrder());
        reverse.putAll(linked);
        return Stream.of(hash, linked, reverse, Map.of("a", "", "Z", "2", "A", "1"));
    }

    @ParameterizedTest
    @MethodSource("equivalentMaps")
    void independentOfMapTypeAndOrder(Map<String, String> input) {
        var result = new ZilBuildOptions(input);
        var expected = new ZilBuildOptions(Map.of("A", "1", "Z", "2", "a", ""));
        assertEquals(expected, result);
        assertEquals(expected.hashCode(), result.hashCode());
        assertEquals(List.of("A", "Z", "a"), List.copyOf(result.definitions().keySet()));
        assertEquals(List.of("1", "2", ""), List.copyOf(result.definitions().values()));
        assertEquals(List.copyOf(expected.definitions().entrySet()), List.copyOf(result.definitions().entrySet()));
    }

    static Stream<Consumer<Map<String, String>>> mutations() {
        return Stream.of(m -> m.put("B", "2"), m -> m.remove("A"), Map::clear,
                m -> m.putAll(Map.of("B", "2")), m -> m.putIfAbsent("B", "2"),
                m -> m.replace("A", "2"), m -> m.replace("A", "1", "2"),
                m -> m.replaceAll((k, v) -> "2"), m -> m.compute("A", (k, v) -> "2"),
                m -> m.computeIfAbsent("B", k -> "2"), m -> m.computeIfPresent("A", (k,v) -> "2"),
                m -> m.merge("A", "2", String::concat), m -> m.remove("A", "1"),
                m -> m.keySet().remove("A"), m -> m.values().clear(),
                m -> m.entrySet().remove(Map.entry("A", "1")),
                m -> m.entrySet().iterator().next().setValue("2"),
                m -> { var it = m.keySet().iterator(); it.next(); it.remove(); },
                m -> { var it = m.values().iterator(); it.next(); it.remove(); },
                m -> { var it = m.entrySet().iterator(); it.next(); it.remove(); });
    }

    @ParameterizedTest
    @MethodSource("mutations")
    void rejectsMutationThroughEveryExposedMapView(Consumer<Map<String, String>> mutate) {
        var options = new ZilBuildOptions(Map.of("A", "1"));
        assertThrows(UnsupportedOperationException.class, () -> mutate.accept(options.definitions()));
        assertEquals(Map.of("A", "1"), options.definitions());
    }

    @Test
    void sourceMapAndItsEntriesCannotChangeSnapshot() {
        var input = new LinkedHashMap<>(Map.of("A", "1"));
        var options = new ZilBuildOptions(input);
        int hash = options.hashCode();
        input.entrySet().iterator().next().setValue("2");
        input.put("B", "3");
        input.clear();
        assertEquals(Map.of("A", "1"), options.definitions());
        assertEquals(hash, options.hashCode());
    }

    @Test
    void wrappingUnmodifiableViewStillCopiesBackingMap() {
        var backing = new HashMap<>(Map.of("A", "1"));
        var result = new ZilBuildOptions(Collections.unmodifiableMap(backing));
        backing.clear();
        assertEquals(Map.of("A", "1"), result.definitions());
    }

    @Test
    void differentiatesAbsentAndDefinedEmptyValue() {
        assertNotEquals(new ZilBuildOptions(Map.of()), new ZilBuildOptions(Map.of("A", "")));
    }
}
