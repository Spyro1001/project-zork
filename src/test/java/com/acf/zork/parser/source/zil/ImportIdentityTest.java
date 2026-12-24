package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ImportIdentityTest {
    private static final SourceRevision REVISION =
            new SourceRevision("https://example.test/Owner/Source", new GitRevision("a".repeat(40)));
    private static final SourcePath ENTRY = new SourcePath("Src/Main.zil");
    private static final ZilBuildOptions OPTIONS = new ZilBuildOptions(Map.of("B", "2", "A", "1"));
    private static final ToolIdentity TOOL =
            new ToolIdentity(ToolIdentity.TOOL_NAME, ToolIdentity.INITIAL_VERSION, new GitRevision("b".repeat(40)));

    private static ZilParseRequest source() {
        return new ZilParseRequest(REVISION, 1, "000101", ENTRY, StandardCharsets.UTF_8, OPTIONS);
    }

    private static ImportIdentity identity() {
        return new ImportIdentity(source(), TOOL);
    }

    @Test
    void retainsIndependentSourceAndTool() {
        var source = source();
        var identity = new ImportIdentity(source, TOOL);
        assertSame(source, identity.source());
        assertSame(TOOL, identity.tool());
        assertNotEquals(source.sourceRevision().revision(), identity.tool().implementationRevision());
    }

    @Test
    void requiresSource() {
        assertThrows(NullPointerException.class, () -> new ImportIdentity(null, TOOL));
    }

    @Test
    void requiresTool() {
        assertThrows(NullPointerException.class, () -> new ImportIdentity(source(), null));
    }

    static Stream<Arguments> changedSources() {
        return Stream.of(
                Arguments.of("repository", new ZilParseRequest(
                        new SourceRevision("https://example.test/other", REVISION.revision()),
                        1, "000101", ENTRY, StandardCharsets.UTF_8, OPTIONS)),
                Arguments.of("revision", new ZilParseRequest(
                        new SourceRevision(REVISION.repository(), new GitRevision("c".repeat(40))),
                        1, "000101", ENTRY, StandardCharsets.UTF_8, OPTIONS)),
                Arguments.of("release", new ZilParseRequest(REVISION, 2, "000101", ENTRY, StandardCharsets.UTF_8, OPTIONS)),
                Arguments.of("serial", new ZilParseRequest(REVISION, 1, "000102", ENTRY, StandardCharsets.UTF_8, OPTIONS)),
                Arguments.of("entry", new ZilParseRequest(REVISION, 1, "000101",
                        new SourcePath("src/Main.zil"), StandardCharsets.UTF_8, OPTIONS)),
                Arguments.of("encoding", new ZilParseRequest(REVISION, 1, "000101", ENTRY, StandardCharsets.US_ASCII, OPTIONS)),
                Arguments.of("option value", new ZilParseRequest(REVISION, 1, "000101", ENTRY, StandardCharsets.UTF_8,
                        new ZilBuildOptions(Map.of("A", "changed", "B", "2")))),
                Arguments.of("option case", new ZilParseRequest(REVISION, 1, "000101", ENTRY, StandardCharsets.UTF_8,
                        new ZilBuildOptions(Map.of("a", "1", "B", "2")))),
                Arguments.of("option presence", new ZilParseRequest(REVISION, 1, "000101", ENTRY, StandardCharsets.UTF_8,
                        new ZilBuildOptions(Map.of("A", "1", "B", "2", "C", "")))));
    }

    @ParameterizedTest
    @MethodSource("changedSources")
    void changingOneSourceComponentChangesImportIdentity(String field, ZilParseRequest changed) {
        assertNotEquals(source(), changed, field);
        assertNotEquals(identity(), new ImportIdentity(changed, TOOL), field);
    }

    static Stream<ToolIdentity> changedTools() {
        return Stream.of(new ToolIdentity(TOOL.name(), "1.0.1", TOOL.implementationRevision()),
                new ToolIdentity(TOOL.name(), TOOL.version(), new GitRevision("c".repeat(40))),
                new ToolIdentity(TOOL.name(), TOOL.version(), new GitRevision("b".repeat(64))));
    }

    @ParameterizedTest
    @MethodSource("changedTools")
    void changingToolChangesImportIdentity(ToolIdentity changed) {
        assertNotEquals(identity(), new ImportIdentity(source(), changed));
    }

    @Test
    void equalityAndHashCodeAreTransitiveAcrossIndependentConstructions() {
        var a = identity();
        var input = new LinkedHashMap<String, String>();
        input.put("B", "2");
        input.put("A", "1");
        var b = new ImportIdentity(new ZilParseRequest(
                new SourceRevision(new String(REVISION.repository()), new GitRevision(REVISION.revision().value())),
                1, new String("000101"), new SourcePath(ENTRY.value()), StandardCharsets.UTF_8,
                new ZilBuildOptions(input)),
                new ToolIdentity(new String(TOOL.name()), new String(TOOL.version()),
                        new GitRevision(TOOL.implementationRevision().value())));
        var c = identity();
        assertEquals(a, a);
        assertEquals(a, b);
        assertEquals(b, a);
        assertEquals(b, c);
        assertEquals(a, c);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(b.hashCode(), c.hashCode());
        assertEquals(List.copyOf(a.source().buildOptions().definitions().entrySet()),
                List.copyOf(b.source().buildOptions().definitions().entrySet()));
        assertFalse(a.equals(null));
        assertNotEquals(a, a.source());
    }

    @Test
    void transitiveImmutabilityPreservesIdentityAndHashAfterCallerMutation() {
        var options = new HashMap<>(OPTIONS.definitions());
        var importIdentity = new ImportIdentity(new ZilParseRequest(REVISION, 1, "000101", ENTRY,
                StandardCharsets.UTF_8, new ZilBuildOptions(options)), TOOL);
        int hash = importIdentity.hashCode();
        options.clear();
        options.put("A", "changed");
        assertThrows(UnsupportedOperationException.class,
                () -> importIdentity.source().buildOptions().definitions().entrySet().iterator().next().setValue("3"));
        assertEquals(identity(), importIdentity);
        assertEquals(hash, importIdentity.hashCode());
    }

    @Test
    void repeatedConstructionHasStableEqualityAndOrderedOptions() {
        var baseline = identity();
        for (int i = 0; i < 100; i++) {
            var next = identity();
            assertEquals(baseline, next);
            assertEquals(baseline.hashCode(), next.hashCode());
            assertEquals(List.of("A", "B"), List.copyOf(next.source().buildOptions().definitions().keySet()));
        }
    }
}
