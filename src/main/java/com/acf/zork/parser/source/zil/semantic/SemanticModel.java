package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.include.ResolvedSource;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** An immutable completed restricted-analysis snapshot. Construction checks
 * supplied-model consistency; it does not recognize declarations or walk ASTs.
 * The accepted source retains original documents, manifest and importer identity. */
public record SemanticModel(ResolvedSource source, List<Declaration> declarations,
                            List<DeclarationCandidate> unacceptedCandidates,
                            SymbolIndex symbolIndex, List<ReferenceAnalysis> references,
                            List<SemanticDiagnostic> semanticDiagnostics) {
    public SemanticModel {
        Objects.requireNonNull(source, "source");
        declarations = List.copyOf(declarations);
        unacceptedCandidates = List.copyOf(unacceptedCandidates);
        Objects.requireNonNull(symbolIndex, "symbolIndex");
        references = List.copyOf(references);
        semanticDiagnostics = SemanticDiagnostics.ordered(source, semanticDiagnostics);
        if (semanticDiagnostics.stream().anyMatch(finding -> finding.severity() == DiagnosticSeverity.ERROR)) {
            throw new IllegalArgumentException("A completed model cannot contain a fatal semantic finding");
        }

        var ranks = new HashMap<SourcePath, Integer>();
        source.documents().forEach(document -> ranks.put(document.path(), ranks.size()));
        var ids = new HashSet<DeclarationId>();
        var expected = new LinkedHashMap<SymbolKey, List<DeclaredSymbol>>();
        SourceProvenance previous = null;
        for (var declaration : declarations) {
            var provenance = declaration.provenance();
            requireSource(source, provenance, declaration.sourceNode(), true);
            requireOrder(ranks, previous, provenance);
            previous = provenance;
            if (!ids.add(declaration.id())) throw new IllegalArgumentException("Duplicate declaration identity");
            for (var symbol : declaration.symbols()) {
                if (symbol.eligibility() == SymbolEligibility.ORDINARY) {
                    expected.computeIfAbsent(symbol.key(), key -> new ArrayList<>()).add(symbol);
                }
            }
        }
        previous = null;
        for (var candidate : unacceptedCandidates) {
            requireSource(source, candidate.provenance(), candidate.sourceNode(),
                    candidate.context() == DeclarationContext.ACTIVE_TOP_LEVEL);
            requireOrder(ranks, previous, candidate.provenance());
            previous = candidate.provenance();
            if (!ids.add(candidate.id())) throw new IllegalArgumentException("Duplicate declaration candidate identity");
        }
        if (!List.copyOf(expected.keySet()).equals(List.copyOf(symbolIndex.entries().keySet()))) {
            throw new IllegalArgumentException("Index keys must match eligible symbols in encounter order");
        }
        for (var entry : expected.entrySet()) {
            if (!entry.getValue().equals(symbolIndex.lookup(entry.getKey()))) {
                throw new IllegalArgumentException("Index must preserve every eligible symbol occurrence in order");
            }
        }

        previous = null;
        for (var analysis : references) {
            var reference = analysis.reference();
            requireSource(source, reference.provenance(), reference.expression().sourceNode(), false);
            requireOrder(ranks, previous, reference.provenance());
            previous = reference.provenance();
            // These checks compare the supplied outcome to the supplied index;
            // they never resolve names by examining source or modifying the model.
            if (!(analysis.resolution() instanceof ReviewRequiredReference)) {
                var key = reference.key().orElseThrow();
                var candidates = symbolIndex.lookup(key);
                switch (analysis.resolution()) {
                    case ResolvedReference resolved -> {
                        if (candidates.size() != 1 || !candidates.getFirst().equals(resolved.target())) {
                            throw new IllegalArgumentException("Resolved target must be the unique indexed candidate");
                        }
                    }
                    case UnresolvedReference ignored -> {
                        if (!candidates.isEmpty()) throw new IllegalArgumentException("Unresolved reference has candidates");
                    }
                    case AmbiguousReference ambiguous -> {
                        if (symbolIndex.group(key).filter(ambiguous.candidates()::equals).isEmpty()) {
                            throw new IllegalArgumentException("Ambiguous outcome must retain the complete indexed group");
                        }
                    }
                    case ReviewRequiredReference ignored -> throw new IllegalStateException("Unreachable resolution");
                }
            }
        }
    }

    private static void requireSource(ResolvedSource source, SourceProvenance provenance,
                                      SyntaxNode node, boolean direct) {
        var document = source.document(provenance.span().sourcePath()).orElseThrow(() ->
                new IllegalArgumentException("Occurrence must locate a resolved document"));
        var nodes = document.document().expressions();
        if (provenance.expressionIndex() >= nodes.size()) {
            throw new IllegalArgumentException("Expression index outside original document");
        }
        var root = nodes.get(provenance.expressionIndex());
        ModelInvariants.requireWithin(root.span(), provenance.span());
        if ((direct || root.span().equals(provenance.span())) && !root.equals(node)) {
            throw new IllegalArgumentException("Top-level occurrence must identify its original syntax node");
        }
    }

    private static void requireOrder(Map<SourcePath, Integer> ranks, SourceProvenance previous,
                                     SourceProvenance next) {
        if (previous == null) return;
        int oldRank = ranks.get(previous.span().sourcePath());
        int rank = ranks.get(next.span().sourcePath());
        if (rank < oldRank || rank == oldRank && (next.expressionIndex() < previous.expressionIndex()
                || next.expressionIndex() == previous.expressionIndex()
                && next.span().start().offset() < previous.span().start().offset())) {
            throw new IllegalArgumentException("Occurrences must retain document and source encounter order");
        }
    }

    public List<SourceDiagnostic> diagnostics() {
        return SemanticDiagnostics.combined(source, semanticDiagnostics);
    }
}
