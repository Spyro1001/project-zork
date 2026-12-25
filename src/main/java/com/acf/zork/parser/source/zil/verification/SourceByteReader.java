package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.SourcePathResolver.fileFailure;

/** Acquire once, verify the raw bytes, then decode those same bytes. */
final class SourceByteReader {
    private SourceByteReader() {}

    static VerifiedSourceFile read(Path file, SourceFileEntry entry, Charset charset) throws VerificationException {
        if (entry.byteLength() > SourceVerifier.MAX_FILE_BYTES) {
            throw fileFailure(SOURCE_FILE_SIZE_LIMIT, entry.path(), "Declared byte length exceeds " + SourceVerifier.MAX_FILE_BYTES);
        }
        InputStream input;
        try {
            input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS);
        } catch (NoSuchFileException exception) {
            throw fileFailure(SOURCE_FILE_NOT_FOUND, entry.path(), "Source file does not exist");
        } catch (IOException | SecurityException | UnsupportedOperationException exception) {
            throw fileFailure(SOURCE_FILE_UNREADABLE, entry.path(), "Cannot open source file without following links");
        }

        return verifyStream(input, entry, charset);
    }

    /** Owns and closes the single acquired stream; also permits deterministic I/O failure tests. */
    static VerifiedSourceFile verifyStream(InputStream input, SourceFileEntry entry, Charset charset)
            throws VerificationException {
        byte[] bytes;
        int expected;
        try (input) {
            if (entry.byteLength() > SourceVerifier.MAX_FILE_BYTES) {
                throw fileFailure(SOURCE_FILE_SIZE_LIMIT, entry.path(), "Declared byte length exceeds " + SourceVerifier.MAX_FILE_BYTES);
            }
            expected = Math.toIntExact(entry.byteLength());
            // One extra byte proves an extension without reading the rest of an arbitrarily large file.
            bytes = input.readNBytes(expected + 1);
        } catch (IOException | SecurityException exception) {
            throw fileFailure(SOURCE_READ_FAILURE, entry.path(), "Cannot read source file");
        }
        if (bytes.length != expected) {
            String actual = bytes.length > expected ? "at least " + bytes.length : Integer.toString(bytes.length);
            throw fileFailure(SOURCE_LENGTH_MISMATCH, entry.path(),
                    "Expected " + expected + " bytes; acquired " + actual);
        }
        Sha256Digest actualDigest = digest(bytes);
        if (!entry.sha256().equals(actualDigest)) {
            throw fileFailure(SOURCE_DIGEST_MISMATCH, entry.path(),
                    "Expected SHA-256 " + entry.sha256().value() + "; actual " + actualDigest.value());
        }
        // Longest signatures first: UTF-32 is unsupported, even when its LE signature
        // could also be interpreted as UTF-16LE followed by a NUL.
        boolean utf32 = startsWith(bytes, 0, 0, 0xfe, 0xff) || startsWith(bytes, 0xff, 0xfe, 0, 0);
        boolean utf8 = startsWith(bytes, 0xef, 0xbb, 0xbf);
        boolean utf16 = startsWith(bytes, 0xfe, 0xff) || startsWith(bytes, 0xff, 0xfe);
        if (utf32 || utf8 || (utf16 && charset != StandardCharsets.UTF_16)) {
            throw fileFailure(SOURCE_UNEXPECTED_BOM, entry.path(), "Unexpected initial byte-order marker for " + charset.name());
        }
        try {
            String text = charset.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
            return new VerifiedSourceFile(entry, text);
        } catch (CharacterCodingException exception) {
            throw fileFailure(SOURCE_DECODING_FAILURE, entry.path(), "Invalid byte sequence for " + charset.name());
        }
    }

    private static Sha256Digest digest(byte[] bytes) {
        try {
            return new Sha256Digest(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
        } catch (NoSuchAlgorithmException exception) {
            // SHA-256 is required by the Java platform; this isn't a source defect.
            throw new IllegalStateException("Required SHA-256 algorithm unavailable", exception);
        }
    }

    private static boolean startsWith(byte[] bytes, int... prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (Byte.toUnsignedInt(bytes[i]) != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
