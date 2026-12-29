package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.*;
import com.acf.zork.parser.source.zil.*;
import com.acf.zork.parser.source.zil.manifest.*;
import com.acf.zork.parser.source.zil.semantic.SourceProvenance;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;

final class CoverageFixtures {
    private CoverageFixtures() {}
    static final SourcePath ROOT = new SourcePath("src/root.zil");
    static final SourcePath DEP = new SourcePath("src/dependency.zil");
    static final SourcePath OTHER = new SourcePath("unused.zil");
    static final SourcePath MISSING = new SourcePath("missing.zil");
    static final ZilParseRequest REQUEST = new ZilParseRequest(
            new SourceRevision("https://example.test/synthetic", new GitRevision("1".repeat(40))),
            1, "000123", ROOT, StandardCharsets.UTF_8, new ZilBuildOptions(Map.of("MODE", "STATIC")));
    static ImportIdentity identity(String revisionDigit) {
        return new ImportIdentity(REQUEST, new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0",
                new GitRevision(revisionDigit.repeat(40))));
    }
    static final ImportIdentity IDENTITY = identity("2");
    static SourceFileEntry file(SourcePath path) {
        return new SourceFileEntry(path, 50, new Sha256Digest("a".repeat(64)));
    }
    static final SourceManifest MANIFEST = new SourceManifest(1, REQUEST, List.of(file(ROOT), file(DEP), file(OTHER)));
    static final CoverageScope SCOPE = new CoverageScope(MANIFEST, List.of(ROOT, DEP),
            Optional.of(List.of(OTHER)), List.of());

    static SourceSpan span(SourcePath path, int start, int end) {
        return new SourceSpan(path, new SourcePosition(start, 1, start + 1), new SourcePosition(end, 1, end + 1));
    }
    static CoverageLocation location(SourcePath path, int index, int start, int end) {
        return new CoverageLocation.SourceOccurrenceLocation(new SourceProvenance(index, span(path, start, end)));
    }
    static CoverageLocation prerequisite(AnalysisStage stage) {
        return new CoverageLocation.PrerequisiteLocation(stage, Optional.empty());
    }
    static CoverageObligationId id(CoverageObligationKind kind, SourcePath path, int start, String role) {
        return new CoverageObligationId(kind, location(path, 0, start, start + 2), role);
    }
    static final CoverageObligationId FORM = id(ACTIVE_TOP_LEVEL_FORM, ROOT, 0, "form");
    static final CoverageObligationId PROPERTY = id(DECLARATION_PROPERTY, ROOT, 0, "role");
    static final CoverageObligationId REF = id(SYMBOLIC_REFERENCE, DEP, 2, "reference");

    static CoverageEvidence evidence(CoverageLocation location) {
        var stage = location instanceof CoverageLocation.PrerequisiteLocation p ? p.stage() : AnalysisStage.STATIC_SEMANTIC;
        return new CoverageEvidence(IDENTITY, MANIFEST, stage, location, "contract.5", "synthetic context",
                "Independently supplied positive fixture observation", Optional.empty(), Optional.empty(), List.of());
    }
    static ObligationOutcome.Classified classified(CoverageObligationId id, ConstructDisposition disposition) {
        Optional<ExclusionRule> rule = switch (disposition) {
            case OUT_OF_SCOPE -> Optional.of(ExclusionRule.BEHAVIORAL_EVALUATION);
            case SUPPRESSED -> Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION);
            default -> Optional.empty();
        };
        return new ObligationOutcome.Classified(id, disposition, List.of(evidence(id.location())), "Fixture rationale", rule);
    }
    static ObligationInventory inventory(List<CoverageObligationId> ids, boolean exhaustive) {
        return new ObligationInventory(ids, exhaustive ? Arrays.stream(CoverageObligationKind.values())
                .map(kind -> new ObligationInventory.CategoryEvidence(kind, ids.stream().filter(id -> id.kind() == kind).count(),
                        evidence(prerequisite(AnalysisStage.COMPLETENESS)))).toList() : List.of());
    }
    static CompletenessAssessment assessment(CoverageScope scope, ObligationInventory inventory,
                                                List<ObligationOutcome> outcomes,
                                                AssessmentExecutionStatus execution, LanguageCoverageStatus coverage) {
        return new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IDENTITY, scope, inventory, outcomes,
                List.of(), execution, coverage, "Synthetic assessment execution");
    }
}
