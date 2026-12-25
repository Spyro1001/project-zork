package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static java.nio.charset.StandardCharsets.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceDecodingTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    static List<Charset> encodings() {
        return List.of(US_ASCII, ISO_8859_1, UTF_8, UTF_16, UTF_16BE, UTF_16LE);
    }

    static Stream<Arguments> valid() {
        return encodings().stream().flatMap(charset -> Stream.of("", "abc", "x\r\ny", "\t trailing  ",
                "\000inside\000", "line\r", "line\n", "bare", "\u007f")
                .map(text -> Arguments.of(charset, text, text.getBytes(charset))));
    }

    @ParameterizedTest
    @MethodSource("valid")
    void strictDecodingAcrossAllSupportedEncodings(Charset charset, String expected, byte[] data) throws Exception {
        write(temp, ENTRY, data);
        assertEquals(expected, success(verifier.verify(temp, manifest(charset, ENTRY, entry(ENTRY, data)))).entryPoint().text());
    }

    static Stream<Arguments> multibyte() {
        return Stream.of(
                Arguments.of(ISO_8859_1, "café ÿ", "636166e920ff"),
                Arguments.of(ISO_8859_1, "\u0080\u009f", "809f"),
                Arguments.of(UTF_8, "café", "636166c3a9"),
                Arguments.of(UTF_8, "雪😀", "e99baaf09f9880"),
                Arguments.of(UTF_8, "\u0080", "c280"),
                Arguments.of(UTF_8, "\u07ff", "dfbf"),
                Arguments.of(UTF_8, "\u0800", "e0a080"),
                Arguments.of(UTF_8, new String(Character.toChars(0x10ffff)), "f48fbfbf"),
                Arguments.of(UTF_8, "\ufffd", "efbfbd"),
                Arguments.of(UTF_16, "雪😀", "96ead83dde00"),
                Arguments.of(UTF_16BE, "雪😀", "96ead83dde00"),
                Arguments.of(UTF_16LE, "雪😀", "ea963dd800de"),
                Arguments.of(UTF_16, "雪😀", "feff96ead83dde00"),
                Arguments.of(UTF_16, "雪😀", "fffeea963dd800de"));
    }

    @ParameterizedTest
    @MethodSource("multibyte")
    void independentlySpecifiedBytesDecodeExactly(Charset charset, String expected, String raw) throws Exception {
        byte[] data = hex(raw);
        write(temp, ENTRY, data);
        assertEquals(expected, success(verifier.verify(temp, manifest(charset, ENTRY, entry(ENTRY, data)))).entryPoint().text());
    }

    static Stream<Arguments> malformed() {
        Stream<Arguments> ascii = Stream.of("80", "ff", "c3a9", "618062", "7fff", "f09f9880")
                .map(raw -> Arguments.of(US_ASCII, raw));
        Stream<Arguments> utf8 = Stream.of("80", "bf", "c0af", "c1bf", "c2", "c261", "df", "e0",
                "e080af", "e282", "e28261", "eda080", "edbfbf", "f0", "f09f", "f09f98",
                "f0808080", "f4908080", "f5808080", "f8", "ff", "6162c3", "e0a061", "e18061")
                .map(raw -> Arguments.of(UTF_8, raw));
        Stream<Arguments> bigEndian = Stream.of(UTF_16, UTF_16BE).flatMap(charset ->
                Stream.of("00", "004100", "d800", "dc00", "d8000041", "0041dc00", "d800d801", "dfff")
                        .map(raw -> Arguments.of(charset, raw)));
        Stream<Arguments> littleEndian = Stream.of("00", "410000", "00d8", "00dc", "00d84100", "410000dc",
                "00d801d8", "ffdf").map(raw -> Arguments.of(UTF_16LE, raw));
        return Stream.of(ascii, utf8, bigEndian, littleEndian).flatMap(s -> s);
    }

    @ParameterizedTest
    @MethodSource("malformed")
    void malformedBytesWithMatchingDigestReachDecoder(Charset charset, String raw) throws Exception {
        byte[] data = hex(raw);
        write(temp, ENTRY, data);
        var result = verifier.verify(temp, manifest(charset, ENTRY, entry(ENTRY, data)));
        failure(result, SOURCE_DECODING_FAILURE, ENTRY);
    }

    @ParameterizedTest
    @MethodSource("malformed")
    void integrityFailurePrecedesMalformedEncoding(Charset charset, String raw) throws Exception {
        byte[] data = hex(raw);
        write(temp, ENTRY, data);
        failure(verifier.verify(temp, manifest(charset, ENTRY, claim(ENTRY, data.length, "0".repeat(64)))),
                SOURCE_DIGEST_MISMATCH, ENTRY);
    }
}
