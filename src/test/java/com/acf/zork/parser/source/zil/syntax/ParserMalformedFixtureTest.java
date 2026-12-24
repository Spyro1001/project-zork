package com.acf.zork.parser.source.zil.syntax;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.diagnostic.DiagnosticCode.*;
import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static org.junit.jupiter.api.Assertions.*;

class ParserMalformedFixtureTest {
    record Case(String name, List<Finding> findings) {
        Input input() {
            return fixture("syntax/malformed/" + name + ".zil");
        }
    }

    /** Offsets refer to the authored LF resources, including zero-width EOF. */
    static Stream<Case> cases() {
        return Stream.of(
                new Case("ancestor-recovery", List.of(
                        new Finding(MISMATCHED_CLOSING_DELIMITER, 22, 1, 20, 1),
                        new Finding(MISSING_PREFIX_OPERAND, 32, 1, 31, 1))),
                new Case("unowned-closer", List.of(
                        new Finding(MISMATCHED_CLOSING_DELIMITER, 9, 1, 0, 1),
                        new Finding(UNEXPECTED_CLOSING_DELIMITER, 27, 1),
                        new Finding(MISSING_PREFIX_OPERAND, 35, 1, 34, 1))),
                new Case("eof-nesting", List.of(
                        new Finding(MISSING_PREFIX_OPERAND, 26, 0, 25, 1),
                        new Finding(MISSING_CLOSING_DELIMITER, 26, 0, 24, 1),
                        new Finding(MISSING_CLOSING_DELIMITER, 26, 0, 17, 1),
                        new Finding(MISSING_CLOSING_DELIMITER, 26, 0, 10, 1))),
                new Case("reader-context", List.of(
                        new Finding(UNSUPPORTED_SYNTAX, 6, 1),
                        new Finding(UNSUPPORTED_SYNTAX, 17, 1),
                        new Finding(UNSUPPORTED_SYNTAX, 34, 1),
                        new Finding(MISSING_PREFIX_OPERAND, 46, 1, 45, 1))),
                new Case("mixed-lexical", List.of(
                        new Finding(UNKNOWN_CHARACTER, 16, 1),
                        new Finding(MISSING_PREFIX_OPERAND, 27, 1, 26, 1))),
                new Case("suppressed-malformed", List.of(
                        new Finding(MISMATCHED_CLOSING_DELIMITER, 11, 1, 9, 1),
                        new Finding(MISSING_PREFIX_OPERAND, 27, 0, 25, 1))),
                new Case("stray-boundary", List.of(
                        new Finding(UNEXPECTED_CLOSING_DELIMITER, 0, 1),
                        new Finding(UNEXPECTED_CLOSING_DELIMITER, 9, 1))),
                new Case("unterminated-text", List.of(
                        new Finding(UNTERMINATED_STRING, 12, 11),
                        new Finding(MISSING_CLOSING_DELIMITER, 23, 0, 7, 1))));
    }

    @ParameterizedTest
    @MethodSource("cases")
    void matchesIndependentOrderedDiagnosticsAndRetainsStream(Case test) {
        var input = test.input();
        var lexical = input.lex();
        var snapshot = new ArrayList<>(lexical.tokens());
        var parser = new Parser();
        var result = parser.parse(lexical);
        assertFailure(input, lexical, snapshot, result);
        assertFindings(input, result, test.findings());
        assertEquals(result, parser.parse(lexical));
        assertEquals(result, new Parser().parse(input.lex()));
    }

    @ParameterizedTest
    @MethodSource("cases")
    void newlineConversionMovesOnlyPhysicalOffsets(Case test) {
        var original = test.input();
        var changed = original.withSource(original.source().replace("\n", "\r\n"));
        var lexical = changed.lex();
        var actual = new Parser().parse(lexical);
        assertFailure(changed, lexical, new ArrayList<>(lexical.tokens()), actual);
        List<Finding> shifted = test.findings().stream().map(f -> {
            int start = shiftedOffset(original.source(), f.offset());
            int end = shiftedOffset(original.source(), f.offset() + f.length());
            Integer related = f.relatedOffset() == null ? null
                    : shiftedOffset(original.source(), f.relatedOffset());
            int relatedLength = related == null ? 0
                    : shiftedOffset(original.source(), f.relatedOffset() + f.relatedLength()) - related;
            return new Finding(f.code(), start, end - start, related, relatedLength);
        }).toList();
        assertFindings(changed, actual, shifted);
    }

    private static int shiftedOffset(String source, int offset) {
        return offset + (int) source.substring(0, offset).chars().filter(c -> c == '\n').count();
    }
}
