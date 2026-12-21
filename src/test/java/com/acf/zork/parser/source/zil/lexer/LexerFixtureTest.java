package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.acf.zork.parser.source.zil.lexer.LexerAssertions.*;
import static com.acf.zork.parser.source.zil.lexer.TokenType.*;
import static org.junit.jupiter.api.Assertions.*;

class LexerFixtureTest {
    @Test
    void minimalFixtureHasExactTokenStreamAndSpans() {
        String fixture = "valid/minimal.zil";
        var path = LexerFixtures.path(fixture);
        var end = new SourcePosition(16, 1, 17);
        LexResult expected = new LexResult(List.of(
                new Token(FORM_OPEN, "<", span(fixture, 0, 1)),
                new Token(SYMBOL, "ROOM", span(fixture, 1, 5)),
                new Token(SYMBOL, "TEST-ROOM", span(fixture, 6, 15)),
                new Token(FORM_CLOSE, ">", span(fixture, 15, 16)),
                new Token(EOF, "", new SourceSpan(path, end, end))), List.of());
        assertEquals(expected, LexerFixtures.lex(fixture));
    }

    private static SourceSpan span(String fixture, int start, int end) {
        return new SourceSpan(LexerFixtures.path(fixture),
                new SourcePosition(start, 1, start + 1), new SourcePosition(end, 1, end + 1));
    }

    // Counts hand-reconciled against the fixture forms; include EOF.
    @ParameterizedTest
    @CsvSource({
            "valid/minimal.zil, 5", "valid/rooms.zil, 72", "valid/objects.zil, 64",
            "valid/routines.zil, 68", "valid/vocabulary.zil, 29", "valid/mixed-source.zil, 88"
    })
    void sourceFixturesHaveExpectedTokenCountsAndNoDiagnostics(String fixture, int count) {
        LexResult result = LexerFixtures.lex(fixture);
        assertEquals(count, result.tokens().size());
        assertTrue(result.diagnostics().isEmpty());
        assertFalse(result.hasErrors());
    }

    @Test
    void roomAndObjectFixturesPreserveDeclarationsAndProperties() {
        LexResult rooms = LexerFixtures.lex("valid/rooms.zil");
        assertContainsSequence(rooms, expect(FORM_OPEN, "<"), expect(SYMBOL, "ROOM"),
                expect(SYMBOL, "TEST-COURTYARD"), expect(LIST_OPEN, "("),
                expect(SYMBOL, "DESC"), expect(STRING, "\"Test Courtyard\""), expect(LIST_CLOSE, ")"));
        assertContainsSequence(rooms, expect(LIST_OPEN, "("), expect(SYMBOL, "NORTH"),
                expect(SYMBOL, "TO"), expect(SYMBOL, "TEST-HALL"), expect(LIST_CLOSE, ")"));
        LexResult objects = LexerFixtures.lex("valid/objects.zil");
        assertContainsSequence(objects, expect(SYMBOL, "CAPACITY"), expect(INTEGER, "25"),
                expect(LIST_CLOSE, ")"));
        assertContainsSequence(objects, expect(SYMBOL, "TEST-COIN"), expect(LIST_OPEN, "("),
                expect(SYMBOL, "IN"), expect(SYMBOL, "TEST-BOX"), expect(LIST_CLOSE, ")"));
    }

    @Test
    void routineFixturePreservesNestedAndSuppressedForms() {
        LexResult result = LexerFixtures.lex("valid/routines.zil");
        assertContainsSequence(result, expect(FORM_OPEN, "<"), expect(SYMBOL, "+"),
                expect(COMMA, ","), expect(SYMBOL, "TEST-SCORE"), expect(DOT, "."),
                expect(SYMBOL, "DELTA"), expect(FORM_CLOSE, ">"));
        assertContainsSequence(result, expect(SEMICOLON, ";"), expect(FORM_OPEN, "<"),
                expect(SYMBOL, "IGNORED"), expect(LIST_OPEN, "("), expect(STRING, "\"Nested\""),
                expect(LIST_OPEN, "("), expect(SYMBOL, "FORMS"), expect(LIST_CLOSE, ")"),
                expect(LIST_CLOSE, ")"), expect(FORM_CLOSE, ">"));
    }

    @Test
    void vocabularyFixturePreservesQuoteAndBothCharacterSpellings() {
        LexResult result = LexerFixtures.lex("valid/vocabulary.zil");
        assertContainsSequence(result, expect(QUOTE, "'"), expect(SYMBOL, "INSPECT"), expect(FORM_CLOSE, ">"));
        assertContainsSequence(result, expect(SYMBOL, "TEST-PUNCT"), expect(CHARACTER, "!\\;"), expect(FORM_CLOSE, ">"));
        assertContainsSequence(result, expect(SYMBOL, "TEST-ALIAS"), expect(CHARACTER, "!\"A"), expect(FORM_CLOSE, ">"));
    }

    @Test
    void mixedSourceFixturePreservesContextualLexemes() {
        LexResult result = LexerFixtures.lex("valid/mixed-source.zil");
        assertContainsSequence(result, expect(SYMBOL, "TEST-ID"), expect(SYMBOL, "FOO!-OBLIST"));
        assertContainsSequence(result, expect(SYMBOL, "TEST-NAME"), expect(SYMBOL, "Test\\ Name"));
        assertContainsSequence(result, expect(SYMBOL, "TEST-PATH"), expect(SYMBOL, "PART.ONE"));
        assertContainsSequence(result, expect(SYMBOL, "TEST-NEGATIVE"), expect(INTEGER, "-42"));
        assertContainsSequence(result, expect(SYMBOL, "TEST-RATIO"), expect(SYMBOL, "1.2"));
        assertContainsSequence(result, expect(SYMBOL, "TEST-ESCAPED"), expect(SYMBOL, "\\#"));
        assertContainsSequence(result, expect(CHARACTER, "!\\<"), expect(FORM_CLOSE, ">"));
        assertContainsSequence(result, expect(HASH, "#"), expect(SYMBOL, "TYPE"));
        assertContainsSequence(result, expect(EXCLAMATION, "!"), expect(COMMA, ","), expect(SYMBOL, "VALUE"));
        assertContainsSequence(result, expect(EXCLAMATION, "!"), expect(FORM_OPEN, "<"), expect(SYMBOL, "VALUE"));
        assertContainsSequence(result, expect(PERCENT, "%"), expect(PERCENT, "%"), expect(FORM_OPEN, "<"),
                expect(SYMBOL, "TEST-MACRO"), expect(QUOTE, "'"), expect(SYMBOL, "NAME"));
        assertContainsSequence(result, expect(SEMICOLON, ";"), expect(FORM_OPEN, "<"),
                expect(SYMBOL, "SUPPRESSED"), expect(LIST_OPEN, "("), expect(STRING, "\"A;B\""));
        // Check raw string spelling separately on LF, CRLF and CR checkouts.
        String source = LexerFixtures.read("valid/mixed-source.zil");
        String newline = source.contains("\r\n") ? "\r\n" : source.contains("\r") ? "\r" : "\n";
        assertContainsSequence(result, expect(SYMBOL, "DESC"),
                expect(STRING, "\"Café: \\\"Read\\\"" + newline + "second line; <not a form> 😀\""),
                expect(LIST_CLOSE, ")"), expect(LIST_OPEN, "("), expect(SYMBOL, "SIZE"), expect(INTEGER, "007"));
    }
}
