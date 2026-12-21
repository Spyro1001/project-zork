package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourcePath;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.*;

class LexerDeterminismTest {
    private static final int REPETITIONS = 25;

    private static Stream<String> fixtures() {
        return Stream.concat(LexerFixtures.VALID.stream(), LexerFixtures.MALFORMED.stream());
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void identicalInputProducesEqualCompleteResults(String fixture) {
        SourcePath path = LexerFixtures.path(fixture);
        String source = LexerFixtures.read(fixture);
        Lexer lexer = new Lexer();
        LexResult baseline = lexer.lex(path, source);
        for (int i = 0; i < REPETITIONS; i++) {
            assertEquals(baseline, lexer.lex(path, source), "Reused lexer, repetition " + i);
            assertEquals(baseline, new Lexer().lex(new SourcePath(path.value()), new String(source)),
                    "Independent lexer, repetition " + i);
        }
    }

    @Test
    void alternatingInputsDoNotContaminateResultsOrSourceIdentity() {
        String validName = "valid/mixed-source.zil";
        String invalidName = "malformed/multiple-errors.zil";
        SourcePath validPath = LexerFixtures.path(validName);
        SourcePath invalidPath = LexerFixtures.path(invalidName);
        String validSource = LexerFixtures.read(validName);
        String invalidSource = LexerFixtures.read(invalidName);
        Lexer lexer = new Lexer();
        LexResult valid = lexer.lex(validPath, validSource);
        LexResult invalid = lexer.lex(invalidPath, invalidSource);
        assertFalse(valid.hasErrors());
        assertTrue(invalid.hasErrors());
        for (int i = 0; i < REPETITIONS; i++) {
            assertEquals(valid, lexer.lex(validPath, validSource));
            assertEquals(invalid, lexer.lex(invalidPath, invalidSource));
        }
        // Same source, different identity must not reuse the original spans.
        SourcePath otherPath = new SourcePath("other/mixed-source.zil");
        LexResult other = lexer.lex(otherPath, validSource);
        assertNotEquals(valid, other);
        assertTrue(other.tokens().stream().allMatch(token -> token.span().sourcePath().equals(otherPath)));
        assertEquals(valid, lexer.lex(validPath, validSource));
        assertEquals(invalid, lexer.lex(invalidPath, invalidSource));
    }
}
