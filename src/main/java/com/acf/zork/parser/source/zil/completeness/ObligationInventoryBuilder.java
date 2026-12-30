package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.syntax.*;
import java.util.*;

import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;

/**
 * Independent population oracle. Enumerates required slots from the accepted
 * syntax, dependency and semantic inventories, never from recognition outcomes.
 * It schedules obligations, not dispositions, and uses the existing context
 * walker rather than implementing another reader or parser.
 */
final class ObligationInventoryBuilder {
    private record Root(com.acf.zork.parser.source.location.SourcePath path, int index) {
        static Root of(SourceProvenance p) { return new Root(p.span().sourcePath(), p.expressionIndex()); }
    }

    interface Sink {
        void charge();
        void expect(CoverageObligationId id, Optional<SemanticEvidence> anchor);
    }

    private final Sink sink;
    private final Map<Root, DeclarationKind> active = new HashMap<>();
    private final Map<SourceProvenance, SemanticExpression> operands = new HashMap<>();
    private final boolean semanticAvailable;
    private SemanticExpression enclosingOperand;

    ObligationInventoryBuilder(Sink sink, boolean semanticAvailable) {
        this.sink = sink;
        this.semanticAvailable = semanticAvailable;
    }

    void enumerate(ResolvedSource source, SemanticModel model, CoverageScope scope) {
        if (source == null) {
            prerequisite(SOURCE_DEPENDENCY, AnalysisStage.DEPENDENCY, "resolved-graph", Optional.empty());
            prerequisite(PREREQUISITE_EVIDENCE, AnalysisStage.DEPENDENCY, "dependency-evidence", Optional.empty());
            for (var path : scope.unavailableRequiredDocuments()) {
                prerequisite(SOURCE_DEPENDENCY, AnalysisStage.DEPENDENCY, "required-document", Optional.of(path));
            }
            return;
        }
        if (model == null) {
            prerequisite(PREREQUISITE_EVIDENCE, AnalysisStage.STATIC_SEMANTIC, "semantic-model", Optional.empty());
        } else {
            for (var d : model.declarations()) {
                sink.charge();
                active.put(Root.of(d.provenance()), d.kind());
                var declaration = new SemanticEvidence.Declaration(d.candidate());
                expect(DECLARATION_KIND_AND_CONTEXT, d.provenance(), "header", declaration);
                if (behavioral(d.kind())) expect(DECLARATION_KIND_AND_CONTEXT, d.provenance(), "behavior-evaluation", declaration);
                for (var symbol : d.symbols()) expect(DECLARATION_KIND_AND_CONTEXT, symbol.provenance(), "identifier");
                for (var p : d.properties()) {
                    var property = new SemanticEvidence.Property(p);
                    expect(DECLARATION_PROPERTY, p.provenance(), "role", property);
                    expect(PROPERTY_VALUE_EXPRESSION, p.provenance(), "property-shape", property);
                    for (var expression : p.expressions()) {
                        operands.put(expression.provenance(), expression);
                        var anchor = new SemanticEvidence.Expression(expression);
                        expect(PROPERTY_VALUE_EXPRESSION, expression.provenance(), "expression-classification", anchor);
                        if (switch (expression.kind()) {
                            case COMPUTED, GLOBAL_VALUE, LOCAL_VALUE, TYPE_DESIGNATED -> true;
                            default -> false;
                        }) expect(PROPERTY_VALUE_EXPRESSION, expression.provenance(), "value-evaluation", anchor);
                    }
                }
            }
            for (var c : model.unacceptedCandidates()) {
                expect(DECLARATION_KIND_AND_CONTEXT, c.provenance(), "header", new SemanticEvidence.Declaration(c));
            }
            for (var r : model.references()) {
                var ref = r.reference();
                expect(SYMBOLIC_REFERENCE, ref.provenance(), "reference." + ref.domain().name(),
                        new SemanticEvidence.AnalyzedReference(r));
            }
        }

        // Active edges are inventoried once at their original source locations.
        // A walk additionally accounts for include-shaped occurrences without edges.
        Set<SourceProvenance> edges = new HashSet<>();
        for (var edge : source.occurrences()) {
            sink.charge();
            var p = new SourceProvenance(edge.expressionIndex(), edge.directiveSpan());
            edges.add(p);
            expect(SOURCE_DEPENDENCY, p, "directive");
        }
        for (var document : source.documents()) {
            sink.charge();
            enclosingOperand = null;
            SourceContextWalker.walk(document, (index, node, context, quotation, continuation, localInert) -> {
                sink.charge();
                boolean top = context == DeclarationContext.ACTIVE_TOP_LEVEL;
                if (!top && node instanceof AtomNode) return true;
                var p = SourceProvenance.of(index, node);
                var annotation = operands.get(p);
                if (annotation != null) enclosingOperand = annotation;
                else if (enclosingOperand != null && !contains(enclosingOperand.provenance(), p)) enclosingOperand = null;
                switch (node) {
                    case FormNode form -> {
                        boolean edge = edges.contains(p);
                        boolean include = edge || IncludeDirectiveShape.isCandidate(form);
                        if (include && !edge) expect(SOURCE_DEPENDENCY, p, "directive");
                        if (quotation != SourceContextWalker.Quotation.NONE) reader(p, "quotation-context", annotation);
                        if (top && (semanticAvailable || edge || quotation != SourceContextWalker.Quotation.NONE)) {
                            // Every eligible form needs a role, even if recognition fails to classify it.
                            expect(ACTIVE_TOP_LEVEL_FORM, p, "form-role");
                        }
                    }
                    case PrefixNode prefix -> {
                        var type = prefix.prefix().type();
                        switch (type) {
                            case PERCENT -> { if (!continuation) reader(p, "reader-evaluation", annotation); }
                            case SEMICOLON -> {
                                reader(p, "suppression", annotation);
                                if (context != DeclarationContext.READER_EVALUATION) reader(p, "active-interpretation", annotation);
                            }
                            case QUOTE -> reader(p, "quotation-context", annotation);
                            case EXCLAMATION, COMMA, DOT -> {
                                reader(p, "reader-context", annotation);
                                var kind = active.get(Root.of(p));
                                boolean inert = context == DeclarationContext.SUPPRESSED || context == DeclarationContext.DIRECTLY_QUOTED
                                        || enclosingOperand != null && localInert && context != DeclarationContext.READER_EVALUATION;
                                if (!inert && context == DeclarationContext.UNSUPPORTED_NESTED && kind != null
                                        && behavioral(kind) && (type == TokenType.COMMA || type == TokenType.DOT)) {
                                    reader(p, "value-evaluation", annotation);
                                }
                            }
                            default -> throw new IllegalStateException("Unexpected accepted reader marker");
                        }
                        if (top && (semanticAvailable || type == TokenType.QUOTE || type == TokenType.SEMICOLON)) {
                            expect(UNCLASSIFIED_ACTIVE_CONSTRUCT, p, "residual");
                        }
                    }
                    case TypedNode ignored -> {
                        reader(p, "typed-syntax", annotation);
                        reader(p, "type-evaluation", annotation);
                        if (top && semanticAvailable) expect(UNCLASSIFIED_ACTIVE_CONSTRUCT, p, "residual");
                    }
                    default -> { if (top && semanticAvailable) expect(UNCLASSIFIED_ACTIVE_CONSTRUCT, p, "residual"); }
                }
                return true;
            });
        }
    }

