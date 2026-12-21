package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.zil.lexer.LexerAssertions.*;
import static com.acf.zork.parser.source.zil.lexer.TokenType.*;
import static org.junit.jupiter.api.Assertions.*;

// A generous termination safeguard, not a throughput target.
@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LexerBoundaryTest {
    private static final SourcePath PATH = new SourcePath("boundary.zil");

    private static Stream<Arguments> largeAtoms() {
        return Stream.of(
                Arguments.of(SYMBOL, "S".repeat(10_000)),
                Arguments.of(INTEGER, "9".repeat(10_000)),
                Arguments.of(STRING, "\"" + "x".repeat(100_000) + "\""));
    }

    @ParameterizedTest
    @MethodSource("largeAtoms")
    void preservesLargeAtomsWithoutTruncationOrNumericConversion(TokenType type, String raw) {
        String source = raw + ">";
        LexResult result = new Lexer().lex(PATH, source);
        assertTokenSequence(result, expect(type, raw), expect(FORM_CLOSE, ">"), expect(EOF, ""));
        assertTrue(result.diagnostics().isEmpty());
        assertSourceConservation(PATH, source, result);
    }

    @Test
    void handlesLongWhitespaceRun() {
        String source = " ".repeat(100_000);
        LexResult result = new Lexer().lex(PATH, source);
        assertTokenSequence(result, expect(EOF, ""));
        assertTrue(result.diagnostics().isEmpty());
        assertSourceConservation(PATH, source, result);
    }

    @Test
    void handlesDeepUnbalancedDelimitersWithoutRecursiveParsing() {
        String source = "<".repeat(10_000);
        LexResult result = new Lexer().lex(PATH, source);
        assertEquals(10_001, result.tokens().size());
        assertTrue(result.tokens().subList(0, 10_000).stream().allMatch(token -> token.type() == FORM_OPEN));
        assertTrue(result.diagnostics().isEmpty());
        assertSourceConservation(PATH, source, result);
    }

    @Test
    void handlesRepeatedSourceExpressions() {
        String source = "<CONSTANT TEST-NUMBER 42>\n".repeat(1_000);
        LexResult result = new Lexer().lex(PATH, source);
        assertEquals(5_001, result.tokens().size());
        for (int i = 0; i < 1_000; i++) {
            int start = 5 * i;
            assertEquals(FORM_OPEN, result.tokens().get(start).type());
            assertEquals(SYMBOL, result.tokens().get(start + 1).type());
            assertEquals("CONSTANT", result.tokens().get(start + 1).lexeme());
            assertEquals(SYMBOL, result.tokens().get(start + 2).type());
            assertEquals("TEST-NUMBER", result.tokens().get(start + 2).lexeme());
            assertEquals(INTEGER, result.tokens().get(start + 3).type());
            assertEquals("42", result.tokens().get(start + 3).lexeme());
            assertEquals(FORM_CLOSE, result.tokens().get(start + 4).type());
        }
        assertTrue(result.diagnostics().isEmpty());
        assertSourceConservation(PATH, source, result);
    }

    @Test
    void handlesTenThousandPhysicalLines() {
        String source = "A\r\n".repeat(10_000);
        LexResult result = new Lexer().lex(PATH, source);
        assertEquals(10_001, result.tokens().size());
        assertTrue(result.tokens().subList(0, 10_000).stream().allMatch(token -> token.type() == SYMBOL));
        assertEquals(new SourcePosition(30_000, 10_001, 1), result.tokens().getLast().span().start());
        assertTrue(result.diagnostics().isEmpty());
        assertSourceConservation(PATH, source, result);
    }

    @Test
    void longUnterminatedStringRetainsAllInputAndTerminates() {
        String source = "\"" + "x".repeat(100_000) + "\\";
        LexResult result = new Lexer().lex(PATH, source);
        assertTokenSequence(result, expect(STRING, source), expect(EOF, ""));
        assertTrue(result.hasErrors());
        assertEquals(1, result.diagnostics().size());
        assertEquals(DiagnosticCode.UNTERMINATED_STRING, result.diagnostics().getFirst().code());
        assertEquals(result.tokens().getFirst().span(), result.diagnostics().getFirst().span());
        assertSourceConservation(PATH, source, result);
    }
}
