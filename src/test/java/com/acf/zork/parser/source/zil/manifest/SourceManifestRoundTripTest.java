package com.acf.zork.parser.source.zil.manifest;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.manifest.ManifestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceManifestRoundTripTest {
    private final SourceManifestCodec codec = new SourceManifestCodec();

    static Stream<List<SourceFileEntry>> inventoryPermutations() {
        var result = new ArrayList<List<SourceFileEntry>>();
        permute(new ArrayList<>(), new ArrayList<>(fiveFiles()), result);
        return result.stream();
    }

    private static void permute(List<SourceFileEntry> prefix, List<SourceFileEntry> remaining,
                                List<List<SourceFileEntry>> result) {
        if (remaining.isEmpty()) {
            result.add(List.copyOf(prefix));
            return;
        }
        for (int i = 0; i < remaining.size(); i++) {
            var next = new ArrayList<>(remaining);
            var old = next.remove(i);
            prefix.add(old);
            permute(prefix, next, result);
            prefix.removeLast();
        }
    }

    @ParameterizedTest
    @MethodSource("inventoryPermutations")
    void allFiveFilePermutationsProduceSameManifestAndBytes(List<SourceFileEntry> entries) {
        var expected = manifest(fiveFiles());
        var actual = manifest(entries);
        assertEquals(expected, actual);
        assertEquals(expected.hashCode(), actual.hashCode());
        byte[] canonical = codec.write(expected);
        assertArrayEquals(canonical, codec.write(actual));
        assertEquals(actual, codec.read(canonical));
        assertArrayEquals(canonical, codec.write(codec.read(canonical)));
    }

    static Stream<Charset> encodings() {
        return Stream.of(StandardCharsets.UTF_8, StandardCharsets.US_ASCII, StandardCharsets.ISO_8859_1,
                StandardCharsets.UTF_16, StandardCharsets.UTF_16BE, StandardCharsets.UTF_16LE);
    }

    @ParameterizedTest
    @MethodSource("encodings")
    void preservesAllCanonicalSourceEncodingsIndependentlyOfManifestUtf8(Charset encoding) {
        var value = new SourceManifest(1, source(ENTRY, encoding, Map.of("A", "雪😀")), List.of(file(ENTRY)));
        assertRoundTrip(value);
        assertSame(encoding, codec.read(codec.write(value)).source().encoding());
    }

    static Stream<SourceManifest> changedSourceFields() {
        var base = source();
        return Stream.of(
                new ZilParseRequest(new SourceRevision("https://example.test/Other", base.sourceRevision().revision()),
                        1, base.serial(), base.entryPath(), base.encoding(), base.buildOptions()),
                new ZilParseRequest(new SourceRevision(REPOSITORY, new GitRevision("a".repeat(40))),
                        1, base.serial(), base.entryPath(), base.encoding(), base.buildOptions()),
                new ZilParseRequest(new SourceRevision(REPOSITORY, new GitRevision("b".repeat(64))),
                        1, base.serial(), base.entryPath(), base.encoding(), base.buildOptions()),
                new ZilParseRequest(base.sourceRevision(), Integer.MAX_VALUE, base.serial(), base.entryPath(),
                        base.encoding(), base.buildOptions()),
                new ZilParseRequest(base.sourceRevision(), 1, "000124", base.entryPath(),
                        base.encoding(), base.buildOptions()),
                new ZilParseRequest(base.sourceRevision(), 1, base.serial(), base.entryPath(),
                        StandardCharsets.US_ASCII, base.buildOptions()),
                new ZilParseRequest(base.sourceRevision(), 1, base.serial(), base.entryPath(),
                        base.encoding(), new ZilBuildOptions(Map.of("A", ""))))
                .map(request -> new SourceManifest(1, request, List.of(file(ENTRY))));
    }

    static Stream<SourceManifest> identityChanges() {
        return Stream.concat(changedSourceFields(), Stream.of(
                new SourceManifest(1, source("src/Root.zil", StandardCharsets.UTF_8, Map.of()),
                        List.of(file("src/Root.zil"))),
                manifest(List.of(file(ENTRY, 1, EMPTY_DIGEST))),
                manifest(List.of(file(ENTRY, 0, ABC_DIGEST))),
                manifest(List.of(file(ENTRY), file("extra.zil")))));
    }

    @ParameterizedTest
    @MethodSource("identityChanges")
    void eachIdentityBearingMutationChangesCanonicalBytes(SourceManifest changed) {
        assertNotEquals(minimal(), changed);
        assertFalse(Arrays.equals(codec.write(minimal()), codec.write(changed)));
        assertRoundTrip(changed);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\n", "\r\n", " \t\r\n  "})
    void acceptsLegalInsignificantJsonWhitespace(String whitespace) {
        var input = whitespace + MINIMAL_JSON.replace(":", whitespace + ":" + whitespace)
                .replace(",", "," + whitespace) + whitespace;
        // Don't mutate the colon inside the repository URL.
        input = input.replace("https" + whitespace + ":" + whitespace + "//", "https://");
        assertArrayEquals(codec.write(minimal()), codec.write(codec.read(utf8(input))));
    }

    static Stream<List<String>> rootPropertyOrders() {
        return Stream.of(List.of("schemaVersion","source","files"), List.of("schemaVersion","files","source"),
                List.of("files","source","schemaVersion"), List.of("files","schemaVersion","source"),
                List.of("source","files","schemaVersion"), List.of("source","schemaVersion","files"));
    }

    @ParameterizedTest
    @MethodSource("rootPropertyOrders")
    void canonicalizesEveryRootOrderAndReversedNestedOrders(List<String> order) throws Exception {
        var mapper = JsonMapper.builder().build();
        var original = mapper.readTree(goldenBytes());
        var reversedSource = mapper.createObjectNode();
        var source = original.get("source");
        for (String key : List.copyOf(source.propertyNames()).reversed()) {
            if (key.equals("buildOptions")) {
                ObjectNode reversed = mapper.createObjectNode();
                var options = source.get(key);
                for (String option : List.copyOf(options.propertyNames()).reversed()) reversed.set(option, options.get(option));
                reversedSource.set(key, reversed);
            } else reversedSource.set(key, source.get(key));
        }
        var reversedFiles = mapper.createArrayNode();
        for (int i = original.get("files").size()-1; i >= 0; i--) {
            var file = original.get("files").get(i);
            var reversed = mapper.createObjectNode();
            for (String key : List.copyOf(file.propertyNames()).reversed()) reversed.set(key, file.get(key));
            reversedFiles.add(reversed);
        }
        var altered = mapper.createObjectNode();
        for (String key : order) {
            altered.set(key, switch (key) {
                case "source" -> reversedSource;
                case "files" -> reversedFiles;
                default -> original.get(key);
            });
        }
        assertArrayEquals(goldenBytes(), codec.write(codec.read(mapper.writeValueAsBytes(altered))));
    }

    @Test
    void equivalentEscapingHasIdenticalCanonicalOutput() {
        var a = MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":{\"A\":\"雪😀/\"}");
        var b = MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":{\"\\u0041\":\"\\u96EA\\uD83D\\uDE00\\/\"}");
        assertArrayEquals(codec.write(codec.read(utf8(a))), codec.write(codec.read(utf8(b))));
    }

    @Test
    void roundTripsGoldenAndMinimal() {
        assertRoundTrip(minimal());
        assertRoundTrip(golden());
    }

    @Test
    void roundTripsTenThousandUniqueFiles() {
        var files = new ArrayList<SourceFileEntry>();
        for (int i = 1; i < SourceManifest.MAX_FILES; i++) files.add(file("file-" + i));
        files.add(file(ENTRY));
        assertRoundTrip(manifest(files));
    }

    private void assertRoundTrip(SourceManifest manifest) {
        byte[] canonical = codec.write(manifest);
        var decoded = codec.read(canonical);
        assertEquals(manifest, decoded);
        assertEquals(manifest.hashCode(), decoded.hashCode());
        assertArrayEquals(canonical, codec.write(decoded));
    }
}
