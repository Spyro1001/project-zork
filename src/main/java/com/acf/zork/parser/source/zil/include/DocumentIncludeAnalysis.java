package com.acf.zork.parser.source.zil.include;

import java.util.List;

/** Invocation-local immutable findings, not an authoritative dependency graph. */
record DocumentIncludeAnalysis(List<IncludeOccurrence> occurrences,
                               List<IncludeDiagnostic> diagnostics, int candidatesExamined) {
    DocumentIncludeAnalysis {
        occurrences = List.copyOf(occurrences);
        diagnostics = List.copyOf(diagnostics);
        if (candidatesExamined < 0 || occurrences.size() > candidatesExamined) {
            throw new IllegalArgumentException("Invalid candidate count");
        }
    }
}
