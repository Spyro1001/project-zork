package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.include.ResolvedSource;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Internal enrichment evidence. Failed evidence never exposes a usable symbol index. */
record PropertyPassResult(ResolvedSource source, List<Declaration> declarations,
                          List<DeclarationCandidate> unacceptedCandidates,
                          Optional<SymbolIndex> symbolIndex,
                          List<SemanticDiagnostic> semanticDiagnostics,
                          int propertyCandidatesExamined, int malformedProperties,
                          int expressionsAnnotated, boolean traversalComplete) {
    PropertyPassResult {
        Objects.requireNonNull(source, "source");
        declarations = List.copyOf(declarations);
        unacceptedCandidates = List.copyOf(unacceptedCandidates);
        Objects.requireNonNull(symbolIndex, "symbolIndex");
        semanticDiagnostics = SemanticDiagnostics.ordered(source, semanticDiagnostics);
        long properties = 0;
        long expressions = 0;
        for (var declaration : declarations) {
            properties += declaration.properties().size();
            for (var property : declaration.properties()) {
                if (property.classification().disposition() == PropertyDisposition.NOT_CLASSIFIED) {
                    throw new IllegalArgumentException("Classification output cannot retain unclassified properties");
                }
                expressions += property.expressions().size();
            }
        }
        long missing = propertyCandidatesExamined - properties - malformedProperties;
        if (propertyCandidatesExamined < 0 || malformedProperties < 0 || expressionsAnnotated < expressions
                || missing < 0 || missing > 1 || (missing == 0 && expressionsAnnotated != expressions)
                || (traversalComplete && missing != 0)) {
            throw new IllegalArgumentException("Property and expression counts must conserve classified occurrences");
        }
        long resourceFailures = semanticDiagnostics.stream()
                .filter(f -> f.code() == SemanticDiagnosticCode.SEMANTIC_RESOURCE_LIMIT_EXCEEDED).count();
        boolean error = semanticDiagnostics.stream().anyMatch(f -> f.severity() == DiagnosticSeverity.ERROR);
        if (resourceFailures != (traversalComplete ? 0 : 1)
                || symbolIndex.isPresent() != (traversalComplete && !error)) {
            throw new IllegalArgumentException("Usable index requires completed error-free classification");
        }
        if (!error && (malformedProperties != 0 || declarations.stream().flatMap(d -> d.properties().stream())
                .anyMatch(p -> p.classification().disposition() == PropertyDisposition.INVALID))) {
            throw new IllegalArgumentException("Malformed property evidence requires an error");
        }
    }

    boolean successful() { return symbolIndex.isPresent(); }

    List<SourceDiagnostic> diagnostics() { return SemanticDiagnostics.combined(source, semanticDiagnostics); }
}
