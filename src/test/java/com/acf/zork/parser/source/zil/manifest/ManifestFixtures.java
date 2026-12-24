package com.acf.zork.parser.source.zil.manifest;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ZilParseRequest;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

final class ManifestFixtures {
    static final String REPOSITORY = "https://example.test/Owner/Synthetic";
    static final String REVISION = "0123456789abcdef0123456789abcdef01234567";
    static final String ENTRY = "src/root.zil";
    static final String EMPTY_DIGEST = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    static final String ABC_DIGEST = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
    static final String MINIMAL_JSON = """
            {"schemaVersion":1,"source":{"repository":"https://example.test/Owner/Synthetic","revision":"0123456789abcdef0123456789abcdef01234567","release":1,"serial":"000123","entryPoint":"src/root.zil","encoding":"UTF-8","buildOptions":{}},"files":[{"path":"src/root.zil","byteLength":0,"sha256":"e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"}]}""";

    private ManifestFixtures() { }

    static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    static SourceFileEntry file(String path) {
        return file(path, 0, EMPTY_DIGEST);
    }

    static SourceFileEntry file(String path, long length, String digest) {
        return new SourceFileEntry(new SourcePath(path), length, new Sha256Digest(digest));
    }

    static ZilParseRequest source(String entry, Charset encoding, Map<String, String> options) {
        return new ZilParseRequest(new SourceRevision(REPOSITORY, new GitRevision(REVISION)),
                1, "000123", new SourcePath(entry), encoding, new ZilBuildOptions(options));
    }

    static ZilParseRequest source() {
        return source(ENTRY, StandardCharsets.UTF_8, Map.of());
    }

    static SourceManifest manifest(List<SourceFileEntry> files) {
        return new SourceManifest(1, source(), files);
    }

    static SourceManifest minimal() {
        return manifest(List.of(file(ENTRY)));
    }

    static SourceManifest withOptions(Map<String, String> options) {
        return new SourceManifest(1, source(ENTRY, StandardCharsets.UTF_8, options), List.of(file(ENTRY)));
    }

    static SourceManifest golden() {
        return new SourceManifest(1, source(ENTRY, StandardCharsets.UTF_8,
                Map.of("z", "line\r\n\t\b\f\u0001\u001f", "A", "quote\" backslash\\ slash/ café 雪 😀",
                        "é", "", "a", "  keep  ")),
                List.of(file(ENTRY), file("src/Mixed Case.zil", Long.MAX_VALUE, ABC_DIGEST),
                        file("A/雪.zil", 3, ABC_DIGEST)));
    }

    static byte[] goldenBytes() throws IOException {
        try (var stream = ManifestFixtures.class.getResourceAsStream("/zil/manifest/synthetic-v1.json")) {
            if (stream == null) throw new IOException("Missing golden fixture");
            return stream.readAllBytes();
        }
    }

    static List<SourceFileEntry> fiveFiles() {
        return List.of(file(ENTRY), file("Z.zil"), file("a.zil"), file("A/room.zil"),
                file("src/é.zil"));
    }
}
