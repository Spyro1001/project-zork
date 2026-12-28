package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static com.acf.zork.parser.source.zil.semantic.ReferenceFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SymbolDomain.*;
import static org.junit.jupiter.api.Assertions.*;

class ReferenceDeterminismTest {
    @TempDir Path root;

    @ParameterizedTest @ValueSource(strings = {"", "<GLOBAL CHECK 0>", "<CONSTANT CHECK 2>", "<OBJECT CHECK>",
            "<DIRECTIONS CHECK>", "<PROPDEF CHECK 0>", "<ROUTINE OTHER ()>", ";<ROUTINE CHECK ()>", "'<ROUTINE CHECK ()>"})
    void addingIndependentOrWrongDomainDeclarationDoesNotChangeBinding(String addition) throws Exception {
        String base = "<OBJECT OBSERVER (ACTION CHECK)> <ROUTINE CHECK ()>";
        var a = analyze(root.resolve("a"), base);
        var b = analyze(root.resolve("b"), addition + " " + base);
        assertEquals(signatures(a), signatures(b));
        assertInstanceOf(ResolvedReference.class, b.references().getFirst().resolution());
    }

    @ParameterizedTest @ValueSource(strings = {"<ROUTINE CHECK ()> <OBJECT OBSERVER (ACTION CHECK)>",
            "<OBJECT OBSERVER (ACTION CHECK)> <ROUTINE CHECK ()>",
            "<OBJECT\r\n OBSERVER\r\n (ACTION ;DISCARDED CHECK)>\r\n<ROUTINE CHECK ()>",
            "<OBJECT ;DISCARDED OBSERVER ;(ACTION HIDDEN) (ACTION CHECK)> <ROUTINE CHECK ()>"})
    void independentReorderingWhitespaceAndSuppressionPreserveMeaningNotSpans(String variation) throws Exception {
        var baseline = analyze(root.resolve("base"), "<OBJECT OBSERVER (ACTION CHECK)> <ROUTINE CHECK ()>");
        var transformed = analyze(root.resolve("transformed"), variation);
        assertEquals(signatures(baseline), signatures(transformed));
        var span = transformed.references().getFirst().reference().provenance().span();
        int expected = variation.indexOf("CHECK", variation.indexOf("(ACTION CHECK)") >= 0
                ? variation.indexOf("(ACTION CHECK)") : variation.indexOf("(ACTION ;DISCARDED"));
        // The third variation contains the intervening suppressed operand.
        assertEquals(expected, span.start().offset());
        assertEquals("CHECK", variation.substring(span.start().offset(), span.end().offset()));
    }

    @Test void addingAndRemovingEligibleCandidatesChangesExactlyTheDisposition() throws Exception {
        String ref = "<OBJECT OBSERVER (ACTION CHECK)>";
        var none = analyze(root.resolve("none"), ref);
        var one = analyze(root.resolve("one"), ref + " <ROUTINE CHECK ()>");
        var many = analyze(root.resolve("many"), "<ROUTINE CHECK ()> " + ref + " <ROUTINE CHECK ()>");
        assertEquals(List.of(new Signature(ROUTINE, "CHECK", "unresolved")), signatures(none));
        assertEquals(List.of(new Signature(ROUTINE, "CHECK", "resolved")), signatures(one));
        assertEquals(List.of(new Signature(ROUTINE, "CHECK", "ambiguous")), signatures(many));
        var candidates = assertInstanceOf(AmbiguousReference.class, many.references().getFirst().resolution()).candidates();
        assertEquals(List.of(0, 2), candidates.occurrences().stream().map(s -> s.provenance().expressionIndex()).toList());
    }

    @Test void consistentRenamePreservesGraphRelation() throws Exception {
        var a = analyze(root.resolve("a"), "<OBJECT A (IN B)> <OBJECT B (IN A)>");
        var b = analyze(root.resolve("b"), "<OBJECT LEFT (IN RIGHT)> <OBJECT RIGHT (IN LEFT)>");
        assertEquals(List.of(1, 0), targetExpressionIndices(a));
        assertEquals(targetExpressionIndices(a), targetExpressionIndices(b));
    }

