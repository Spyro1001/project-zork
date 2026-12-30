package com.acf.zork.parser.source.zil.completeness;

import java.util.*;

/** Descriptive counts derived solely from immutable inventory and outcomes. */
public record CompletenessSummary(long inventoried, long supported, long recognizedUnsupported,
                                  long unclassified, long outOfScope, long suppressed,
                                  long evidenceGaps, long pending) {
    public CompletenessSummary {
        if (inventoried < 0 || supported < 0 || recognizedUnsupported < 0 || unclassified < 0
                || outOfScope < 0 || suppressed < 0 || evidenceGaps < 0 || pending < 0) {
            throw new IllegalArgumentException("Negative coverage count");
        }
        long covered = 0;
        for (long count : new long[]{supported, recognizedUnsupported, unclassified, outOfScope, suppressed, evidenceGaps, pending}) {
            if (count > inventoried - covered) throw new IllegalArgumentException("Coverage counts do not conserve inventory");
            covered += count;
        }
        if (covered != inventoried) throw new IllegalArgumentException("Coverage counts do not conserve inventory");
    }

    public long classified() {
        return supported + recognizedUnsupported + unclassified + outOfScope + suppressed;
    }

    public static CompletenessSummary from(CompletenessAssessment assessment) {
        Objects.requireNonNull(assessment, "assessment");
        return count(assessment.inventory().obligations().size(), assessment.outcomes());
    }

    static CompletenessSummary count(long size, List<ObligationOutcome> outcomes) {
        var counts = new EnumMap<ConstructDisposition, Long>(ConstructDisposition.class);
        long gaps = 0;
        for (var outcome : outcomes) {
            switch (outcome) {
                case ObligationOutcome.Classified c -> counts.merge(c.disposition(), 1L, Long::sum);
                case ObligationOutcome.EvidenceGap ignored -> gaps++;
            }
        }
        return new CompletenessSummary(size, counts.getOrDefault(ConstructDisposition.SUPPORTED, 0L),
                counts.getOrDefault(ConstructDisposition.RECOGNIZED_UNSUPPORTED, 0L),
                counts.getOrDefault(ConstructDisposition.UNCLASSIFIED, 0L),
                counts.getOrDefault(ConstructDisposition.OUT_OF_SCOPE, 0L),
                counts.getOrDefault(ConstructDisposition.SUPPRESSED, 0L), gaps, size - outcomes.size());
    }
}
