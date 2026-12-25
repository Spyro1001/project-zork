package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class SourceByteReaderTest {
    private static final class TrackingInput extends InputStream {
        private final int length;
        private final int chunk;
        private final int failAt;
        private final boolean failClose;
        private int consumed;
        private boolean closed;

        TrackingInput(int length, int chunk, int failAt, boolean failClose) {
            this.length = length;
            this.chunk = chunk;
            this.failAt = failAt;
            this.failClose = failClose;
        }

        @Override
        public int read() throws IOException {
            byte[] one = new byte[1];
            int read = read(one, 0, 1);
            return read < 0 ? -1 : Byte.toUnsignedInt(one[0]);
        }

        @Override
        public int read(byte[] bytes, int offset, int requested) throws IOException {
            assertFalse(closed);
            if (requested == 0) return 0;
            if (consumed >= failAt) throw new IOException("Injected read failure: private/host/path");
            if (consumed == length) return -1;
            int count = Math.min(Math.min(Math.min(requested, chunk), length - consumed), failAt - consumed);
            java.util.Arrays.fill(bytes, offset, offset + count, (byte) 'a');
            consumed += count;
            return count;
        }

        @Override
        public void close() throws IOException {
            closed = true;
            if (failClose) throw new IOException("Injected close failure: private/host/path");
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 7, 8, 16, 8192})
    void shortReadsUseOnlyTheSingleStreamAndVerifyAllBytes(int chunk) throws Exception {
        byte[] expected = bytes("a".repeat(37));
        var input = new TrackingInput(37, chunk, Integer.MAX_VALUE, false);
        var file = SourceByteReader.verifyStream(input, entry(ENTRY, expected), UTF_8);
        assertEquals("a".repeat(37), file.text());
        assertEquals(37, input.consumed);
        assertTrue(input.closed);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 7, 8, 8191, 8192, 8193})
    void oversizedInputConsumesAtMostExpectedPlusOne(int expected) {
        var input = new TrackingInput(Integer.MAX_VALUE, 3, Integer.MAX_VALUE, false);
        var failure = assertThrows(VerificationException.class, () ->
                SourceByteReader.verifyStream(input, claim(ENTRY, expected, EMPTY), UTF_8));
        assertEquals(SOURCE_LENGTH_MISMATCH, failure.failure().code());
        assertEquals(expected + 1, input.consumed);
        assertTrue(input.closed);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 7, 10, 11})
    void readFailureIsClassifiedAndClosesStream(int failAt) {
        var input = new TrackingInput(11, 2, failAt, false);
        var failure = assertThrows(VerificationException.class, () ->
                SourceByteReader.verifyStream(input, entry(ENTRY, bytes("a".repeat(11))), UTF_8));
        assertEquals(SOURCE_READ_FAILURE, failure.failure().code());
        assertEquals(java.util.Optional.of(path(ENTRY)), failure.failure().path());
        assertEquals("Cannot read source file", failure.failure().detail());
        assertTrue(input.closed);
    }

    @Test
    void closeFailureCannotCertifyAnOtherwiseMatchingRead() {
        var input = new TrackingInput(0, 1, Integer.MAX_VALUE, true);
        var failure = assertThrows(VerificationException.class, () ->
                SourceByteReader.verifyStream(input, claim(ENTRY, 0, EMPTY), UTF_8));
        assertEquals(SOURCE_READ_FAILURE, failure.failure().code());
        assertTrue(input.closed);
    }

    @Test
    void oversizedLengthClaimNeverConsumesStream() {
        var input = new TrackingInput(1, 1, 0, false);
        var failure = assertThrows(VerificationException.class, () ->
                SourceByteReader.verifyStream(input, claim(ENTRY, Long.MAX_VALUE, EMPTY), UTF_8));
        assertEquals(SOURCE_FILE_SIZE_LIMIT, failure.failure().code());
        assertEquals(0, input.consumed);
        assertTrue(input.closed);
    }
}
