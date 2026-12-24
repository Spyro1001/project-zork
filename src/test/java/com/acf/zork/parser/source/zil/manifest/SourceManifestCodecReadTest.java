package com.acf.zork.parser.source.zil.manifest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.manifest.ManifestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceManifestCodecReadTest {
    private final SourceManifestCodec codec = new SourceManifestCodec();
    private static final JsonMapper FIXTURE_JSON = JsonMapper.builder().build();

    record Field(String parent, String name, String kind, String location) { }

    static Stream<Field> fields() {
        return Stream.of(
                new Field("", "schemaVersion", "integer", "schemaVersion"),
                new Field("", "source", "object", "source"),
                new Field("", "files", "array", "files"),
                new Field("/source", "repository", "string", "source.repository"),
                new Field("/source", "revision", "string", "source.revision"),
                new Field("/source", "release", "integer", "source.release"),
                new Field("/source", "serial", "string", "source.serial"),
                new Field("/source", "entryPoint", "string", "source.entryPoint"),
                new Field("/source", "encoding", "string", "source.encoding"),
                new Field("/source", "buildOptions", "object", "source.buildOptions"),
                new Field("/files/0", "path", "string", "files[0].path"),
                new Field("/files/0", "byteLength", "integer", "files[0].byteLength"),
                new Field("/files/0", "sha256", "string", "files[0].sha256"));
    }

    @Test
    void readsIndependentlyAuthoredMinimalDocument() {
        assertEquals(minimal(), codec.read(utf8(MINIMAL_JSON)));
    }

    @Test
    void readsIndependentlyAuthoredGoldenDocument() throws Exception {
        assertEquals(golden(), codec.read(goldenBytes()));
    }

    @ParameterizedTest
    @MethodSource("fields")
    void rejectsEachMissingRequiredProperty(Field field) {
        ObjectNode root = (ObjectNode) FIXTURE_JSON.readTree(MINIMAL_JSON);
        ((ObjectNode) root.at(field.parent())).remove(field.name());
        var exception = assertThrows(SourceManifestException.class, () -> codec.read(FIXTURE_JSON.writeValueAsBytes(root)));
        assertTrue(exception.getMessage().contains(field.location()), exception.getMessage());
    }

    @ParameterizedTest
    @MethodSource("fields")
    void rejectsEachExplicitNullProperty(Field field) {
        ObjectNode root = (ObjectNode) FIXTURE_JSON.readTree(MINIMAL_JSON);
        ((ObjectNode) root.at(field.parent())).putNull(field.name());
        var exception = assertThrows(SourceManifestException.class, () -> codec.read(FIXTURE_JSON.writeValueAsBytes(root)));
        assertTrue(exception.getMessage().contains(field.location()), exception.getMessage());
    }

    static Stream<Arguments> wrongTypes() {
        var examples = Map.of("string", "\"1\"", "integer", "1", "boolean", "true",
                "array", "[]", "object", "{}", "fraction", "1.0");
        return fields().flatMap(field -> examples.entrySet().stream()
                .filter(e -> !e.getKey().equals(field.kind()))
                .map(e -> Arguments.of(field, e.getValue())));
    }

    @ParameterizedTest
    @MethodSource("wrongTypes")
    void rejectsTypeCoercionAtEveryProperty(Field field, String replacement) {
        ObjectNode root = (ObjectNode) FIXTURE_JSON.readTree(MINIMAL_JSON);
        ((ObjectNode) root.at(field.parent())).set(field.name(), FIXTURE_JSON.readTree(replacement));
        var exception = assertThrows(SourceManifestException.class, () -> codec.read(FIXTURE_JSON.writeValueAsBytes(root)));
        assertTrue(exception.getMessage().contains(field.location()), exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/source", "/files/0"})
    void rejectsUnknownFixedObjectFields(String parent) {
        ObjectNode root = (ObjectNode) FIXTURE_JSON.readTree(MINIMAL_JSON);
        ((ObjectNode) root.at(parent)).put("unexpected", 1);
        assertTrue(assertThrows(SourceManifestException.class,
                () -> codec.read(FIXTURE_JSON.writeValueAsBytes(root))).getMessage().contains("unexpected"));
    }

    static Stream<Arguments> invalidOptionValues() {
        return Stream.of("null", "1", "true", "[]", "{}", "1.5")
                .map(value -> Arguments.of(value));
    }

    @ParameterizedTest
    @MethodSource("invalidOptionValues")
    void rejectsNonStringDefinitionValues(String value) {
        String json = MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":{\"FLAG\":" + value + "}");
        assertTrue(assertThrows(SourceManifestException.class, () -> codec.read(utf8(json)))
                .getMessage().contains("source.buildOptions"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\\t", "\\u2003"})
    void rejectsBlankDefinitionKeys(String escapedKey) {
        String json = MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":{\"" + escapedKey + "\":\"x\"}");
        assertTrue(assertThrows(SourceManifestException.class, () -> codec.read(utf8(json)))
                .getMessage().contains("source.buildOptions"));
    }

    static Stream<Arguments> duplicateProperties() {
        return Stream.of(
                Arguments.of("\"schemaVersion\":1", "\"schemaVersion\":1,\"schemaVersion\":1"),
                Arguments.of("\"schemaVersion\":1", "\"schemaVersion\":1,\"schemaVersion\":2"),
                Arguments.of("\"serial\":\"000123\"", "\"serial\":\"000123\",\"serial\":\"000999\""),
                Arguments.of("\"release\":1", "\"release\":1,\"relea\\u0073e\":1"),
                Arguments.of("\"byteLength\":0", "\"byteLength\":0,\"byteLength\":1"),
                Arguments.of("\"path\":\"src/root.zil\"", "\"path\":\"src/root.zil\",\"path\":\"other\""),
                Arguments.of("\"buildOptions\":{}", "\"buildOptions\":{\"A\":\"x\",\"A\":\"x\"}"),
                Arguments.of("\"buildOptions\":{}", "\"buildOptions\":{\"A\":\"x\",\"\\u0041\":\"y\"}"),
                Arguments.of("\"buildOptions\":{}", "\"buildOptions\":{},\"buildOptions\":{}"));
    }

    @ParameterizedTest
    @MethodSource("duplicateProperties")
    void rejectsDuplicateJsonKeysIncludingEscapedAliases(String original, String replacement) {
        var exception = assertThrows(SourceManifestException.class,
                () -> codec.read(utf8(MINIMAL_JSON.replace(original, replacement))));
        assertNotNull(exception.getCause());
        assertTrue(exception.getMessage().toLowerCase(java.util.Locale.ROOT).contains("duplicate"),
                exception.getMessage());
    }

    static Stream<Arguments> invalidIntegers() {
        return Stream.of(
                Arguments.of("\"schemaVersion\":1", "schemaVersion", "0"),
                Arguments.of("\"schemaVersion\":1", "schemaVersion", "-1"),
                Arguments.of("\"schemaVersion\":1", "schemaVersion", "2"),
                Arguments.of("\"schemaVersion\":1", "schemaVersion", "2147483648"),
                Arguments.of("\"release\":1", "release", "0"),
                Arguments.of("\"release\":1", "release", "-1"),
                Arguments.of("\"release\":1", "release", "2147483648"),
                Arguments.of("\"release\":1", "release", "-2147483649"),
                Arguments.of("\"release\":1", "release", "1e0"),
                Arguments.of("\"byteLength\":0", "byteLength", "-1"),
                Arguments.of("\"byteLength\":0", "byteLength", "-9223372036854775808"),
                Arguments.of("\"byteLength\":0", "byteLength", "-9223372036854775809"),
                Arguments.of("\"byteLength\":0", "byteLength", "9223372036854775808"),
                Arguments.of("\"byteLength\":0", "byteLength", "0e0"),
                Arguments.of("\"byteLength\":0", "byteLength", "0.0"),
                Arguments.of("\"byteLength\":0", "byteLength", "\"0\""),
                Arguments.of("\"byteLength\":0", "byteLength", "false"),
                Arguments.of("\"byteLength\":0", "byteLength", "999999999999999999999"));
    }

    @ParameterizedTest
    @MethodSource("invalidIntegers")
    void rejectsNumericallyInvalidValues(String original, String key, String replacement) {
        assertThrows(SourceManifestException.class,
                () -> codec.read(utf8(MINIMAL_JSON.replace(original, "\"" + key + "\":" + replacement))));
    }

    static Stream<Arguments> invalidIdentityFields() {
        return Stream.of(
                Arguments.of(REPOSITORY, "http://example.test/repo", "source.repository"),
                Arguments.of(REPOSITORY, "https://EXAMPLE.test/repo", "source.repository"),
                Arguments.of(REPOSITORY, "https://example.test/repo.git", "source.repository"),
                Arguments.of(REPOSITORY, "https://example.test/../repo", "source.repository"),
                Arguments.of(REVISION, "HEAD", "source.revision"),
                Arguments.of(REVISION, "0".repeat(40), "source.revision"),
                Arguments.of(REVISION, REVISION.toUpperCase(java.util.Locale.ROOT), "source.revision"),
                Arguments.of("000123", "123", "source.serial"),
                Arguments.of("000123", "１２３４５６", "source.serial"),
                Arguments.of("UTF-8", "utf-8", "source.encoding"),
                Arguments.of("UTF-8", "UTF8", "source.encoding"),
                Arguments.of("UTF-8", "windows-1252", "source.encoding"),
                Arguments.of(EMPTY_DIGEST, "f".repeat(63), "files[0].sha256"),
                Arguments.of(EMPTY_DIGEST, "F".repeat(64), "files[0].sha256"),
                Arguments.of(EMPTY_DIGEST, "g".repeat(64), "files[0].sha256"));
    }

    @ParameterizedTest
    @MethodSource("invalidIdentityFields")
    void wrapsMalformedDomainIdentityWithPropertyContext(String original, String replacement, String location) {
        var exception = assertThrows(SourceManifestException.class,
                () -> codec.read(utf8(MINIMAL_JSON.replace(original, replacement))));
        assertTrue(exception.getMessage().contains(location), exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/root.zil", "../root.zil", "src/../root.zil", "./root.zil", "C:/root.zil",
            "C:\\\\root.zil", "src//root.zil", "src/", "", "src/\\u0000root.zil"})
    void rejectsInvalidPathsInBothFields(String value) {
        var invalidEntry = MINIMAL_JSON.replace("\"entryPoint\":\"" + ENTRY + "\"", "\"entryPoint\":\"" + value + "\"");
        var invalidFile = MINIMAL_JSON.replace("\"path\":\"" + ENTRY + "\"", "\"path\":\"" + value + "\"");
        assertTrue(assertThrows(SourceManifestException.class, () -> codec.read(utf8(invalidEntry)))
                .getMessage().contains("source.entryPoint"));
        assertTrue(assertThrows(SourceManifestException.class, () -> codec.read(utf8(invalidFile)))
                .getMessage().contains("files[0].path"));
    }

    @Test
    void acceptsJsonNegativeZeroAsZeroAndCanonicalizesIt() {
        String json = MINIMAL_JSON.replace("\"byteLength\":0", "\"byteLength\":-0");
        assertEquals(minimal(), codec.read(utf8(json)));
        assertArrayEquals(codec.write(minimal()), codec.write(codec.read(utf8(json))));
    }

    @Test
    void preservesCaseAndAllZeroDigest() {
        var json = MINIMAL_JSON.replace(EMPTY_DIGEST, "0".repeat(64)).replace(ENTRY, "SRC/ROOT.zil");
        var result = codec.read(utf8(json));
        assertEquals("SRC/ROOT.zil", result.source().entryPath().value());
        assertEquals("0".repeat(64), result.files().getFirst().sha256().value());
    }

    @Test
    void permitsArbitraryDefinitionKeysWithCaseAndExactValues() {
        var json = MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":{\"unknown\":\"  yes  \","
                + "\"A\":\"\",\"a\":\"false\"}");
        assertEquals(Map.of("unknown", "  yes  ", "A", "", "a", "false"),
                codec.read(utf8(json)).source().buildOptions().definitions());
    }

    @Test
    void invalidDomainConstructionPreservesCause() {
        var exception = assertThrows(SourceManifestException.class,
                () -> codec.read(utf8(MINIMAL_JSON.replace(REVISION, "HEAD"))));
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    @Test
    void duplicateAndMissingFilePathsFailAggregateValidation() {
        String item = MINIMAL_JSON.substring(MINIMAL_JSON.indexOf("[") + 1, MINIMAL_JSON.lastIndexOf("]"));
        for (String duplicate : List.of(item, item.replace("\"byteLength\":0", "\"byteLength\":1"))) {
            var e = assertThrows(SourceManifestException.class,
                    () -> codec.read(utf8(MINIMAL_JSON.replace("]}", "," + duplicate + "]}"))));
            assertTrue(e.getMessage().contains("Duplicate source file path"));
        }
        for (String inventory : List.of("[]", "[null]", "[" + item.replace(ENTRY, "src/Root.zil") + "]")) {
            assertThrows(SourceManifestException.class,
                    () -> codec.read(utf8(MINIMAL_JSON.replace("[" + item + "]", inventory))));
        }
    }

    static Stream<String> malformedJson() {
        return Stream.of("", " ", "null", "true", "1", "[]", "{}", MINIMAL_JSON.substring(0, MINIMAL_JSON.length()-1),
                MINIMAL_JSON + " {}", MINIMAL_JSON + " null", MINIMAL_JSON + " 1", MINIMAL_JSON + " junk",
                "/* comment */" + MINIMAL_JSON, "// comment\n" + MINIMAL_JSON, "#" + MINIMAL_JSON,
                MINIMAL_JSON.replace("\"schemaVersion\"", "'schemaVersion'"),
                MINIMAL_JSON.replace("\"schemaVersion\"", "schemaVersion"),
                MINIMAL_JSON.replace("\"schemaVersion\":1", "\"schemaVersion\":+1"),
                MINIMAL_JSON.replace("\"schemaVersion\":1", "\"schemaVersion\":01"),
                MINIMAL_JSON.replace("\"byteLength\":0", "\"byteLength\":NaN"),
                MINIMAL_JSON.replace("\"byteLength\":0", "\"byteLength\":Infinity"),
                MINIMAL_JSON.replace("\"byteLength\":0", "\"byteLength\":.0"),
                MINIMAL_JSON.replace("\"byteLength\":0", "\"byteLength\":0."),
                MINIMAL_JSON.replace("]}", ",]}"),
                MINIMAL_JSON.replace("]}", ",,]}"),
                MINIMAL_JSON.substring(0, MINIMAL_JSON.length()-1) + ",}",
                MINIMAL_JSON.replace("UTF-8", "UTF\\q-8"),
                MINIMAL_JSON.replace("UTF-8", "UTF\n-8"),
                MINIMAL_JSON.replace("UTF-8", "UTF\u0001-8"),
                MINIMAL_JSON.replace("UTF-8", "UTF\u001e-8"));
    }

    @ParameterizedTest
    @MethodSource("malformedJson")
    void rejectsMalformedOrNonstandardJson(String input) {
        assertThrows(SourceManifestException.class, () -> codec.read(utf8(input)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UTF-16", "UTF-16BE", "UTF-16LE", "UTF-32BE", "UTF-32LE"})
    void rejectsAlternativeDocumentEncodings(String encoding) {
        assertThrows(SourceManifestException.class, () -> codec.read(MINIMAL_JSON.getBytes(Charset.forName(encoding))));
    }

    static Stream<byte[]> invalidUtf8() {
        return Stream.of(new byte[]{(byte) 0x80}, new byte[]{(byte) 0xc0, (byte) 0xaf},
                new byte[]{(byte) 0xe2, (byte) 0x82}, new byte[]{(byte) 0xed, (byte) 0xa0, (byte) 0x80},
                new byte[]{(byte) 0xf4, (byte) 0x90, (byte) 0x80, (byte) 0x80});
    }

    @ParameterizedTest
    @MethodSource("invalidUtf8")
    void rejectsMalformedUtf8WithoutReplacement(byte[] invalid) {
        byte[] valid = utf8(MINIMAL_JSON);
        byte[] input = Arrays.copyOf(valid, valid.length + invalid.length);
        System.arraycopy(invalid, 0, input, valid.length, invalid.length);
        var exception = assertThrows(SourceManifestException.class, () -> codec.read(input));
        assertTrue(exception.getMessage().contains("UTF-8"));
        assertNotNull(exception.getCause());
    }

    @Test
    void rejectsBomEvenWhenRemainingBytesAreValid() {
        assertTrue(assertThrows(SourceManifestException.class, () -> codec.read(utf8("\uFEFF" + MINIMAL_JSON)))
                .getMessage().contains("BOM"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\\uD800", "\\uDC00", "\\uD800A", "A\\uDC00"})
    void rejectsUnpairedEscapedSurrogatesInKeysAndValues(String invalid) {
        for (String buildOptions : List.of("{\"A\":\"" + invalid + "\"}", "{\"" + invalid + "\":\"A\"}")) {
            assertThrows(SourceManifestException.class,
                    () -> codec.read(utf8(MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":" + buildOptions))));
        }
    }

    @Test
    void acceptsEscapedSupplementaryUnicodePair() {
        var json = MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":{\"x\":\"\\uD83D\\uDE00\"}");
        assertEquals(withOptions(Map.of("x", "😀")), codec.read(utf8(json)));
    }

    @ParameterizedTest
    @ValueSource(ints = {65535, 65536})
    void acceptsStringAndNameAtOrJustBelowLimit(int size) {
        String value = "x".repeat(size);
        String json = MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":{\"" + value + "\":\"" + value + "\"}");
        assertEquals(withOptions(Map.of(value, value)), codec.read(utf8(json)));
    }

    @Test
    void rejectsStringAndNameOverLimit() {
        String oversized = "x".repeat(SourceManifestCodec.MAX_STRING_CHARS + 1);
        for (String options : List.of("{\"A\":\"" + oversized + "\"}", "{\"" + oversized + "\":\"A\"}")) {
            assertThrows(SourceManifestException.class,
                    () -> codec.read(utf8(MINIMAL_JSON.replace("\"buildOptions\":{}", "\"buildOptions\":" + options))));
        }
    }

    @Test
    void rejectsExcessiveNesting() {
        String deep = "[".repeat(SourceManifestCodec.MAX_NESTING_DEPTH + 1)
                + "0" + "]".repeat(SourceManifestCodec.MAX_NESTING_DEPTH + 1);
        assertNotNull(assertThrows(SourceManifestException.class, () -> codec.read(utf8(deep))).getCause());
    }

    @Test
    void enforcesExactInputByteCeilingIncludingInsignificantWhitespace() {
        byte[] original = utf8(MINIMAL_JSON);
        byte[] atLimit = Arrays.copyOf(original, SourceManifestCodec.MAX_DOCUMENT_BYTES);
        Arrays.fill(atLimit, original.length, atLimit.length, (byte) ' ');
        assertEquals(minimal(), codec.read(atLimit));
        byte[] over = Arrays.copyOf(atLimit, atLimit.length + 1);
        over[over.length - 1] = ' ';
        assertTrue(assertThrows(SourceManifestException.class, () -> codec.read(over)).getMessage().contains("bytes"));
    }

    @Test
    void rejectsOverLimitInventoryBeforeDuplicateValidation() {
        String item = MINIMAL_JSON.substring(MINIMAL_JSON.indexOf("[") + 1, MINIMAL_JSON.lastIndexOf("]"));
        String files = "[" + (item + ",").repeat(SourceManifest.MAX_FILES) + item + "]";
        var exception = assertThrows(SourceManifestException.class,
                () -> codec.read(utf8(MINIMAL_JSON.replace("[" + item + "]", files))));
        assertTrue(exception.getMessage().contains("10000"));
    }

    @Test
    void rejectsNullArrayAtApiBoundary() {
        assertThrows(NullPointerException.class, () -> codec.read(null));
    }
}
