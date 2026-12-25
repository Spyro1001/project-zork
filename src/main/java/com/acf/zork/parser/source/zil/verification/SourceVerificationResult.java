package com.acf.zork.parser.source.zil.verification;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Exactly one complete verified source or a nonempty list of findings; no partial source. */
public sealed interface SourceVerificationResult
        permits SourceVerificationResult.Success, SourceVerificationResult.Failure {

    record Success(VerifiedSource source) implements SourceVerificationResult {
        public Success {
            Objects.requireNonNull(source, "source");
        }
    }

    record Failure(List<SourceVerificationFailure> failures) implements SourceVerificationResult {
        public Failure {
            failures = List.copyOf(Objects.requireNonNull(failures, "failures"));
            if (failures.isEmpty()) {
                throw new IllegalArgumentException("At least one verification failure is required");
            }
            if (failures.stream().anyMatch(f -> f.code().rootScoped())) {
                if (failures.size() != 1) {
                    throw new IllegalArgumentException("Inventory-wide failure must stand alone");
                }
            } else {
                if (failures.stream().map(f -> f.path().orElseThrow()).distinct().count() != failures.size()) {
                    throw new IllegalArgumentException("At most one failure per manifest path");
                }
                failures = failures.stream()
                        .sorted(Comparator.comparing(f -> f.path().orElseThrow().value()))
                        .toList();
            }
        }
    }
}
