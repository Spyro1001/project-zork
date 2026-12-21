package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.lexer.LexerAssertions.assertSourceConservation;
import static org.junit.jupiter.api.Assertions.*;

class LexerSourceIntegrityTest {
    private static final SourcePath PATH = new SourcePath("integrity.zil");

    private static Stream<String> fixtures() {
        return Stream.concat(LexerFixtures.VALID.stream(), LexerFixtures.MALFORMED.stream());
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void fixturesAccountForAllSourceIncludingRecoveryTokens(String fixture) {
        var path = LexerFixtures.path(fixture);
        String source = LexerFixtures.read(fixture);
        assertSourceConservation(path, source, new Lexer().lex(path, source));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\n", "\r", "\r\n"})
    void physicalLineEndingVariantsAndEscapesRetainCoordinates(String newline) {
        String source = " \t;<(A)" + newline + "(B)>\f"
                + "FOO\\" + newline + "BAR \"First" + newline + "😀\" !\\" + newline
                + "<X>" + newline + "\t ";
        LexResult result = new Lexer().lex(PATH, source);
        assertTrue(result.diagnostics().isEmpty());
        assertSourceConservation(PATH, source, result);
    }

    @Test
    void mixedLineEndingsWithinOneSourceRetainCoordinates() {
        String source = "\t;<(A)\r\n(B)>\rFOO\\\nBAR \"First\r\n😀\" !\\\r<X>\n\f ";
        LexResult result = new Lexer().lex(PATH, source);
        assertTrue(result.diagnostics().isEmpty());
        assertSourceConservation(PATH, source, result);
    }

    @Test
    void accountsForEmptySourceAndTrailingWhitespace() {
        for (String source : List.of("", " \t\r\n\f", "A\n\r\n \t")) {
            assertSourceConservation(PATH, source, new Lexer().lex(PATH, source));
        }
    }

    @Test
    void conservationOracleRejectsSilentlyDroppedNonWhitespace() {
        var end = new SourcePosition(1, 1, 2);
        LexResult dropped = new LexResult(
                List.of(new Token(TokenType.EOF, "", new SourceSpan(PATH, end, end))), List.of());
        assertThrows(AssertionError.class, () -> assertSourceConservation(PATH, "A", dropped));
        assertThrows(AssertionError.class, () -> assertSourceConservation(PATH, "\u00A0", dropped));
    }

    @Test
    void conservationOracleRejectsIncorrectSpellingAndCoordinates() {
        var start = new SourcePosition(0, 1, 1);
        var end = new SourcePosition(1, 1, 2);
        Token eof = new Token(TokenType.EOF, "", new SourceSpan(PATH, end, end));
        LexResult wrongSpelling = new LexResult(
                List.of(new Token(TokenType.SYMBOL, "B", new SourceSpan(PATH, start, end)), eof), List.of());
        assertThrows(AssertionError.class, () -> assertSourceConservation(PATH, "A", wrongSpelling));
        LexResult wrongCoordinates = new LexResult(List.of(new Token(TokenType.SYMBOL, "A",
                new SourceSpan(PATH, new SourcePosition(0, 2, 1), new SourcePosition(1, 2, 2))), eof), List.of());
        assertThrows(AssertionError.class, () -> assertSourceConservation(PATH, "A", wrongCoordinates));
    }
}
