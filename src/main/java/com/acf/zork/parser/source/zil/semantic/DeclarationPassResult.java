package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.include.ResolvedSource;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Internal first-pass evidence only; never a completed SemanticAnalysisResult.
 * Failure may retain observed candidates, but cannot expose a usable index. */
record DeclarationPassResult(ResolvedSource source, List<Declaration> declarations,
                             List<DeclarationCandidate> unacceptedCandidates,
                             Optional<SymbolIndex> symbolIndex,
                             List<SemanticDiagnostic> semanticDiagnostics, int candidatesExamined,
                             boolean traversalComplete) {
    DeclarationPassResult {
        Objects.requireNonNull(source, "source");
        declarations = List.copyOf(declarations);
        unacceptedCandidates = List.copyOf(unacceptedCandidates);
        Objects.requireNonNull(symbolIndex, "symbolIndex");
        semanticDiagnostics = SemanticDiagnostics.ordered(source, semanticDiagnostics);
        if (candidatesExamined < 0 || candidatesExamined != (long) declarations.size() + unacceptedCandidates.size()) {
            throw new IllegalArgumentException("Admitted candidate count must match retained occurrences");
        }
        long resourceFailures = semanticDiagnostics.stream()
                .filter(finding -> finding.code() == SemanticDiagnosticCode.SEMANTIC_RESOURCE_LIMIT_EXCEEDED).count();
        if (resourceFailures > 1 || (!traversalComplete && resourceFailures != 1)) {
            throw new IllegalArgumentException("Interrupted traversal requires one terminal resource diagnostic");
        }
        boolean error = semanticDiagnostics.stream().anyMatch(finding -> finding.severity() == DiagnosticSeverity.ERROR);
        if (symbolIndex.isPresent() != (traversalComplete && !error) || (!traversalComplete && !error)) {
            throw new IllegalArgumentException("Usable index requires completed error-free first pass");
        }
    }

    boolean successful() { return symbolIndex.isPresent(); }

    List<SourceDiagnostic> diagnostics() { return SemanticDiagnostics.combined(source, semanticDiagnostics); }
}
