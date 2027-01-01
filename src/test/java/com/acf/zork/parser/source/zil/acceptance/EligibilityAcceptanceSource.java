package com.acf.zork.parser.source.zil.acceptance;

import com.acf.zork.parser.source.*;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.*;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.manifest.*;
import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.verification.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Independently authored static-metalanguage fixtures and public contract oracles. */
final class EligibilityAcceptanceSource {
    static final SourcePath ROOT = new SourcePath("src/root.zil");
    static final SourcePath DEP = new SourcePath("src/instrument.zil");
    static final SourcePath UNUSED = new SourcePath("unused.zil");
    static final PolicyIdentity POLICY = new PolicyIdentity(new ConsumerIdentity("static-reference"),
            "strict-static-eligibility", "1.0.0");
    static final CoverageProfileIdentity PROFILE = new CoverageProfileIdentity("zil-restricted-static-coverage", "1.0.0");
    static final Sha256Digest PLACEHOLDER = new Sha256Digest("0".repeat(64));
    static final Set<String> REQUIREMENTS = Set.of(
            "REQ-STG-01", "REQ-STG-02", "REQ-STG-03", "REQ-STG-04", "REQ-STG-05", "REQ-STG-06",
            "REQ-CAP-01", "REQ-CAP-02", "REQ-CAP-03", "REQ-CAP-04", "REQ-CAP-05", "REQ-CAP-06",
            "REQ-CAP-07", "REQ-CAP-08", "REQ-CAP-09",
            "REQ-INT-01", "REQ-INT-02", "REQ-INT-03", "REQ-PRE-01", "REQ-PRE-02");

    private EligibilityAcceptanceSource() {}

    static ZilParseRequest request(String revision) {
        return new ZilParseRequest(new SourceRevision("https://example.test/eligibility-acceptance",
                new GitRevision(revision.repeat(40))), 1, "000007", ROOT, StandardCharsets.UTF_8,
                new ZilBuildOptions(Map.of("MODE", "STATIC")));
    }

    static ToolIdentity tool(String revision) {
        return new ToolIdentity("project-zork-zil-importer", "1.0.0", new GitRevision(revision.repeat(40)));
    }

    static Map<SourcePath, String> single(String text) {
        return Map.of(ROOT, text);
    }

    static Map<SourcePath, String> multi() {
        var files = new LinkedHashMap<SourcePath, String>();
        files.put(ROOT, "<INSERT-FILE \"instrument\">\n<OBJECT SENSOR (ACTION MEASURE)>");
        files.put(DEP, "<ROUTINE MEASURE ()>");
        files.put(UNUSED, "<UNREACHABLE-SYNTHETIC>");
        return files;
    }

    static SourceManifest manifest(Map<SourcePath, String> files, String revision) throws Exception {
        var entries = new ArrayList<SourceFileEntry>();
        for (var file : files.entrySet()) {
            byte[] bytes = file.getValue().getBytes(StandardCharsets.UTF_8);
            String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            entries.add(new SourceFileEntry(file.getKey(), bytes.length, new Sha256Digest(sha)));
        }
        return new SourceManifest(1, request(revision), entries);
    }

    static void write(Path root, Map<SourcePath, String> files) throws Exception {
        for (var file : files.entrySet()) {
            Path target = root.resolve(file.getKey().value());
            Files.createDirectories(target.getParent());
            Files.writeString(target, file.getValue(), StandardCharsets.UTF_8);
        }
    }

    static IncludeResolutionResult resolve(Path root, SourceManifest manifest, ToolIdentity tool) {
        var verified = assertInstanceOf(SourceVerificationResult.Success.class,
                new SourceVerifier().verify(root, manifest));
        return new IncludeResolver().resolve(verified.source(), tool);
    }

    static ReviewAggregationInput pipeline(Path root, Map<SourcePath, String> files,
                                           List<SourcePath> reachable, List<SourcePath> unused) throws Exception {
        return pipeline(root, files, reachable, unused, "3", "4");
    }

    static ReviewAggregationInput pipeline(Path root, Map<SourcePath, String> files,
                                           List<SourcePath> reachable, List<SourcePath> unused,
                                           String revision, String importer) throws Exception {
        write(root, files);
        var manifest = manifest(files, revision);
        var expectedManifest = manifest(files, revision);
        var expectedScope = new CoverageScope(expectedManifest, reachable, Optional.of(unused), List.of());
        var graph = assertInstanceOf(IncludeResolutionResult.Success.class, resolve(root, manifest, tool(importer)));
        var semantic = assertInstanceOf(SemanticAnalysisResult.Success.class,
                new StaticSemanticAnalyzer().analyze(graph.source()));
        var recognition = new UnsupportedConstructRecognizer().recognize(semantic);
        var assessment = new CompletenessAssessor().assess(semantic, recognition);
        var expected = EvidenceSnapshot.of(new ImportIdentity(request(revision), tool(importer)), PROFILE,
                expectedScope, PLACEHOLDER);
        var observed = EvidenceSnapshot.of(assessment.identity(), assessment.profile(), assessment.scope(), PLACEHOLDER);
        assertEquals(expected, observed, "independently declared identities and population");
        return bind(new ReviewAggregationInput(new EligibilityContext(expected, observed), Optional.of(assessment),
                Optional.of(recognition), Optional.of(semantic), Optional.of(graph), Optional.empty()));
    }

