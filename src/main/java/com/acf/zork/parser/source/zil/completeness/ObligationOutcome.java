package com.acf.zork.parser.source.zil.completeness;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Missing evidence is deliberately not a sixth construct disposition. */
public sealed interface ObligationOutcome permits ObligationOutcome.Classified, ObligationOutcome.EvidenceGap {
    CoverageObligationId id();
    String rationale();
    List<CoverageEvidence> evidence();

    record Classified(CoverageObligationId id, ConstructDisposition disposition,
                      List<CoverageEvidence> evidence, String rationale, Optional<ExclusionRule> exclusion)
            implements ObligationOutcome {
        public Classified {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(disposition, "disposition");
            evidence = List.copyOf(evidence);
            CoverageValues.nonblank(rationale, "rationale");
            Objects.requireNonNull(exclusion, "exclusion");
            if (evidence.stream().noneMatch(e -> e.location().equals(id.location()))) {
                throw new IllegalArgumentException("Classification requires positive evidence anchored to its occurrence/prerequisite");
            }
            boolean excluded = disposition == ConstructDisposition.OUT_OF_SCOPE
                    || disposition == ConstructDisposition.SUPPRESSED;
            if (excluded != exclusion.isPresent()
                    || exclusion.filter(rule -> rule.disposition() != disposition).isPresent()
                    || (id.kind() == CoverageObligationKind.PREREQUISITE_EVIDENCE
                    && disposition != ConstructDisposition.SUPPORTED)) {
                throw new IllegalArgumentException("Exclusion requires the corresponding contractual rule; unmet prerequisites are evidence gaps");
            }
        }
    }

    record EvidenceGap(CoverageObligationId id, List<CoverageEvidence> evidence, String rationale)
            implements ObligationOutcome {
        public EvidenceGap {
            Objects.requireNonNull(id, "id");
            evidence = List.copyOf(evidence);
            CoverageValues.nonblank(rationale, "rationale");
        }
    }
}
