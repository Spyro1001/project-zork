package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.location.SourcePosition;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static org.junit.jupiter.api.Assertions.*;

class ParserMultiErrorRecoveryTest {
    private final Parser parser = new Parser();

    /** Hand-authored token-index oracle: primary and optional related marker. */
    private record Expected(SyntaxDiagnosticCode code, int primary, int related) {
    }

    private static Expected finding(SyntaxDiagnosticCode code, int primary, int related) {
        return new Expected(code, primary, related);
    }

    static Stream<Arguments> scenarios() {
        return Stream.of(
                Arguments.of("<A .> <B (C> <D ,> <VALID>",
                        List.of(finding(MISSING_PREFIX_OPERAND, 3, 2),
                                finding(MISMATCHED_CLOSING_DELIMITER, 8, 6),
                                finding(MISSING_PREFIX_OPERAND, 12, 11))),
                Arguments.of("<((A> ) <.>",
                        List.of(finding(MISMATCHED_CLOSING_DELIMITER, 4, 2),
                                finding(MISMATCHED_CLOSING_DELIMITER, 4, 1),
                                finding(UNEXPECTED_CLOSING_DELIMITER, 5, -1),
                                finding(MISSING_PREFIX_OPERAND, 8, 7))),
                Arguments.of("(< <A) > (,)",
                        List.of(finding(MISMATCHED_CLOSING_DELIMITER, 4, 2),
                                finding(MISMATCHED_CLOSING_DELIMITER, 4, 1),
                                finding(UNEXPECTED_CLOSING_DELIMITER, 5, -1),
                                finding(MISSING_PREFIX_OPERAND, 8, 7))),
                Arguments.of("<) A ) .> ( > ,)",
                        List.of(finding(MISMATCHED_CLOSING_DELIMITER, 1, 0),
                                finding(MISMATCHED_CLOSING_DELIMITER, 3, 0),
                                finding(MISSING_PREFIX_OPERAND, 5, 4),
                                finding(MISMATCHED_CLOSING_DELIMITER, 7, 6),
                                finding(MISSING_PREFIX_OPERAND, 9, 8))),
                Arguments.of("'<(A> <,> (;)",
                        List.of(finding(MISMATCHED_CLOSING_DELIMITER, 4, 2),
                                finding(MISSING_PREFIX_OPERAND, 7, 6),
                                finding(MISSING_PREFIX_OPERAND, 10, 9))),
                Arguments.of("<' #TYPE X .> >",
                        List.of(finding(UNSUPPORTED_SYNTAX, 2, -1),
                                finding(MISSING_PREFIX_OPERAND, 6, 5),
                                finding(UNEXPECTED_CLOSING_DELIMITER, 7, -1))),
                Arguments.of("(!X .) #TYPE X <;>",
                        List.of(finding(UNSUPPORTED_SYNTAX, 1, -1),
                                finding(MISSING_PREFIX_OPERAND, 4, 3),
                                finding(UNSUPPORTED_SYNTAX, 5, -1),
                                finding(MISSING_PREFIX_OPERAND, 10, 9))),
                Arguments.of("(<;>", List.of(finding(MISSING_PREFIX_OPERAND, 3, 2),
                        finding(MISSING_CLOSING_DELIMITER, 4, 0))),
                Arguments.of("<(;,", List.of(finding(MISSING_PREFIX_OPERAND, 4, 3),
                        finding(MISSING_CLOSING_DELIMITER, 4, 1),
                        finding(MISSING_CLOSING_DELIMITER, 4, 0))),
                Arguments.of("<)> (>) <.>", List.of(finding(MISMATCHED_CLOSING_DELIMITER, 1, 0),
                        finding(MISMATCHED_CLOSING_DELIMITER, 4, 3),
                        finding(MISSING_PREFIX_OPERAND, 8, 7))),
                Arguments.of("> #T X <.> )", List.of(finding(UNEXPECTED_CLOSING_DELIMITER, 0, -1),
                        finding(UNSUPPORTED_SYNTAX, 1, -1), finding(MISSING_PREFIX_OPERAND, 6, 5),
                        finding(UNEXPECTED_CLOSING_DELIMITER, 7, -1))),
                Arguments.of("<)> ') ", List.of(finding(MISMATCHED_CLOSING_DELIMITER, 1, 0),
                        finding(MISSING_PREFIX_OPERAND, 4, 3), finding(UNEXPECTED_CLOSING_DELIMITER, 4, -1))),
                Arguments.of("<) A", List.of(finding(MISMATCHED_CLOSING_DELIMITER, 1, 0),
                        finding(MISSING_CLOSING_DELIMITER, 3, 0))));
    }

