package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static com.acf.zork.parser.source.zil.syntax.ParserTreeAssertions.assertTokenIdentity;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 15, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserReaderStressTest {
    private final Parser parser = new Parser();

    @ParameterizedTest
    @ValueSource(strings = {"'X ", ",X ", ".X ", ";<A> ", "%%<A> ", "!<A> ", "!,X "})
    void iteratesTenThousandReaderExpressions(String expression) {
        var lexical = input(expression.repeat(10_000));
        var document = parser.parse(lexical).document().orElseThrow();
        assertEquals(10_000, document.expressions().size());
        assertTokenIdentity(lexical, document);
    }

    @ParameterizedTest
    @ValueSource(strings = {"<.>", "(,)", "<;'>", "<)>" , "(<A)", "<!X>", "<#T X>"})
    void recoversFromTenThousandIndependentErrors(String defective) {
        var lexical = input(defective.repeat(10_000) + "<VALID>");
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertTrue(result.document().isEmpty());
        assertEquals(10_000, result.syntaxDiagnostics().size());
        assertTrue(result.syntaxDiagnostics().getLast().span().start().offset() >= 9999 * defective.length());
        assertEquals(result, parser.parse(lexical));
    }

    @Test
    void alternatingAncestorUnwindsDoNotLeakDelimiterOwnership() {
        var lexical = input("<((A> (<<B) ".repeat(5_000) + "<)>");
        var result = parser.parse(lexical);
        assertTrue(result.document().isEmpty());
        assertEquals(20_001, result.syntaxDiagnostics().size());
        assertTrue(result.syntaxDiagnostics().stream()
                .allMatch(finding -> finding.code() == MISMATCHED_CLOSING_DELIMITER));
    }

    @Test
    void eofUnwindsAtMostTheActiveBoundedDepth() {
        var lexical = input("<(".repeat(64) + "A");
        var result = parser.parse(lexical);
        assertEquals(128, result.syntaxDiagnostics().size());
        for (int i = 0; i < 128; i++) {
            var finding = result.syntaxDiagnostics().get(i);
            assertEquals(MISSING_CLOSING_DELIMITER, finding.code());
            assertEquals(lexical.tokens().getLast().span(), finding.span());
            assertEquals(lexical.tokens().get(127 - i).span(), finding.relatedSpan().orElseThrow());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {42, 17, 1729, 8675309, -1})
    void generatedValidFixturesAndCorruptionsAreDeterministic(int seed) {
        Random random = new Random(seed);
        for (int sample = 0; sample < 100; sample++) {
            var valid = new StringBuilder();
            int siblings = 1 + random.nextInt(5);
            for (int i = 0; i < siblings; i++) {
                valid.append(fixture(random, 3)).append(' ');
            }
            var lexical = input(valid.toString());
            var expected = parser.parse(lexical);
            assertFalse(expected.hasErrors(), valid.toString());
            assertEquals(siblings, expected.document().orElseThrow().expressions().size());
            assertTokenIdentity(lexical, expected.document().orElseThrow());
            // Independently append two structural defects separated by a balanced form.
            var malformed = input(valid + "> <OK> (.)");
            var bad = parser.parse(malformed);
            assertSame(malformed, bad.lexResult());
            assertTrue(bad.document().isEmpty());
            assertEquals(List.of(UNEXPECTED_CLOSING_DELIMITER, MISSING_PREFIX_OPERAND),
                    bad.syntaxDiagnostics().stream().map(f -> f.code()).toList());
            assertEquals(bad, parser.parse(malformed));
            assertEquals(expected, parser.parse(lexical));
        }
    }

    // Construct synthetically balanced shapes using text templates rather than
    // reproducing recognition/recovery logic. Suppression is only at expression
    // boundaries; no dialect-dependent prefix/comment interaction is inferred.
    private String fixture(Random random, int depth) {
        String[] atoms = {"IDENT", "-42", "\"a;😀<>\"", "!\\>", "A!-OB"};
        if (depth == 0) {
            return atoms[random.nextInt(atoms.length)];
        }
        String a = fixture(random, depth - 1);
        String b = fixture(random, depth - 1);
        return switch (random.nextInt(9)) {
            case 0 -> a;
            case 1 -> "<" + a + " " + b + ">";
            case 2 -> "(" + a + " " + b + ")";
            case 3 -> "'(" + a + ")";
            case 4 -> ";<" + a + " " + b + ">";
            case 5 -> "!,X";
            case 6 -> "!<" + a + ">";
            case 7 -> "%%<" + a + ">";
            default -> ".X";
        };
    }

    @Test
    void sharesFacadeAcrossConcurrentReaderAndRecoveryInvocations() throws Exception {
        var lexical = new Lexer();
        var inputs = IntStream.range(0, 120).mapToObj(i -> lexical.lex(new SourcePath("reader-" + i + ".zil"),
                switch (i % 4) {
                    case 0 -> "<;A !.X %%<B> '(" + i + ")>";
                    case 1 -> "<A (B> <.>";
                    case 2 -> "'".repeat(129);
                    default -> "<#TYPE X> ;<OK>";
                })).toList();
        var expected = inputs.stream().map(new Parser()::parse).toList();
        List<Callable<ParseResult>> tasks = new ArrayList<>();
        inputs.forEach(in -> tasks.add(() -> parser.parse(in)));
        try (var executor = Executors.newFixedThreadPool(4)) {
            var futures = executor.invokeAll(tasks);
            for (int i = 0; i < futures.size(); i++) {
                var actual = futures.get(i).get();
                assertEquals(expected.get(i), actual);
                assertSame(inputs.get(i), actual.lexResult());
                if (actual.document().isPresent()) {
                    assertTokenIdentity(inputs.get(i), actual.document().orElseThrow());
                }
            }
        }
    }
}
