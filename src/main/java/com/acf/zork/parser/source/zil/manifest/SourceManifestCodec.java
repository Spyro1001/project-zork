package com.acf.zork.parser.source.zil.manifest;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.StreamReadConstraints;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.core.json.JsonReadFeature;
import tools.jackson.core.json.JsonWriteFeature;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.core.util.Separators;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Strict version-1 JSON reader and byte-canonical writer. No filesystem, network,
 * Spring context, global mapper configuration or invocation-shared mutable state.
 */
public final class SourceManifestCodec {
    public static final int MAX_DOCUMENT_BYTES = 16 * 1024 * 1024;
    public static final int MAX_NESTING_DEPTH = 16;
    public static final int MAX_STRING_CHARS = 65_536;
    public static final int MAX_NUMBER_CHARS = 20;

    private static final JsonMapper MAPPER = createMapper();

    private static JsonMapper createMapper() {
        var factory = JsonFactory.builder()
                .streamReadConstraints(StreamReadConstraints.builder()
                        .maxNestingDepth(MAX_NESTING_DEPTH)
                        .maxStringLength(MAX_STRING_CHARS)
                        .maxNameLength(MAX_STRING_CHARS)
                        .maxNumberLength(MAX_NUMBER_CHARS)
                        .build())
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(JsonWriteFeature.ESCAPE_NON_ASCII, JsonWriteFeature.ESCAPE_FORWARD_SLASHES)
                .enable(JsonWriteFeature.WRITE_HEX_UPPER_CASE);
        // Explicitly refuse nonstandard JSON extensions.
        for (JsonReadFeature extension : JsonReadFeature.values()) {
            factory.disable(extension);
        }
        return JsonMapper.builder(factory.build())
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .build();
    }

