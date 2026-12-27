package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.zil.lexer.TokenType.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxShape.*;
import static org.junit.jupiter.api.Assertions.*;

class ParserMetamorphicTest {
    private enum Formatting {
        INDENT("  "), TAB("\t"), LF("\n"), CRLF("\r\n"), MIXED(" \t\f\r\n");
        final String gap;

        Formatting(String gap) {
            this.gap = gap;
        }
    }

    static Stream<Arguments> formattingCases() {
        return ParserValidFixtureTest.cases().flatMap(test ->
                Stream.of(Formatting.values()).map(format -> Arguments.of(test, format)));
    }

    /** Rewrite whitespace outside tokens only. Insert at safe compound boundaries
     * but never between adjacent reader markers or a segment and its operand.
     * In particular a newline inside a raw string is not formatting whitespace. */
    private static String format(Input input, String whitespace) {
        var tokens = input.lex().tokens();
        var output = new StringBuilder(whitespace);
        int previousEnd = 0;
        TokenType previousType = null;
        for (var token : tokens) {
            int start = token.span().start().offset();
            if (start > previousEnd || previousType == FORM_OPEN || previousType == LIST_OPEN
                    || token.type() == FORM_CLOSE || token.type() == LIST_CLOSE) {
                output.append(whitespace);
            }
            output.append(token.lexeme());
            previousEnd = token.span().end().offset();
            previousType = token.type();
        }
        return output.append(whitespace).toString();
    }

    @ParameterizedTest
    @MethodSource("formattingCases")
    void safeWhitespaceChangesCoordinatesNotShape(ParserValidFixtureTest.Case test, Formatting formatting) {
        var input = test.input();
        var changed = input.withSource(format(input, formatting.gap));
        var doc = parseSuccess(changed);
        assertEquals(test.expressions(), SyntaxShape.of(doc));
        assertNotEquals(parseSuccess(input).eof().span(), doc.eof().span());
    }

    static Stream<ParserValidFixtureTest.Case> fixtures() {
        return ParserValidFixtureTest.cases();
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void duplicateAndConcatenateMaintainMultiplicityAndOrder(ParserValidFixtureTest.Case test) {
        var input = test.input();
        var twice = new ArrayList<>(test.expressions());
        twice.addAll(test.expressions());
        assertEquals(twice, SyntaxShape.of(parseSuccess(input.withSource(
                input.source() + "\r\n" + input.source()))));

        var other = fixture("syntax/valid/readers.zil");
        var expected = new ArrayList<>(test.expressions());
        expected.addAll(ParserValidFixtureTest.cases().filter(c -> c.name().equals("readers"))
                .findFirst().orElseThrow().expressions());
        assertEquals(expected, SyntaxShape.of(parseSuccess(input.withSource(
                input.source() + "\n" + other.source()))));
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void wholeFileCrLfConversionPreservesStructureAndChangesEmbeddedRawLineEndings(
            ParserValidFixtureTest.Case test) {
        var input = test.input();
        var changed = input.withSource(input.source().replace("\n", "\r\n"));
        var expected = test.expressions().stream().map(ParserMetamorphicTest::crlfShape).toList();
        assertEquals(expected, SyntaxShape.of(parseSuccess(changed)));
    }

    private static SyntaxShape crlfShape(SyntaxShape shape) {
        return new SyntaxShape(shape.type(), shape.raw().replace("\n", "\r\n"),
                shape.children().stream().map(ParserMetamorphicTest::crlfShape).toList());
    }

    private enum Wrap {
        FORM, LIST, QUOTED_FORM, COMMA_FORM, DOT_FORM, SUPPRESSED_FORM, SEGMENT_FORM, PERCENT_FORM, DOUBLE_PERCENT_FORM, TYPED_FORM
    }

    static Stream<Arguments> wrappingCases() {
        return fixtures().flatMap(test -> Stream.of(Wrap.values()).map(wrap -> Arguments.of(test, wrap)));
    }

    @ParameterizedTest
    @MethodSource("wrappingCases")
    void wrappingPreservesEntireChildSequence(ParserValidFixtureTest.Case test, Wrap wrap) {
        var input = test.input();
        var children = test.expressions().toArray(SyntaxShape[]::new);
        String source = "<" + input.source() + ">";
        SyntaxShape expected = form(children);
        switch (wrap) {
            case LIST -> {
                source = "(" + input.source() + ")";
                expected = list(children);
            }
            case QUOTED_FORM -> {
                source = "'" + source;
                expected = prefix(QUOTE, "'", expected);
            }
            case COMMA_FORM -> {
                source = "," + source;
                expected = prefix(COMMA, ",", expected);
            }
            case DOT_FORM -> {
                source = "." + source;
                expected = prefix(DOT, ".", expected);
            }
            case PERCENT_FORM -> {
                source = "%" + source;
                expected = prefix(PERCENT, "%", expected);
            }
            case SUPPRESSED_FORM -> {
                source = ";" + source;
                expected = prefix(SEMICOLON, ";", expected);
            }
            case SEGMENT_FORM -> {
                source = "!" + source;
                expected = prefix(EXCLAMATION, "!", expected);
            }
            case DOUBLE_PERCENT_FORM -> {
                source = "%%" + source;
                expected = prefix(PERCENT, "%", prefix(PERCENT, "%", expected));
            }
            case TYPED_FORM -> {
                source = "#TYPE" + source;
                expected = typed("TYPE", expected);
            }
            case FORM -> { }
        }
        assertEquals(List.of(expected), SyntaxShape.of(parseSuccess(input.withSource(source))));
    }
}
