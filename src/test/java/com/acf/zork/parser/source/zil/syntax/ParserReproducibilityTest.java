package com.acf.zork.parser.source.zil.syntax;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import com.acf.zork.parser.source.zil.lexer.Lexer;

import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserReproducibilityTest {
    static Stream<Input> inputs() {
        return Stream.concat(
                Stream.concat(ParserValidFixtureTest.cases().map(ParserValidFixtureTest.Case::input),
                        ParserMalformedFixtureTest.cases().map(ParserMalformedFixtureTest.Case::input)),
                Stream.of(synthetic("depth", "'".repeat(129) + "X <TAIL>"),
                        synthetic("empty", ""), synthetic("crlf", "<A \"😀\"\r\n ;(B)>\r\n")));
    }

    private static void assertEquivalent(Input input, ParseResult expected, ParseResult actual) {
        assertEquals(expected, actual, input.path().toString());
        assertEquals(expected.diagnostics(), actual.diagnostics());
        assertEquals(expected.hasErrors(), actual.hasErrors());
        if (actual.document().isPresent()) {
            assertSuccess(input, actual.lexResult(), actual);
        } else {
            assertFailure(input, actual.lexResult(), new ArrayList<>(actual.lexResult().tokens()), actual);
        }
    }

    @ParameterizedTest
    @MethodSource("inputs")
    void tenRunsAcrossSharedAndFreshLexerParserInvocations(Input input) {
        var parser = new Parser();
        var lexical = input.lex();
        var expected = parser.parse(lexical);
        for (int i = 0; i < 10; i++) {
            var sameStream = parser.parse(lexical);
            assertSame(lexical, sameStream.lexResult());
            assertEquivalent(input, expected, sameStream);
            var freshStream = input.lex();
            var independent = (i % 2 == 0 ? parser : new Parser()).parse(freshStream);
            assertSame(freshStream, independent.lexResult());
            assertEquivalent(input, expected, independent);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 42, 119, 880429})
    void fixtureOrderAndDepthAbortDoNotLeakState(int seed) {
        var corpus = inputs().toList();
        var expected = corpus.stream().map(input -> new Parser().parse(input.lex())).toList();
        var ordering = new ArrayList<Integer>();
        for (int i = 0; i < corpus.size(); i++) {
            ordering.add(i);
        }
        Collections.shuffle(ordering, new Random(seed));
        var parser = new Parser();
        for (int pass = 0; pass < 2; pass++) {
            for (int index : ordering) {
                var input = corpus.get(index);
                var lexical = input.lex();
                var actual = parser.parse(lexical);
                assertSame(lexical, actual.lexResult());
                assertEquivalent(input, expected.get(index), actual);
            }
            Collections.reverse(ordering);
        }
    }

    @Test
    void successErrorDepthEmptySuccessKeepsOriginalResultUnchanged() {
        var parser = new Parser();
        var good = fixture("syntax/valid/readers.zil");
        var expected = new Parser().parse(good.lex());
        var initialLexical = good.lex();
        var initial = parser.parse(initialLexical);
        assertSuccess(good, initialLexical, initial);
        for (var bad : List.of(fixture("syntax/malformed/reader-context.zil"),
                synthetic("depth", "'".repeat(129) + "X"))) {
            var lexical = bad.lex();
            var snapshot = new ArrayList<>(lexical.tokens());
            assertFailure(bad, lexical, snapshot, parser.parse(lexical));
        }
        var empty = synthetic("empty", "");
        var emptyLexical = empty.lex();
        assertEquals(List.of(), assertSuccess(empty, emptyLexical, parser.parse(emptyLexical)).expressions());
        assertEquivalent(good, expected, parser.parse(good.lex()));
        assertEquivalent(good, expected, initial);
        assertSame(initialLexical, initial.lexResult());
    }

    @Test
    void concurrentSharedFacadeUsesInvocationLocalLexicalStreams() throws Exception {
        var corpus = inputs().toList();
        var parser = new Parser();
        var sharedLexer = new Lexer();
        var expected = corpus.stream().map(input -> new Parser().parse(input.lex())).toList();
        var tasks = new ArrayList<Callable<ParseResult>>();
        for (int pass = 0; pass < 4; pass++) {
            for (var input : corpus) {
                tasks.add(() -> {
                    var lexical = sharedLexer.lex(input.path(), input.source());
                    var result = parser.parse(lexical);
                    assertSame(lexical, result.lexResult());
                    return result;
                });
            }
        }
        try (var executor = Executors.newFixedThreadPool(4)) {
            var futures = executor.invokeAll(tasks);
            for (int i = 0; i < futures.size(); i++) {
                int index = i % corpus.size();
                assertEquivalent(corpus.get(index), expected.get(index), futures.get(i).get());
            }
        }
    }
}