    private static List<Integer> targetExpressionIndices(ReferencePassResult result) {
        return result.references().stream().map(a -> assertInstanceOf(ResolvedReference.class, a.resolution())
                .target().declarationId().provenance().expressionIndex()).toList();
    }

    @Test void independentCorporaAndConcurrentInvocationsShareNoState() throws Exception {
        var a = classified(root.resolve("a"), "<OBJECT OBSERVER (ACTION CHECK)> <ROUTINE CHECK ()>");
        var b = classified(root.resolve("b"), Map.of("test.zil", "<OBJECT OBSERVER (ACTION CHECK)>",
                "unused.zil", "<ROUTINE CHECK ()>"));
        var pass = new ReferencePass();
        var expectedA = pass.analyze(a);
        var expectedB = pass.analyze(b);
        var limits = new ReferenceLimits(100, 0, 5);
        var expectedFailure = pass.analyze(a, limits);
        assertTrue(expectedA.successful());
        assertTrue(expectedB.successful());
        assertFalse(expectedFailure.successful());
        assertInstanceOf(ResolvedReference.class, expectedA.references().getFirst().resolution());
        assertInstanceOf(UnresolvedReference.class, expectedB.references().getFirst().resolution());
        var jobs = new ArrayList<Callable<ReferencePassResult>>();
        var expected = new ArrayList<ReferencePassResult>();
        for (int i = 0; i < 12; i++) {
            switch (i % 3) {
                case 0 -> { jobs.add(() -> pass.analyze(a)); expected.add(expectedA); }
                case 1 -> { jobs.add(() -> pass.analyze(b)); expected.add(expectedB); }
                default -> { jobs.add(() -> pass.analyze(a, limits)); expected.add(expectedFailure); }
            }
        }
        try (var executor = Executors.newFixedThreadPool(4)) {
            var results = executor.invokeAll(jobs);
            for (int i = 0; i < results.size(); i++) assertEquals(expected.get(i), results.get(i).get());
        }
        assertEquals(expectedB, new ReferencePass().analyze(b));
        assertEquals(expectedA, pass.analyze(a));
        assertEquals(expectedFailure, pass.analyze(a, limits));
    }

    @Test void independentlyGeneratedSeed42ReferenceConservation() throws Exception {
        var random = new Random(42L);
        var text = new StringBuilder("<OBJECT PROBE ");
        var expected = new ArrayList<Signature>();
        int n = 240;
        for (int i = 0; i < n; i++) {
            switch (random.nextInt(6)) {
                case 0 -> { text.append("(SIZE K) "); expected.add(new Signature(CONSTANT, "K", "resolved")); }
                case 1 -> { text.append("(ACTION CHECK) "); expected.add(new Signature(ROUTINE, "CHECK", "ambiguous")); }
                case 2 -> { text.append("(ACTION MISSING) "); expected.add(new Signature(ROUTINE, "MISSING", "unresolved")); }
                case 3 -> { text.append("(ACTION <COMPUTE>) "); expected.add(new Signature(ROUTINE, "", "review")); }
                case 4 -> text.append("(SYNONYM K CHECK) ");
                case 5 -> { text.append("(SETTING ,GLOBAL-NAME) ");
                    expected.add(new Signature(PROPERTY_DEFAULT, "SETTING", "resolved"));
                    expected.add(new Signature(VARIABLE, "GLOBAL-NAME", "resolved"));
                }
            }
        }
        text.append("> <CONSTANT K 1> <ROUTINE CHECK ()> <ROUTINE CHECK ()> <PROPDEF SETTING 0> <GLOBAL GLOBAL-NAME 0>");
        var result = analyze(root, text.toString());
        assertTrue(result.successful());
        assertEquals(expected, signatures(result));
        assertEquals(expected.size(), result.referencesExamined());
        var positions = result.references().stream().map(a -> a.reference().provenance().span().start().offset()).toList();
        assertEquals(positions.stream().distinct().sorted().toList(), positions);
    }
}
