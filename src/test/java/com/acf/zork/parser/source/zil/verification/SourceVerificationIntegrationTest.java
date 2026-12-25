package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import com.acf.zork.parser.source.zil.syntax.Parser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceVerificationIntegrationTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    static Stream<Charset> encodings() {
        return SourceDecodingTest.encodings().stream();
    }

    @ParameterizedTest
    @MethodSource("encodings")
    void canonicalManifestToVerifiedSnapshotToExistingLexerAndParser(Charset charset) throws Exception {
        String text = "  <SYNTHETIC (A B)>\r\n\t<EXAMPLE 1>  ";
        byte[] data = text.getBytes(charset);
        var original = manifest(charset, ENTRY, entry(ENTRY, data));
        var codec = new SourceManifestCodec();
        var loaded = codec.read(codec.write(original));
        Path acquired = write(temp, ENTRY, data);
        var file = success(verifier.verify(temp, loaded)).entryPoint();
        Files.delete(acquired); // No downstream stage can reopen the source.
        var lexer = new Lexer();
        var parser = new Parser();
        var expected = parser.parse(lexer.lex(path(ENTRY), text));
        var actual = parser.parse(lexer.lex(file.path(), file.text()));
        assertFalse(actual.hasErrors());
        assertEquals(expected, actual);
        assertEquals(text.length(), actual.lexResult().tokens().getLast().span().end().offset());
        failure(verifier.verify(temp, loaded), SOURCE_FILE_NOT_FOUND, ENTRY);
    }

    @Test
    void byteVerificationDoesNotCertifySyntacticCorrectness() throws Exception {
        String malformed = "<SYNTHETIC";
        byte[] data = bytes(malformed);
        write(temp, ENTRY, data);
        var file = success(verifier.verify(temp, manifest(entry(ENTRY, data)))).entryPoint();
        var parsed = new Parser().parse(new Lexer().lex(file.path(), file.text()));
        assertTrue(parsed.hasErrors());
        assertTrue(parsed.document().isEmpty());
    }
}
