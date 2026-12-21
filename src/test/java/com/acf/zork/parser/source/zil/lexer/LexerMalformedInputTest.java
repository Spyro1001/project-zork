package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.zil.lexer.LexerAssertions.*;
import static com.acf.zork.parser.source.zil.lexer.TokenType.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LexerMalformedInputTest {
    private static Stream<Arguments> terminalErrors() {
        return Stream.of(
                Arguments.of("malformed/unterminated-string.zil", STRING, "\"first\nsecond",
                        DiagnosticCode.UNTERMINATED_STRING, "Expected closing quotation mark", 3, 7),
                Arguments.of("malformed/dangling-escape.zil", SYMBOL, "NAME\\",
                        DiagnosticCode.DANGLING_ESCAPE, "Expected character after escape", 2, 25),
                Arguments.of("malformed/incomplete-character.zil", CHARACTER, "!\\",
                        DiagnosticCode.INCOMPLETE_CHARACTER_LITERAL, "Expected character after literal prefix", 2, 22));
    }

    @ParameterizedTest
    @MethodSource("terminalErrors")
    void terminalErrorPreservesPrecedingTokensAndDiagnosesFullRawSpan(
            String fixture, TokenType type, String raw, DiagnosticCode code,
            String message, int endLine, int endColumn) {
        SourcePath path = LexerFixtures.path(fixture);
        String source = LexerFixtures.read(fixture);
        String newline = source.contains("\r\n") ? "\r\n" : source.contains("\r") ? "\r" : "\n";
        String spelling = raw.replace("\n", newline);
        LexResult result = new Lexer().lex(path, source);
        assertTokenSequence(result,
                expect(FORM_OPEN, "<"), expect(SYMBOL, "CONSTANT"), expect(SYMBOL, "TEST-OK"),
                expect(INTEGER, "7"), expect(FORM_CLOSE, ">"),
                expect(FORM_OPEN, "<"), expect(SYMBOL, "CONSTANT"), expect(SYMBOL, "TEST-BAD"),
                expect(type, spelling), expect(EOF, ""));
        var expectedSpan = new SourceSpan(path,
                new SourcePosition(source.indexOf(spelling), 2, 20),
                new SourcePosition(source.length(), endLine, endColumn));
        assertEquals(expectedSpan, result.tokens().get(8).span());
        assertEquals(List.of(new Diagnostic(code, message, expectedSpan)), result.diagnostics());
        assertTrue(result.hasErrors());
        assertEquals(DiagnosticSeverity.ERROR, result.diagnostics().getFirst().severity());
        assertSourceConservation(path, source, result);
    }

    @Test
    void recoversFromMultipleErrorsAndContinuesThroughValidDefinitions() {
        String fixture = "malformed/multiple-errors.zil";
        SourcePath path = LexerFixtures.path(fixture);
        String source = LexerFixtures.read(fixture);
        LexResult result = new Lexer().lex(path, source);
        assertTokenSequence(result,
                expect(UNKNOWN, "["), expect(FORM_OPEN, "<"), expect(SYMBOL, "CONSTANT"),
                expect(SYMBOL, "TEST-OK"), expect(INTEGER, "7"), expect(FORM_CLOSE, ">"),
                expect(FORM_OPEN, "<"), expect(SYMBOL, "CONSTANT"), expect(SYMBOL, "TEST-BAD"),
                expect(CHARACTER, "!\\é"), expect(FORM_CLOSE, ">"),
                expect(UNKNOWN, "😀"), expect(FORM_OPEN, "<"), expect(SYMBOL, "CONSTANT"),
                expect(SYMBOL, "TEST-LAST"), expect(INTEGER, "8"), expect(FORM_CLOSE, ">"),
                expect(UNKNOWN, "]"), expect(EOF, ""));
        assertEquals(List.of(
                diagnostic(path, source, "[", 1, 1, DiagnosticCode.UNKNOWN_CHARACTER, "Unrecognized character U+005B"),
                diagnostic(path, source, "!\\é", 2, 20, DiagnosticCode.INVALID_CHARACTER_LITERAL, "Expected ASCII character in literal"),
                diagnostic(path, source, "😀", 3, 1, DiagnosticCode.UNKNOWN_CHARACTER, "Unrecognized character U+1F600"),
                diagnostic(path, source, "]", 3, 25, DiagnosticCode.UNKNOWN_CHARACTER, "Unrecognized character U+005D")),
                result.diagnostics());
        assertEquals(List.of(result.tokens().get(0).span(), result.tokens().get(9).span(),
                        result.tokens().get(11).span(), result.tokens().get(17).span()),
                result.diagnostics().stream().map(Diagnostic::span).toList());
        assertTrue(result.hasErrors());
        assertSourceConservation(path, source, result);
    }

    private static Diagnostic diagnostic(SourcePath path, String source, String raw, int line, int column,
                                         DiagnosticCode code, String message) {
        int offset = source.indexOf(raw);
        return new Diagnostic(code, message, new SourceSpan(path,
                new SourcePosition(offset, line, column),
                new SourcePosition(offset + raw.length(), line, column + raw.length())));
    }

    private static Stream<Arguments> syntacticallyInvalidInputs() {
        return Stream.of(
                Arguments.of("<ROOM TEST-ROOM (DESC \"Test\")",
                        List.of(FORM_OPEN, SYMBOL, SYMBOL, LIST_OPEN, SYMBOL, STRING, LIST_CLOSE, EOF)),
                Arguments.of(">>>>))))",
                        List.of(FORM_CLOSE, FORM_CLOSE, FORM_CLOSE, FORM_CLOSE,
                                LIST_CLOSE, LIST_CLOSE, LIST_CLOSE, LIST_CLOSE, EOF)),
                Arguments.of("<FORM (X> )",
                        List.of(FORM_OPEN, SYMBOL, LIST_OPEN, SYMBOL, FORM_CLOSE, LIST_CLOSE, EOF)),
                Arguments.of(";<IGNORED (X)",
                        List.of(SEMICOLON, FORM_OPEN, SYMBOL, LIST_OPEN, SYMBOL, LIST_CLOSE, EOF)));
    }

    @ParameterizedTest
    @MethodSource("syntacticallyInvalidInputs")
    void leavesStructuralErrorsToParser(String source, List<TokenType> types) {
        var path = new SourcePath("syntactically-invalid.zil");
        LexResult result = new Lexer().lex(path, source);
        assertEquals(types, result.tokens().stream().map(Token::type).toList());
        assertTrue(result.diagnostics().isEmpty());
        assertSourceConservation(path, source, result);
    }
}
