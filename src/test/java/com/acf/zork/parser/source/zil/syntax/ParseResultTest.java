package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class ParseResultTest {
    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\r\n\t"})
    void cleanEmptyInputRetainsDocumentAndLexicalResult(String source) {
        var input = input(source);
        var document = emptyDocument(input);
        var result = new ParseResult(input, Optional.of(document), List.of());
        assertSame(input, result.lexResult());
        assertSame(document, result.document().orElseThrow());
        assertFalse(result.hasErrors());
        assertFalse(result.hasLexicalErrors());
        assertFalse(result.hasSyntaxErrors());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void cleanNonemptyDocumentRetainsOriginalTokensAndValueEquality() {
        var input = input("X");
        var document = new SyntaxDocument(List.of(new AtomNode(input.tokens().getFirst())), input.tokens().getLast());
        var result = new ParseResult(input, Optional.of(document), List.of());
        assertSame(input.tokens().getFirst(), ((AtomNode) result.document().orElseThrow().expressions().getFirst()).token());
        var equal = new ParseResult(input, Optional.of(document), List.of());
        assertEquals(equal, result);
        assertEquals(equal.hashCode(), result.hashCode());
    }

    @ParameterizedTest
    @EnumSource(DiagnosticCode.class)
    void preservesLexicalFailuresAndProhibitsDocument(DiagnosticCode code) {
        var diagnostic = new Diagnostic(code, "lexical finding", span(0, 0));
        var input = new LexResult(input("").tokens(), List.of(diagnostic));
        var result = new ParseResult(input, Optional.empty(), List.of());
        assertTrue(result.hasLexicalErrors());
        assertFalse(result.hasSyntaxErrors());
        assertTrue(result.hasErrors());
        assertTrue(result.document().isEmpty());
        assertSame(diagnostic, result.diagnostics().getFirst());
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input, Optional.of(emptyDocument(input)), List.of()));
    }

    @ParameterizedTest
    @EnumSource(SyntaxDiagnosticCode.class)
    void preservesSyntaxFailuresAndProhibitsDocument(SyntaxDiagnosticCode code) {
        var input = input("");
        var diagnostic = new SyntaxDiagnostic(code, "syntax finding", span(0, 0));
        var result = new ParseResult(input, Optional.empty(), List.of(diagnostic));
        assertFalse(result.hasLexicalErrors());
        assertTrue(result.hasSyntaxErrors());
        assertTrue(result.hasErrors());
        assertTrue(result.document().isEmpty());
        assertSame(diagnostic, result.syntaxDiagnostics().getFirst());
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input, Optional.of(emptyDocument(input)), List.of(diagnostic)));
    }

    @Test
    void retainsBothErrorStages() {
        var input = input("[ >");
        var finding = syntax("unsupported or misplaced token", 2, 3);
        var result = new ParseResult(input, Optional.empty(), List.of(finding));
        assertTrue(result.hasLexicalErrors());
        assertTrue(result.hasSyntaxErrors());
        assertTrue(result.hasErrors());
        assertSame(input, result.lexResult());
        assertEquals(2, result.diagnostics().size());
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input, Optional.of(emptyDocument(input)), List.of(finding)));
    }

    @Test
    void rejectsMissingDocumentForCleanInput() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input(""), Optional.empty(), List.of()));
    }

    @Test
    void rejectsDocumentWithDifferentEofPosition() {
        var input = input(" ");
        var wrong = emptyDocument(input("  "));
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input, Optional.of(wrong), List.of()));
    }

    @Test
    void rejectsDocumentFromDifferentSource() {
        var wrong = new SyntaxDocument(List.of(), token(OTHER, TokenType.EOF, "", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input(""), Optional.of(wrong), List.of()));
    }

    @Test
    void rejectsNullComponentsAndDiagnosticElements() {
        var input = input("");
        var document = Optional.of(emptyDocument(input));
        assertThrows(NullPointerException.class, () -> new ParseResult(null, document, List.of()));
        assertThrows(NullPointerException.class, () -> new ParseResult(input, null, List.of()));
        assertThrows(NullPointerException.class, () -> new ParseResult(input, document, null));
        assertThrows(NullPointerException.class,
                () -> new ParseResult(input, document, Arrays.asList((SyntaxDiagnostic) null)));
    }

    @Test
    void rejectsForeignPrimaryDiagnostic() {
        var foreign = new SourceSpan(OTHER, position(0), position(0));
        var diagnostic = new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX, "foreign", foreign);
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input(""), Optional.empty(), List.of(diagnostic)));
    }

    @Test
    void rejectsPrimarySpanBeyondEof() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input("X"), Optional.empty(), List.of(syntax("out of range", 1, 2))));
    }

    @Test
    void rejectsRelatedSpanBeyondEof() {
        var diagnostic = new SyntaxDiagnostic(SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER,
                "out of range", span(1, 1), Optional.of(span(2, 3)));
        assertThrows(IllegalArgumentException.class,
                () -> new ParseResult(input("X"), Optional.empty(), List.of(diagnostic)));
    }

    @Test
    void acceptsRelatedOpeningAndEofPrimary() {
        var input = input("<");
        var diagnostic = new SyntaxDiagnostic(SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER,
                "missing >", input.tokens().getLast().span(), Optional.of(input.tokens().getFirst().span()));
        var result = new ParseResult(input, Optional.empty(), List.of(diagnostic));
        assertSame(diagnostic, result.syntaxDiagnostics().getFirst());
        assertEquals(0, diagnostic.span().length());
        assertEquals(span(0, 1), diagnostic.relatedSpan().orElseThrow());
    }
}