    private static boolean behavioral(DeclarationKind kind) {
        return switch (kind) {
            case ROUTINE, GLOBAL, CONSTANT, PROPDEF -> true;
            default -> false;
        };
    }

    private static boolean contains(SourceProvenance enclosing, SourceProvenance nested) {
        return Root.of(enclosing).equals(Root.of(nested))
                && enclosing.span().start().offset() <= nested.span().start().offset()
                && enclosing.span().end().offset() >= nested.span().end().offset();
    }

    private void reader(SourceProvenance p, String role, SemanticExpression expression) {
        expect(READER_CONSTRUCT, p, role, expression == null ? null : new SemanticEvidence.Expression(expression));
    }

    private void expect(CoverageObligationKind kind, SourceProvenance p, String role) {
        expect(kind, p, role, null);
    }

    private void expect(CoverageObligationKind kind, SourceProvenance p, String role, SemanticEvidence anchor) {
        sink.expect(new CoverageObligationId(kind, new CoverageLocation.SourceOccurrenceLocation(p), role), Optional.ofNullable(anchor));
    }

    private void prerequisite(CoverageObligationKind kind, AnalysisStage stage, String role,
                              Optional<com.acf.zork.parser.source.location.SourcePath> path) {
        sink.expect(new CoverageObligationId(kind, new CoverageLocation.PrerequisiteLocation(stage, path), role), Optional.empty());
    }
}
