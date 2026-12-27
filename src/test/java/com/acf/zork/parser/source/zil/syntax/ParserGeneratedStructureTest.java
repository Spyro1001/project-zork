package com.acf.zork.parser.source.zil.syntax;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.diagnostic.DiagnosticCode.*;
import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserFixtureChecks.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 15, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserGeneratedStructureTest {
    static Stream<ZilFixtureGenerator.Sample> samples() {
        return ZilFixtureGenerator.SEEDS.stream().flatMap(seed -> ZilFixtureGenerator.samples(seed).stream());
    }

    static Stream<Long> seeds() {
        return ZilFixtureGenerator.SEEDS.stream();
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void generatorReplayAndBoundsAreIndependentOfParsing(long seed) {
        var samples = ZilFixtureGenerator.samples(seed);
        assertEquals(samples, ZilFixtureGenerator.samples(seed));
        assertEquals(ZilFixtureGenerator.SAMPLES_PER_SEED, samples.size());
        for (var sample : samples) {
            assertTrue(sample.expressions().size() <= ZilFixtureGenerator.MAX_WIDTH);
            assertTrue(sample.expressions().stream().mapToInt(SyntaxShape::tokenCount).sum()
                    <= ZilFixtureGenerator.MAX_TOKENS);
            sample.expressions().forEach(shape -> assertBounds(shape, 0));
        }
    }

    private static void assertBounds(SyntaxShape shape, int depth) {
        assertTrue(depth <= ZilFixtureGenerator.MAX_DEPTH);
        assertTrue(shape.children().size() <= ZilFixtureGenerator.MAX_WIDTH);
        shape.children().forEach(child -> assertBounds(child, depth + 1));
    }

    private record Mutation(Input input, List<Finding> findings) { }

    @ParameterizedTest
    @MethodSource("samples")
    void generatedDocumentMatchesIndependentConstruction(ZilFixtureGenerator.Sample sample) {
        var input = synthetic("generated-" + sample.seed() + "-" + sample.index(), sample.source());
        var lexical = input.lex();
        var parser = new Parser();
        int expectedTokens = sample.expressions().stream().mapToInt(SyntaxShape::tokenCount).sum();
        assertTrue(expectedTokens <= ZilFixtureGenerator.MAX_TOKENS, sample.toString());
        assertEquals(expectedTokens + 1, lexical.tokens().size(), sample.toString());
        var result = parser.parse(lexical);
        try {
            var document = assertSuccess(input, lexical, result);
            assertEquals(sample.expressions(), SyntaxShape.of(document));
            assertEquals(result, parser.parse(lexical));
            assertEquals(result, new Parser().parse(input.lex()));
        } catch (AssertionError e) {
            throw new AssertionError(sample.toString(), e);
        }
    }

    @ParameterizedTest
    @MethodSource("samples")
    void controlledMutationProducesKnownFailureAndPreservesStream(ZilFixtureGenerator.Sample sample) {
        var input = synthetic("generated-" + sample.seed() + "-" + sample.index(), sample.source());
        var parser = new Parser();
        var valid = parser.parse(input.lex());
        assertFalse(valid.hasErrors(), sample.toString());
        var mutation = mutate(input, sample.index() % 8);
        var lexical = mutation.input().lex();
        var snapshot = new ArrayList<>(lexical.tokens());
        try {
            var failed = parser.parse(lexical);
            assertFailure(mutation.input(), lexical, snapshot, failed);
            assertFindings(mutation.input(), failed, mutation.findings());
            assertEquals(failed, parser.parse(lexical));
            assertEquals(failed, new Parser().parse(mutation.input().lex()));
            assertEquals(valid, parser.parse(input.lex()));
        } catch (AssertionError e) {
            throw new AssertionError(sample + ", mutated source=" + mutation.input().source(), e);
        }
    }

    private static Mutation mutate(Input original, int style) {
        String src = original.source();
        int length = src.length();
        // Each controlled mutation introduces an independently predictable error.
        // Separating whitespace prevents accidental changes to neighboring atoms.
        return switch (style) {
            case 0 -> new Mutation(original.withSource(">\n" + src),
                    List.of(new Finding(UNEXPECTED_CLOSING_DELIMITER, 0, 1)));
            case 1 -> new Mutation(original.withSource(src + "\n,"),
                    List.of(new Finding(MISSING_PREFIX_OPERAND, length + 2, 0, length + 1, 1)));
            case 2 -> new Mutation(original.withSource("(" + src),
                    List.of(new Finding(MISSING_CLOSING_DELIMITER, length + 1, 0, 0, 1)));
            case 3 -> new Mutation(original.withSource(src + "\n<(X>"),
                    List.of(new Finding(MISMATCHED_CLOSING_DELIMITER, length + 4, 1, length + 2, 1)));
            case 4 -> new Mutation(original.withSource(src + "\n#TYPE"),
                    List.of(new Finding(MISSING_TYPED_OPERAND, length + 6, 0, length + 1, 1)));
            case 5 -> new Mutation(original.withSource(src + "\n! X"),
                    List.of(new Finding(UNSUPPORTED_SYNTAX, length + 1, 1)));
            case 6 -> new Mutation(original.withSource("[\n" + src + "\n)"),
                    List.of(new Finding(UNKNOWN_CHARACTER, 0, 1),
                            new Finding(UNEXPECTED_CLOSING_DELIMITER, length + 3, 1)));
            default -> new Mutation(original.withSource(src + "\n<(,"),
                    List.of(new Finding(MISSING_PREFIX_OPERAND, length + 4, 0, length + 3, 1),
                            new Finding(MISSING_CLOSING_DELIMITER, length + 4, 0, length + 2, 1),
                            new Finding(MISSING_CLOSING_DELIMITER, length + 4, 0, length + 1, 1)));
        };
    }
}
