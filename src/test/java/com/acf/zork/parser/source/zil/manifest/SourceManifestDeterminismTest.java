package com.acf.zork.parser.source.zil.manifest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.acf.zork.parser.source.zil.manifest.ManifestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceManifestDeterminismTest {
    private final SourceManifestCodec codec = new SourceManifestCodec();

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 42, 119, 12345, -1})
    void independentOfMapAndInventoryDiscoveryOrderAcrossRepeatedRuns(int seed) {
        var reference = new SourceManifest(1, source(ENTRY, java.nio.charset.StandardCharsets.UTF_8,
                Map.of("A", "1", "z", " 2 ", "é", "😀")), fiveFiles());
        byte[] expected = codec.write(reference);
        var rng = new Random(seed);
        for (int i = 0; i < 20; i++) {
            var keys = new ArrayList<>(reference.source().buildOptions().definitions().keySet());
            Collections.shuffle(keys, rng);
            Map<String, String> definitions = switch (i % 3) {
                case 0 -> new HashMap<>();
                case 1 -> new LinkedHashMap<>();
                default -> new TreeMap<>(Collections.reverseOrder());
            };
            keys.forEach(k -> definitions.put(k, reference.source().buildOptions().definitions().get(k)));
            var files = new ArrayList<>(fiveFiles());
            Collections.shuffle(files, rng);
            var actual = new SourceManifest(1, source(ENTRY, java.nio.charset.StandardCharsets.UTF_8, definitions), files);
            assertArrayEquals(expected, codec.write(actual));
            assertEquals(reference, codec.read(expected));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"tr-TR", "sv-SE", "en-US", "ja-JP"})
    @ResourceLock(Resources.LOCALE)
    void localeDoesNotAffectNaturalSortingOrFormatting(String languageTag) {
        var previous = Locale.getDefault();
        var previousDisplay = Locale.getDefault(Locale.Category.DISPLAY);
        var previousFormat = Locale.getDefault(Locale.Category.FORMAT);
        byte[] reference = codec.write(golden());
        try {
            Locale.setDefault(Locale.forLanguageTag(languageTag));
            assertArrayEquals(reference, codec.write(golden()));
            assertEquals(golden(), codec.read(reference));
        } finally {
            Locale.setDefault(previous);
            Locale.setDefault(Locale.Category.DISPLAY, previousDisplay);
            Locale.setDefault(Locale.Category.FORMAT, previousFormat);
        }
    }

    @Test
    @Timeout(30)
    void concurrentCallsShareNoInvocationStateIncludingAfterMalformedInput() throws Exception {
        var jobs = new ArrayList<Callable<Void>>();
        var shared = golden();
        byte[] sharedBytes = codec.write(shared);
        for (int thread = 0; thread < 32; thread++) {
            final int id = thread;
            var unique = withOptions(Map.of("worker", Integer.toString(id), "text", "雪😀"));
            byte[] uniqueBytes = codec.write(unique);
            jobs.add(() -> {
                for (int i = 0; i < 20; i++) {
                    assertArrayEquals(sharedBytes, codec.write(shared));
                    assertEquals(shared, codec.read(sharedBytes));
                    assertThrows(SourceManifestException.class, () -> codec.read(utf8("{\"a\":")));
                    assertArrayEquals(uniqueBytes, codec.write(unique));
                    assertEquals(unique, codec.read(uniqueBytes));
                }
                return null;
            });
        }
        try (var pool = Executors.newFixedThreadPool(8)) {
            for (var result : pool.invokeAll(jobs, 25, TimeUnit.SECONDS)) {
                assertFalse(result.isCancelled(), "Concurrent codec jobs timed out");
                result.get();
            }
        }
    }

    @Test
    void repeatedIndependentCodecInstancesProduceIdenticalBytes() {
        byte[] bytes = codec.write(golden());
        for (int i = 0; i < 100; i++) {
            var independent = new SourceManifestCodec();
            assertArrayEquals(bytes, independent.write(golden()));
            assertEquals(golden(), independent.read(bytes));
        }
    }
}
