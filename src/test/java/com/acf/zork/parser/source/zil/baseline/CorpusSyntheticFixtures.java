package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;

final class CorpusSyntheticFixtures {
    static final ToolIdentity TOOL = CorpusPrerequisites.tool("1".repeat(40));
    static final String SENTINEL = "SYNTHETIC_PRIVATE_SPELLING";

    private CorpusSyntheticFixtures() {}

    static SourceManifest write(Path root, String entryPoint, Map<String, String> inputs) throws IOException {
        var entries = new ArrayList<SourceFileEntry>();
        for (var input : inputs.entrySet()) {
            var path = new SourcePath(input.getKey());
            byte[] raw = input.getValue().getBytes(StandardCharsets.UTF_8);
            var target = root.resolve(path.value());
            Files.createDirectories(target.getParent());
            Files.write(target, raw);
            entries.add(new SourceFileEntry(path, raw.length,
                    new Sha256Digest(HistoricalBaseline.sha256(raw))));
        }
        return new SourceManifest(1, new ZilParseRequest(
                new SourceRevision("https://example.invalid/lab/synthetic", new GitRevision("2".repeat(40))),
                1, "000001", new SourcePath(entryPoint), StandardCharsets.UTF_8,
                new ZilBuildOptions(Map.of())), entries);
    }

    static VerifiedSource snapshot(Path root, Map<String, String> inputs) throws IOException {
        var entry = inputs.keySet().stream().sorted().findFirst().orElseThrow();
        return HistoricalSourceChecks.accept(root, write(root, entry, inputs));
    }

    static CorpusReport report(Path root, Map<String, String> inputs) throws IOException {
        var entry = inputs.keySet().stream().sorted().findFirst().orElseThrow();
        var manifest = write(root, entry, inputs);
        return CorpusPrerequisites.characterize(root, manifest, source -> new CorpusRunner().run(source, TOOL));
    }
}
