package com.acf.zork.parser.source.zil.baseline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class CorpusReproducibilityTest {
    private static final Map<String, String> INPUTS = Map.of(
            "a.zil", " <A (B C)>\r\n",
            "b.zil", "[ )", "c.zil", "'".repeat(129) + "Z",
            "d.zil", ";<X> <B>");

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 42, 119, 880429})
    void repeatAcrossRelocatedAndPermutedInventories(int seed, @TempDir Path root) throws Exception {
        var paths = new ArrayList<>(INPUTS.keySet().stream().sorted().toList());
        Collections.shuffle(paths, new java.util.Random(seed));
        var shuffled = new LinkedHashMap<String, String>();
        paths.forEach(path -> shuffled.put(path, INPUTS.get(path)));
        var a = CorpusSyntheticFixtures.snapshot(Files.createDirectory(root.resolve("a")), INPUTS);
        var b = CorpusSyntheticFixtures.snapshot(Files.createDirectory(root.resolve("b")), shuffled);
        var runner = new CorpusRunner();
        var first = runner.run(a, CorpusSyntheticFixtures.TOOL);
        var second = runner.run(b, CorpusSyntheticFixtures.TOOL);
        assertEquals(first, second);
        assertEquals(first, new CorpusRunner().run(a, CorpusSyntheticFixtures.TOOL));
        assertArrayEquals(new CorpusReportWriter().render(first), new CorpusReportWriter().render(second));
        assertEquals(a, b);
        assertThrows(UnsupportedOperationException.class, () -> a.files().clear());
    }

    @Test
    void changingOnlyImporterRevisionChangesIdentityNotFileReports(@TempDir Path root) throws Exception {
        var source = CorpusSyntheticFixtures.snapshot(root, INPUTS);
        var runner = new CorpusRunner();
        var original = runner.run(source, CorpusSyntheticFixtures.TOOL);
        var changed = runner.run(source, CorpusPrerequisites.tool("f".repeat(40)));
        assertNotEquals(original.identity(), changed.identity());
        assertEquals(original.identity().source(), changed.identity().source());
        assertEquals(original.manifestSha256(), changed.manifestSha256());
        assertEquals(original.files(), changed.files());
        assertFalse(java.util.Arrays.equals(new CorpusReportWriter().render(original),
                new CorpusReportWriter().render(changed)));
    }
}
