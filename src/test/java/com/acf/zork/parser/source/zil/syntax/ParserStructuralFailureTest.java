package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserStructuralFailureTest {
    private final Parser parser = new Parser();

    @ParameterizedTest
    @ValueSource(strings = {">", ")", "> )", ") > >"})
    void reportsEveryStrayTopLevelCloser(String source) {
        var lexical = input(source);
        var result = parser.parse(lexical);
        assertTrue(result.hasSyntaxErrors());
        assertFalse(result.hasLexicalErrors());
        assertTrue(result.document().isEmpty());
        assertSame(lexical, result.lexResult());
        assertEquals(lexical.tokens().size() - 1, result.syntaxDiagnostics().size());
        for (int i = 0; i < result.syntaxDiagnostics().size(); i++) {
            var finding = result.syntaxDiagnostics().get(i);
            assertEquals(SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER, finding.code());
            assertEquals(lexical.tokens().get(i).span(), finding.span());
            assertTrue(finding.relatedSpan().isEmpty());
        }
    }

    static Stream<Arguments> mismatches() {
        return Stream.of(
                Arguments.of("<)>", 0, 1),
                Arguments.of("(>)", 0, 1),
                Arguments.of("<A)>", 0, 2),
                Arguments.of("(A>)", 0, 2),
                Arguments.of("<(A>", 1, 3),
                Arguments.of("(<A)", 1, 3),
                Arguments.of("<() )> <AFTER>", 0, 4),
                Arguments.of("(< > >) <AFTER>", 0, 5));
    }

    @ParameterizedTest
    @MethodSource("mismatches")
    void reportsWrongCloserAndInnermostOpeningThenSynchronizes(String source, int opening, int wrong) {
        var lexical = input(source);
        var diagnostic = onlySyntaxFailure(lexical, SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER);
        assertEquals(span(wrong, wrong + 1), diagnostic.span());
        assertEquals(span(opening, opening + 1), diagnostic.relatedSpan().orElseThrow());
        assertTrue(diagnostic.message().contains("Expected"));
    }

    static Stream<Arguments> missingClosers() {
        return Stream.of(
                Arguments.of("<", List.of(0)),
                Arguments.of("(", List.of(0)),
                Arguments.of("<A", List.of(0)),
                Arguments.of("(A", List.of(0)),
                Arguments.of("<(A", List.of(1, 0)),
                Arguments.of("(<A", List.of(1, 0)),
                Arguments.of("<(A)", List.of(0)),
                Arguments.of("(<A> ", List.of(0)));
    }

    @ParameterizedTest
    @MethodSource("missingClosers")
    void reportsMissingCloserAtEofWithoutInventingToken(String source, List<Integer> openings) {
        var lexical = input(source);
        var result = parser.parse(lexical);
        assertTrue(result.document().isEmpty());
        assertSame(lexical, result.lexResult());
        assertEquals(openings.size(), result.syntaxDiagnostics().size());
        for (int i = 0; i < openings.size(); i++) {
            var diagnostic = result.syntaxDiagnostics().get(i);
            int opening = openings.get(i);
            assertEquals(SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER, diagnostic.code());
            assertEquals(lexical.tokens().getLast().span(), diagnostic.span());
            assertEquals(0, diagnostic.span().length());
            assertEquals(span(opening, opening + 1), diagnostic.relatedSpan().orElseThrow());
        }
    }

    static Stream<Arguments> readerConstructs() {
        return Stream.of("!", "#")
                .flatMap(marker -> Stream.of(
                        Arguments.of(marker + "X <AFTER>", 0),
                        Arguments.of("<A " + marker + "(B)>", 3)));
    }

    @ParameterizedTest
    @MethodSource("readerConstructs")
    void rejectsUnsupportedReaderMarkerWithoutGuessingOperand(String source, int offset) {
        var lexical = input(source);
        assertFalse(lexical.hasErrors());
        var diagnostic = onlySyntaxFailure(lexical, SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX);
        assertEquals(span(offset, offset + 1), diagnostic.span());
        assertTrue(diagnostic.relatedSpan().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"!X", "! <A>", "!'(A)", "#TYPE <A>"})
    void doesNotGuessAtContextualReaderSemantics(String source) {
        var lexical = input(source);
        var diagnostic = onlySyntaxFailure(lexical, SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX);
        assertEquals(lexical.tokens().getFirst().span(), diagnostic.span());
    }

    @ParameterizedTest
    @ValueSource(strings = {"[", "<A [ B>", "(] A)", "\"unclosed", "FOO\\",
            "!\\", "!\\é", "!\\😀"})
    void preservesLexicalErrorsWithoutPublishingDocumentOrDuplicatingFindings(String source) {
        var lexical = input(source);
        assertTrue(lexical.hasErrors());
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertTrue(result.hasLexicalErrors());
        assertFalse(result.hasSyntaxErrors());
        assertTrue(result.document().isEmpty());
        assertEquals(lexical.diagnostics(), result.diagnostics());
    }

    @Test
    void continuesPastDiagnosedUnknownAndFindsLaterMismatch() {
        var lexical = input("<[ A)> <AFTER>");
        var result = parser.parse(lexical);
        assertTrue(result.hasLexicalErrors());
        assertTrue(result.hasSyntaxErrors());
        assertTrue(result.document().isEmpty());
        assertEquals(2, result.diagnostics().size());
        assertSame(lexical.diagnostics().getFirst(), result.diagnostics().getFirst());
        assertEquals(SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER,
                result.syntaxDiagnostics().getFirst().code());
        assertEquals(span(4, 5), result.syntaxDiagnostics().getFirst().span());
    }

    @Test
    void continuesAfterMalformedAtomicTokenAndFindsMissingCloser() {
        var lexical = input("(\"unterminated");
        var result = parser.parse(lexical);
        assertEquals(DiagnosticCode.UNTERMINATED_STRING, lexical.diagnostics().getFirst().code());
        assertEquals(SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER,
                result.syntaxDiagnostics().getFirst().code());
        assertTrue(result.document().isEmpty());
        assertEquals(2, result.diagnostics().size());
    }

    @Test
    void reportsSyntheticUnknownWithoutLexicalError() {
        var lexical = stream(token(TokenType.UNKNOWN, 0), token(TokenType.EOF, 1));
        var finding = onlySyntaxFailure(lexical, SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX);
        assertEquals(span(0, 1), finding.span());
    }

    @Test
    void unrelatedLexicalFindingDoesNotExcuseSyntheticUnknown() {
        var lexical = new LexResult(List.of(token(TokenType.UNKNOWN, 0), token(TokenType.EOF, 1)),
                List.of(lexical("unrelated", 1, 1)));
        var result = parser.parse(lexical);
        assertEquals(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX, result.syntaxDiagnostics().getFirst().code());
        assertTrue(result.hasLexicalErrors());
        assertTrue(result.document().isEmpty());
    }

    @Test
    void retainsPriorFindingsAndContinuesAfterAncestorMismatch() {
        var lexical = input("> A ) <(B> ) >");
        var result = parser.parse(lexical);
        assertEquals(List.of(SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER,
                        SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER,
                        SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER,
                        SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER,
                        SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER),
                result.syntaxDiagnostics().stream().map(f -> f.code()).toList());
        assertTrue(result.document().isEmpty());
    }

    private SyntaxDiagnostic onlySyntaxFailure(
            LexResult lexical, SyntaxDiagnosticCode code) {
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertFalse(result.hasLexicalErrors());
        assertTrue(result.hasSyntaxErrors());
        assertTrue(result.hasErrors());
        assertTrue(result.document().isEmpty());
        assertEquals(1, result.syntaxDiagnostics().size());
        var diagnostic = result.syntaxDiagnostics().getFirst();
        assertEquals(code, diagnostic.code());
        return diagnostic;
    }
}
