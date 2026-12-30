package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.include.IncludeResolutionResult;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.syntax.*;
import com.acf.zork.parser.source.zil.verification.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.completeness.AssessmentExecutionStatus.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.completeness.PipelineReportAssertions.assertProjection;

/**
 * Ordinary, synthetic cross-stage acceptance tests. Expectations are stated
 * from the restricted static coverage contract, not captured from a prior run.
 * No historical source, fixture, baseline or opt-in Maven profile is required.
 */
class CompletenessPipelineIntegrationTest {
    @TempDir Path root;
    private final UnsupportedConstructRecognizer recognizer = new UnsupportedConstructRecognizer();
    private final CompletenessAssessor assessor = new CompletenessAssessor();
    private final CompletenessReportWriter writer = new CompletenessReportWriter();

    private static final String ENTRY = """
            <INSERT-FILE "dependency">
            <INSERT-FILE "dependency">
            <OBJECT INSTRUMENT (DESC "SYNTHETIC-PRIVATE-λ") (CALIBRATION 42) (ACTION ABSENT)>
            <QUOTE <OBJECT NEVER-ACTIVE>>
            ;<OBJECT ALSO-INACTIVE>
            42
            """;
    private static final Map<String, String> FILES = Map.of(
            "src/root.zil", ENTRY,
            "src/dependency.zil", "<MYSTERY-SYNTHETIC> <ROUTINE CHECK () <WORK>>",
            "unused.zil", "<MYSTERY-SYNTHETIC> <OBJECT NOT-REACHABLE>");
    private record Pipeline(SemanticAnalysisResult.Success input, RecognitionResult recognition,
                            CompletenessAssessment report, byte[] bytes) {}

    private Pipeline run(Path directory, Map<String, String> files) throws Exception {
        var input = assertInstanceOf(SemanticAnalysisResult.Success.class,
                RecognitionFixtures.analyze(directory, files));
        var recognition = recognizer.recognize(input);
        var report = assessor.assess(input, recognition);
        assertEquals(RecognitionStatus.COMPLETE, recognition.status());
        assertEquals(input.identity(), recognition.identity());
        assertEquals(input.identity(), report.identity());
        assertEquals(input.manifest(), report.scope().manifest());
        assertSame(input.manifest(), report.scope().manifest());
        assertEquals(recognition.scope(), report.scope());
        assertEquals(input.diagnostics(), recognition.upstreamDiagnostics());
        assertEquals(input.diagnostics(), report.upstreamDiagnostics());
        assertTrue(report.outcomes().containsAll(recognition.outcomes()));
        assertEquals(COMPLETE, report.executionStatus());
        assertTrue(report.inventory().hasExhaustivenessEvidence());
        assertOriginalOccurrences(input, report);
        byte[] bytes = writer.write(report);
        assertProjection(report, bytes);
        return new Pipeline(input, recognition, report, bytes);
    }

