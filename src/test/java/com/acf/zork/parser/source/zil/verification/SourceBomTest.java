package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static java.nio.charset.StandardCharsets.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceBomTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    static Stream<Arguments> unexpected() {
        return SourceDecodingTest.encodings().stream().flatMap(charset ->
                Stream.of("efbbbf", "feff", "fffe", "0000feff", "fffe0000")
                        .filter(signature -> charset != UTF_16 || !(signature.equals("feff") || signature.equals("fffe")))
                        .map(signature -> Arguments.of(charset, signature)));
    }

    @ParameterizedTest
    @MethodSource("unexpected")
    void rejectsUnexpectedInitialSignaturesEvenWithMatchingDigest(Charset charset, String signature) throws Exception {
        byte[] data = hex(signature);
        write(temp, ENTRY, data);
        var m = manifest(charset, ENTRY, entry(ENTRY, data));
        failure(verifier.verify(temp, m), SOURCE_UNEXPECTED_BOM, ENTRY);
    }

    @ParameterizedTest
    @MethodSource("unexpected")
    void digestFailureHasPriorityOverUnexpectedBom(Charset charset, String signature) throws Exception {
        byte[] data = hex(signature);
        write(temp, ENTRY, data);
        failure(verifier.verify(temp, manifest(charset, ENTRY, claim(ENTRY, data.length, "0".repeat(64)))),
                SOURCE_DIGEST_MISMATCH, ENTRY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"feff", "fffe"})
    void genericUtf16AcceptsItsOwnEncodingSignatureOnly(String signature) throws Exception {
        byte[] data = hex(signature);
        write(temp, ENTRY, data);
        assertEquals("", success(verifier.verify(temp, manifest(UTF_16, ENTRY, entry(ENTRY, data)))).entryPoint().text());
    }

    static Stream<Arguments> interior() {
        return Stream.of(
                Arguments.of(UTF_8, "61efbbbf62", "a\ufeffb"),
                Arguments.of(UTF_16BE, "0061feff0062", "a\ufeffb"),
                Arguments.of(UTF_16LE, "6100fffe6200", "a\ufeffb"),
                Arguments.of(UTF_16, "feff0061feff0062", "a\ufeffb"),
                Arguments.of(ISO_8859_1, "61efbbbf62", "aï»¿b"));
    }

    @ParameterizedTest
    @MethodSource("interior")
    void interiorMarkerLikeContentIsNotStripped(Charset charset, String raw, String expected) throws Exception {
        byte[] data = hex(raw);
        write(temp, ENTRY, data);
        assertEquals(expected, success(verifier.verify(temp, manifest(charset, ENTRY, entry(ENTRY, data)))).entryPoint().text());
    }

    @ParameterizedTest
    @ValueSource(strings = {"feff00", "fffe00", "feffd800", "fffe00d8"})
    void allowedUtf16SignatureDoesNotMaskMalformedTail(String raw) throws Exception {
        byte[] data = hex(raw);
        write(temp, ENTRY, data);
        failure(verifier.verify(temp, manifest(UTF_16, ENTRY, entry(ENTRY, data))), SOURCE_DECODING_FAILURE, ENTRY);
    }
}
