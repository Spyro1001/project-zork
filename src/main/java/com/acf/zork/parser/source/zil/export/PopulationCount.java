package com.acf.zork.parser.source.zil.export;

import java.util.OptionalLong;

/** Zero observed, zero established and unavailable are different values. */
public sealed interface PopulationCount permits PopulationCount.EstablishedCount,
        PopulationCount.PartialCount, PopulationCount.UnavailableCount {
    OptionalLong observed();
    record EstablishedCount(long count) implements PopulationCount {
        public EstablishedCount { ArtifactValues.require(count >= 0, "Negative population"); }
        @Override public OptionalLong observed() { return OptionalLong.of(count); }
    }
    record PartialCount(long count) implements PopulationCount {
        public PartialCount { ArtifactValues.require(count >= 0, "Negative population"); }
        @Override public OptionalLong observed() { return OptionalLong.of(count); }
    }
    record UnavailableCount() implements PopulationCount {
        @Override public OptionalLong observed() { return OptionalLong.empty(); }
    }
}