    static ReviewAggregationInput single(Path root, String text) throws Exception {
        return pipeline(root, single(text), List.of(ROOT), List.of());
    }

    static ReviewAggregationInput bind(ReviewAggregationInput draft) {
        var digest = EvidenceSnapshotBinder.fingerprint(draft);
        return context(draft, new EligibilityContext(withDigest(draft.context().expected(), digest),
                withDigest(draft.context().observed(), digest)));
    }

    static EvidenceSnapshot withDigest(EvidenceSnapshot s, Sha256Digest digest) {
        return new EvidenceSnapshot(s.source(), s.importer(), s.profile(), s.scope(), Optional.of(digest));
    }

    static ReviewAggregationInput context(ReviewAggregationInput input, EligibilityContext context) {
        return new ReviewAggregationInput(context, input.assessment(), input.recognition(), input.semantic(),
                input.dependency(), input.verificationFailure());
    }

    static ReviewAggregationInput interrupted(CompletenessAssessment assessment, RecognitionResult recognition,
                                               Optional<SemanticAnalysisResult> semantic,
                                               IncludeResolutionResult graph) {
        // An unfinished pipeline is not trusted. A matching claim must not make it eligible.
        var claim = EvidenceSnapshot.of(assessment.identity(), assessment.profile(), assessment.scope(), PLACEHOLDER);
        return new ReviewAggregationInput(new EligibilityContext(claim, claim), Optional.of(assessment),
                Optional.of(recognition), semantic, Optional.of(graph), Optional.empty());
    }

    static EligibilityResult evaluate(ReviewAggregationInput input) {
        return new EligibilityEvaluator().evaluate(POLICY, input);
    }

    static RequirementOutcome outcome(EligibilityResult result, String id) {
        return result.outcomes().stream().filter(o -> o.requirement().value().equals(id)).findFirst().orElseThrow();
    }

    static void partition(EligibilityResult result) {
        assertTrue(result.accounting().populationEstablished());
        var ids = new HashSet<String>();
        for (var o : result.outcomes()) assertTrue(ids.add(o.requirement().value()));
        for (var id : result.accounting().pending()) assertTrue(ids.add(id.value()));
        assertEquals(REQUIREMENTS, ids);
    }

    static Set<ReviewFindingKind> kinds(EligibilityResult result) {
        return result.review().findings().stream().map(ReviewFinding::kind).collect(Collectors.toSet());
    }

    static void links(EligibilityResult result) {
        var anchors = new HashSet<EvidenceId>();
        var findings = new HashSet<FindingId>();
        result.review().evidence().forEach(a -> assertTrue(anchors.add(a.id())));
        result.review().findings().forEach(f -> {
            assertTrue(findings.add(f.id()));
            assertTrue(anchors.contains(f.primaryEvidence()));
            assertTrue(anchors.containsAll(f.evidence()));
        });
        for (var o : result.outcomes()) assertTrue(anchors.containsAll(o.evidence()));
        var pairs = new HashSet<List<String>>();
        for (var effect : result.effects()) {
            assertTrue(findings.contains(effect.finding()));
            assertTrue(anchors.containsAll(effect.evidence()));
            assertTrue(pairs.add(List.of(effect.requirement().value(), effect.finding().value())));
            assertTrue(outcome(result, effect.requirement().value()).evidence().containsAll(effect.evidence()));
        }
    }

    static void rejected(PolicyIdentity policy, ReviewAggregationInput input, EligibilityResult decision) {
        var calls = new AtomicInteger();
        var sideEffects = new ArrayList<String>();
        assertThrows(EligibilityRejectionException.class, () -> new EligibilityGate().execute(policy, input, decision, () -> {
            calls.incrementAndGet();
            sideEffects.add("entered");
            return 1;
        }));
        assertEquals(0, calls.get());
        assertTrue(sideEffects.isEmpty());
    }

    static void permitted(ReviewAggregationInput input, EligibilityResult decision) {
        var calls = new AtomicInteger();
        var sideEffects = new ArrayList<String>();
        assertEquals("accepted", new EligibilityGate().execute(POLICY, input, decision, () -> {
            calls.incrementAndGet();
            sideEffects.add("entered");
            return "accepted";
        }));
        assertEquals(1, calls.get());
        assertEquals(List.of("entered"), sideEffects);
    }
}
