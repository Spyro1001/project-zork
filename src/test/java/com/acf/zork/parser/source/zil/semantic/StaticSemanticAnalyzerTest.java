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

import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class StaticSemanticAnalyzerTest {
    @TempDir Path root;
    private final StaticSemanticAnalyzer analyzer = new StaticSemanticAnalyzer();

    private static SemanticModel complete(SemanticAnalysisResult result) {
        return assertInstanceOf(SemanticAnalysisResult.Success.class, result).model();
    }

    private static SemanticAnalysisResult.Failure failed(SemanticAnalysisResult result) {
        return assertInstanceOf(SemanticAnalysisResult.Failure.class, result);
    }

    @Test void emptyDocumentPublishesEmptyModelAndOriginalIdentity() throws Exception {
        var input = source(root, Map.of("test.zil", ""));
        var result = analyzer.analyze(input);
        var model = complete(result);
        assertSame(input, model.source());
        assertSame(input.manifest(), result.manifest());
        assertSame(input.identity(), result.identity());
        assertTrue(model.declarations().isEmpty());
        assertTrue(model.unacceptedCandidates().isEmpty());
        assertTrue(model.symbolIndex().entries().isEmpty());
        assertTrue(model.references().isEmpty());
        assertEquals(input.diagnostics(), result.diagnostics());
    }

    @Test void fullPipelineRetainsSourceAndAllPassEvidence() throws Exception {
        var input = source(root, Map.of(
                "test.zil", "<OBJECT SENSOR (ACTION MEASURE) (ACTION MISSING) (ACTION <ROOM NESTED>) "
                        + "(SIZE LIMIT) (SETTING ,G) (DESC \"Synthetic instrument\")> "
                        + "<INSERT-FILE \"part\"> <INSERT-FILE \"part\"> ;<OBJECT INERT>",
                "part.zil", "<ROUTINE MEASURE ()> <ROUTINE MEASURE ()> <CONSTANT LIMIT 5> <PROPDEF SETTING 0> <GLOBAL G 1>",
                "unused.zil", "<ROUTINE MISSING ()>"));
        var declaration = new DeclarationPass().analyze(input);
        var property = new PropertyPass().analyze(declaration);
        var reference = new ReferencePass().analyze(property);
        var model = complete(analyzer.analyze(input));
        assertTrue(reference.successful());
        assertSame(input, model.source());
        assertEquals(reference.declarations(), model.declarations());
        assertEquals(reference.unacceptedCandidates(), model.unacceptedCandidates());
        assertEquals(reference.symbolIndex().orElseThrow(), model.symbolIndex());
        assertEquals(reference.references(), model.references());
        assertEquals(reference.semanticDiagnostics(), model.semanticDiagnostics());
        assertEquals(reference.diagnostics(), model.diagnostics());
        assertEquals(6, model.declarations().size());
        assertEquals(2, model.unacceptedCandidates().size());
        assertEquals(6, model.declarations().getFirst().properties().size());
        assertEquals(6, model.references().size());
        var refs = model.references();
        var ambiguous = assertInstanceOf(AmbiguousReference.class, refs.get(0).resolution());
        assertSame(model.symbolIndex().group(refs.get(0).reference().key().orElseThrow()).orElseThrow(),
                ambiguous.candidates());
        assertEquals(2, ambiguous.candidates().occurrences().size());
        assertInstanceOf(UnresolvedReference.class, refs.get(1).resolution());
        assertInstanceOf(ReviewRequiredReference.class, refs.get(2).resolution());
        for (var ref : refs.subList(3, 6)) {
            var target = assertInstanceOf(ResolvedReference.class, ref.resolution()).target();
            assertSame(model.symbolIndex().lookup(ref.reference().key().orElseThrow()).getFirst(), target);
            assertEquals("part.zil", target.provenance().span().sourcePath().value());
        }
        assertSame(input.entryPoint().document().expressions().getFirst(), model.declarations().getFirst().sourceNode());
        assertTrue(model.declarations().stream().flatMap(d -> d.properties().stream())
                .noneMatch(p -> p.classification().disposition() == PropertyDisposition.NOT_CLASSIFIED));
        assertThrows(UnsupportedOperationException.class, () -> model.declarations().clear());
        assertThrows(UnsupportedOperationException.class, () -> model.unacceptedCandidates().clear());
        assertThrows(UnsupportedOperationException.class, () -> model.symbolIndex().entries().clear());
        assertThrows(UnsupportedOperationException.class, () -> ambiguous.candidates().occurrences().clear());
        assertThrows(UnsupportedOperationException.class, () -> model.references().clear());
        assertThrows(UnsupportedOperationException.class, () -> model.semanticDiagnostics().clear());
        assertThrows(UnsupportedOperationException.class, () -> model.diagnostics().clear());
    }

    @Test void sameSpanWarningsRetainAllThreeStagesAndStableOrder() throws Exception {
        var input = source(root, Map.of("test.zil", "<OBJECT SENSOR (ACTION <ROOM NESTED>)>"));
        var model = complete(analyzer.analyze(input));
        assertEquals(List.of(UNSUPPORTED_DECLARATION_CONTEXT, UNSUPPORTED_PROPERTY_FORM, UNSUPPORTED_REFERENCE),
                model.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
        assertEquals(1, model.semanticDiagnostics().stream().map(SemanticDiagnostic::span).distinct().count());
        assertEquals(model, complete(analyzer.analyze(input)));
    }

    @Test void acceptedSourcePriorFindingsAreNotFabricatedOrDuplicated() throws Exception {
        // All currently implemented prior-stage findings are fatal. Suppressed
        // include syntax produces no finding; the only finding is semantic.
        var input = source(root, Map.of("test.zil", ";<INSERT-FILE \"unused\"> <OBJECT SENSOR (ACTION MISSING)>"));
        var result = analyzer.analyze(input);
        complete(result);
        assertTrue(input.diagnostics().isEmpty());
        assertEquals(input.diagnostics().size() + 1, result.diagnostics().size());
    }

    @Test void fatalDeclarationStopsClassificationAndBindingButKeepsIndependentFindings() throws Exception {
        var input = source(root, Map.of("test.zil", "<ROOM> <OBJECT SENSOR (ACTION)> <ROUTINE F ()> <ROUTINE F ()>"));
        var result = failed(analyzer.analyze(input));
        assertSame(input, result.source());
        assertEquals(List.of(INVALID_DECLARATION, DUPLICATE_DECLARATION),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

    @Test void fatalPropertyStopsBindingButKeepsIndependentPropertyFindings() throws Exception {
        var input = source(root, Map.of("test.zil", "<OBJECT SENSOR (ACTION) (SIZE 3 4) (ACTION MISSING)>"));
        var result = failed(analyzer.analyze(input));
        assertEquals(List.of(INVALID_PROPERTY_DECLARATION, INVALID_PROPERTY_DECLARATION),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
        assertSame(input, result.source());
    }

    @Test void nullInputsRejected() {
        assertThrows(NullPointerException.class, () -> analyzer.analyze(null));
        assertThrows(NullPointerException.class, () -> analyzer.analyze(null, SemanticAnalysisLimits.DEFAULT));
    }

    @ParameterizedTest @ValueSource(strings = {
            "<OBJECT SENSOR (ACTION MEASURE)> <ROUTINE MEASURE ()>",
            "<ROUTINE MEASURE ()> <OBJECT SENSOR (ACTION MEASURE)>",
            "<OBJECT\r\n SENSOR\r\n (ACTION ;INERT MEASURE)>\r\n<ROUTINE MEASURE ()>",
            "<GLOBAL MEASURE 0> <OBJECT SENSOR (ACTION MEASURE)> <ROUTINE MEASURE ()>",
            ";<ROUTINE MEASURE ()> <OBJECT SENSOR (ACTION MEASURE)> <ROUTINE MEASURE ()>"
    })
    void transformationsPreserveBindingNotNecessarilyPositions(String text) throws Exception {
        var a = source(root.resolve("a"), Map.of("test.zil", text));
        var b = source(root.resolve("b"), Map.of("test.zil", text));
        var model = complete(analyzer.analyze(a));
        assertEquals(model, complete(analyzer.analyze(b)));
        var ref = model.references().getFirst();
        assertEquals(SymbolDomain.ROUTINE, ref.reference().domain());
        var target = assertInstanceOf(ResolvedReference.class, ref.resolution()).target();
        assertEquals("MEASURE", target.name().value());
        assertEquals("MEASURE", text.substring(ref.reference().provenance().span().start().offset(),
                ref.reference().provenance().span().end().offset()));
    }

    @Test void addingCandidatesChangesOnlyApplicableBindings() throws Exception {
        String prefix = "<OBJECT SENSOR (ACTION CHECK) (SIZE LIMIT)> <CONSTANT LIMIT 3> ";
        for (int copies = 0; copies <= 2; copies++) {
            var model = complete(analyzer.analyze(source(root.resolve("case" + copies),
                    Map.of("test.zil", prefix + "<ROUTINE CHECK ()> ".repeat(copies)))));
            var refs = model.references();
            assertInstanceOf(ResolvedReference.class, refs.get(1).resolution());
            switch (copies) {
                case 0 -> assertInstanceOf(UnresolvedReference.class, refs.getFirst().resolution());
                case 1 -> assertInstanceOf(ResolvedReference.class, refs.getFirst().resolution());
                default -> assertInstanceOf(AmbiguousReference.class, refs.getFirst().resolution());
            }
        }
    }

    @Test void concurrentRepeatedSuccessAndFailureDoNotShareState() throws Exception {
        var good = source(root.resolve("good"), Map.of("test.zil", "<OBJECT SENSOR (ACTION CHECK)> <ROUTINE CHECK ()>"));
        var missing = source(root.resolve("missing"), Map.of("test.zil", "<OBJECT SENSOR (ACTION CHECK)>"));
        var invalid = source(root.resolve("invalid"), Map.of("test.zil", "<ROOM>"));
        var inputs = List.of(good, missing, invalid);
        var expected = inputs.stream().map(analyzer::analyze).toList();
        var jobs = new ArrayList<Callable<SemanticAnalysisResult>>();
        for (int i = 0; i < 24; i++) {
            var input = inputs.get(i % inputs.size());
            jobs.add(() -> analyzer.analyze(input));
        }
        try (var executor = Executors.newFixedThreadPool(4)) {
            var results = executor.invokeAll(jobs);
            for (int i = 0; i < results.size(); i++) assertEquals(expected.get(i % expected.size()), results.get(i).get());
        }
        assertEquals(expected.getFirst(), analyzer.analyze(good));
        assertEquals(expected.getFirst(), new StaticSemanticAnalyzer().analyze(good));
    }

    @Test void seed42SyntheticCharacterizationConservesBindingsAndOccurrences() throws Exception {
        var random = new Random(42L);
        var input = new StringBuilder("<OBJECT SENSOR ");
        var expected = new ArrayList<String>();
        int properties = 200;
        for (int i = 0; i < properties; i++) {
            switch (random.nextInt(4)) {
                case 0 -> { input.append("(ACTION CHECK) "); expected.add("ResolvedReference"); }
                case 1 -> { input.append("(ACTION MISSING) "); expected.add("UnresolvedReference"); }
                case 2 -> { input.append("(ACTION DUP) "); expected.add("AmbiguousReference"); }
                case 3 -> { input.append("(ACTION <COMPUTE>) "); expected.add("ReviewRequiredReference"); }
            }
        }
        input.append("> <ROUTINE CHECK ()> <ROUTINE DUP ()> <ROUTINE DUP ()>");
        var source = source(root, Map.of("test.zil", input.toString()));
        var model = complete(analyzer.analyze(source));
        assertEquals(properties, model.declarations().getFirst().properties().size());
        assertEquals(expected, model.references().stream().map(r -> r.resolution().getClass().getSimpleName()).toList());
        assertEquals(model, complete(analyzer.analyze(source)));
    }

    @ParameterizedTest @ValueSource(strings = {
            "<OBJECT SENSOR (ACTION 0)>",
            "<ROOM WORKSHOP (ACTION 0)>",
            "<OBJECT SENSOR (ACTION ;OLD 0)>",
            "<OBJECT\r\n SENSOR (ACTION\r\n 0)>"
    })
    void exactZeroRetainsOriginalAnnotationWithoutReference(String text) throws Exception {
        var input = source(root, Map.of("test.zil", text));
        var model = complete(analyzer.analyze(input));
        var property = model.declarations().getFirst().properties().getFirst();
        assertEquals(new PropertyClassification(PropertyRole.ACTION, PropertyDisposition.SUPPORTED),
                property.classification());
        var literal = assertInstanceOf(LiteralExpression.class, property.expressions().getFirst());
        assertEquals(ExpressionKind.INTEGER_LITERAL, literal.kind());
        assertSame(property.sourceNode().children().getLast(), literal.sourceNode());
        assertEquals(literal.sourceNode().span(), literal.provenance().span());
        assertEquals("0", literal.sourceNode().token().lexeme());
        assertTrue(model.references().isEmpty());
        assertTrue(model.semanticDiagnostics().isEmpty());
        assertEquals(model, complete(analyzer.analyze(input)));
    }

    @Test void mixedActionOperandsConservePropertiesAndAllSymbolicOutcomes() throws Exception {
        var input = source(root, Map.of("test.zil",
                "<OBJECT SENSOR (ACTION 0) (ACTION CHECK) (ACTION MISSING) "
                        + "(ACTION DUP) (ACTION <COMPUTE>)> "
                        + "<ROUTINE CHECK ()> <ROUTINE DUP ()> <ROUTINE DUP ()>"));
        var properties = new PropertyPass().analyze(new DeclarationPass().analyze(input));
        assertTrue(properties.successful());
        assertEquals(5, properties.propertyCandidatesExamined());
        assertEquals(5, properties.expressionsAnnotated());
        assertEquals(0, properties.malformedProperties());
        var references = new ReferencePass().analyze(properties);
        assertTrue(references.successful());
        assertEquals(4, references.referencesExamined());
        var model = complete(analyzer.analyze(input));
        assertEquals(5, model.declarations().getFirst().properties().size());
        assertEquals(references.references(), model.references());
        assertEquals(4, model.references().size());
        assertInstanceOf(ResolvedReference.class, model.references().get(0).resolution());
        assertInstanceOf(UnresolvedReference.class, model.references().get(1).resolution());
        assertInstanceOf(AmbiguousReference.class, model.references().get(2).resolution());
        assertInstanceOf(ReviewRequiredReference.class, model.references().get(3).resolution());
        assertEquals(model, complete(analyzer.analyze(input)));
    }

    @Test void zeroChargesNoReferenceBudgetButLiteralStillChargesExpressionBudget() throws Exception {
        var input = source(root, Map.of("test.zil", "<OBJECT SENSOR (ACTION 0)>"));
        var limits = new SemanticAnalysisLimits(DeclarationLimits.DEFAULT,
                new PropertyLimits(1000, 1, 1, 0), new ReferenceLimits(1000, 0, 0), 10000, 0);
        var model = complete(analyzer.analyze(input, limits));
        assertTrue(model.references().isEmpty());
        assertEquals(1, model.declarations().getFirst().properties().getFirst().expressions().size());
        var noExpressions = new SemanticAnalysisLimits(DeclarationLimits.DEFAULT,
                new PropertyLimits(1000, 1, 0, 0), new ReferenceLimits(1000, 0, 0), 10000, 0);
        assertEquals(List.of(SEMANTIC_RESOURCE_LIMIT_EXCEEDED),
                failed(analyzer.analyze(input, noExpressions)).semanticDiagnostics().stream()
                        .map(SemanticDiagnostic::code).toList());
        assertEquals(model, complete(analyzer.analyze(input, limits)));
    }

    @ParameterizedTest @ValueSource(strings = {
            "<DIRECTIONS ACTION> <OBJECT SENSOR (ACTION 0)>",
            "<OBJECT SENSOR (ACTION ;%0 0)>"
    })
    void zeroInReviewRequiredContextDoesNotSuppressReviewEvidence(String text) throws Exception {
        var model = complete(analyzer.analyze(source(root, Map.of("test.zil", text))));
        var property = model.declarations().stream().filter(d -> !d.properties().isEmpty())
                .findFirst().orElseThrow().properties().getFirst();
        assertEquals(PropertyDisposition.REVIEW_REQUIRED, property.classification().disposition());
        assertEquals(1, model.references().size());
        assertInstanceOf(ReviewRequiredReference.class, model.references().getFirst().resolution());
        assertEquals(List.of(UNSUPPORTED_PROPERTY_FORM, UNSUPPORTED_REFERENCE),
                model.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

    @Test void largeAmbiguousGroupIsSharedThroughPublishedModel() throws Exception {
        int n = 5_000;
        var input = source(root, Map.of("test.zil",
                "<OBJECT SENSOR " + "(ACTION DUP) ".repeat(n) + "> " + "<ROUTINE DUP ()> ".repeat(n)));
        var model = complete(analyzer.analyze(input));
        var group = model.symbolIndex().group(key(SymbolDomain.ROUTINE, "DUP")).orElseThrow();
        assertEquals(n, group.occurrences().size());
        assertEquals(n, model.references().size());
        for (var ref : model.references()) {
            assertSame(group, assertInstanceOf(AmbiguousReference.class, ref.resolution()).candidates());
        }
        assertEquals(n * 2 - 1, model.semanticDiagnostics().size());
    }
}
