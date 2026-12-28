package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;

import static com.acf.zork.parser.source.zil.semantic.ReferenceFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static org.junit.jupiter.api.Assertions.*;

class ReferenceResourceLimitTest {
    @TempDir Path root;

    private static void exhausted(ReferencePassResult result, String message, int offset) {
        assertFalse(result.successful());
        assertFalse(result.traversalComplete());
        assertTrue(result.symbolIndex().isEmpty());
        var terminal = result.semanticDiagnostics().stream().filter(f -> f.code() == SEMANTIC_RESOURCE_LIMIT_EXCEEDED).toList();
        assertEquals(1, terminal.size());
        assertEquals(message, terminal.getFirst().message());
        assertEquals(offset, terminal.getFirst().span().start().offset());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5})
    void referenceLimitsChargeAllAdmittedOccurrencesAndStopOnFirstExcess(int limit) throws Exception {
        String text = "<OBJECT A (SETTING ,G) (ACTION MISSING) (ACTION <COMPUTE>)> <PROPDEF SETTING 0> <GLOBAL G 1>";
        var input = classified(root, text);
        var result = new ReferencePass().analyze(input, new ReferenceLimits(1000, limit, 10));
        assertEquals(Math.min(4, limit), result.referencesExamined());
        if (limit < 4) {
            int offset = switch (limit) {
                case 0 -> text.indexOf("SETTING");
                case 1 -> text.indexOf(",G");
                case 2 -> text.indexOf("MISSING");
                default -> text.indexOf("<COMPUTE>");
            };
            exhausted(result, "Reference occurrence budget exhausted", offset);
        } else {
            assertTrue(result.successful());
            assertEquals(List.of("resolved", "resolved", "unresolved", "review"),
                    signatures(result).stream().map(Signature::disposition).toList());
        }
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4})
    void stageDiagnosticLimitExcludesPriorFindingsAndPreservesAdmittedFailureOccurrence(int limit) throws Exception {
        String text = "<OBJECT OBSERVER (ACTION MISSING) (ACTION CHECK) (ACTION <COMPUTE>) (ACTION CHECK)> "
                + "<ROUTINE CHECK ()> <ROUTINE CHECK ()>";
        var input = classified(root, text);
        var result = new ReferencePass().analyze(input, new ReferenceLimits(1000, 10, limit));
        for (var f : input.semanticDiagnostics()) assertTrue(result.semanticDiagnostics().stream().anyMatch(g -> g == f));
        if (limit < 4) {
            int offset = switch (limit) {
                case 0 -> text.indexOf("MISSING");
                case 1 -> text.indexOf("CHECK");
                case 2 -> text.indexOf("<COMPUTE>");
                default -> text.indexOf("CHECK", text.indexOf("<COMPUTE>"));
            };
            exhausted(result, "Reference diagnostic budget exhausted", offset);
            assertEquals(limit + 1, result.referencesExamined());
            assertEquals(input.semanticDiagnostics().size() + limit + 1, result.semanticDiagnostics().size());
        } else {
            assertTrue(result.successful());
            assertEquals(4, result.referencesExamined());
            assertEquals(input.semanticDiagnostics().size() + 4, result.semanticDiagnostics().size());
        }
    }

    @ParameterizedTest @ValueSource(longs = {0, 16, 17, 18, 20, 37, 38, 39, 40, 41})
    void traversalAllowanceChargesWholeApplicableDeclarationSpans(long limit) throws Exception {
        String a = "<OBJECT A (IN A)>", b = "<OBJECT B (ACTION F)>";
        String text = a + " <GLOBAL G 1> " + b + " <ROUTINE F ()>";
        var result = new ReferencePass().analyze(classified(root, text), new ReferenceLimits(limit, 10, 10));
        if (limit < a.length()) {
            exhausted(result, "Reference traversal budget exhausted", 0);
            assertEquals(0, result.referencesExamined());
        } else if (limit < a.length() + b.length()) {
            exhausted(result, "Reference traversal budget exhausted", text.indexOf(b));
            assertEquals(1, result.referencesExamined());
        } else {
            assertTrue(result.successful());
            assertEquals(2, result.referencesExamined());
        }
    }

    @Test void zeroAllowanceWorksForEmptyAndNoApplicableProperties() throws Exception {
        var pass = new ReferencePass();
        var limits = new ReferenceLimits(0, 0, 0);
        var empty = pass.analyze(classified(root.resolve("empty"), ""), limits);
        var noProperties = pass.analyze(classified(root.resolve("none"), "<OBJECT A> <ROUTINE F ()> <GLOBAL G 0>"), limits);
        assertTrue(empty.successful());
        assertTrue(noProperties.successful());
        assertTrue(empty.references().isEmpty());
        assertTrue(noProperties.references().isEmpty());
    }

    @Test void negativeAllowancesRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ReferenceLimits(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ReferenceLimits(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ReferenceLimits(0, 0, -1));
    }

    @Test void defaultDiagnosticsCeilingStopsLargeUnresolvedSet() throws Exception {
        int limit = ReferenceLimits.DEFAULT.maxDiagnostics();
        String prefix = "<PROPDEF SETTING 0> <OBJECT A (SETTING ";
        String text = prefix + ",X ".repeat(limit + 1) + ")>";
        var input = classified(root, text);
        var result = new ReferencePass().analyze(input);
        exhausted(result, "Reference diagnostic budget exhausted", prefix.length() + limit * 3);
        assertEquals(limit + 2, result.referencesExamined());
        assertEquals(limit + 1, result.semanticDiagnostics().size());
    }

    @Test void duplicateHeavyReferencesShareOneImmutableCandidateGroup() throws Exception {
        int count = 10_000;
        String text = "<OBJECT A " + "(ACTION F) ".repeat(count) + "> " + "<ROUTINE F ()> ".repeat(count);
        var input = classified(root, text);
        var result = new ReferencePass().analyze(input);
        assertTrue(result.successful());
        assertEquals(count, result.referencesExamined());
        var group = result.symbolIndex().orElseThrow().group(SemanticFixtures.key(SymbolDomain.ROUTINE, "F")).orElseThrow();
        assertEquals(count, group.occurrences().size());
        for (var reference : result.references()) assertSame(group,
                assertInstanceOf(AmbiguousReference.class, reference.resolution()).candidates());
        assertEquals(count * 2 - 1, result.semanticDiagnostics().size());
    }
}
