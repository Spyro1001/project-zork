package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.span;
import static org.junit.jupiter.api.Assertions.*;

class DiagnosticOrderingTest {
    @Test
    void interleavesStagesByPrimaryStartOffset() {
        var lateLexical = lexical("late lexical", 5, 6);
        var earlyLexical = lexical("early lexical", 1, 2);
        var syntax = syntax("middle syntax", 3, 4);
        var input = new LexResult(input("ABCDEF").tokens(), List.of(lateLexical, earlyLexical));
        var result = new ParseResult(input, Optional.empty(), List.of(syntax));
        assertEquals(List.of(earlyLexical, syntax, lateLexical), result.diagnostics());
        assertEquals(List.of(lateLexical, earlyLexical), input.diagnostics());
        assertEquals(List.of(syntax), result.syntaxDiagnostics());
    }

    @Test
    void usesEndOffsetBeforeStagePrecedence() {
        var longLexical = lexical("long", 0, 4);
        var shortSyntax = syntax("short", 0, 1);
        var input = new LexResult(input("ABCD").tokens(), List.of(longLexical));
        var result = new ParseResult(input, Optional.empty(), List.of(shortSyntax));
        assertEquals(List.of(shortSyntax, longLexical), result.diagnostics());
    }

    @Test
    void tiesPreserveStageAndEmissionOrderRatherThanMessageOrCode() {
        var lexical1 = lexical("z lexical", 0, 1);
        var lexical2 = lexical("a lexical", 0, 1);
        var syntax1 = new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX, "z syntax", span(0, 1));
        var syntax2 = new SyntaxDiagnostic(SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER, "a syntax", span(0, 1));
        var input = new LexResult(input("A").tokens(), List.of(lexical1, lexical2));
        var result = new ParseResult(input, Optional.empty(), List.of(syntax1, syntax2));
        assertEquals(List.of(lexical1, lexical2, syntax1, syntax2), result.diagnostics());
        assertSame(lexical1, result.diagnostics().get(0));
        assertSame(syntax2, result.diagnostics().get(3));
    }

    @Test
    void relatedLocationDoesNotChangePrimaryOrdering() {
        var late = new SyntaxDiagnostic(SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER,
                "missing", span(4, 4), Optional.of(span(0, 1)));
        var early = syntax("earlier primary", 1, 2);
        var result = new ParseResult(input("ABCD"), Optional.empty(), List.of(late, early));
        assertEquals(List.of(early, late), result.diagnostics());
        assertEquals(List.of(late, early), result.syntaxDiagnostics());
    }

    @Test
    void equalRepeatedFindingsRemainSeparate() {
        var first = syntax("same", 0, 0);
        var second = syntax("same", 0, 0);
        var result = new ParseResult(input(""), Optional.empty(), List.of(first, second));
        assertEquals(2, result.diagnostics().size());
        assertSame(first, result.diagnostics().get(0));
        assertSame(second, result.diagnostics().get(1));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5, 25})
    void repeatedViewsAndIndependentResultsAreDeterministic(int repetitions) {
        var lexical = lexical("lexical", 1, 1);
        var syntax1 = syntax("late", 2, 3);
        var syntax2 = syntax("early", 0, 1);
        var input = new LexResult(input("ABC").tokens(), List.of(lexical));
        var result = new ParseResult(input, Optional.empty(), List.of(syntax1, syntax2));
        List<SourceDiagnostic> expected = List.of(syntax2, lexical, syntax1);
        for (int i = 0; i < repetitions; i++) {
            assertEquals(expected, result.diagnostics());
            assertEquals(expected, new ParseResult(input, Optional.empty(), List.of(syntax1, syntax2)).diagnostics());
        }
    }
}
