package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.syntax.CorpusConservationChecks;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.syntax.Parser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CorpusDiagnosticTest {
    private static final SourcePath PATH = new SourcePath("synthetic.zil");

    @ParameterizedTest
    @EnumSource(DiagnosticCode.class)
    void everyLexicalCodeProjectedFromRealLexing(DiagnosticCode code) {
        String text = switch (code) {
            case UNKNOWN_CHARACTER -> "[";
            case UNTERMINATED_STRING -> "\"abc";
            case DANGLING_ESCAPE -> "A\\";
            case INCOMPLETE_CHARACTER_LITERAL -> "!\\";
            case INVALID_CHARACTER_LITERAL -> "!\\é";
        };
        var lexical = new Lexer().lex(PATH, text);
        var parsed = new Parser().parse(lexical);
        CorpusConservationChecks.check(PATH, text, lexical, lexical.tokens(), parsed);
        var actual = lexical.diagnostics().stream().filter(d -> d.code() == code).findFirst().orElseThrow();
        var projected = CorpusDiagnostic.from(actual);
        assertInstanceOf(CorpusDiagnostic.Lexical.class, projected);
        assertEquals(CorpusDiagnostic.Stage.LEXICAL, projected.stage());
        assertEquals(code, projected.code());
        assertEquals(code.severity(), projected.severity());
        assertEquals(actual.span(), projected.span());
        assertEquals(Optional.empty(), projected.relatedSpan());
        assertFalse(parsed.document().isPresent());
    }

    @ParameterizedTest
    @EnumSource(SyntaxDiagnosticCode.class)
    void everySyntaxCodeProjectedFromRealParsing(SyntaxDiagnosticCode code) {
        String text = switch (code) {
            case UNEXPECTED_CLOSING_DELIMITER -> ")";
            case MISMATCHED_CLOSING_DELIMITER -> "<A )";
            case MISSING_CLOSING_DELIMITER -> "<A";
            case MISSING_PREFIX_OPERAND -> "'";
            case UNSUPPORTED_SYNTAX -> "#42 X";
            case MISSING_TYPE_DESIGNATOR -> "#";
            case MISSING_TYPED_OPERAND -> "#T";
            case NESTING_DEPTH_EXCEEDED -> "'".repeat(129) + "A";
        };
        var lexical = new Lexer().lex(PATH, text);
        var parsed = new Parser().parse(lexical);
        CorpusConservationChecks.check(PATH, text, lexical, lexical.tokens(), parsed);
        var actual = parsed.syntaxDiagnostics().stream().filter(d -> d.code() == code).findFirst().orElseThrow();
        var projected = CorpusDiagnostic.from(actual);
        assertInstanceOf(CorpusDiagnostic.Syntax.class, projected);
        assertEquals(CorpusDiagnostic.Stage.SYNTAX, projected.stage());
        assertEquals(code, projected.code());
        assertEquals(code.severity(), projected.severity());
        assertEquals(actual.span(), projected.span());
        assertEquals(actual.relatedSpan(), projected.relatedSpan());
        assertFalse(parsed.document().isPresent());
    }

    @Test
    void equalSpansPreserveStageEmissionOrderAndDuplicateOccurrences() {
        var tokens = new Lexer().lex(PATH, "A").tokens();
        var span = tokens.getFirst().span();
        var lexical1 = new Diagnostic(DiagnosticCode.INVALID_CHARACTER_LITERAL, "z", span);
        var lexical2 = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "a", span);
        var syntax1 = new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX, "z", span);
        var syntax2 = new SyntaxDiagnostic(SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER, "a", span,
                Optional.of(span));
        var lexical = new LexResult(tokens, List.of(lexical1, lexical2, lexical2));
        var parsed = new ParseResult(lexical, Optional.empty(), List.of(syntax1, syntax2, syntax2));
        CorpusConservationChecks.check(PATH, "A", lexical, tokens, parsed);
        var result = parsed.diagnostics().stream().map(CorpusDiagnostic::from).toList();
        assertEquals(List.of(DiagnosticCode.INVALID_CHARACTER_LITERAL, DiagnosticCode.UNKNOWN_CHARACTER,
                DiagnosticCode.UNKNOWN_CHARACTER, SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX,
                SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER,
                SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER),
                result.stream().map(CorpusDiagnostic::code).toList());
        assertEquals(6, result.size());
        assertEquals(Optional.of(span), result.getLast().relatedSpan());
        assertEquals(DiagnosticSeverity.ERROR, result.getFirst().severity());
    }

    @Test
    void projectionDoesNotRetainMessageEvenInRecordToString() {
        var span = new Lexer().lex(PATH, "A").tokens().getFirst().span();
        var lexical = CorpusDiagnostic.from(new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER,
                CorpusSyntheticFixtures.SENTINEL, span));
        var syntax = CorpusDiagnostic.from(new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX,
                CorpusSyntheticFixtures.SENTINEL, span));
        assertFalse(lexical.toString().contains(CorpusSyntheticFixtures.SENTINEL));
        assertFalse(syntax.toString().contains(CorpusSyntheticFixtures.SENTINEL));
    }
}
