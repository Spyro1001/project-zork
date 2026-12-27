package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.lexer.TokenType.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxShape.*;
import static org.junit.jupiter.api.Assertions.*;

class ParserTypedExpressionTest {
    static Stream<Arguments> operands() {
        var operands = List.of(
                atom(INTEGER, "-0042"), symbol("VALUE"), atom(STRING, "\"a # b😀\""),
                atom(CHARACTER, "!\\#"), list(symbol("A"), form(symbol("F"))),
                form(symbol("F"), list()), prefix(QUOTE, "'", symbol("A")),
                typed("INNER", atom(INTEGER, "9")),
                prefix(COMMA, ",", symbol("A")), prefix(DOT, ".", symbol("A")),
                prefix(PERCENT, "%", symbol("A")), prefix(PERCENT, "%", prefix(PERCENT, "%", symbol("A"))),
                prefix(EXCLAMATION, "!", form(symbol("A"))), prefix(EXCLAMATION, "!", prefix(COMMA, ",", symbol("A"))),
                prefix(EXCLAMATION, "!", prefix(DOT, ".", symbol("A"))));
        return operands.stream().flatMap(operand -> {
            var t = typed("T", operand);
            return Stream.of(Arguments.of(t.render() + " NEXT", List.of(t, symbol("NEXT"))),
                    Arguments.of("<" + t.render() + " NEXT>", List.of(form(t, symbol("NEXT")))),
                    Arguments.of("(" + t.render() + " NEXT)", List.of(list(t, symbol("NEXT")))));
        });
    }

    @ParameterizedTest
    @MethodSource("operands")
    void bindsOneCompleteOrdinaryOperandInEachContext(String source, List<SyntaxShape> expected) {
        assertEquals(expected, SyntaxShape.of(parseSuccess(synthetic("typed-operand", source))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"BYTE", "DECL", "Whatever", "UNKNOWN-TYPE", "T!-OB", "Test\\ Name", "T\\#X", "+42"})
    void preservesSymbolDesignatorsWithoutTypeValidation(String name) {
        var document = parseSuccess(synthetic("designator", "#" + name + " 42"));
        assertEquals(List.of(typed(name, atom(INTEGER, "42"))), SyntaxShape.of(document));
    }

    static Stream<Arguments> formerlyRejectedValidCases() {
        return Stream.of(Arguments.of("#TYPE X", typed("TYPE", symbol("X"))),
                Arguments.of("#T <A>", typed("T", form(symbol("A")))),
                Arguments.of("#X <AFTER>", typed("X", form(symbol("AFTER")))),
                Arguments.of("#TYPE <A>", typed("TYPE", form(symbol("A")))));
    }

    @ParameterizedTest
    @MethodSource("formerlyRejectedValidCases")
    void reclassifiesFormerUnsupportedHashRegressions(String source, SyntaxShape expected) {
        assertEquals(List.of(expected), SyntaxShape.of(parseSuccess(synthetic("formerly-rejected", source))));
    }

    @Test
    void bindsBothTypedSiblingsAndPreservesDistinctOccurrences() {
        var input = synthetic("siblings", "<#T 42 #T 42>");
        var lexical = input.lex();
        var document = assertSuccess(input, lexical, new Parser().parse(lexical));
        var form = (FormNode) document.expressions().getFirst();
        assertEquals(2, form.children().size());
        var first = (TypedNode) form.children().getFirst();
        var second = (TypedNode) form.children().getLast();
        assertSame(lexical.tokens().get(1), first.marker());
        assertSame(lexical.tokens().get(2), first.designator());
        assertSame(lexical.tokens().get(4), second.marker());
        assertSame(lexical.tokens().get(5), second.designator());
        assertEquals(SyntaxShape.of(first), SyntaxShape.of(second));
        assertNotEquals(first.span(), second.span());
    }

    @ParameterizedTest
    @ValueSource(strings = {"'", ",", ".", "%", "%%", "!,", "!.", ";"})
    void typedExpressionIsCompleteReaderOperand(String prefix) {
        var input = synthetic("outer-reader", prefix + "#T (A) NEXT");
        var document = parseSuccess(input);
        assertEquals(2, document.expressions().size());
        SyntaxNode node = document.expressions().getFirst();
        for (int i = 0; i < prefix.length(); i++) {
            node = assertInstanceOf(PrefixNode.class, node).operand();
        }
        assertEquals(typed("T", list(symbol("A"))), SyntaxShape.of(node));
    }

    @Test
    void permitsSuppressionWithinTheCompoundOperand() {
        assertEquals(List.of(typed("T", list(prefix(SEMICOLON, ";", typed("U", symbol("A"))), symbol("B")))),
                SyntaxShape.of(parseSuccess(synthetic("nested-suppression", "#T (;#U A B)"))));
    }

    @Test
    void adjacentHashTerminatesPreviousAtomRatherThanAbsorbingIt() {
        assertEquals(List.of(symbol("A"), typed("T", list(symbol("B")))),
                SyntaxShape.of(parseSuccess(synthetic("adjacent", "A#T(B)"))));
    }
}