    @Test void independentlyCountedMultiDocumentInventoryReconcilesAllNineCategories() throws Exception {
        var pipeline = run(root, FILES);
        var report = pipeline.report();
        assertEquals(LanguageCoverageStatus.PARTIAL, report.coverageStatus());
        assertEquals(List.of(CoverageFixtures.ROOT, CoverageFixtures.DEP), report.scope().reachableDocuments());
        assertEquals(List.of(CoverageFixtures.OTHER), report.scope().unreferencedDocuments().orElseThrow());
        assertTrue(report.scope().unavailableRequiredDocuments().isEmpty());
        assertEquals(2, pipeline.input().source().occurrences().size());
        assertEquals(2, pipeline.input().source().documents().size());

        // Independent oracle: two include forms, one object, a direct quote,
        // one unknown form and one routine. Header/name per accepted declaration,
        // one excluded routine evaluation, one quoted/suppressed header each.
        // Three properties each have a role, shape and one operand; ACTION
        // has one symbolic reference. Direct quote and suppression supply
        // three reader obligations; suppression and integer supply two residuals.
        // Seven positive prerequisite obligations complete the inventory.
        long[] expectedByCategory = {6, 7, 3, 6, 1, 3, 2, 2, 7};
        for (var kind : CoverageObligationKind.values()) {
            long expected = expectedByCategory[Integer.parseInt(kind.contractId().substring(3)) - 1];
            assertEquals(expected, report.inventory().obligations().stream().filter(id -> id.kind() == kind).count(), kind.name());
            assertEquals(expected, report.inventory().exhaustiveCategories().stream()
                    .filter(p -> p.kind() == kind).findFirst().orElseThrow().accountedCount(), kind.name());
        }
        assertEquals(new CompletenessSummary(37, 27, 1, 3, 3, 3, 0, 0), CompletenessSummary.from(report));

        // Pay attention to roles rather than token spelling or diagnostic count.
        assertDisposition(report, DECLARATION_PROPERTY, "role", "(CALIBRATION 42)", RECOGNIZED_UNSUPPORTED);
        assertDisposition(report, PROPERTY_VALUE_EXPRESSION, "property-shape", "(CALIBRATION 42)", UNCLASSIFIED);
        assertDisposition(report, PROPERTY_VALUE_EXPRESSION, "expression-classification", "42", SUPPORTED);
        assertDisposition(report, SYMBOLIC_REFERENCE, "reference.ROUTINE", "ABSENT", SUPPORTED);
        assertDisposition(report, DECLARATION_KIND_AND_CONTEXT, "header", "<OBJECT NEVER-ACTIVE>", OUT_OF_SCOPE);
        assertDisposition(report, DECLARATION_KIND_AND_CONTEXT, "header", "<OBJECT ALSO-INACTIVE>", SUPPRESSED);
        assertDisposition(report, UNCLASSIFIED_ACTIVE_CONSTRUCT, "residual", "42", UNCLASSIFIED);

        var reference = pipeline.input().model().references().getFirst();
        assertInstanceOf(UnresolvedReference.class, reference.resolution());
        var ref = report.outcomes().stream().filter(o -> o.id().kind() == SYMBOLIC_REFERENCE).findFirst().orElseThrow();
        assertSame(reference, assertInstanceOf(SemanticEvidence.AnalyzedReference.class,
                ref.evidence().getFirst().semanticEvidence().orElseThrow()).value());
        assertEquals(2, report.upstreamDiagnostics().size()); // unsupported property, unresolved reference
        String json = new String(pipeline.bytes(), StandardCharsets.UTF_8);
        for (String forbidden : List.of("SYNTHETIC-PRIVATE", "INSTRUMENT", "NEVER-ACTIVE", "ALSO-INACTIVE",
                "NOT-REACHABLE", "MYSTERY-SYNTHETIC", "ABSENT", root.toString(), "sourceNode")) {
            assertFalse(json.contains(forbidden), forbidden);
        }
    }

    static Stream<Arguments> supportedAndReviewCases() {
        return Stream.of(
                Arguments.of("", LanguageCoverageStatus.COMPLETE),
                Arguments.of("<OBJECT DEVICE (DESC \"Synthetic\")>", LanguageCoverageStatus.COMPLETE),
                Arguments.of("<ROUTINE SIGNAL () <WORK .X ,Y>>", LanguageCoverageStatus.COMPLETE),
                Arguments.of(";<OBJECT HIDDEN> '<OBJECT INERT>", LanguageCoverageStatus.COMPLETE),
                Arguments.of("<OBJECT DEVICE (ACTION ABSENT)>", LanguageCoverageStatus.COMPLETE),
                Arguments.of("<ROUTINE CHECK ()> <ROUTINE CHECK ()> <OBJECT DEVICE (ACTION CHECK)>", LanguageCoverageStatus.COMPLETE),
                Arguments.of("<MYSTERY-SYNTHETIC>", LanguageCoverageStatus.PARTIAL),
                Arguments.of("<DEFMAC SYNTH () <WORK>>", LanguageCoverageStatus.PARTIAL),
                Arguments.of("<COND (<TEST> <WORK>)>", LanguageCoverageStatus.PARTIAL),
                Arguments.of(";%<OBJECT HIDDEN>", LanguageCoverageStatus.PARTIAL),
                Arguments.of("'<OUTER %%X>", LanguageCoverageStatus.PARTIAL),
                Arguments.of("<OBJECT DEVICE (ACTION <COMPUTE>)>", LanguageCoverageStatus.PARTIAL),
                Arguments.of("<OBJECT DEVICE (ACTION <OBJECT NESTED>)>", LanguageCoverageStatus.PARTIAL));
    }

    @ParameterizedTest @MethodSource("supportedAndReviewCases")
    void independentContractExamplesSurviveTheEntirePipeline(String source, LanguageCoverageStatus expected) throws Exception {
        var result = run(root, Map.of("src/root.zil", source));
        assertEquals(expected, result.report().coverageStatus());
        var summary = CompletenessSummary.from(result.report());
        assertEquals(expected == LanguageCoverageStatus.PARTIAL, summary.recognizedUnsupported() + summary.unclassified() > 0);
        assertEquals(0, summary.evidenceGaps());
        assertEquals(0, summary.pending());
    }