    public SourceManifest read(byte[] json) {
        Objects.requireNonNull(json, "json");
        if (json.length > MAX_DOCUMENT_BYTES) {
            throw new SourceManifestException("Manifest exceeds " + MAX_DOCUMENT_BYTES + " bytes");
        }
        final String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(json)).toString();
        } catch (CharacterCodingException ex) {
            throw new SourceManifestException("Manifest must contain valid UTF-8", ex);
        }
        if (text.startsWith("\uFEFF")) {
            throw new SourceManifestException("Manifest must not start with a UTF-8 BOM");
        }

        try {
            JsonNode root = MAPPER.readTree(text);
            requireObject(root, "$", "schemaVersion", "source", "files");
            int version = integer(root.get("schemaVersion"), "schemaVersion");
            if (version != SourceManifest.CURRENT_SCHEMA_VERSION) {
                throw new SourceManifestException("Unsupported manifest schema version: " + version);
            }
            var source = readSource(root.get("source"));
            var files = readFiles(root.get("files"));
            var manifest = construct("files", () -> new SourceManifest(version, source, files));
            // A compact/escaped input may expand when canonicalized. Reject if the
            // canonical form would exceed the same output/read budget.
            write(manifest);
            return manifest;
        } catch (JacksonException ex) {
            throw new SourceManifestException("Invalid manifest JSON: " + ex.getMessage(), ex);
        }
    }

    public byte[] write(SourceManifest manifest) {
        Objects.requireNonNull(manifest, "manifest");
        var output = new BoundedOutput();
        var indent = new DefaultIndenter("  ", "\n");
        var separators = Separators.createDefaultInstance()
                .withObjectNameValueSpacing(Separators.Spacing.AFTER)
                .withObjectEntrySpacing(Separators.Spacing.NONE)
                .withArrayElementSpacing(Separators.Spacing.NONE)
                .withObjectEmptySeparator("")
                .withArrayEmptySeparator("");
        var pretty = new DefaultPrettyPrinter(separators)
                .withObjectIndenter(indent).withArrayIndenter(indent);
        try (JsonGenerator json = MAPPER.writer().with(pretty).createGenerator(
                new OutputStreamWriter(output, StandardCharsets.UTF_8.newEncoder()))) {
            json.writeStartObject();
            json.writeNumberProperty("schemaVersion", manifest.schemaVersion());
            writeSource(json, manifest.source());
            json.writeArrayPropertyStart("files");
            int index = 0;
            for (var file : manifest.files()) {
                json.writeStartObject();
                stringProperty(json, "path", file.path().value(), "files[" + index + "].path");
                json.writeNumberProperty("byteLength", file.byteLength());
                stringProperty(json, "sha256", file.sha256().value(), "files[" + index + "].sha256");
                json.writeEndObject();
                index++;
            }
            json.writeEndArray();
            json.writeEndObject();
            json.writeRaw('\n');
        } catch (JacksonException ex) {
            throw new SourceManifestException("Cannot serialize source manifest: " + ex.getMessage(), ex);
        }
        return output.bytes.toByteArray();
    }

    private static ZilParseRequest readSource(JsonNode node) {
        requireObject(node, "source", "repository", "revision", "release", "serial",
                "entryPoint", "encoding", "buildOptions");
        var revision = construct("source.revision",
                () -> new GitRevision(string(node.get("revision"), "source.revision")));
        var repository = construct("source.repository",
                () -> new SourceRevision(string(node.get("repository"), "source.repository"), revision));
        int release = integer(node.get("release"), "source.release");
        if (release <= 0) {
            throw new SourceManifestException("Invalid source.release: release must be positive");
        }
        String serial = string(node.get("serial"), "source.serial");
        if (!serial.matches("[0-9]{6}")) {
            throw new SourceManifestException("Invalid source.serial: expected six ASCII digits");
        }
        var entry = construct("source.entryPoint",
                () -> new SourcePath(string(node.get("entryPoint"), "source.entryPoint")));
        Charset encoding = encoding(string(node.get("encoding"), "source.encoding"));

        var options = node.get("buildOptions");
        if (!options.isObject()) {
            throw new SourceManifestException("Expected object at source.buildOptions");
        }
        Map<String, String> definitions = new HashMap<>();
        for (var property : options.properties()) {
            String key = checkedString(property.getKey(), "source.buildOptions key");
            String path = "source.buildOptions[" + key + "]";
            if (key.isBlank()) {
                throw new SourceManifestException("Invalid source.buildOptions: blank definition name");
            }
            definitions.put(key, string(property.getValue(), path));
        }
        return construct("source", () -> new ZilParseRequest(repository, release, serial, entry,
                encoding, new ZilBuildOptions(definitions)));
    }

    private static List<SourceFileEntry> readFiles(JsonNode node) {
        if (!node.isArray()) {
            throw new SourceManifestException("Expected array at files");
        }
        if (node.size() == 0 || node.size() > SourceManifest.MAX_FILES) {
            throw new SourceManifestException("File inventory must contain 1 to "
                    + SourceManifest.MAX_FILES + " entries");
        }
        List<SourceFileEntry> entries = new ArrayList<>(node.size());
        for (int i = 0; i < node.size(); i++) {
            String path = "files[" + i + "]";
            var file = node.get(i);
            requireObject(file, path, "path", "byteLength", "sha256");
            var sourcePath = construct(path + ".path",
                    () -> new SourcePath(string(file.get("path"), path + ".path")));
            long byteLength = longInteger(file.get("byteLength"), path + ".byteLength");
            if (byteLength < 0) {
                throw new SourceManifestException("Invalid " + path + ".byteLength: must be nonnegative");
            }
            var sha256 = construct(path + ".sha256",
                    () -> new Sha256Digest(string(file.get("sha256"), path + ".sha256")));
            entries.add(new SourceFileEntry(sourcePath, byteLength, sha256));
        }
        return entries;
    }

    private static void writeSource(JsonGenerator json, ZilParseRequest source) {
        json.writeObjectPropertyStart("source");
        stringProperty(json, "repository", source.sourceRevision().repository(), "source.repository");
        stringProperty(json, "revision", source.sourceRevision().revision().value(), "source.revision");
        json.writeNumberProperty("release", source.release());
        stringProperty(json, "serial", source.serial(), "source.serial");
        stringProperty(json, "entryPoint", source.entryPath().value(), "source.entryPoint");
        stringProperty(json, "encoding", source.encoding().name(), "source.encoding");
        json.writeObjectPropertyStart("buildOptions");
        for (var property : source.buildOptions().definitions().entrySet()) {
            String key = checkedString(property.getKey(), "source.buildOptions key");
            stringProperty(json, key, property.getValue(), "source.buildOptions[" + key + "]");
        }
        json.writeEndObject();
        json.writeEndObject();
    }

    private static Charset encoding(String name) {
        return switch (name) {
            case "US-ASCII" -> StandardCharsets.US_ASCII;
            case "ISO-8859-1" -> StandardCharsets.ISO_8859_1;
            case "UTF-8" -> StandardCharsets.UTF_8;
            case "UTF-16" -> StandardCharsets.UTF_16;
            case "UTF-16BE" -> StandardCharsets.UTF_16BE;
            case "UTF-16LE" -> StandardCharsets.UTF_16LE;
            default -> throw new SourceManifestException("Invalid source.encoding: expected a canonical supported name");
        };
    }

    private static void requireObject(JsonNode node, String path, String... properties) {
        if (node == null || !node.isObject()) {
            throw new SourceManifestException("Expected object at " + path);
        }
        var expected = List.of(properties);
        for (String key : properties) {
            if (!node.has(key)) {
                throw new SourceManifestException("Missing required property: " + child(path, key));
            }
            if (!node.hasNonNull(key)) {
                throw new SourceManifestException("Null required property: " + child(path, key));
            }
        }
        for (String key : node.propertyNames()) {
            if (!expected.contains(key)) {
                throw new SourceManifestException("Unknown property: " + child(path, key));
            }
        }
    }

    private static String child(String parent, String property) {
        return parent.equals("$") ? property : parent + "." + property;
    }

    private static int integer(JsonNode node, String path) {
        if (!node.isIntegralNumber() || !node.canConvertToInt()) {
            throw new SourceManifestException("Expected signed 32-bit JSON integer at " + path);
        }
        return node.intValue();
    }

    private static long longInteger(JsonNode node, String path) {
        if (!node.isIntegralNumber() || !node.canConvertToLong()) {
            throw new SourceManifestException("Expected signed 64-bit JSON integer at " + path);
        }
        return node.longValue();
    }

    private static String string(JsonNode node, String path) {
        if (!node.isString()) {
            throw new SourceManifestException("Expected string at " + path);
        }
        return checkedString(node.stringValue(), path);
    }

    private static void stringProperty(JsonGenerator json, String name, String value, String path) {
        json.writeStringProperty(name, checkedString(value, path));
    }

    // Jackson's string/name constraints can be approximate; enforce an exact,
    // symmetric UTF-16 code-unit ceiling and require well-formed Unicode strings.
    private static String checkedString(String value, String path) {
        if (value.length() > MAX_STRING_CHARS) {
            throw new SourceManifestException("String exceeds " + MAX_STRING_CHARS + " characters at " + path);
        }
        if (!StandardCharsets.UTF_8.newEncoder().canEncode(value)) {
            throw new SourceManifestException("Unpaired Unicode surrogate at " + path);
        }
        return value;
    }

    private static <T> T construct(String path, Supplier<T> constructor) {
        try {
            return constructor.get();
        } catch (SourceManifestException ex) {
            throw ex;
        } catch (IllegalArgumentException ex) {
            throw new SourceManifestException("Invalid " + path + ": " + ex.getMessage(), ex);
        }
    }

    /** Bound encoded output before accepting any bytes beyond the document ceiling. */
    private static final class BoundedOutput extends OutputStream {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        @Override public void write(int value) {
            checkCapacity(1);
            bytes.write(value);
        }

        @Override public void write(byte[] buffer, int offset, int length) {
            checkCapacity(length);
            bytes.write(buffer, offset, length);
        }

        private void checkCapacity(int length) {
            if (length > MAX_DOCUMENT_BYTES - bytes.size()) {
                throw new SourceManifestException("Canonical manifest exceeds " + MAX_DOCUMENT_BYTES + " bytes");
            }
        }
    }
}
