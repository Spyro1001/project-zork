package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 15, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserTypedStressTest {
    @Test
    void tenThousandIndependentTypedExpressionsConserveTokens() {
        var input = synthetic("typed-wide", "#T 42 ".repeat(10_000));
        var document = parseSuccess(input);
        assertEquals(10_000, document.expressions().size());
        assertTrue(document.expressions().stream().allMatch(TypedNode.class::isInstance));
    }

    @Test
    void tenThousandMalformedExpressionsRecoverIndependently() {
        var input = synthetic("typed-errors", "<#T>".repeat(10_000) + "<#>");
        var lexical = input.lex();
        var parser = new Parser();
        var failed = parser.parse(lexical);
        assertFailure(input, lexical, List.copyOf(lexical.tokens()), failed);
        assertEquals(10_001, failed.syntaxDiagnostics().size());
        assertEquals(10_000L, failed.syntaxDiagnostics().stream().filter(d -> d.code() == MISSING_TYPED_OPERAND).count());
        assertEquals(MISSING_TYPE_DESIGNATOR, failed.syntaxDiagnostics().getLast().code());
        assertEquals(failed, parser.parse(input.lex()));
    }

    @Test
    void depthAbortDrainsLongTypedAndUnaryChainAndLargeTail() {
        var lexical = synthetic("typed-abort", "'#T ".repeat(5_000) + "<".repeat(100_000)).lex();
        var parser = new Parser();
        var result = parser.parse(lexical);
        assertSame(lexical, result.lexResult());
        assertTrue(result.document().isEmpty());
        assertEquals(1, result.syntaxDiagnostics().size());
        assertEquals(NESTING_DEPTH_EXCEEDED, result.syntaxDiagnostics().getFirst().code());
        assertEquals(256, result.syntaxDiagnostics().getFirst().span().start().offset());
        assertFalse(parser.parse(synthetic("after-abort", "#T A").lex()).hasErrors());
    }

    @Test
    void concurrentSharedParserIsEquivalentToFreshInstancesAcrossSuccessAndFailure() throws Exception {
        var inputs = IntStream.range(0, 200).mapToObj(i -> synthetic("typed-concurrent-" + i, switch (i % 4) {
            case 0 -> "#T (A #U 42)";
            case 1 -> "<#T> #";
            case 2 -> "#T ".repeat(129) + "A";
            default -> ";#T 'A";
        }).lex()).toList();
        var expected = inputs.stream().map(new Parser()::parse).toList();
        var shared = new Parser();
        List<Callable<ParseResult>> jobs = inputs.stream().<Callable<ParseResult>>map(input -> () -> shared.parse(input)).toList();
        try (var executor = Executors.newFixedThreadPool(4)) {
            var futures = executor.invokeAll(jobs);
            for (int i = 0; i < futures.size(); i++) {
                assertEquals(expected.get(i), futures.get(i).get());
            }
        }
    }
}
