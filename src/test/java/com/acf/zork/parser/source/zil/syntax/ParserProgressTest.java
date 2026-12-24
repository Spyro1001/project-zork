package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserProgressTest {
    private final Parser parser = new Parser();

    @ParameterizedTest
    @ValueSource(strings = {"<", "("})
    void iteratesTenThousandSiblingAtomsWithoutRecursingHorizontally(String opening) {
        String closing = opening.equals("<") ? ">" : ")";
        var lexical = input(opening + "A ".repeat(10_000) + closing);
        var document = parser.parse(lexical).document().orElseThrow();
        var root = (CompoundNode) document.expressions().getFirst();
        assertEquals(10_000, root.children().size());
        assertSame(lexical.tokens().get(1), ((AtomNode) root.children().getFirst()).token());
        assertSame(lexical.tokens().get(10_000), ((AtomNode) root.children().getLast()).token());
        assertSame(lexical.tokens().get(10_001), root.closing());
    }

    @ParameterizedTest
    @ValueSource(strings = {"<>", "()", "<(A)>", "42 "})
    void iteratesTenThousandTopLevelExpressions(String expression) {
        var lexical = input(expression.repeat(10_000));
        var result = parser.parse(lexical);
        assertFalse(result.hasErrors());
        assertEquals(10_000, result.document().orElseThrow().expressions().size());
        assertSame(lexical.tokens().getLast(), result.document().orElseThrow().eof());
    }

    @ParameterizedTest
    @ValueSource(strings = {">", ")"})
    void progressesThroughTenThousandRecoverableClosers(String closer) {
        var result = parser.parse(input(closer.repeat(10_000)));
        assertEquals(10_000, result.syntaxDiagnostics().size());
        assertEquals(9999, result.syntaxDiagnostics().getLast().span().start().offset());
        assertTrue(result.document().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"[", "😀"})
    void progressesThroughTenThousandUnknownTokensWithoutDuplicateDiagnostics(String unknown) {
        var result = parser.parse(input(unknown.repeat(10_000) + ">"));
        assertEquals(10_000, result.lexResult().diagnostics().size());
        assertEquals(1, result.syntaxDiagnostics().size());
        assertEquals(SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER,
                result.syntaxDiagnostics().getFirst().code());
        assertEquals(10_000 * unknown.length(), result.syntaxDiagnostics().getFirst().span().start().offset());
    }

    @Test
    void drainsLargeFatalTailWithoutAdditionalGrammarRecursion() {
        var lexical = input("<".repeat(129) + "<".repeat(100_000));
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertTrue(result.document().isEmpty());
        assertEquals(1, result.syntaxDiagnostics().size());
        assertEquals(SyntaxDiagnosticCode.NESTING_DEPTH_EXCEEDED,
                result.syntaxDiagnostics().getFirst().code());
    }

    @Test
    void seededMixedTokenSequencesAlwaysTerminateAndPreserveInput() {
        var random = new Random(42L);
        String[] fragments = {"A ", "42 ", "<", ">", "(", ")", "[", "!", "\"a;<>\"", " ",
                "'",";","!\\A"};
        for (int sample = 0; sample < 1_000; sample++) {
            var source = new StringBuilder();
            int size = random.nextInt(65);
            for (int i = 0; i < size; i++) {
                source.append(fragments[random.nextInt(fragments.length)]);
            }
            var lexical = input(source.toString());
            var result = parser.parse(lexical);
            assertSame(lexical, result.lexResult());
            assertEquals(!result.hasErrors(), result.document().isPresent());
            assertEquals(result, parser.parse(lexical));
        }
    }
}
