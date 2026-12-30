package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.manifest.*;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.verification.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Independent synthetic source fixtures; never rely on historical content. */
final class RecognitionFixtures {
    private RecognitionFixtures() {}

    static IncludeResolutionResult resolve(Path root, Map<String, String> files) throws Exception {
        var entries = new ArrayList<SourceFileEntry>();
        for (var entry : files.entrySet()) {
            var bytes = entry.getValue().getBytes(StandardCharsets.UTF_8);
            var target = root.resolve(entry.getKey());
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
            entries.add(new SourceFileEntry(new SourcePath(entry.getKey()), bytes.length,
                    new Sha256Digest(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)))));
        }
        var manifest = new SourceManifest(1, CoverageFixtures.REQUEST, entries);
        var verified = assertInstanceOf(SourceVerificationResult.Success.class, new SourceVerifier().verify(root, manifest));
        return new IncludeResolver().resolve(verified.source(), CoverageFixtures.IDENTITY.tool());
    }

    static SemanticAnalysisResult analyze(Path root, Map<String, String> files) throws Exception {
        var graph = assertInstanceOf(IncludeResolutionResult.Success.class, resolve(root, files));
        return new StaticSemanticAnalyzer().analyze(graph.source());
    }

    static SemanticAnalysisResult analyze(Path root, String text) throws Exception {
        return analyze(root, Map.of(CoverageFixtures.ROOT.value(), text));
    }

    static SemanticAnalysisResult.Success success(Path root, String text) throws Exception {
        return assertInstanceOf(SemanticAnalysisResult.Success.class, analyze(root, text));
    }

    static RecognitionResult recognize(Path root, String text) throws Exception {
        return new UnsupportedConstructRecognizer().recognize(success(root, text));
    }

    static List<ObligationOutcome.Classified> classified(RecognitionResult result, CoverageObligationKind kind, String role) {
        return result.outcomes().stream().filter(ObligationOutcome.Classified.class::isInstance)
                .map(ObligationOutcome.Classified.class::cast)
                .filter(o -> o.id().kind() == kind && o.id().role().equals(role)).toList();
    }

    static List<ObligationOutcome.Classified> gaps(RecognitionResult result) {
        return result.outcomes().stream().filter(ObligationOutcome.Classified.class::isInstance)
                .map(ObligationOutcome.Classified.class::cast)
                .filter(o -> o.disposition() == ConstructDisposition.RECOGNIZED_UNSUPPORTED
                        || o.disposition() == ConstructDisposition.UNCLASSIFIED).toList();
    }

    static SourceProvenance provenance(ObligationOutcome outcome) {
        return assertInstanceOf(CoverageLocation.SourceOccurrenceLocation.class, outcome.id().location()).provenance();
    }

    static List<String> signature(RecognitionResult result) {
        return result.outcomes().stream().filter(ObligationOutcome.Classified.class::isInstance)
                .map(ObligationOutcome.Classified.class::cast)
                .map(o -> o.id().kind().contractId() + ":" + o.id().role() + ":" + o.disposition())
                .sorted().toList();
    }
}
