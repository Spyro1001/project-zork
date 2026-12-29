package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.source;
import static org.junit.jupiter.api.Assertions.*;

class StaticSemanticBudgetTest {
    @TempDir Path root;
    private final StaticSemanticAnalyzer analyzer = new StaticSemanticAnalyzer();

    private static SemanticAnalysisLimits aggregate(long traversal, int diagnostics) {
        return new SemanticAnalysisLimits(DeclarationLimits.DEFAULT, PropertyLimits.DEFAULT,
                ReferenceLimits.DEFAULT, traversal, diagnostics);
    }

    private static SemanticDiagnostic terminal(SemanticAnalysisResult result, String message) {
        var failure = assertInstanceOf(SemanticAnalysisResult.Failure.class, result);
        var limits = failure.semanticDiagnostics().stream()
                .filter(f -> f.code() == SEMANTIC_RESOURCE_LIMIT_EXCEEDED).toList();
        assertEquals(1, limits.size());
        assertEquals(message, limits.getFirst().message());
        return limits.getFirst();
    }

    @ParameterizedTest @ValueSource(ints = {-1, 0, 1})
    void traversalExactAggregateBoundary(int delta) throws Exception {
        String declaration = "<OBJECT SENSOR (ACTION CHECK)>";
        String text = declaration + " <ROUTINE CHECK ()>";
        var input = source(root, Map.of("test.zil", text));
        long work = text.length() + 1L + 2L * declaration.length();
        var result = analyzer.analyze(input, aggregate(work + delta, 0));
        if (delta < 0) {
            var finding = terminal(result, "Analysis traversal budget exhausted");
            assertEquals(declaration.length(), finding.span().length());
        } else assertInstanceOf(SemanticAnalysisResult.Success.class, result);
    }

