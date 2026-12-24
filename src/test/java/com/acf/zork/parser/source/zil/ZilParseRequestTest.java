package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ZilParseRequestTest {
    private static final SourceRevision REVISION =
            new SourceRevision("https://example.test/Owner/Source", new GitRevision("a".repeat(40)));
    private static final SourcePath ENTRY = new SourcePath("Src/Main.zil");
    private static final ZilBuildOptions OPTIONS = new ZilBuildOptions(Map.of("A", "yes"));

    private static ZilParseRequest request(int release, String serial, SourcePath entry, Charset encoding) {
        return new ZilParseRequest(REVISION, release, serial, entry, encoding, OPTIONS);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 63, 119, Integer.MAX_VALUE})
    void acceptsPositiveRelease(int release) {
        var source = request(release, "000101", ENTRY, StandardCharsets.UTF_8);
        assertEquals(release, source.release());
        assertSame(REVISION, source.sourceRevision());
        assertSame(OPTIONS, source.buildOptions());
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -119, -1, 0})
    void rejectsNonPositiveRelease(int release) {
        assertThrows(IllegalArgumentException.class,
                () -> request(release, "000101", ENTRY, StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @ValueSource(strings = {"000000", "000101", "880429", "999999", "123456"})
    void serialIsIdentifierNotCalendarDate(String serial) {
        assertEquals(serial, request(1, serial, ENTRY, StandardCharsets.UTF_8).serial());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "00001", "0000000", " 00001", "00001 ", "+12345", "-12345",
            "12.345", "12345a", "1234\n6", "１２３４５６", "١٢٣٤٥٦", "12345\u0000", "1e2345", "01/101"})
    void rejectsMalformedSerial(String serial) {
        assertThrows(IllegalArgumentException.class, () -> request(1, serial, ENTRY, StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Main.zil", "Src/Main.ZIL", "nested/deep/entry", "entry with space"})
    void preservesEntryWithoutReinterpretation(String path) {
        var entry = new SourcePath(path);
        var source = request(1, "000101", entry, StandardCharsets.UTF_8);
        assertSame(entry, source.entryPath());
        assertEquals(path, source.entryPath().value());
    }

    static Stream<Charset> standardEncodings() {
        return Stream.of(StandardCharsets.US_ASCII, StandardCharsets.ISO_8859_1,
                StandardCharsets.UTF_8, StandardCharsets.UTF_16,
                StandardCharsets.UTF_16BE, StandardCharsets.UTF_16LE);
    }

    @ParameterizedTest
    @MethodSource("standardEncodings")
    void preservesStableEncoding(Charset encoding) {
        var source = request(1, "000101", ENTRY, encoding);
        assertSame(encoding, source.encoding());
        assertEquals(encoding.name(), source.encoding().name());
    }

    @ParameterizedTest
    @ValueSource(strings = {"X-custom-encoding", "UTF-8"})
    void rejectsArbitraryProviderEvenWithStandardName(String name) {
        Charset custom = new Charset(name, new String[0]) {
            @Override public boolean contains(Charset other) { throw new AssertionError("No decoding"); }
            @Override public CharsetDecoder newDecoder() { throw new AssertionError("No decoding"); }
            @Override public CharsetEncoder newEncoder() { throw new AssertionError("No encoding"); }
        };
        assertThrows(IllegalArgumentException.class, () -> request(1, "000101", ENTRY, custom));
    }

    @Test
    void requiresRevision() {
        assertThrows(NullPointerException.class,
                () -> new ZilParseRequest(null, 1, "000101", ENTRY, StandardCharsets.UTF_8, OPTIONS));
    }

    @Test
    void requiresSerial() {
        assertThrows(NullPointerException.class, () -> request(1, null, ENTRY, StandardCharsets.UTF_8));
    }

    @Test
    void requiresEntry() {
        assertThrows(NullPointerException.class, () -> request(1, "000101", null, StandardCharsets.UTF_8));
    }

    @Test
    void requiresEncoding() {
        assertThrows(NullPointerException.class, () -> request(1, "000101", ENTRY, null));
    }

    @Test
    void requiresOptions() {
        assertThrows(NullPointerException.class,
                () -> new ZilParseRequest(REVISION, 1, "000101", ENTRY, StandardCharsets.UTF_8, null));
    }

    @Test
    void independentEqualRequestsHaveEqualHashes() {
        var a = request(1, "000101", ENTRY, StandardCharsets.UTF_8);
        var b = new ZilParseRequest(new SourceRevision(REVISION.repository(),
                new GitRevision(REVISION.revision().value())), 1, "000101", new SourcePath(ENTRY.value()),
                StandardCharsets.UTF_8, new ZilBuildOptions(Map.of("A", "yes")));
        assertEquals(a, b);
        assertEquals(b, a);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
