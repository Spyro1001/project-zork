package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.zil.lexer.TokenType.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxShape.*;
import static org.junit.jupiter.api.Assertions.*;

class ParserValidFixtureTest {
    /** Independently written full shape expectations; never generated from the lexer or parser. */
    record Case(String name, List<SyntaxShape> expressions) {
        Input input() {
            return fixture("syntax/valid/" + name + ".zil");
        }
    }

    static Stream<Case> cases() {
        return Stream.of(
                new Case("atoms", List.of(symbol("ALPHA"), atom(INTEGER, "-004"),
                        atom(STRING, "\"Café; 😀 <>()\""), atom(CHARACTER, "!\\>"),
                        symbol("Test\\ Name"), symbol("PART.ONE"), symbol("FOO!-OBLIST"))),
                new Case("nesting", List.of(form(symbol("OUTER"),
                        list(symbol("A"), form(symbol("INNER"), list(), list(symbol("B"), symbol("C"))),
                                form(), symbol("D")), list(symbol("E"))),
                        list(), form(), symbol("TAIL"))),
                new Case("readers", List.of(
                        prefix(QUOTE, "'", list(symbol("A"), prefix(COMMA, ",", symbol("B")),
                                prefix(DOT, ".", symbol("C")))),
                        prefix(EXCLAMATION, "!", form(symbol("PACK"), symbol("A"))),
                        prefix(EXCLAMATION, "!", prefix(COMMA, ",", symbol("VALUE"))),
                        prefix(EXCLAMATION, "!", prefix(DOT, ".", symbol("VALUE"))),
                        prefix(PERCENT, "%", prefix(PERCENT, "%", form(symbol("MAKE"),
                                prefix(QUOTE, "'", symbol("NAME"))))),
                        prefix(SEMICOLON, ";", form(symbol("OMIT"), list(symbol("A"),
                                prefix(SEMICOLON, ";", list(symbol("B"), symbol("C")))))),
                        symbol("KEEP"), prefix(SEMICOLON, ";", form(symbol("IGNORE"))), symbol("AFTER"))),
                new Case("declarations", List.of(
                        form(symbol("ROOM"), symbol("LAB-ALCOVE"),
                                list(symbol("DESC"), atom(STRING, "\"A quiet alcove\"")),
                                list(symbol("EAST"), symbol("TO"), symbol("LAB-ARCH"), symbol("IF"), symbol("GATE-OPEN")),
                                list(symbol("ACTION"), symbol("LAB-INSPECT"))),
                        form(symbol("OBJECT"), symbol("LAB-PRISM"),
                                list(symbol("IN"), symbol("LAB-ALCOVE")), list(symbol("SIZE"), atom(INTEGER, "3"))),
                        form(symbol("ROUTINE"), symbol("LAB-INSPECT"), list(symbol("ITEM")),
                                form(symbol("COND"),
                                        list(form(symbol("CHECK"), prefix(DOT, ".", symbol("ITEM"))),
                                                form(symbol("REPORT"), atom(STRING, "\"Ready\""))),
                                        list(symbol("T"), form(symbol("RETURN"), atom(INTEGER, "0"))))))),
                new Case("escaped-text", List.of(form(symbol("TEXT"),
                        atom(STRING, "\"one; \\\"two\\\"\nline 😀 ()<>\"")),
                        prefix(SEMICOLON, ";", form(symbol("NOTE"), list(symbol("A"), symbol("B")))))),
                new Case("typed", List.of(
                        form(typed("T", atom(INTEGER, "42")), typed("T", list(symbol("A"), symbol("B")))),
                        prefix(QUOTE, "'", typed("OUTER", typed("INNER", atom(CHARACTER, "!\\#")))),
                        prefix(SEMICOLON, ";", typed("Quoted", atom(STRING, "\"😀 #\""))),
                        typed("T", list(prefix(SEMICOLON, ";", typed("U", symbol("A"))), symbol("B"))))),
                new Case("whitespace", List.of()),
                new Case("repetitions", List.of(form(symbol("DEFINE"), symbol("SAME"), list(symbol("A"))),
                        form(symbol("DEFINE"), symbol("SAME"), list(symbol("A"))),
                        prefix(SEMICOLON, ";", list(form(symbol("DEFINE"), symbol("SAME"), list(symbol("A"))))))));
    }

    @ParameterizedTest
    @MethodSource("cases")
    void matchesIndependentShapeAndConservesAllTokens(Case test) {
        var input = test.input();
        var document = parseSuccess(input);
        assertEquals(test.expressions(), SyntaxShape.of(document));
    }

    static Stream<Arguments> lexerFixtures() {
        return Stream.of(Arguments.of("minimal", 1), Arguments.of("rooms", 3),
                Arguments.of("objects", 2), Arguments.of("routines", 3), Arguments.of("vocabulary", 5));
    }

    @ParameterizedTest
    @MethodSource("lexerFixtures")
    void alsoAcceptsExistingSyntheticLexerResources(String name, int expressionCount) {
        var input = fixture("lexer/valid/" + name + ".zil");
        assertEquals(expressionCount, parseSuccess(input).expressions().size());
    }

    @Test
    void duplicateDeclarationsAreDifferentOccurrencesEvenWhenShapesMatch() {
        var document = parseSuccess(fixture("syntax/valid/repetitions.zil"));
        var first = document.expressions().get(0);
        var second = document.expressions().get(1);
        assertEquals(SyntaxShape.of(first), SyntaxShape.of(second));
        assertNotEquals(first.span(), second.span());
        assertTrue(first.span().end().offset() < second.span().start().offset());
    }

    @Test
    void explicitMultilineCoordinatesIncludeTrailingWhitespace() {
        var input = fixture("syntax/valid/escaped-text.zil");
        var document = parseSuccess(input);
        // Hand-authored absolute positions, including the two UTF-16 units of 😀.
        assertEquals(new com.acf.zork.parser.source.location.SourcePosition(2, 1, 3),
                document.expressions().getFirst().span().start());
        var form = (FormNode) document.expressions().getFirst();
        assertEquals(2, form.children().get(1).span().end().line());
        assertEquals(14, form.children().get(1).span().end().column());
        assertEquals(4, document.span().end().line());
        assertEquals(3, document.span().end().column());
    }
}