    @ParameterizedTest
    @MethodSource("scenarios")
    void recoversAndRetainsExactProvenance(String source, List<Expected> expected) {
        var lexical = input(source);
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertFalse(result.hasLexicalErrors());
        assertTrue(result.hasSyntaxErrors());
        assertTrue(result.document().isEmpty());
        assertEquals(expected.size(), result.syntaxDiagnostics().size());
        for (int i = 0; i < expected.size(); i++) {
            var e = expected.get(i);
            var actual = result.syntaxDiagnostics().get(i);
            assertEquals(e.code(), actual.code(), "finding " + i);
            assertEquals(lexical.tokens().get(e.primary()).span(), actual.span(), "finding " + i);
            if (e.related() == -1) {
                assertTrue(actual.relatedSpan().isEmpty());
            } else {
                assertEquals(lexical.tokens().get(e.related()).span(), actual.relatedSpan().orElseThrow());
            }
        }
        assertEquals(result, parser.parse(lexical));
    }

    @Test
    void coordinatesSurviveCrLfAndSupplementaryCharactersAcrossRecovery() {
        var lexical = input("<\"😀\"\r\n .>\r\n(<A)\r\n%");
        var result = parser.parse(lexical);
        assertEquals(3, result.syntaxDiagnostics().size());
        var missing = result.syntaxDiagnostics().get(0);
        assertEquals(MISSING_PREFIX_OPERAND, missing.code());
        assertEquals(new SourcePosition(9, 2, 3), missing.span().start());
        assertEquals(new SourcePosition(8, 2, 2), missing.relatedSpan().orElseThrow().start());
        var mismatch = result.syntaxDiagnostics().get(1);
        assertEquals(MISMATCHED_CLOSING_DELIMITER, mismatch.code());
        assertEquals(new SourcePosition(15, 3, 4), mismatch.span().start());
        assertEquals(new SourcePosition(13, 3, 2), mismatch.relatedSpan().orElseThrow().start());
        var eof = result.syntaxDiagnostics().getLast();
        assertEquals(MISSING_PREFIX_OPERAND, eof.code());
        assertEquals(new SourcePosition(19, 4, 2), eof.span().start());
        assertEquals(0, eof.span().length());
    }

    @Test
    void diagnosedUnknownOperandIsNotDuplicatedAndLaterErrorsRemainVisible() {
        var lexical = input("<.[ ,> (;)");
        var result = parser.parse(lexical);
        assertTrue(result.hasLexicalErrors());
        assertEquals(1, lexical.diagnostics().size());
        assertSame(lexical.diagnostics().getFirst(), result.diagnostics().getFirst());
        assertEquals(List.of(MISSING_PREFIX_OPERAND, MISSING_PREFIX_OPERAND),
                result.syntaxDiagnostics().stream().map(f -> f.code()).toList());
        assertTrue(result.document().isEmpty());
    }

    @Test
    void depthAbortKeepsPreviousErrorsAndDoesNotInventEofCascades() {
        var lexical = input("<.> (" + "'".repeat(128) + "X > #T");
        var result = parser.parse(lexical);
        assertEquals(List.of(MISSING_PREFIX_OPERAND, NESTING_DEPTH_EXCEEDED),
                result.syntaxDiagnostics().stream().map(f -> f.code()).toList());
        assertTrue(result.document().isEmpty());
        assertSame(lexical, result.lexResult());
    }
}
