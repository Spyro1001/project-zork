package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourcePath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

final class LexerFixtures {
    static final List<String> VALID = List.of(
            "valid/minimal.zil", "valid/rooms.zil", "valid/objects.zil",
            "valid/routines.zil", "valid/vocabulary.zil", "valid/mixed-source.zil");
    static final List<String> MALFORMED = List.of(
            "malformed/unterminated-string.zil", "malformed/dangling-escape.zil",
            "malformed/incomplete-character.zil", "malformed/multiple-errors.zil");

    private LexerFixtures() {
    }

    static SourcePath path(String fixture) {
        return new SourcePath("zil/lexer/" + fixture);
    }

    /** Preserve physical line endings and all source characters. */
    static String read(String fixture) {
        String resource = "/" + path(fixture).value();
        try (var stream = LexerFixtures.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalArgumentException("Missing fixture: " + resource);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read fixture: " + resource, e);
        }
    }

    static LexResult lex(String fixture) {
        return new Lexer().lex(path(fixture), read(fixture));
    }
}
