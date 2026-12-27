package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.diagnostic.DiagnosticCode.*;
import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static org.junit.jupiter.api.Assertions.*;

class ParserTypedMalformedTest {
    static Stream<Arguments> cases() {
        return Stream.of(
                Arguments.of("#", List.of(new Finding(MISSING_TYPE_DESIGNATOR, 1, 0, 0, 1))),
                Arguments.of("#T", List.of(new Finding(MISSING_TYPED_OPERAND, 2, 0, 0, 1))),
                Arguments.of("#TYPE42", List.of(new Finding(MISSING_TYPED_OPERAND, 7, 0, 0, 1))),
                Arguments.of("<#>", List.of(new Finding(MISSING_TYPE_DESIGNATOR, 2, 1, 1, 1))),
                Arguments.of("(#T)", List.of(new Finding(MISSING_TYPED_OPERAND, 3, 1, 1, 1))),
                Arguments.of("#123", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 3, 0, 1))),
                Arguments.of("<A #(B)>", List.of(new Finding(UNSUPPORTED_SYNTAX, 4, 1, 3, 1))),
                Arguments.of("#42 X", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 2, 0, 1))),
                Arguments.of("#-42 X", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 3, 0, 1))),
                Arguments.of("#\"T\" X", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 3, 0, 1))),
                Arguments.of("#!\\A X", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 3, 0, 1))),
                Arguments.of("#(T) X", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 1, 0, 1))),
                Arguments.of("#<T> X", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 1, 0, 1))),
                Arguments.of("#'T X", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 1, 0, 1))),
                Arguments.of("#;A T X", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 1, 0, 1))),
                Arguments.of("#T ;A X", List.of(new Finding(UNSUPPORTED_SYNTAX, 3, 1))),
                Arguments.of("!#T X", List.of(new Finding(UNSUPPORTED_SYNTAX, 0, 1))),
                Arguments.of("#T ' ", List.of(new Finding(MISSING_PREFIX_OPERAND, 5, 0, 3, 1))),
                Arguments.of("'#T", List.of(new Finding(MISSING_TYPED_OPERAND, 3, 0, 1, 1))),
                Arguments.of("#T #U", List.of(new Finding(MISSING_TYPED_OPERAND, 5, 0, 3, 1))),
                Arguments.of("#T #", List.of(new Finding(MISSING_TYPE_DESIGNATOR, 4, 0, 3, 1))),
                Arguments.of("<#T", List.of(new Finding(MISSING_TYPED_OPERAND, 3, 0, 1, 1),
                        new Finding(MISSING_CLOSING_DELIMITER, 3, 0, 0, 1))),
                Arguments.of("<(#T> <#>", List.of(new Finding(MISSING_TYPED_OPERAND, 4, 1, 2, 1),
                        new Finding(MISMATCHED_CLOSING_DELIMITER, 4, 1, 1, 1),
                        new Finding(MISSING_TYPE_DESIGNATOR, 8, 1, 7, 1))),
                Arguments.of("<#(A)> <#T>", List.of(new Finding(UNSUPPORTED_SYNTAX, 2, 1, 1, 1),
                        new Finding(MISSING_TYPED_OPERAND, 10, 1, 8, 1))),
                Arguments.of("#[ A", List.of(new Finding(UNKNOWN_CHARACTER, 1, 1))),
                Arguments.of("#T [ A", List.of(new Finding(UNKNOWN_CHARACTER, 3, 1))),
                Arguments.of("#T {A}", List.of(new Finding(UNKNOWN_CHARACTER, 3, 1),
                        new Finding(UNKNOWN_CHARACTER, 5, 1))),
                Arguments.of("#8{A}", List.of(new Finding(UNSUPPORTED_SYNTAX, 1, 1, 0, 1),
                        new Finding(UNKNOWN_CHARACTER, 2, 1), new Finding(UNKNOWN_CHARACTER, 4, 1))),
                Arguments.of("#T \"abc", List.of(new Finding(UNTERMINATED_STRING, 3, 4))),
                Arguments.of("#T\\", List.of(new Finding(DANGLING_ESCAPE, 1, 2),
                        new Finding(MISSING_TYPED_OPERAND, 3, 0, 0, 1))),
                Arguments.of("#T\r\n", List.of(new Finding(MISSING_TYPED_OPERAND, 4, 0, 0, 1)))
        );
    }

    @Test
    void unknownDesignatorWithoutMatchingLexicalFindingRemainsUnsupported() {
        var source = ParserTestInputs.input("#[ A");
        var lexical = new com.acf.zork.parser.source.zil.lexer.LexResult(source.tokens(), List.of());
        var result = new Parser().parse(lexical);
        assertTrue(result.document().isEmpty());
        assertSame(lexical, result.lexResult());
        assertEquals(1, result.syntaxDiagnostics().size());
        assertEquals(UNSUPPORTED_SYNTAX, result.syntaxDiagnostics().getFirst().code());
        assertEquals(source.tokens().get(1).span(), result.syntaxDiagnostics().getFirst().span());
    }

    @ParameterizedTest
    @MethodSource("cases")
    void exactDiagnosticsAndRecoveryRemainDeterministic(String source, List<Finding> findings) {
        var input = synthetic("typed-malformed", source);
        var lexical = input.lex();
        var parser = new Parser();
        var expected = parser.parse(lexical);
        assertFailure(input, lexical, List.copyOf(lexical.tokens()), expected);
        assertFindings(input, expected, findings);
        assertEquals(expected, parser.parse(input.lex()));
        assertFalse(parser.parse(synthetic("valid-after", "#T A").lex()).hasErrors());
    }
}
