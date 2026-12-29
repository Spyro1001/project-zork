package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.include.ResolvedSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;

/** First semantic pass over the accepted source graph. No parsing or evaluation. */
final class DeclarationPass {
    DeclarationPassResult analyze(ResolvedSource source) {
        return analyze(source, DeclarationLimits.DEFAULT);
    }

    DeclarationPassResult analyze(ResolvedSource source, DeclarationLimits limits) {
        return analyze(source, limits, SemanticBudget.standalone());
    }

    DeclarationPassResult analyze(ResolvedSource source, DeclarationLimits limits, SemanticBudget budget) {
        return new Session(Objects.requireNonNull(source, "source"),
                Objects.requireNonNull(limits, "limits"), Objects.requireNonNull(budget, "budget")).run();
    }

    private static final class Session {
        private final ResolvedSource source;
        private final DeclarationDocumentAnalyzer analyzer = new DeclarationDocumentAnalyzer();
        private final SymbolIndexBuilder index = new SymbolIndexBuilder();
        private final List<Declaration> declarations = new ArrayList<>();
        private final List<DeclarationCandidate> unaccepted = new ArrayList<>();
        private final List<SemanticDiagnostic> findings = new ArrayList<>();
        private long remainingTraversalUnits;
        private final int candidateAllowance;
        private int remainingCandidates;
        private int remainingSymbols;
        private int remainingDiagnostics;
        private boolean exhausted;
        private final SemanticBudget budget;

        Session(ResolvedSource source, DeclarationLimits limits, SemanticBudget budget) {
            this.budget = budget;
            this.source = source;
            remainingTraversalUnits = limits.maxTraversalUnits();
            candidateAllowance = limits.maxCandidates();
            remainingCandidates = candidateAllowance;
            remainingSymbols = limits.maxSymbols();
            remainingDiagnostics = limits.maxDiagnostics();
        }

        DeclarationPassResult run() {
            for (var document : source.documents()) {
                var span = document.document().span();
                long units = (long) span.length() + 1;
                if (units > remainingTraversalUnits) {
                    exhaust("Declaration traversal budget exhausted", new SourceSpan(span.sourcePath(), span.start(), span.start()));
                    break;
                }
                if (!budget.chargeTraversal(units)) {
                    exhaust("Analysis traversal budget exhausted", new SourceSpan(span.sourcePath(), span.start(), span.start()));
                    break;
                }
                remainingTraversalUnits -= units;
                if (!analyzer.analyze(document, this::recognize)) break;
            }
            boolean traversalComplete = !exhausted;
            if (traversalComplete) {
                // Report duplicates only after collection, even if an independent
                // header was malformed. No group is preferred for resolution.
                try (var duplicates = index.duplicates()) {
                    duplicates.allMatch(symbol -> report(new SemanticDiagnostic(DUPLICATE_DECLARATION,
                            "Additional declaration of the same symbol key", symbol.provenance().span())));
                }
            }
            boolean error = findings.stream().anyMatch(finding -> finding.severity() == DiagnosticSeverity.ERROR);
            return new DeclarationPassResult(source, declarations, unaccepted,
                    error ? Optional.empty() : Optional.of(index.freeze()), findings, candidateAllowance - remainingCandidates, traversalComplete);
        }

        private boolean recognize(DeclarationCandidate candidate, DeclarationShape shape) {
            if (remainingCandidates == 0) {
                return exhaust("Declaration candidate budget exhausted", candidate.provenance().span());
            }
            remainingCandidates--;
            // An admitted candidate is conserved even when its validation is interrupted.
            boolean accepted = switch (candidate.context()) {
                case SUPPRESSED, DIRECTLY_QUOTED -> false;
                case UNSUPPORTED_NESTED, READER_EVALUATION -> {
                    report(new SemanticDiagnostic(UNSUPPORTED_DECLARATION_CONTEXT,
                            "Declaration candidate in unsupported context", candidate.provenance().span()));
                    yield false;
                }
                case ACTIVE_TOP_LEVEL -> recognizeActive(candidate, shape);
            };
            if (!accepted) unaccepted.add(candidate);
            return !exhausted;
        }

        private boolean recognizeActive(DeclarationCandidate candidate, DeclarationShape shape) {
            return switch (shape.assess(candidate.kind())) {
                case DeclarationShape.Rejected rejected -> {
                    report(rejected.diagnostic());
                    yield false;
                }
                case DeclarationShape.Header header -> acceptHeader(candidate, header);
            };
        }

        private boolean acceptHeader(DeclarationCandidate candidate, DeclarationShape.Header header) {
            // Budget structurally valid headers atomically before retaining symbols.
            if (header.structuralFinding().isEmpty() && header.symbols().size() > remainingSymbols) {
                return exhaust("Declared symbol budget exhausted", header.symbols().get(remainingSymbols).span());
            }
            var symbols = new ArrayList<DeclaredSymbol>();
            var owner = candidate.id();
            for (var atom : header.symbols()) {
                var eligibility = DeclarationShape.eligibility(atom);
                if (eligibility == SymbolEligibility.REVIEW_REQUIRED && !report(new SemanticDiagnostic(
                        UNSUPPORTED_IDENTIFIER, "Identifier representation requires review", atom.span()))) return false;
                if (header.structuralFinding().isEmpty()) {
                    symbols.add(new DeclaredSymbol(owner, candidate.kind().domain(), atom, eligibility));
                }
            }
            if (header.structuralFinding().isPresent()) {
                report(header.structuralFinding().orElseThrow());
                return false;
            }
            remainingSymbols -= symbols.size();
            var declaration = new Declaration(candidate, symbols, List.of());
            declarations.add(declaration);
            index.add(declaration);
            return true;
        }

        private boolean report(SemanticDiagnostic diagnostic) {
            if (remainingDiagnostics == 0) {
                return exhaust("Semantic diagnostic budget exhausted", diagnostic.span());
            }
            if (!budget.chargeDiagnostic()) {
                return exhaust("Analysis diagnostic budget exhausted", diagnostic.span());
            }
            remainingDiagnostics--;
            findings.add(diagnostic);
            return true;
        }

        private boolean exhaust(String message, SourceSpan span) {
            findings.add(new SemanticDiagnostic(SEMANTIC_RESOURCE_LIMIT_EXCEEDED, message, span));
            exhausted = true;
            return false;
        }
    }
}
