package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.review.*;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

public record ArtifactFinding(FindingId id, ReviewFindingKind kind, EvidenceId primaryEvidence,
                              List<EvidenceId> evidence) {
    public ArtifactFinding {
        tag(Objects.requireNonNull(id).value()); Objects.requireNonNull(kind); tag(Objects.requireNonNull(primaryEvidence).value());
        evidence = sortedUnique(evidence); evidence.forEach(e -> tag(e.value()));
        require(evidence.contains(primaryEvidence), "Finding must retain primary evidence");
    }
}
