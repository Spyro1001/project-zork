package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.ListNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;

/** Immutable enrichment of accepted active headers. No lookup binding or evaluation. */
final class PropertyPass {
    PropertyPassResult analyze(DeclarationPassResult input) {
        return analyze(input, PropertyLimits.DEFAULT);
    }

    PropertyPassResult analyze(DeclarationPassResult input, PropertyLimits limits) {
        return analyze(input, limits, SemanticBudget.standalone());
    }

    PropertyPassResult analyze(DeclarationPassResult input, PropertyLimits limits, SemanticBudget budget) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(limits, "limits");
        if (!input.successful()) throw new IllegalArgumentException("Classification requires a successful declaration pass");
        return new Session(input, limits, Objects.requireNonNull(budget, "budget")).run();
    }

    private static final class Session {
        private final DeclarationPassResult input;
        private final SymbolIndex index;
        private final PropertyClassifier properties = new PropertyClassifier();
        private final ExpressionClassifier expressions = new ExpressionClassifier();
        private final List<Declaration> enriched = new ArrayList<>();
        private final List<SemanticDiagnostic> findings;
        private long traversalRemaining;
        private int propertiesRemaining;
        private int expressionsRemaining;
        private int diagnosticsRemaining;
        private int candidatesExamined;
        private int malformedProperties;
        private int expressionsAnnotated;
        private boolean exhausted;
        private final SemanticBudget budget;

        Session(DeclarationPassResult input, PropertyLimits limits, SemanticBudget budget) {
            this.budget = budget;
            this.input = input;
            index = input.symbolIndex().orElseThrow();
            findings = new ArrayList<>(input.semanticDiagnostics());
            traversalRemaining = limits.maxTraversalUnits();
            propertiesRemaining = limits.maxProperties();
            expressionsRemaining = limits.maxExpressions();
            diagnosticsRemaining = limits.maxDiagnostics();
        }

        PropertyPassResult run() {
            for (var declaration : input.declarations()) {
                if (declaration.kind() == DeclarationKind.ROOM || declaration.kind() == DeclarationKind.OBJECT) {
                    var span = declaration.provenance().span();
                    if (span.length() > traversalRemaining) {
                        exhaust("Property traversal budget exhausted", span);
                        break;
                    }
                    if (!budget.chargeTraversal(span.length())) {
                        exhaust("Analysis traversal budget exhausted", span);
                        break;
                    }
                    traversalRemaining -= span.length();
                    enriched.add(classifyBody(declaration));
                } else {
                    enriched.add(declaration);
                }
                if (exhausted) break;
            }
            boolean error = findings.stream().anyMatch(f -> f.severity() == DiagnosticSeverity.ERROR);
            return new PropertyPassResult(input.source(), enriched, input.unacceptedCandidates(),
                    error ? Optional.empty() : Optional.of(index), findings, candidatesExamined,
                    malformedProperties, expressionsAnnotated, !exhausted);
        }

        private Declaration classifyBody(Declaration declaration) {
            var occurrences = new ArrayList<PropertyOccurrence>();
            var children = declaration.sourceNode().children().iterator();
            var name = declaration.symbols().getFirst().sourceNode();
            // Exact original header identity from the successful first pass. The
            // child sequence includes suppressed expressions before the identifier.
            while (children.hasNext() && children.next() != name) { /* skip header */ }
            while (children.hasNext() && !exhausted) {
                var child = children.next();
                if (ExpressionClassifier.suppressed(child)) {
                    reportSuppressedReader(child);
                    continue;
                }
                if (propertiesRemaining == 0) {
                    exhaust("Property candidate budget exhausted", child.span());
                    break;
                }
                propertiesRemaining--;
                candidatesExamined++;
                var occurrence = classifyProperty(declaration.provenance().expressionIndex(), child);
                occurrence.ifPresent(occurrences::add);
            }
            return new Declaration(declaration.candidate(), declaration.symbols(), occurrences);
        }

        private Optional<PropertyOccurrence> classifyProperty(int expressionIndex, SyntaxNode node) {
            if (!(node instanceof ListNode list)) {
                reject("Property body expression must be a list", node.span());
                return Optional.empty();
            }
            var head = list.children().stream().filter(child -> !ExpressionClassifier.suppressed(child)).findFirst();
            if (head.isEmpty() || !(head.orElseThrow() instanceof AtomNode atom) || atom.token().type() != TokenType.SYMBOL) {
                reject("Property requires an effective symbol head", head.map(SyntaxNode::span).orElse(list.span()));
                // A reader operation underneath ordinary suppression is independently
                // reviewable; never classify operands of a malformed property head.
                for (var child : list.children()) {
                    if (exhausted) break;
                    if (ExpressionClassifier.suppressed(child)) reportSuppressedReader(child);
                }
                return Optional.empty();
            }
            var annotations = new ArrayList<SemanticExpression>();
            boolean suppressedReader = false;
            for (var child : list.children()) {
                if (ExpressionClassifier.suppressed(child)) {
                    suppressedReader |= reportSuppressedReader(child);
                    if (exhausted) return Optional.empty();
                    continue;
                }
                if (child == atom) continue;
                if (expressionsRemaining == 0) {
                    exhaust("Property expression budget exhausted", child.span());
                    return Optional.empty();
                }
                expressionsRemaining--;
                var expression = expressions.classify(expressionIndex, child);
                expressionsAnnotated++;
                annotations.add(expression);
                if (expression instanceof ReviewRequiredExpression review) {
                    if (!report(new SemanticDiagnostic(UNSUPPORTED_PROPERTY_FORM, review.reason(), child.span()))) {
                        return Optional.empty();
                    }
                }
            }
            var assessment = properties.assess(atom, annotations, list.span(), index);
            var classification = assessment.classification();
            if (suppressedReader && classification.disposition() == PropertyDisposition.SUPPORTED) {
                classification = new PropertyClassification(classification.role(), PropertyDisposition.REVIEW_REQUIRED);
            }
            // The annotation itself is complete even if the final diagnostic
            // exceeds its allowance. Retain it as internal failed evidence.
            var occurrence = new PropertyOccurrence(atom, annotations, SourceProvenance.of(expressionIndex, list),
                    list, classification);
            assessment.finding().ifPresent(this::report);
            return Optional.of(occurrence);
        }

        private void reject(String message, SourceSpan span) {
            malformedProperties++;
            report(new SemanticDiagnostic(INVALID_PROPERTY_DECLARATION, message, span));
        }

        /** At most one independent reader finding per directly suppressed subtree. */
        private boolean reportSuppressedReader(SyntaxNode child) {
            var reader = ExpressionClassifier.suppressedReaderEvaluation(child);
            reader.ifPresent(prefix -> report(new SemanticDiagnostic(UNSUPPORTED_PROPERTY_FORM,
                    "Reader evaluation within suppressed property syntax requires review", prefix.prefix().span())));
            return reader.isPresent();
        }

        private boolean report(SemanticDiagnostic diagnostic) {
            if (diagnosticsRemaining == 0) {
                return exhaust("Property diagnostic budget exhausted", diagnostic.span());
            }
            if (!budget.chargeDiagnostic()) {
                return exhaust("Analysis diagnostic budget exhausted", diagnostic.span());
            }
            diagnosticsRemaining--;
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
