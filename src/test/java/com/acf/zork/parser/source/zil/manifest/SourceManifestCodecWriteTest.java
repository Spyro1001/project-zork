package com.acf.zork.parser.source.zil.manifest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static com.acf.zork.parser.source.zil.manifest.ManifestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceManifestCodecWriteTest {
    private final SourceManifestCodec codec = new SourceManifestCodec();

    @Test
    void matchesIndependentlyAuthoredGoldenBytes() throws Exception {
        assertArrayEquals(goldenBytes(), codec.write(golden()));
    }

    @Test
    void writesStableUtf8WithoutBomCarriageReturnOrTrailingWhitespace() {
        byte[] bytes = codec.write(golden());
        assertEquals('{', bytes[0]);
        String text = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(text.contains("café 雪 😀"));
        assertTrue(text.endsWith("}\n"));
        assertFalse(text.endsWith("\n\n"));
        assertFalse(text.contains("\r"));
        for (String line : text.split("\n", -1)) {
            assertEquals(line.stripTrailing(), line);
        }
    }

    @Test
    void writesEmptyDefinitionsExplicitly() {
        assertTrue(text(minimal()).contains("\"buildOptions\": {}"));
    }

    @Test
    void canonicalizesEscapesAndDoesNotEscapeSlashOrUnicodeUnnecessarily() {
        String json = text(withOptions(Map.of("A", "\"\\/\u0000\b\f\t\r\n\u001eé😀")));
        assertTrue(json.contains("\\\"\\\\/\\u0000\\b\\f\\t\\r\\n\\u001Eé😀"), json);
        assertTrue(json.contains("https://example.test/Owner/Synthetic"));
        assertEquals(withOptions(Map.of("A", "\"\\/\u0000\b\f\t\r\n\u001eé😀")), codec.read(utf8(json)));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, 3, 999, 2147483647L, 2147483648L, Long.MAX_VALUE})
    void emitsIntegerByteLengthWithoutExponentOrQuotes(long length) {
        String json = text(manifest(List.of(file(ENTRY, length, ABC_DIGEST))));
        assertTrue(json.contains("\"byteLength\": " + length + ","));
    }

    @Test
    void keepsLeadingZerosInSerialString() {
        assertTrue(text(minimal()).contains("\"serial\": \"000123\""));
    }

    @Test
    void usesExplicitFixedPropertySetsAndNoVolatileMetadata() {
        var tree = JsonMapper.builder().build().readTree(codec.write(golden()));
        assertEquals(List.of("schemaVersion", "source", "files"), List.copyOf(tree.propertyNames()));
        assertEquals(List.of("repository", "revision", "release", "serial", "entryPoint", "encoding", "buildOptions"),
                List.copyOf(tree.get("source").propertyNames()));
        assertEquals(List.of("path", "byteLength", "sha256"),
                List.copyOf(tree.get("files").get(0).propertyNames()));
        assertEquals(List.of("A", "a", "z", "é"),
                List.copyOf(tree.get("source").get("buildOptions").propertyNames()));
    }

    @Test
    void returnedBytesAreIndependentOfCodecAndOtherCalls() {
        byte[] first = codec.write(minimal());
        first[0] = 0;
        byte[] second = codec.write(minimal());
        assertNotSame(first, second);
        assertEquals('{', second[0]);
        assertEquals(minimal(), codec.read(second));
    }

    @ParameterizedTest
    @ValueSource(ints = {65535, 65536})
    void writesValidTextAtOrBelowCeiling(int count) {
        String value = "x".repeat(count);
        var manifest = withOptions(Map.of(value, value));
        assertEquals(manifest, codec.read(codec.write(manifest)));
    }

    @ParameterizedTest
    @ValueSource(ints = {32767, 32768})
    void textCeilingCountsUtf16CodeUnitsRatherThanUnicodeScalars(int count) {
        String value = "😀".repeat(count);
        var manifest = withOptions(Map.of(value, value));
        assertEquals(manifest, codec.read(codec.write(manifest)));
    }

    @Test
    void supplementaryStringsOverCodeUnitLimitAreRejectedSymmetrically() {
        String value = "😀".repeat(32769);
        assertThrows(SourceManifestException.class, () -> codec.write(withOptions(Map.of("A", value))));
        assertThrows(SourceManifestException.class, () -> codec.read(utf8(MINIMAL_JSON.replace(
                "\"buildOptions\":{}", "\"buildOptions\":{\"A\":\"" + value + "\"}"))));
    }

    @Test
    void rejectsOversizedKeysValuesAndPathsOnWrite() {
        String oversized = "x".repeat(SourceManifestCodec.MAX_STRING_CHARS + 1);
        for (SourceManifest manifest : List.of(withOptions(Map.of("A", oversized)),
                withOptions(Map.of(oversized, "A")),
                new SourceManifest(1, source(oversized, StandardCharsets.UTF_8, Map.of()), List.of(file(oversized))),
                manifest(List.of(file(ENTRY), file(oversized))))) {
            assertThrows(SourceManifestException.class, () -> codec.write(manifest));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"\uD800", "\uDC00", "a\uD800b"})
    void rejectsIllFormedUtf16WithoutLossyReplacement(String invalid) {
        for (var manifest : List.of(withOptions(Map.of("A", invalid)), withOptions(Map.of(invalid, "A")),
                manifest(List.of(file(ENTRY), file(invalid))))) {
            assertTrue(assertThrows(SourceManifestException.class, () -> codec.write(manifest))
                    .getMessage().contains("surrogate"));
        }
    }

    @Test
    void canonicalDocumentCeilingIsSymmetricAndCountsEncodedBytes() {
        var options = new TreeMap<String, String>();
        // Fill the exact byte budget with valid ASCII strings, each below its own ceiling.
        for (int i = 0; i < 256; i++) options.put("k%03d".formatted(i), "");
        int budget = SourceManifestCodec.MAX_DOCUMENT_BYTES - codec.write(withOptions(options)).length;
        String lastKey = null;
        for (String key : options.keySet()) {
            int take = Math.min(budget, SourceManifestCodec.MAX_STRING_CHARS);
            options.put(key, "x".repeat(take));
            budget -= take;
            if (take < SourceManifestCodec.MAX_STRING_CHARS) {
                lastKey = key;
                break;
            }
        }
        assertEquals(0, budget);
        assertNotNull(lastKey);
        var atLimit = withOptions(options);
        byte[] canonical = codec.write(atLimit);
        assertEquals(SourceManifestCodec.MAX_DOCUMENT_BYTES, canonical.length);
        assertEquals(atLimit, codec.read(canonical));

        String value = options.get(lastKey);
        // One Unicode scalar may be several UTF-8 bytes. Replace the final ASCII
        // character with a two-byte character, or append one byte to an empty value.
        String increased = value.isEmpty() ? "x" : value.substring(0, value.length()-1) + "é";
        options.put(lastKey, increased);
        var over = withOptions(options);
        assertTrue(assertThrows(SourceManifestException.class, () -> codec.write(over))
                .getMessage().contains("Canonical manifest exceeds"));

        // It's also invalid if a noncanonical but smaller input would expand over
        // the limit during canonicalization.
        String compact = new String(canonical, StandardCharsets.UTF_8)
                .replace("\n", "").replace(" ", "");
        compact = compact.replace("\"" + lastKey + "\":\"" + value + "\"",
                "\"" + lastKey + "\":\"" + increased + "\"");
        byte[] compactBytes = utf8(compact);
        assertTrue(compactBytes.length < SourceManifestCodec.MAX_DOCUMENT_BYTES);
        assertTrue(assertThrows(SourceManifestException.class, () -> codec.read(compactBytes))
                .getMessage().contains("Canonical manifest exceeds"));
    }

    @Test
    void rejectsNullManifestAtApiBoundary() {
        assertThrows(NullPointerException.class, () -> codec.write(null));
    }

    @Test
    void supplementarySchemaMatchesCoreVersionOneContract() throws Exception {
        var mapper = JsonMapper.builder().build();
        var schema = mapper.readTree(Files.readAllBytes(Path.of("docs/schemas/source-manifest-v1.schema.json")));
        assertEquals("https://json-schema.org/draft/2020-12/schema", schema.get("$schema").stringValue());
        assertEquals(SourceManifest.CURRENT_SCHEMA_VERSION, schema.at("/properties/schemaVersion/const").intValue());
        var data = mapper.readTree(codec.write(golden()));
        assertEquals(Set.copyOf(data.propertyNames()), stringSet(schema.get("required")));
        var source = schema.at("/properties/source");
        assertEquals(Set.copyOf(data.get("source").propertyNames()), stringSet(source.get("required")));
        var file = schema.at("/properties/files/items");
        assertEquals(Set.copyOf(data.get("files").get(0).propertyNames()), stringSet(file.get("required")));
        for (var object : List.of(schema, source, file)) {
            assertFalse(object.get("additionalProperties").booleanValue());
        }
        assertEquals(SourceManifest.MAX_FILES, schema.at("/properties/files/maxItems").intValue());
        assertEquals(1, schema.at("/properties/files/minItems").intValue());
        assertEquals(Long.MAX_VALUE, file.at("/properties/byteLength/maximum").longValue());
        assertEquals(0, file.at("/properties/byteLength/minimum").intValue());
        assertEquals(64, file.at("/properties/sha256/maxLength").intValue());
        assertEquals(SourceManifestCodec.MAX_STRING_CHARS, source.at("/properties/buildOptions/additionalProperties/maxLength").intValue());
        assertEquals(Set.of("US-ASCII", "ISO-8859-1", "UTF-8", "UTF-16", "UTF-16BE", "UTF-16LE"),
                stringSet(source.at("/properties/encoding/enum")));
    }

    private static Set<String> stringSet(tools.jackson.databind.JsonNode array) {
        var strings = new ArrayList<String>();
        for (var element : array) strings.add(element.stringValue());
        return strings.stream().collect(Collectors.toUnmodifiableSet());
    }

    private String text(SourceManifest manifest) {
        return new String(codec.write(manifest), StandardCharsets.UTF_8);
    }
}
