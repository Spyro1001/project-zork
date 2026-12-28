package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.include.ResolvedSource;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Internal evidence; only a complete reference pass exposes a usable index. */
record ReferencePassResult(ResolvedSource source, List<Declaration> declarations,
                           List<DeclarationCandidate> unacceptedCandidates,
                           Optional<SymbolIndex> symbolIndex, List<ReferenceAnalysis> references,
                           List<SemanticDiagnostic> semanticDiagnostics, int referencesExamined,
                           boolean traversalComplete) {
    ReferencePassResult {
        Objects.requireNonNull(source, "source");
        declarations = List.copyOf(declarations);
        unacceptedCandidates = List.copyOf(unacceptedCandidates);
        Objects.requireNonNull(symbolIndex, "symbolIndex");
        references = List.copyOf(references);
        semanticDiagnostics = SemanticDiagnostics.ordered(source, semanticDiagnostics);

        if (referencesExamined < 0 || referencesExamined != references.size()) {
            throw new IllegalArgumentException("Reference counts must conserve admitted occurrences");
        }
        long limits = semanticDiagnostics.stream()
                .filter(f -> f.code() == SemanticDiagnosticCode.SEMANTIC_RESOURCE_LIMIT_EXCEEDED).count();
        boolean error = semanticDiagnostics.stream().anyMatch(f -> f.severity() == DiagnosticSeverity.ERROR);
        if (limits != (traversalComplete ? 0 : 1)
                || symbolIndex.isPresent() != (traversalComplete && !error)) {
            throw new IllegalArgumentException("Usable index requires a complete error-free reference pass");
        }

        var ranks = new HashMap<SourcePath, Integer>();
        source.documents().forEach(document -> ranks.put(document.path(), ranks.size()));
        SourceProvenance previous = null;
        for (var analysis : references) {
            var provenance = analysis.reference().provenance();
            var document = source.document(provenance.span().sourcePath()).orElseThrow(() ->
                    new IllegalArgumentException("Reference must locate a resolved document"));
            var expressions = document.document().expressions();
            if (provenance.expressionIndex() >= expressions.size()) {
                throw new IllegalArgumentException("Reference must locate its original top-level expression");
            }
            ModelInvariants.requireWithin(expressions.get(provenance.expressionIndex()).span(), provenance.span());
            if (previous != null) {
                int before = ranks.get(previous.span().sourcePath());
                int after = ranks.get(provenance.span().sourcePath());
                if (after < before || after == before && (provenance.expressionIndex() < previous.expressionIndex()
                        || provenance.expressionIndex() == previous.expressionIndex()
                        && provenance.span().start().offset() <= previous.span().start().offset())) {
                    throw new IllegalArgumentException("Reference occurrences must retain source encounter order");
                }
            }
            previous = provenance;
            if (symbolIndex.isEmpty() || analysis.resolution() instanceof ReviewRequiredReference) continue;
            var group = symbolIndex.orElseThrow().group(analysis.reference().key().orElseThrow());
            boolean consistent = switch (analysis.resolution()) {
                case ResolvedReference resolved -> group.isPresent()
                        && group.orElseThrow().occurrences().size() == 1
                        && group.orElseThrow().occurrences().getFirst() == resolved.target();
                case AmbiguousReference ambiguous -> group.isPresent()
                        && group.orElseThrow() == ambiguous.candidates();
                case UnresolvedReference ignored -> group.isEmpty();
                case ReviewRequiredReference ignored -> true;
            };
            if (!consistent) throw new IllegalArgumentException("Reference outcome must preserve the supplied index");
        }
    }

    boolean successful() { return symbolIndex.isPresent(); }

    List<SourceDiagnostic> diagnostics() { return SemanticDiagnostics.combined(source, semanticDiagnostics); }
}
