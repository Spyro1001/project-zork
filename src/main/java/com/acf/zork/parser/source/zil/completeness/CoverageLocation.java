package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.semantic.SourceProvenance;
import java.util.Objects;
import java.util.Optional;

/** Either original occurrence provenance or a non-occurrence prerequisite address. */
public sealed interface CoverageLocation
        permits CoverageLocation.SourceOccurrenceLocation, CoverageLocation.PrerequisiteLocation {
    Optional<SourcePath> sourcePath();

    record SourceOccurrenceLocation(SourceProvenance provenance) implements CoverageLocation {
        public SourceOccurrenceLocation { Objects.requireNonNull(provenance, "provenance"); }
        @Override public Optional<SourcePath> sourcePath() {
            return Optional.of(provenance.span().sourcePath());
        }
    }

    /** A prerequisite is addressed by its stage and optional affected document,
     * not by a fabricated node, index, or span. The finding supplies its reason. */
    record PrerequisiteLocation(AnalysisStage stage, Optional<SourcePath> sourcePath)
            implements CoverageLocation {
        public PrerequisiteLocation {
            Objects.requireNonNull(stage, "stage");
            Objects.requireNonNull(sourcePath, "sourcePath");
        }
        public String spanUnavailableReason() {
            return "Stage or document prerequisite has no identified source occurrence";
        }
    }
}
