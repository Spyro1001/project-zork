package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.review.UpstreamCoverage;
import com.acf.zork.parser.source.zil.review.ProcessingAccounting;
import java.util.Objects;
import java.util.Optional;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

public record InventoryStage(ArtifactOriginId origin, AnalysisStage stage, Status status,
                             Optional<UpstreamCoverage> coverage, Optional<ProcessingAccounting> accounting) {
    public enum Status { COMPLETE, INCOMPLETE, FAILED, UNAVAILABLE }
    public InventoryStage {
        Objects.requireNonNull(origin); Objects.requireNonNull(stage); Objects.requireNonNull(status);
        Objects.requireNonNull(coverage); Objects.requireNonNull(accounting);
        require(stage == AnalysisStage.COMPLETENESS || coverage.isEmpty(), "Coverage must identify completeness stage");
        require(coverage.isEmpty() || coverage.orElseThrow().execution().name().equals(status.name()), "Coverage execution differs from stage");
        require(status != Status.UNAVAILABLE || coverage.isEmpty() && accounting.isEmpty(), "Unavailable stage carries observations");
        require(status != Status.COMPLETE || accounting.flatMap(ProcessingAccounting::exhaustedLimit).isEmpty(),
                "Resource-exhausted stage cannot claim completion");
    }
}
