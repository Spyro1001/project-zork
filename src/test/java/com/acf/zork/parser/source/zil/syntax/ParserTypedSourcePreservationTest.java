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

class ParserTypedSourcePreservationTest {
    static Stream<Arguments> gaps() {
        return Stream.of("", " ", "\t", "\n", "\r\n", "\f").flatMap(before ->
                Stream.of("", " ", "\t", "\n", "\r\n", "\f").map(after -> Arguments.of(before, after)));
    }

    @ParameterizedTest
    @MethodSource("gaps")
    void acceptsIndependentWhitespaceAndAdjacentStructuralBoundaries(String before, String after) {
        String source = " #" + before + "T" + after + "(A) \r\n";
        var input = synthetic("typed-gaps", source);
        var lexical = input.lex();
        var doc = assertSuccess(input, lexical, new Parser().parse(lexical));
        var typed = assertInstanceOf(TypedNode.class, doc.expressions().getFirst());
        assertSame(lexical.tokens().get(0), typed.marker());
        assertSame(lexical.tokens().get(1), typed.designator());
        assertEquals(span(input, 1, source.indexOf(')')), typed.span());
        assertEquals(List.of(typed("T", list(symbol("A")))), SyntaxShape.of(doc));
    }

    @Test
    void hashInsideStringEscapedSymbolAndCharacterRemainsLiteral() {
        var document = parseSuccess(synthetic("literal-hash", "\"#T\" A\\#B !\\# #T \"😀#\""));
        assertEquals(List.of(atom(STRING, "\"#T\""), symbol("A\\#B"), atom(CHARACTER, "!\\#"),
                typed("T", atom(STRING, "\"😀#\""))), SyntaxShape.of(document));
    }

    @Test
    void multilineDesignatorAndSupplementaryOperandUseOriginalUtf16Spans() {
        String source = "#\r\nT\\ Name\n\"😀\"";
        var input = synthetic("typed-coordinates", source);
        var typed = assertInstanceOf(TypedNode.class, parseSuccess(input).expressions().getFirst());
        assertEquals(span(input, 0, source.length()), typed.span());
        assertEquals(span(input, 3, 7), typed.designator().span());
        assertEquals(span(input, 11, 4), typed.operand().span());
        assertEquals("T\\ Name", typed.designator().lexeme());
    }
}
