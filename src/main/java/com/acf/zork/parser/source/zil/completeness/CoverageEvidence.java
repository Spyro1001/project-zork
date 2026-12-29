package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.semantic.DeclarationId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Supplied positive observation with its origin, rule and context. Not a
 * classifier: neither rule applicability nor truth is inferred during construction.
 * Optional semantic anchors reuse original immutable upstream identities/nodes. */
public record CoverageEvidence(ImportIdentity identity, SourceManifest manifest, AnalysisStage stage, CoverageLocation location, String ruleId,
                               String context, String observation,
                               Optional<DeclarationId> declaration, Optional<SemanticEvidence> semanticEvidence,
                               List<SourceDiagnostic> diagnostics) {
    public CoverageEvidence {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(manifest, "manifest");
        if (!identity.source().equals(manifest.source())) {
            throw new IllegalArgumentException("Evidence manifest and import source must match");
        }
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(location, "location");
        CoverageValues.identifier(ruleId, "ruleId");
        CoverageValues.nonblank(context, "context");
        CoverageValues.nonblank(observation, "observation");
        Objects.requireNonNull(declaration, "declaration");
        Objects.requireNonNull(semanticEvidence, "semanticEvidence");
        diagnostics = CoverageValues.diagnostics(diagnostics);
        if (location instanceof CoverageLocation.PrerequisiteLocation prerequisite) {
            if (prerequisite.stage() != stage || declaration.isPresent() || semanticEvidence.isPresent()) {
                throw new IllegalArgumentException("Prerequisite evidence must match its stage, without semantic occurrence anchors");
            }
        } else {
            var provenance = ((CoverageLocation.SourceOccurrenceLocation) location).provenance();
            declaration.ifPresent(d -> {
                var owner = d.provenance();
                if (!owner.span().sourcePath().equals(provenance.span().sourcePath())
                        || owner.expressionIndex() != provenance.expressionIndex()
                        || owner.span().start().offset() > provenance.span().start().offset()
                        || owner.span().end().offset() < provenance.span().end().offset()) {
                    throw new IllegalArgumentException("Declaration anchor must contain evidence occurrence");
                }
            });
            semanticEvidence.ifPresent(observationAnchor -> {
                if (!observationAnchor.provenance().equals(provenance)) {
                    throw new IllegalArgumentException("Semantic anchor must identify the evidence occurrence");
                }
                if (observationAnchor instanceof SemanticEvidence.Declaration candidate
                        && declaration.filter(owner -> !owner.equals(candidate.value().id())).isPresent()) {
                    throw new IllegalArgumentException("Declaration anchors must identify the same candidate");
                }
            });
        }
    }
}