    @Test void aggregateTraversalStopsAtActualStageBoundaryAcrossDocuments() throws Exception {
        String entry = "<INSERT-FILE \"part\"> <OBJECT SENSOR (ACTION CHECK)>";
        String part = "<ROUTINE CHECK ()>";
        var input = source(root, Map.of("test.zil", entry, "part.zil", part));
        long first = entry.length() + part.length() + 2L;
        long property = "<OBJECT SENSOR (ACTION CHECK)>".length();
        var declaration = terminal(analyzer.analyze(input, aggregate(first - 1, 10)), "Analysis traversal budget exhausted");
        assertEquals("part.zil", declaration.span().sourcePath().value());
        assertEquals(0, declaration.span().length());
        var classification = terminal(analyzer.analyze(input, aggregate(first, 10)), "Analysis traversal budget exhausted");
        assertEquals("test.zil", classification.span().sourcePath().value());
        assertEquals(property, classification.span().length());
        var reference = terminal(analyzer.analyze(input, aggregate(first + property, 10)), "Analysis traversal budget exhausted");
        assertEquals(classification.span(), reference.span());
        assertInstanceOf(SemanticAnalysisResult.Success.class, analyzer.analyze(input, aggregate(first + 2 * property, 0)));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4})
    void diagnosticBudgetCountsEachNewFindingOnceAcrossThreePasses(int limit) throws Exception {
        var input = source(root, Map.of("test.zil", "<OBJECT SENSOR (ACTION <ROOM NESTED>)>"));
        var result = analyzer.analyze(input, aggregate(1000, limit));
        var expected = List.of(UNSUPPORTED_DECLARATION_CONTEXT, UNSUPPORTED_PROPERTY_FORM, UNSUPPORTED_REFERENCE);
        if (limit < 3) {
            terminal(result, "Analysis diagnostic budget exhausted");
            var findings = assertInstanceOf(SemanticAnalysisResult.Failure.class, result).semanticDiagnostics();
            assertEquals(limit + 1, findings.size());
            assertEquals(expected.subList(0, limit), findings.subList(0, limit).stream().map(SemanticDiagnostic::code).toList());
        } else {
            var model = assertInstanceOf(SemanticAnalysisResult.Success.class, result).model();
            assertEquals(expected, model.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
        }
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2})
    void localDiagnosticLimitsTakePrecedenceWhenBothExhausted(int stage) throws Exception {
        var input = source(root, Map.of("test.zil", "<OBJECT SENSOR (ACTION <ROOM NESTED>)>"));
        var limits = new SemanticAnalysisLimits(new DeclarationLimits(1000, 10, 10, stage == 0 ? 0 : 10),
                new PropertyLimits(1000, 10, 10, stage == 1 ? 0 : 10),
                new ReferenceLimits(1000, 10, stage == 2 ? 0 : 10), 1000, stage);
        terminal(analyzer.analyze(input, limits), List.of("Semantic diagnostic budget exhausted",
                "Property diagnostic budget exhausted", "Reference diagnostic budget exhausted").get(stage));
    }

    @ParameterizedTest @ValueSource(strings = {"candidates", "symbols", "properties", "expressions", "references",
            "declarationTraversal", "propertyTraversal", "referenceTraversal"})
    void everyLocalWorkLimitStillApplies(String resource) throws Exception {
        var input = source(root, Map.of("test.zil", "<OBJECT SENSOR (ACTION CHECK)> <ROUTINE CHECK ()>"));
        var limits = new SemanticAnalysisLimits(
                new DeclarationLimits(resource.equals("declarationTraversal") ? 0 : 1000,
                        resource.equals("candidates") ? 0 : 10, resource.equals("symbols") ? 0 : 10, 10),
                new PropertyLimits(resource.equals("propertyTraversal") ? 0 : 1000,
                        resource.equals("properties") ? 0 : 10, resource.equals("expressions") ? 0 : 10, 10),
                new ReferenceLimits(resource.equals("referenceTraversal") ? 0 : 1000,
                        resource.equals("references") ? 0 : 10, 10), 10_000, 100);
        String expected = switch (resource) {
            case "candidates" -> "Declaration candidate budget exhausted";
            case "symbols" -> "Declared symbol budget exhausted";
            case "properties" -> "Property candidate budget exhausted";
            case "expressions" -> "Property expression budget exhausted";
            case "references" -> "Reference occurrence budget exhausted";
            case "declarationTraversal" -> "Declaration traversal budget exhausted";
            case "propertyTraversal" -> "Property traversal budget exhausted";
            default -> "Reference traversal budget exhausted";
        };
        terminal(analyzer.analyze(input, limits), expected);
    }

    @Test void zeroSemanticDiagnosticsPermitsCleanAnalysisAndFreshBudgetAfterFailure() throws Exception {
        var input = source(root, Map.of("test.zil", "<OBJECT SENSOR (ACTION CHECK)> <ROUTINE CHECK ()>"));
        var limits = aggregate(0, 0);
        var failure = analyzer.analyze(input, limits);
        terminal(failure, "Analysis traversal budget exhausted");
        var success = analyzer.analyze(input, aggregate(1000, 0));
        assertInstanceOf(SemanticAnalysisResult.Success.class, success);
        assertEquals(failure, analyzer.analyze(input, limits));
        assertEquals(success, analyzer.analyze(input, aggregate(1000, 0)));
    }

    @Test void evenEmptyDocumentChargesOneTraversalUnit() throws Exception {
        var input = source(root, Map.of("test.zil", ""));
        terminal(analyzer.analyze(input, aggregate(0, 0)), "Analysis traversal budget exhausted");
        assertInstanceOf(SemanticAnalysisResult.Success.class, analyzer.analyze(input, aggregate(1, 0)));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1})
    void defaultAggregateDiagnosticCeilingIsSharedRatherThanThreeIndependentAllowances(int excess) throws Exception {
        int half = SemanticAnalysisLimits.DEFAULT.maxDiagnostics() / 2;
        String text = "<OBJECT SENSOR " + "(ACTION CHECK) ".repeat(half + excess) + "> "
                + "<ROUTINE CHECK ()> ".repeat(half + 1);
        var input = source(root, Map.of("test.zil", text));
        var result = analyzer.analyze(input);
        if (excess == 0) {
            var model = assertInstanceOf(SemanticAnalysisResult.Success.class, result).model();
            assertEquals(half * 2, model.semanticDiagnostics().size());
            assertEquals(half, model.references().size());
        } else {
            terminal(result, "Analysis diagnostic budget exhausted");
            assertEquals(half * 2 + 1, assertInstanceOf(SemanticAnalysisResult.Failure.class, result).semanticDiagnostics().size());
        }
    }

    @Test void invalidConfigurationRejected() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> aggregate(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> aggregate(0, -1));
        assertThrows(NullPointerException.class, () -> new SemanticAnalysisLimits(null, PropertyLimits.DEFAULT,
                ReferenceLimits.DEFAULT, 0, 0));
        assertThrows(NullPointerException.class, () -> new SemanticAnalysisLimits(DeclarationLimits.DEFAULT, null,
                ReferenceLimits.DEFAULT, 0, 0));
        assertThrows(NullPointerException.class, () -> new SemanticAnalysisLimits(DeclarationLimits.DEFAULT,
                PropertyLimits.DEFAULT, null, 0, 0));
        var input = source(root, Map.of("test.zil", ""));
        assertThrows(NullPointerException.class, () -> analyzer.analyze(input, null));
    }
}
