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

class SourceFidelityTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    static Stream<Arguments> whitespaceAndLines() {
        return SourceDecodingTest.encodings().stream().flatMap(charset ->
                Stream.of("", " ", "\t", "\n", "\r", "\r\n", "  <SAMPLE>  ", "a\rb\nc\r\nd",
                        "a\r\n\r\n", "\t a \t\n\t b \t", "\n\nabc", "abc\n\n", "abc\r\n", "abc")
                        .map(text -> Arguments.of(charset, text)));
    }

    @ParameterizedTest
    @MethodSource("whitespaceAndLines")
    void preservesEachPhysicalLineAndWhitespaceSequence(Charset charset, String text) throws Exception {
        byte[] data = text.getBytes(charset);
        write(temp, ENTRY, data);
        var source = success(verifier.verify(temp, manifest(charset, ENTRY, entry(ENTRY, data))));
        assertEquals(text, source.entryPoint().text());
        assertEquals(data.length, source.entryPoint().entry().byteLength());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\r\n", "\r", "\n", " ", "\t", "\n\n"})
    void newlineAndTrailingWhitespaceVariantsAreDifferentEvidence(String ending) throws Exception {
        byte[] original = bytes("abc");
        byte[] modified = bytes("abc" + ending);
        var expected = manifest(entry(ENTRY, original));
        var distinct = manifest(entry(ENTRY, modified));
        write(temp, ENTRY, modified);
        failure(verifier.verify(temp, expected), SOURCE_LENGTH_MISMATCH, ENTRY);
        assertEquals("abc" + ending, success(verifier.verify(temp, distinct)).entryPoint().text());
        assertNotEquals(expected, distinct);
    }

    @ParameterizedTest
    @ValueSource(strings = {"e\u0301", "é", "A\u030a", "Å", "雪😀", "\ufffd", "\u200b", "x\ufeff"})
    void preservesUnicodeWithoutNormalization(String text) throws Exception {
        byte[] data = bytes(text);
        write(temp, ENTRY, data);
        assertEquals(text, success(verifier.verify(temp, manifest(entry(ENTRY, data)))).entryPoint().text());
    }
}
