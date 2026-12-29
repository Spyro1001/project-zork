package com.acf.zork.parser.source.zil.completeness;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Discovered obligation population plus explicit producer evidence of complete
 * discovery by category. Checks supplied counts and identity, not actual discovery. */
public record ObligationInventory(List<CoverageObligationId> obligations,
                                  List<CategoryEvidence> exhaustiveCategories) {
    public ObligationInventory {
        obligations = List.copyOf(obligations);
        exhaustiveCategories = List.copyOf(exhaustiveCategories);
        if (new HashSet<>(obligations).size() != obligations.size()) {
            throw new IllegalArgumentException("Duplicate obligation identity");
        }
        Map<CoverageObligationKind, Long> counts = new EnumMap<>(CoverageObligationKind.class);
        obligations.forEach(id -> counts.merge(id.kind(), 1L, Math::addExact));
        var seen = new HashSet<CoverageObligationKind>();
        for (var proof : exhaustiveCategories) {
            if (!seen.add(proof.kind()) || proof.accountedCount() != counts.getOrDefault(proof.kind(), 0L)) {
                throw new IllegalArgumentException("Category evidence must be unique and conserve its supplied population");
            }
        }
        exhaustiveCategories = exhaustiveCategories.stream()
                .sorted(java.util.Comparator.comparing(p -> p.kind().contractId())).toList();
    }

    public boolean hasExhaustivenessEvidence() { return exhaustiveCategories.size() == CoverageObligationKind.values().length; }

    /** An inventory-wide claim for a category, including an explicitly verified empty category. */
    public record CategoryEvidence(CoverageObligationKind kind, long accountedCount, CoverageEvidence evidence) {
        public CategoryEvidence {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(evidence, "evidence");
            if (accountedCount < 0
                    || !(evidence.location() instanceof CoverageLocation.PrerequisiteLocation location)
                    || location.sourcePath().isPresent()) {
                throw new IllegalArgumentException("Category evidence requires a nonnegative count and assessment-wide evidence");
            }
        }
    }
}
