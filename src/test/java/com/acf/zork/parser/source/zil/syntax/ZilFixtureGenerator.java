package com.acf.zork.parser.source.zil.syntax;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import static com.acf.zork.parser.source.zil.lexer.TokenType.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxShape.*;

/** Constructs a bounded syntax value first, then renders it to source.
 * Never derives expectations from parsed text or implements a recognizer. */
final class ZilFixtureGenerator {
    static final int MAX_DEPTH = 8;
    static final int MAX_WIDTH = 5;
    static final int MAX_TOKENS = 512;
    static final int SAMPLES_PER_SEED = 20;
    static final List<Long> SEEDS = List.of(0L, 1L, 42L, 119L, 880429L);

    private static final List<SyntaxShape> ATOMS = List.of(
            symbol("A"), symbol("A!-OB"), symbol("Test\\ Name"), symbol("PART.ONE"),
            atom(INTEGER, "-0042"), atom(INTEGER, "007"),
            atom(STRING, "\"escaped \\\"quote\\\" ; <> 😀\""),
            atom(STRING, "\"line1\nline2\""), atom(CHARACTER, "!\\>"), atom(CHARACTER, "!\"A"));

    private final Random random;

    ZilFixtureGenerator(long seed) {
        random = new Random(seed);
    }

    record Sample(long seed, int index, List<SyntaxShape> expressions) {
        String source() {
            return expressions.stream().map(SyntaxShape::render).collect(Collectors.joining("\n"));
        }

        @Override
        public String toString() {
            return "seed=" + seed + ", case=" + index + ", source=" + source();
        }
    }

    static List<Sample> samples(long seed) {
        var generator = new ZilFixtureGenerator(seed);
        var samples = new ArrayList<Sample>();
        for (int i = 0; i < SAMPLES_PER_SEED; i++) {
            int count = 1 + generator.random.nextInt(MAX_WIDTH);
            List<SyntaxShape> expressions = new ArrayList<>();
            for (int j = 0; j < count; j++) {
                expressions.add(generator.expression(MAX_DEPTH, MAX_TOKENS / count, true));
            }
            samples.add(new Sample(seed, i, List.copyOf(expressions)));
        }
        return samples;
    }

    private SyntaxShape expression(int depth, int budget, boolean allowSuppression) {
        if (depth == 0 || budget == 1) {
            return randomAtom();
        }
        return switch (random.nextInt(11)) {
            case 0 -> randomAtom();
            case 1 -> compound(true, depth, budget);
            case 2 -> compound(false, depth, budget);
            case 3 -> prefix(QUOTE, "'", expression(depth - 1, budget - 1, false));
            case 4 -> prefix(COMMA, ",", expression(depth - 1, budget - 1, false));
            case 5 -> prefix(DOT, ".", expression(depth - 1, budget - 1, false));
            case 6 -> allowSuppression
                    ? prefix(SEMICOLON, ";", expression(depth - 1, budget - 1, false)) : randomAtom();
            case 7 -> depth >= 2 && budget >= 3
                    ? prefix(PERCENT, "%", prefix(PERCENT, "%", expression(depth - 2, budget - 2, false)))
                    : prefix(PERCENT, "%", expression(depth - 1, budget - 1, false));
            case 8 -> depth >= 2 && budget >= 3
                    ? prefix(EXCLAMATION, "!", prefix(COMMA, ",", expression(depth - 2, budget - 2, false)))
                    : randomAtom();
            case 9 -> budget >= 3
                    ? typed("T!-OB", expression(depth - 1, budget - 2, false))
                    : randomAtom();
            default -> depth >= 2 && budget >= 3
                    ? prefix(EXCLAMATION, "!", compound(true, depth - 1, budget - 1)) : randomAtom();
        };
    }

    private SyntaxShape compound(boolean angle, int depth, int budget) {
        int available = budget - 2;
        int count = random.nextInt(Math.min(MAX_WIDTH, available) + 1);
        var children = new SyntaxShape[count];
        for (int i = 0; i < count; i++) {
            children[i] = expression(depth - 1, available / count, true);
        }
        return angle ? form(children) : list(children);
    }

    private SyntaxShape randomAtom() {
        return ATOMS.get(random.nextInt(ATOMS.size()));
    }
}