    static Stream<Arguments> dependencyFailures() {
        return Stream.of(
                Arguments.of("<OBJECT DEVICE (DESC \"unterminated", "LEXICAL"),
                Arguments.of("<OBJECT DEVICE", "STRUCTURAL"),
                Arguments.of("<INSERT-FILE \"absent\">", "DEPENDENCY"),
                Arguments.of("<INSERT-FILE \"root\">", "DEPENDENCY"),
                Arguments.of("<INSERT-FILE <COMPUTE>>", "DEPENDENCY"));
    }

    @ParameterizedTest @MethodSource("dependencyFailures")
    void actualUpstreamFailuresPreserveDiagnosticsWithoutInventingOccurrences(String source, String failedStage) throws Exception {
        var failed = assertInstanceOf(IncludeResolutionResult.Failure.class,
                RecognitionFixtures.resolve(root, Map.of("src/root.zil", source)));
        var recognition = recognizer.recognize(failed);
        var report = assessor.assess(failed, recognition);
        assertEquals(INCOMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertFalse(report.scope().established());
        assertEquals(failed.diagnostics(), report.upstreamDiagnostics());
        assertTrue(report.outcomes().stream().allMatch(o -> o.id().location() instanceof CoverageLocation.PrerequisiteLocation));
        assertTrue(report.inventory().exhaustiveCategories().isEmpty());
        var json = assertProjection(report, writer.write(report));
        boolean stagePresent = false;
        for (var diagnostic : json.get("upstreamDiagnostics")) {
            stagePresent |= failedStage.equals(diagnostic.get("stage").stringValue());
        }
        assertTrue(stagePresent, failedStage);
    }

    @Test void semanticFailureAndMissingSemanticStageRemainDifferentFromCompletedAnalysis() throws Exception {
        var graph = assertInstanceOf(IncludeResolutionResult.Success.class, RecognitionFixtures.resolve(root,
                Map.of("src/root.zil", ";%%X <OBJECT>")));
        var missing = assessor.assess(graph, recognizer.recognize(graph));
        var failed = assertInstanceOf(SemanticAnalysisResult.Failure.class, new StaticSemanticAnalyzer().analyze(graph.source()));
        var assessed = assessor.assess(failed, recognizer.recognize(failed));
        for (var report : List.of(missing, assessed)) {
            assertEquals(INCOMPLETE, report.executionStatus());
            assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
            assertTrue(report.scope().established());
            assertEquals(1, CompletenessSummary.from(report).recognizedUnsupported());
            assertFalse(report.inventory().hasExhaustivenessEvidence());
            assertProjection(report, writer.write(report));
        }
        assertEquals(graph.diagnostics(), missing.upstreamDiagnostics());
        assertEquals(failed.diagnostics(), assessed.upstreamDiagnostics());
        assertNotEquals(missing.upstreamDiagnostics(), assessed.upstreamDiagnostics());
    }

    @Test void normalExecutionWithoutAllRecognitionEvidenceCannotCertifyEvenWithoutDiagnostics() throws Exception {
        var input = RecognitionFixtures.success(root, "<MYSTERY-SYNTHETIC> <MYSTERY-SYNTHETIC>");
        var complete = recognizer.recognize(input);
        var truncated = new RecognitionResult(complete.profile(), complete.identity(), complete.scope(),
                List.of(complete.outcomes().getFirst()), complete.upstreamDiagnostics(), complete.status(), complete.rationale());
        var report = assessor.assess(input, truncated);
        assertEquals(COMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertTrue(report.upstreamDiagnostics().isEmpty());
        assertTrue(report.outcomes().contains(truncated.outcomes().getFirst()));
        assertInstanceOf(ObligationOutcome.EvidenceGap.class, report.outcomes().stream()
                .filter(o -> o.id().equals(complete.outcomes().getLast().id())).findFirst().orElseThrow());
        assertFalse(report.inventory().hasExhaustivenessEvidence());
        assertProjection(report, writer.write(report));
    }

    @Test void fatalAssessmentConflictKeepsPreviouslyAdmittedFindingsAndSerializesFailure() throws Exception {
        var input = RecognitionFixtures.success(root, "<MYSTERY-SYNTHETIC> <OBJECT DEVICE (ACTION ABSENT)>");
        var recognition = recognizer.recognize(input);
        var original = input.model();
        var ref = original.references().getFirst();
        var conflicting = new SemanticModel(original.source(), original.declarations(), original.unacceptedCandidates(),
                original.symbolIndex(), List.of(ref, ref), original.semanticDiagnostics());
        var report = assessor.assess(new SemanticAnalysisResult.Success(conflicting), recognition);
        assertEquals(FAILED, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertEquals(1, CompletenessSummary.from(report).unclassified());
        assertEquals(input.diagnostics(), report.upstreamDiagnostics());
        assertFalse(report.inventory().hasExhaustivenessEvidence());
        assertProjection(report, writer.write(report));
        assertEquals(LanguageCoverageStatus.PARTIAL, assessor.assess(input, recognition).coverageStatus());
    }

    @Test void independentlyBoundedRecognitionAssessmentAndSerializationFailClosedAndRecover() throws Exception {
        var input = RecognitionFixtures.success(root, "<MYSTERY-SYNTHETIC> <MYSTERY-SYNTHETIC>");
        var full = recognizer.recognize(input);
        var expected = assessor.assess(input, full);
        byte[] canonical = writer.write(expected);
        for (var limit : List.of(new RecognitionLimits(0, 100, 100), new RecognitionLimits(1000, 1, 100))) {
            var recognition = recognizer.recognize(input, limit);
            assertFalse(recognition.completed());
            var report = assessor.assess(input, recognition);
            assertEquals(INCOMPLETE, report.executionStatus());
            assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
            assertTrue(report.outcomes().containsAll(recognition.outcomes()));
            assertProjection(report, writer.write(report));
        }
        for (var limit : List.of(new CompletenessLimits(0, 100, 100), new CompletenessLimits(1000, 1, 100))) {
            var report = assessor.assess(input, full, limit);
            assertEquals(INCOMPLETE, report.executionStatus());
            assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
            assertTrue(report.outcomes().contains(full.outcomes().getFirst()));
            assertProjection(report, writer.write(report));
        }
        assertThrows(CompletenessReportWriter.ReportLimitExceededException.class,
                () -> writer.write(expected, new CompletenessLimits(1000, 1000, canonical.length - 1)));
        assertArrayEquals(canonical, writer.write(expected, new CompletenessLimits(1000, 1000, canonical.length)));
        assertEquals(full, recognizer.recognize(input));
        assertEquals(expected, assessor.assess(input, full));
        assertArrayEquals(canonical, writer.write(expected));
    }

    @Test void independentCheckoutAndManifestOrderProduceIdenticalBytes() throws Exception {
        var first = run(root.resolve("first"), FILES);
        var reversed = new LinkedHashMap<String, String>();
        FILES.keySet().stream().sorted(Comparator.reverseOrder()).forEach(k -> reversed.put(k, FILES.get(k)));
        var second = run(root.resolve("second"), reversed);
        assertEquals(first.report(), second.report());
        assertArrayEquals(first.bytes(), second.bytes());
    }

    @Test void whitespaceAndRepeatedOccurrenceMetamorphismsPreserveExpectedRelations() throws Exception {
        var first = run(root.resolve("base"), Map.of("src/root.zil", "<MYSTERY-SYNTHETIC> <OBJECT DEVICE>"));
        var spaced = run(root.resolve("spacing"), Map.of("src/root.zil", "\n <MYSTERY-SYNTHETIC>\r\n  <OBJECT  DEVICE> "));
        assertEquals(CompletenessSummary.from(first.report()), CompletenessSummary.from(spaced.report()));
        assertNotEquals(first.report().scope().manifest(), spaced.report().scope().manifest());
        assertFalse(Arrays.equals(first.bytes(), spaced.bytes()));
        var repeated = run(root.resolve("repeated"), Map.of("src/root.zil",
                "<MYSTERY-SYNTHETIC> <OBJECT DEVICE> <MYSTERY-SYNTHETIC>"));
        var before = CompletenessSummary.from(first.report());
        var after = CompletenessSummary.from(repeated.report());
        assertEquals(before.inventoried() + 1, after.inventoried());
        assertEquals(before.unclassified() + 1, after.unclassified());
        assertEquals(before.supported(), after.supported());
    }

    @Test void acceptedEvidenceSupportsConcurrentReplaysEvenAfterSourceFilesAreRemoved() throws Exception {
        var pipeline = run(root, FILES);
        for (String path : FILES.keySet()) Files.delete(root.resolve(path));
        try (var executor = Executors.newFixedThreadPool(4)) {
            List<Callable<byte[]>> jobs = Collections.nCopies(16, () -> {
                var recognition = recognizer.recognize(pipeline.input());
                assertEquals(pipeline.recognition(), recognition);
                var report = assessor.assess(pipeline.input(), recognition);
                assertEquals(pipeline.report(), report);
                return writer.write(report);
            });
            for (var future : executor.invokeAll(jobs)) assertArrayEquals(pipeline.bytes(), future.get());
        }
        assertThrows(UnsupportedOperationException.class, () -> pipeline.report().outcomes().clear());
        assertThrows(UnsupportedOperationException.class, () -> pipeline.report().inventory().obligations().clear());
        assertThrows(UnsupportedOperationException.class, () -> pipeline.report().outcomes().getFirst().evidence().clear());
    }

    @Test void deterministicStressConservesDistinctRepeatedOccurrences() throws Exception {
        int n = 256;
        var pipeline = run(root, Map.of("src/root.zil", "<MYSTERY-SYNTHETIC>\n".repeat(n)));
        assertEquals(LanguageCoverageStatus.PARTIAL, pipeline.report().coverageStatus());
        assertEquals(new CompletenessSummary(n + 7, 7, 0, n, 0, 0, 0, 0), CompletenessSummary.from(pipeline.report()));
        var locations = pipeline.report().inventory().obligations().stream()
                .filter(id -> id.kind() == ACTIVE_TOP_LEVEL_FORM)
                .map(id -> ((CoverageLocation.SourceOccurrenceLocation) id.location()).provenance()).toList();
        for (int i = 0; i < n; i++) {
            assertEquals(i, locations.get(i).expressionIndex());
            assertEquals(i + 1, locations.get(i).span().start().line());
        }
    }

    @Test void emptyReachableDocumentsHaveExplicitZeroAccountingRatherThanDisappearing() throws Exception {
        var result = run(root, Map.of("src/root.zil", "<INSERT-FILE \"dependency\">",
                "src/dependency.zil", "", "unused.zil", "<MYSTERY-SYNTHETIC>"));
        assertEquals(LanguageCoverageStatus.COMPLETE, result.report().coverageStatus());
        assertEquals(new CompletenessSummary(9, 9, 0, 0, 0, 0, 0, 0), CompletenessSummary.from(result.report()));
        var rows = assertProjection(result.report(), result.bytes()).get("documentAccounting");
        assertEquals(3, rows.size());
        assertEquals("src/root.zil", rows.get(0).get("path").stringValue());
        assertEquals("src/dependency.zil", rows.get(1).get("path").stringValue());
        assertEquals(0, rows.get(1).get("inventoried").longValue());
        assertTrue(rows.get(2).get("path").isNull());
    }

    @Test void mismatchedManifestCannotContributeRecognitionEvidenceEvenWithSameImportIdentity() throws Exception {
        var a = run(root.resolve("a"), Map.of("src/root.zil", "<MYSTERY-SYNTHETIC>"));
        var b = run(root.resolve("b"), Map.of("src/root.zil", "<OBJECT DEVICE>"));
        assertEquals(a.input().identity(), b.input().identity());
        var report = assessor.assess(b.input(), a.recognition());
        assertEquals(INCOMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertEquals(b.input().manifest(), report.scope().manifest());
        assertEquals(0, CompletenessSummary.from(report).unclassified());
        assertFalse(report.inventory().hasExhaustivenessEvidence());
        assertProjection(report, writer.write(report));
        assertArrayEquals(b.bytes(), writer.write(assessor.assess(b.input(), b.recognition())));
    }

    @Test void unverifiedChangedBytesAreRejectedBeforeDownstreamAnalysis() throws Exception {
        var result = run(root, Map.of("src/root.zil", "<OBJECT DEVICE>"));
        Files.writeString(root.resolve("src/root.zil"), "<OBJECT SENSOR>", StandardCharsets.UTF_8);
        var failure = assertInstanceOf(SourceVerificationResult.Failure.class,
                new SourceVerifier().verify(root, result.input().manifest()));
        assertEquals(1, failure.failures().size());
        assertEquals(SourceVerificationCode.SOURCE_DIGEST_MISMATCH, failure.failures().getFirst().code());
        assertEquals(Optional.of(CoverageFixtures.ROOT), failure.failures().getFirst().path());
        // The immutable previously accepted snapshot is independent of failed reverification.
        assertArrayEquals(result.bytes(), writer.write(assessor.assess(result.input(), recognizer.recognize(result.input()))));
    }

    @Test void semanticResourceExhaustionAndDiagnosticLinkExhaustionNeverCertify() throws Exception {
        var graph = assertInstanceOf(IncludeResolutionResult.Success.class, RecognitionFixtures.resolve(root,
                Map.of("src/root.zil", "<OBJECT DEVICE (CALIBRATION 42)>")));
        var defaults = SemanticAnalysisLimits.DEFAULT;
        var failed = assertInstanceOf(SemanticAnalysisResult.Failure.class, new StaticSemanticAnalyzer().analyze(graph.source(),
                new SemanticAnalysisLimits(defaults.declarations(), defaults.properties(), defaults.references(), 0, 100)));
        assertTrue(failed.semanticDiagnostics().stream().anyMatch(d -> d.code() == SemanticDiagnosticCode.SEMANTIC_RESOURCE_LIMIT_EXCEEDED));
        var incomplete = assessor.assess(failed, recognizer.recognize(failed));
        assertEquals(INCOMPLETE, incomplete.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, incomplete.coverageStatus());
        assertProjection(incomplete, writer.write(incomplete));

        var input = assertInstanceOf(SemanticAnalysisResult.Success.class, new StaticSemanticAnalyzer().analyze(graph.source()));
        var limited = recognizer.recognize(input, new RecognitionLimits(1000, 1000, 0));
        assertEquals(RecognitionStatus.DIAGNOSTIC_LINK_LIMIT_EXCEEDED, limited.status());
        var report = assessor.assess(input, limited);
        assertEquals(INCOMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertEquals(input.diagnostics(), report.upstreamDiagnostics());
        assertProjection(report, writer.write(report));
        assertEquals(LanguageCoverageStatus.PARTIAL, assessor.assess(input, recognizer.recognize(input)).coverageStatus());
    }

    private static void assertDisposition(CompletenessAssessment report, CoverageObligationKind kind, String role,
                                          String fragment, ConstructDisposition expected) {
        var matching = report.outcomes().stream().filter(o -> o.id().kind() == kind && o.id().role().equals(role))
                .filter(o -> o.id().location() instanceof CoverageLocation.SourceOccurrenceLocation)
                .filter(o -> {
                    var span = ((CoverageLocation.SourceOccurrenceLocation) o.id().location()).provenance().span();
                    return span.sourcePath().equals(CoverageFixtures.ROOT)
                            && ENTRY.substring(span.start().offset(), span.end().offset()).equals(fragment);
                }).toList();
        assertEquals(1, matching.size(), kind + ":" + role + ":" + fragment);
        assertEquals(expected, assertInstanceOf(ObligationOutcome.Classified.class, matching.getFirst()).disposition());
    }

    // Independent generic AST walk only for verifying original provenance;
    // it neither classifies constructs nor derives expected inventory membership.
    private static void assertOriginalOccurrences(SemanticAnalysisResult.Success input, CompletenessAssessment report) {
        var spans = new HashSet<SourceProvenance>();
        for (var doc : input.source().documents()) {
            var expressions = doc.document().expressions();
            for (int index = 0; index < expressions.size(); index++) {
                var nodes = new ArrayDeque<SyntaxNode>();
                nodes.push(expressions.get(index));
                while (!nodes.isEmpty()) {
                    var node = nodes.pop();
                    spans.add(SourceProvenance.of(index, node));
                    switch (node) {
                        case CompoundNode compound -> nodes.addAll(compound.children());
                        case PrefixNode prefix -> nodes.push(prefix.operand());
                        case TypedNode typed -> nodes.push(typed.operand());
                        case AtomNode ignored -> { }
                    }
                }
            }
        }
        assertEquals(report.inventory().obligations().size(), new HashSet<>(report.inventory().obligations()).size());
        for (var outcome : report.outcomes()) {
            if (outcome.id().location() instanceof CoverageLocation.SourceOccurrenceLocation original) {
                assertTrue(spans.contains(original.provenance()), outcome.id().toString());
            }
            for (var evidence : outcome.evidence()) {
                assertEquals(input.identity(), evidence.identity());
                assertSame(input.manifest(), evidence.manifest());
                if (evidence.location() instanceof CoverageLocation.SourceOccurrenceLocation original) {
                    assertTrue(spans.contains(original.provenance()), evidence.location().toString());
                }
                for (var diagnostic : evidence.diagnostics()) {
                    assertTrue(input.diagnostics().stream().anyMatch(d -> d == diagnostic));
                }
            }
        }
    }

}
