package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.location.SourceSpan;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;

/** Stateless restricted reference analysis over an accepted property pass. */
final class ReferencePass {
    ReferencePassResult analyze(PropertyPassResult input) {
        return analyze(input, ReferenceLimits.DEFAULT);
    }

    ReferencePassResult analyze(PropertyPassResult input, ReferenceLimits limits) {
        return analyze(input, limits, SemanticBudget.standalone());
    }

    ReferencePassResult analyze(PropertyPassResult input, ReferenceLimits limits, SemanticBudget budget) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(limits, "limits");
        if (!input.successful()) throw new IllegalArgumentException("Reference analysis requires successful property classification");
        return new Session(input, limits, Objects.requireNonNull(budget, "budget")).run();
    }

    private static final class Session {
        private final PropertyPassResult input;
        private final SymbolIndex index;
        private final ReferenceSites sites = new ReferenceSites();
        private final ReferenceBinder binder = new ReferenceBinder();
        private final List<ReferenceAnalysis> references = new ArrayList<>();
        private final List<SemanticDiagnostic> findings;
        private long traversalRemaining;
        private int referencesRemaining;
        private int diagnosticsRemaining;
        private int referencesExamined;
        private boolean exhausted;
        private final SemanticBudget budget;

        Session(PropertyPassResult input, ReferenceLimits limits, SemanticBudget budget) {
            this.budget = budget;
            this.input = input;
            index = input.symbolIndex().orElseThrow();
            findings = new ArrayList<>(input.semanticDiagnostics());
            traversalRemaining = limits.maxTraversalUnits();
            referencesRemaining = limits.maxReferences();
            diagnosticsRemaining = limits.maxDiagnostics();
        }

        ReferencePassResult run() {
            for (var declaration : input.declarations()) {
                if (declaration.properties().isEmpty()) continue;
                var span = declaration.provenance().span();
                if (span.length() > traversalRemaining) {
                    exhaust("Reference traversal budget exhausted", span);
                    break;
                }
                if (!budget.chargeTraversal(span.length())) {
                    exhaust("Analysis traversal budget exhausted", span);
                    break;
                }
                traversalRemaining -= span.length();
                for (var property : declaration.properties()) {
                    boolean supported = property.classification().disposition() == PropertyDisposition.SUPPORTED;
                    if (!sites.visit(property, (domain, expression, requiredKind) ->
                            analyze(domain, expression, requiredKind, supported))) break;
                }
                if (exhausted) break;
            }
            return new ReferencePassResult(input.source(), input.declarations(), input.unacceptedCandidates(),
                    exhausted ? Optional.empty() : Optional.of(index), references, findings,
                    referencesExamined, !exhausted);
        }

        private boolean analyze(SymbolDomain domain, SemanticExpression expression, ExpressionKind requiredKind,
                                boolean supported) {
            var span = expression.provenance().span();
            if (referencesRemaining == 0) return exhaust("Reference occurrence budget exhausted", span);
            referencesRemaining--;
            referencesExamined++;
            var analysis = binder.bind(index, domain, expression, requiredKind, supported);
            references.add(analysis);
            // Do not copy or format every ambiguity candidate per occurrence.
            return switch (analysis.resolution()) {
                case ResolvedReference ignored -> true;
                case UnresolvedReference ignored -> report(UNRESOLVED_REFERENCE,
                        "No eligible declaration in lookup domain " + domain, span);
                case AmbiguousReference ambiguous -> report(AMBIGUOUS_REFERENCE,
                        "Multiple eligible declarations in lookup domain " + domain
                                + " (" + ambiguous.candidates().occurrences().size() + ")", span);
                case ReviewRequiredReference review -> report(UNSUPPORTED_REFERENCE, review.reason(), span);
            };
        }

        private boolean report(SemanticDiagnosticCode code, String message, SourceSpan span) {
            if (diagnosticsRemaining == 0) return exhaust("Reference diagnostic budget exhausted", span);
            if (!budget.chargeDiagnostic()) {
                return exhaust("Analysis diagnostic budget exhausted", span);
            }
            diagnosticsRemaining--;
            findings.add(new SemanticDiagnostic(code, message, span));
            return true;
        }

        private boolean exhaust(String message, SourceSpan span) {
            findings.add(new SemanticDiagnostic(SEMANTIC_RESOURCE_LIMIT_EXCEEDED, message, span));
            exhausted = true;
            return false;
        }
    }
}
