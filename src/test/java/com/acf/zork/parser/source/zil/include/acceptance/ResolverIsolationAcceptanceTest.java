package com.acf.zork.parser.source.zil.include.acceptance;

import com.acf.zork.parser.source.zil.include.IncludeResolutionLimits;
import com.acf.zork.parser.source.zil.include.IncludeResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.acf.zork.parser.source.zil.include.acceptance.AcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class ResolverIsolationAcceptanceTest {
    @TempDir Path root;

    @Test @Timeout(30) void concurrentPublicFacadeUseOverIndependentSnapshotsAfterAcquisition() throws Exception {
        var good = verify(root.resolve("good"), "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"A\"> <INSERT-FILE \"B\">",
                "a.zil", "<INSERT-FILE \"B\">", "b.zil", ""));
        var bad = verify(root.resolve("bad"), "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"A\"> <INSERT-FILE \"B\">",
                "a.zil", "<INSERT-FILE \"ENTRY\">", "b.zil", "<"));
        var resolver = new IncludeResolver();
        var limits = new IncludeResolutionLimits(1, 1000, 2, 0);
        var results = List.of(resolver.resolve(good, TOOL), resolver.resolve(bad, TOOL),
                resolver.resolve(good, TOOL, limits), resolver.resolve(bad, TOOL, limits));
        for (String name : List.of("entry.zil", "a.zil", "b.zil")) {
            Files.delete(root.resolve("good").resolve(name));
            Files.delete(root.resolve("bad").resolve(name));
        }
        var jobs = new ArrayList<Callable<Void>>();
        for (int i = 0; i < 24; i++) {
            int type = i % 4;
            jobs.add(() -> {
                for (int j = 0; j < 10; j++) {
                    var actual = switch (type) {
                        case 0 -> resolver.resolve(good, TOOL);
                        case 1 -> resolver.resolve(bad, TOOL);
                        case 2 -> resolver.resolve(good, TOOL, limits);
                        default -> resolver.resolve(bad, TOOL, limits);
                    };
                    assertEquals(results.get(type), actual);
                }
                return null;
            });
        }
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (var future : executor.invokeAll(jobs)) future.get(10, TimeUnit.SECONDS);
        }
    }
}
