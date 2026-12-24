package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static org.junit.jupiter.api.Assertions.*;

class ParserMissingOperandTest {
    private final Parser parser = new Parser();

    static Stream<Arguments> dangling() {
        return Stream.of(",", ".", "'", ";", "%", "%%", "!,", "!.", "',.",
                        ";'%,", "%!,")
                .flatMap(chain -> Stream.of(
                        Arguments.of(chain, "", "", 1),
                        Arguments.of(chain, "<", ">", 1),
                        Arguments.of(chain, "(", ")", 1),
                        Arguments.of(chain, "<(", ">", 2),
                        Arguments.of(chain, "(<", ")", 2),
                        Arguments.of(chain, "<(", "", 3)));
    }

    @ParameterizedTest
    @MethodSource("dangling")
    void diagnosesInnermostUnresolvedMarkerAndLeavesBoundaryToOwner(
            String chain, String open, String close, int findingCount) {
        var lexical = input(open + chain + "\r\n" + close);
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertTrue(result.document().isEmpty());
        assertFalse(result.hasLexicalErrors());
        assertEquals(findingCount, result.syntaxDiagnostics().size());
        var missing = result.syntaxDiagnostics().getFirst();
        assertEquals(MISSING_PREFIX_OPERAND, missing.code());
        int boundaryIndex = open.length() + chain.length();
        assertEquals(lexical.tokens().get(boundaryIndex).span(), missing.span());
        assertEquals(lexical.tokens().get(boundaryIndex - 1).span(), missing.relatedSpan().orElseThrow());
        if (findingCount == 2) {
            assertEquals(MISMATCHED_CLOSING_DELIMITER, result.syntaxDiagnostics().get(1).code());
            assertEquals(lexical.tokens().get(1).span(),
                    result.syntaxDiagnostics().get(1).relatedSpan().orElseThrow());
            assertEquals(missing.span(), result.syntaxDiagnostics().get(1).span());
        } else if (findingCount == 3) {
            assertEquals(List.of(MISSING_PREFIX_OPERAND, MISSING_CLOSING_DELIMITER,
                            MISSING_CLOSING_DELIMITER),
                    result.syntaxDiagnostics().stream().map(f -> f.code()).toList());
            assertEquals(lexical.tokens().get(1).span(),
                    result.syntaxDiagnostics().get(1).relatedSpan().orElseThrow());
            assertEquals(lexical.tokens().getFirst().span(),
                    result.syntaxDiagnostics().get(2).relatedSpan().orElseThrow());
        }
        assertEquals(result, parser.parse(lexical));
    }
}
