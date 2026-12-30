package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.syntax.*;

import java.util.*;

import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;

/** Task 7c: classify individual static-language obligations under the approved
 * restricted coverage contract. Never acquires, parses, interprets or binds
 * source, nor assesses aggregate completeness or claims exhaustive discovery. */
public final class UnsupportedConstructRecognizer {
    public RecognitionResult recognize(SemanticAnalysisResult input) {
        return recognize(input, RecognitionLimits.DEFAULT);
    }

    public RecognitionResult recognize(SemanticAnalysisResult input, RecognitionLimits limits) {
        Objects.requireNonNull(input, "input");
        var source = input.source();
        return new Session(input.identity(), CoverageScope.fromResolved(source), input.diagnostics(), limits)
                .run(source, input instanceof SemanticAnalysisResult.Success success ? success.model() : null);
    }

    /** Retain dependency failure evidence, or structural evidence when semantic
     * analysis has not been supplied. Do not invoke a missing stage here. */
    public RecognitionResult recognize(IncludeResolutionResult input) {
        return recognize(input, RecognitionLimits.DEFAULT);
    }

    public RecognitionResult recognize(IncludeResolutionResult input, RecognitionLimits limits) {
        Objects.requireNonNull(input, "input");
        if (input instanceof IncludeResolutionResult.Success success) {
            return new Session(input.identity(), CoverageScope.fromResolved(success.source()), input.diagnostics(), limits)
                    .run(success.source(), null);
        }
        var missing = input.diagnostics().stream().filter(IncludeDiagnostic.class::isInstance)
                .map(IncludeDiagnostic.class::cast).flatMap(d -> d.missingTarget().stream()).distinct().toList();
        var scope = new CoverageScope(input.manifest(), List.of(), Optional.empty(), missing);
        return new Session(input.identity(), scope, input.diagnostics(), limits).run(null, null);
    }

    private record Root(SourcePath path, int index) {
        static Root of(SourceProvenance p) { return new Root(p.span().sourcePath(), p.expressionIndex()); }
    }

    /** The sole stateful implementation is invocation-local. */
    private static final class Session {
        private final ImportIdentity identity;
        private final CoverageScope scope;
        private final List<SourceDiagnostic> diagnostics;
        private final Map<SourcePath, List<SourceDiagnostic>> byDocument = new HashMap<>();
        private final Map<Root, Declaration> declarations = new HashMap<>();
        private final Set<SourceProvenance> unavailableHeaders = new HashSet<>();
        private final Map<SourceProvenance, SemanticExpression> expressions = new HashMap<>();
        private final Set<SourceProvenance> dependencies = new HashSet<>();
        private final Map<CoverageObligationId, ObligationOutcome> outcomes = new LinkedHashMap<>();
        private long units;
        private int remainingOutcomes;
        private int remainingLinks;
        private boolean missingEvidence;
        private boolean semanticAvailable;
        private SemanticExpression enclosingOperand;

        Session(ImportIdentity identity, CoverageScope scope, List<SourceDiagnostic> diagnostics, RecognitionLimits limits) {
            this.identity = identity;
            this.scope = scope;
            this.diagnostics = diagnostics;
            Objects.requireNonNull(limits, "limits");
            units = limits.maxTraversalUnits();
            remainingOutcomes = limits.maxOutcomes();
            remainingLinks = limits.maxDiagnosticLinks();
        }

        RecognitionResult run(ResolvedSource source, SemanticModel model) {
            String reason = "Recognition completed over supplied static evidence; exhaustiveness not assessed";
            RecognitionStatus status = RecognitionStatus.COMPLETE;
            try {
                indexDiagnostics();
                if (source == null) {
                    prerequisiteGap(AnalysisStage.DEPENDENCY, SOURCE_DEPENDENCY, "resolved-graph", Optional.empty(),
                            "No accepted dependency graph or occurrence inventory is available");
                    prerequisiteGap(AnalysisStage.DEPENDENCY, PREREQUISITE_EVIDENCE, "dependency-evidence", Optional.empty(),
                            "Required accepted dependency and structural evidence is unavailable");
                    for (var path : scope.unavailableRequiredDocuments()) {
                        charge(1);
                        prerequisiteGap(AnalysisStage.DEPENDENCY, SOURCE_DEPENDENCY, "required-document", Optional.of(path),
                                "Required include target is unavailable; no original target expression span exists");
                    }
                } else {
                    semanticAvailable = model != null;
                    if (!semanticAvailable) {
                        prerequisiteGap(AnalysisStage.STATIC_SEMANTIC, PREREQUISITE_EVIDENCE, "semantic-model", Optional.empty(),
                                "No accepted static semantic model is available");
                    } else {
                        semantic(model);
                    }
                    for (var occurrence : source.occurrences()) {
                        charge(1);
                        var p = new SourceProvenance(occurrence.expressionIndex(), occurrence.directiveSpan());
                        dependencies.add(p);
                        emit(SOURCE_DEPENDENCY, p, "directive", SUPPORTED, AnalysisStage.DEPENDENCY,
                                "ACTIVE_TOP_LEVEL", "Accepted literal include occurrence and verified dependency edge",
                                Optional.empty(), Optional.empty(), Optional.empty());
                    }
                    for (var document : source.documents()) {
                        // Charge even empty documents; one accepted source is walked
                        // once, not once for each incoming include occurrence.
                        charge((long) document.document().span().length() + 1);
                        SourceContextWalker.walk(document, this::visit);
                    }
                }
                if (missingEvidence) {
                    status = RecognitionStatus.MISSING_EVIDENCE;
                    reason = "Recognition lacks required upstream or occurrence evidence";
                }
            } catch (BudgetExhausted exhausted) {
                status = exhausted.status;
                reason = exhausted.getMessage();
            }
            return new RecognitionResult(CoverageProfileIdentity.INITIAL, identity, scope,
                    List.copyOf(outcomes.values()), diagnostics, status, reason);
        }

        private void indexDiagnostics() {
            for (var diagnostic : diagnostics) {
                charge(1);
                byDocument.computeIfAbsent(diagnostic.span().sourcePath(), ignored -> new ArrayList<>()).add(diagnostic);
            }
            byDocument.values().forEach(list -> list.sort(Comparator
                    .comparingInt((SourceDiagnostic d) -> d.span().start().offset())
                    .thenComparingInt(d -> d.span().end().offset())));
        }

        private void semantic(SemanticModel model) {
            for (var d : model.declarations()) {
                charge(1);
                declarations.put(Root.of(d.provenance()), d);
                var candidate = d.candidate();
                var anchor = Optional.<SemanticEvidence>of(new SemanticEvidence.Declaration(candidate));
                emit(DECLARATION_KIND_AND_CONTEXT, d.provenance(), "header", SUPPORTED, AnalysisStage.STATIC_SEMANTIC,
                        candidate.context().name(), "Accepted declaration header: " + d.kind(),
                        Optional.of(d.id()), anchor, Optional.empty());
                for (var symbol : d.symbols()) {
                    charge(1);
                    var disposition = symbol.eligibility() == SymbolEligibility.ORDINARY ? SUPPORTED : RECOGNIZED_UNSUPPORTED;
                    emit(DECLARATION_KIND_AND_CONTEXT, symbol.provenance(), "identifier", disposition,
                            AnalysisStage.STATIC_SEMANTIC, candidate.context().name(), "Identifier eligibility: " + symbol.eligibility(),
                            Optional.of(d.id()), Optional.empty(), Optional.empty());
                }
                // A declaration header does not claim support for the associated
                // parameter/body or initializer evaluation.
                switch (d.kind()) {
                    case ROUTINE, GLOBAL, CONSTANT, PROPDEF ->
                            exclude(DECLARATION_KIND_AND_CONTEXT, d.provenance(), "behavior-evaluation",
                                    AnalysisStage.STATIC_SEMANTIC, candidate.context().name(), ExclusionRule.BEHAVIORAL_EVALUATION,
                                    "Evaluation of declaration body, parameters or initializer is outside the profile",
                                    Optional.of(d.id()), anchor);
                    default -> { }
                }
                for (var property : d.properties()) property(d, property);
            }
            for (var c : model.unacceptedCandidates()) {
                charge(1);
                var anchor = Optional.<SemanticEvidence>of(new SemanticEvidence.Declaration(c));
                var owner = Optional.of(c.id());
                switch (c.context()) {
                    case SUPPRESSED -> exclude(DECLARATION_KIND_AND_CONTEXT, c.provenance(), "header",
                            AnalysisStage.STATIC_SEMANTIC, c.context().name(), ExclusionRule.ESTABLISHED_READER_SUPPRESSION,
                            "Ordinary suppression excludes active declaration interpretation", owner, anchor);
                    case DIRECTLY_QUOTED -> exclude(DECLARATION_KIND_AND_CONTEXT, c.provenance(), "header",
                            AnalysisStage.STATIC_SEMANTIC, c.context().name(), ExclusionRule.ESTABLISHED_INERT_CONTEXT,
                            "Direct quotation excludes active declaration interpretation", owner, anchor);
                    case UNSUPPORTED_NESTED, READER_EVALUATION -> emit(DECLARATION_KIND_AND_CONTEXT, c.provenance(), "header",
                            RECOGNIZED_UNSUPPORTED, AnalysisStage.STATIC_SEMANTIC, c.context().name(),
                            "Recognized declaration context requires review: " + c.kind(), owner, anchor, Optional.empty());
                    case ACTIVE_TOP_LEVEL -> {
                        unavailableHeaders.add(c.provenance());
                        occurrenceGap(DECLARATION_KIND_AND_CONTEXT, c.provenance(), "header",
                                AnalysisStage.STATIC_SEMANTIC, "Active candidate lacks an accepted header", owner, anchor);
                        occurrenceGap(ACTIVE_TOP_LEVEL_FORM, c.provenance(), "form-role",
                                AnalysisStage.STATIC_SEMANTIC, "Active candidate lacks accepted top-level role evidence", owner, anchor);
                    }
                }
            }
            for (var analysis : model.references()) {
                charge(1);
                var ref = analysis.reference();
                var disposition = analysis.resolution() instanceof ReviewRequiredReference ? RECOGNIZED_UNSUPPORTED : SUPPORTED;
                // Resolution integrity (missing/ambiguous target) is independent
                // of whether the static role and representation are supported.
                emit(SYMBOLIC_REFERENCE, ref.provenance(), "reference." + ref.domain().name(),
                        disposition, AnalysisStage.STATIC_SEMANTIC, "REFERENCE_SITE",
                        analysis.resolution() instanceof ReviewRequiredReference review
                                ? review.reason() : "Supported reference role and representation; target resolution is separate",
                        owner(ref.provenance()), Optional.of(new SemanticEvidence.AnalyzedReference(analysis)), Optional.empty());
            }
        }

        private void property(Declaration owner, PropertyOccurrence property) {
            charge(1);
            var p = property.provenance();
            var declaration = Optional.of(owner.id());
            var anchor = Optional.<SemanticEvidence>of(new SemanticEvidence.Property(property));
            var classification = property.classification();
            String context = "PROPERTY." + classification.role().name();
            switch (classification.disposition()) {
                case NOT_CLASSIFIED, INVALID -> {
                    occurrenceGap(DECLARATION_PROPERTY, p, "role", AnalysisStage.STATIC_SEMANTIC, "No accepted property role classification is available",
                            declaration, anchor);
                    occurrenceGap(PROPERTY_VALUE_EXPRESSION, p, "property-shape", AnalysisStage.STATIC_SEMANTIC, "No accepted operand-shape evidence is available",
                            declaration, anchor);
                }
                case SUPPORTED, REVIEW_REQUIRED -> {
                    var disposition = classification.disposition() == PropertyDisposition.SUPPORTED
                            ? SUPPORTED : RECOGNIZED_UNSUPPORTED;
                    emit(DECLARATION_PROPERTY, p, "role", disposition, AnalysisStage.STATIC_SEMANTIC, context,
                            "Upstream property classification: " + classification.disposition(), declaration, anchor, Optional.empty());
                    var shape = classification.role() == PropertyRole.UNKNOWN ? UNCLASSIFIED : disposition;
                    emit(PROPERTY_VALUE_EXPRESSION, p, "property-shape", shape, AnalysisStage.STATIC_SEMANTIC, context,
                            shape == UNCLASSIFIED ? "No applicable operand grammar established for unknown property role"
                                    : "Upstream role-specific operand-shape evidence: " + classification.disposition(),
                            declaration, anchor, Optional.empty());
                }
            }
            for (var expression : property.expressions()) {
                charge(1);
                expressions.put(expression.provenance(), expression);
                var evidence = Optional.<SemanticEvidence>of(new SemanticEvidence.Expression(expression));
                var disposition = expression.kind() == ExpressionKind.REQUIRES_REVIEW ? RECOGNIZED_UNSUPPORTED : SUPPORTED;
                emit(PROPERTY_VALUE_EXPRESSION, expression.provenance(), "expression-classification",
                        disposition, AnalysisStage.STATIC_SEMANTIC, context,
                        expression instanceof ReviewRequiredExpression review ? review.reason()
                                : "Positive static expression annotation: " + expression.kind(),
                        declaration, evidence, Optional.empty());
                switch (expression.kind()) {
                    case COMPUTED, GLOBAL_VALUE, LOCAL_VALUE, TYPE_DESIGNATED ->
                            exclude(PROPERTY_VALUE_EXPRESSION, expression.provenance(), "value-evaluation",
                                    AnalysisStage.STATIC_SEMANTIC, context, ExclusionRule.BEHAVIORAL_EVALUATION,
                                    "Expression value evaluation is outside the profile", declaration, evidence);
                    default -> { }
                }
            }
        }

        private boolean visit(int index, SyntaxNode node, DeclarationContext context,
                              SourceContextWalker.Quotation quotation, boolean continuation, boolean localReaderInert) {
            boolean top = context == DeclarationContext.ACTIVE_TOP_LEVEL;
            if (!top && node instanceof AtomNode) return true;
            var p = SourceProvenance.of(index, node);
            var owner = owner(p);
            var annotation = expressions.get(p);
            if (annotation != null) enclosingOperand = annotation;
            else if (enclosingOperand != null && !contains(enclosingOperand.provenance(), p)) enclosingOperand = null;
            boolean localInert = enclosingOperand != null && localReaderInert && context != DeclarationContext.READER_EVALUATION;
            var anchor = Optional.ofNullable(annotation).map(SemanticEvidence.Expression::new)
                    .map(SemanticEvidence.class::cast);

            if (node instanceof FormNode form) {
                boolean include = dependencies.contains(p) || IncludeDirectiveShape.isCandidate(form);
                if (include && !dependencies.contains(p)) {
                    if (inert(context)) {
                        exclude(SOURCE_DEPENDENCY, p, "directive", AnalysisStage.DEPENDENCY, context.name(),
                                exclusion(context), "Inert include-shaped occurrence is not an active dependency", owner, Optional.empty());
                    } else {
                        // Accepted graphs normally cannot contain such unaccounted
                        // directives. Missing an edge is not positive support.
                        occurrenceGap(SOURCE_DEPENDENCY, p, "directive", AnalysisStage.DEPENDENCY,
                                "Include-shaped occurrence lacks an accepted dependency edge", owner, Optional.empty());
                    }
                }
                if (quotation != SourceContextWalker.Quotation.NONE) {
                    readerQuote(p, context, quotation == SourceContextWalker.Quotation.DIRECT, owner, anchor);
                }
                if (top) {
                    var declaration = declarations.get(Root.of(p));
                    if (declaration != null) {
                        emit(ACTIVE_TOP_LEVEL_FORM, p, "form-role", SUPPORTED, AnalysisStage.STATIC_SEMANTIC, context.name(),
                                "Active top-level declaration established by accepted header",
                                Optional.of(declaration.id()), Optional.of(new SemanticEvidence.Declaration(declaration.candidate())),
                                Optional.empty());
                    } else if (dependencies.contains(p)) {
                        emit(ACTIVE_TOP_LEVEL_FORM, p, "form-role", SUPPORTED, AnalysisStage.DEPENDENCY, context.name(),
                                "Active top-level include established by accepted dependency edge", owner, Optional.empty(), Optional.empty());
                    } else if (quotation == SourceContextWalker.Quotation.DIRECT) {
                        exclude(ACTIVE_TOP_LEVEL_FORM, p, "form-role", AnalysisStage.STRUCTURAL, context.name(),
                                ExclusionRule.ESTABLISHED_INERT_CONTEXT, "Direct quotation is not active declaration or body semantics",
                                owner, Optional.empty());
                    } else if (quotation == SourceContextWalker.Quotation.UNSUPPORTED_SHAPE) {
                        emit(ACTIVE_TOP_LEVEL_FORM, p, "form-role", RECOGNIZED_UNSUPPORTED, AnalysisStage.STRUCTURAL, context.name(),
                                "Quotation head recognized but its effective shape is unsupported", owner, Optional.empty(), Optional.empty());
                    } else if (semanticAvailable && !include && !unavailableHeaders.contains(p)) {
                        emit(ACTIVE_TOP_LEVEL_FORM, p, "form-role", UNCLASSIFIED, AnalysisStage.STRUCTURAL, context.name(),
                                "No recognized active top-level form role is established", owner, Optional.empty(), Optional.empty());
                    }
                }
            } else if (node instanceof PrefixNode prefix) {
                readerPrefix(p, prefix, context, continuation, localInert, owner, anchor);
                if (top && (prefix.prefix().type() == TokenType.SEMICOLON || prefix.prefix().type() == TokenType.QUOTE)) {
                    exclude(UNCLASSIFIED_ACTIVE_CONSTRUCT, p, "residual", AnalysisStage.STRUCTURAL, context.name(),
                            prefix.prefix().type() == TokenType.SEMICOLON ? ExclusionRule.ESTABLISHED_READER_SUPPRESSION
                                    : ExclusionRule.ESTABLISHED_INERT_CONTEXT,
                            "Direct reader context excludes active interpretation", owner, Optional.empty());
                } else if (top && semanticAvailable) {
                    residual(p, context, owner);
                }
            } else if (node instanceof TypedNode) {
                emit(READER_CONSTRUCT, p, "typed-syntax", SUPPORTED, AnalysisStage.STRUCTURAL, context.name(),
                        "Accepted typed syntax preserves marker, designator and operand, not evaluated type semantics",
                        owner, anchor, Optional.empty());
                exclude(READER_CONSTRUCT, p, "type-evaluation", AnalysisStage.STRUCTURAL, context.name(),
                        ExclusionRule.BEHAVIORAL_EVALUATION, "Type interpretation and evaluation are outside the profile", owner, anchor);
                if (top && semanticAvailable) residual(p, context, owner);
            } else if (top && semanticAvailable) {
                residual(p, context, owner);
            }
            return true;
        }

        private void residual(SourceProvenance p, DeclarationContext context, Optional<DeclarationId> owner) {
            emit(UNCLASSIFIED_ACTIVE_CONSTRUCT, p, "residual", UNCLASSIFIED, AnalysisStage.STRUCTURAL, context.name(),
                    "No applicable active role is established for this residual top-level expression",
                    owner, Optional.empty(), Optional.empty());
        }

        private void readerQuote(SourceProvenance p, DeclarationContext context, boolean directShape,
                                 Optional<DeclarationId> owner, Optional<SemanticEvidence> anchor) {
            if (inert(context)) {
                exclude(READER_CONSTRUCT, p, "quotation-context", AnalysisStage.STRUCTURAL, context.name(),
                        exclusion(context), "Enclosing established inert context excludes active quotation effects", owner, anchor);
            } else {
                boolean directTop = directShape && context == DeclarationContext.ACTIVE_TOP_LEVEL;
                boolean annotated = directShape && context != DeclarationContext.READER_EVALUATION
                        && anchor.filter(a -> a instanceof SemanticEvidence.Expression e
                                && e.value().kind() == ExpressionKind.QUOTED_DATA).isPresent();
                emit(READER_CONSTRUCT, p, "quotation-context", directTop || annotated ? SUPPORTED : RECOGNIZED_UNSUPPORTED,
                        annotated ? AnalysisStage.STATIC_SEMANTIC : AnalysisStage.STRUCTURAL, context.name(),
                        directTop ? "Direct top-level quotation establishes inert data"
                                : annotated ? "Accepted quoted-data operand classification; descendant declaration contexts are independent"
                                : "Quotation shape or nested inertness is not established under the context contract",
                        owner, anchor, Optional.empty());
            }
        }

        private void readerPrefix(SourceProvenance p, PrefixNode prefix, DeclarationContext context, boolean continuation,
                                  boolean localInert, Optional<DeclarationId> owner, Optional<SemanticEvidence> anchor) {
            TokenType type = prefix.prefix().type();
            switch (type) {
                case PERCENT -> {
                    if (!continuation) {
                        emit(READER_CONSTRUCT, p, "reader-evaluation", RECOGNIZED_UNSUPPORTED, AnalysisStage.STRUCTURAL,
                                context.name(), "Reader evaluation requires review even in otherwise inert source", owner, anchor, Optional.empty());
                    }
                }
                case SEMICOLON -> {
                    if (context == DeclarationContext.READER_EVALUATION) {
                        emit(READER_CONSTRUCT, p, "suppression", RECOGNIZED_UNSUPPORTED, AnalysisStage.STRUCTURAL, context.name(),
                                "Reader evaluation takes precedence over ordinary suppression", owner, anchor, Optional.empty());
                    } else {
                        emit(READER_CONSTRUCT, p, "suppression", SUPPORTED, AnalysisStage.STRUCTURAL, context.name(),
                                "Ordinary suppression is established; its operand remains in the syntax tree", owner, anchor, Optional.empty());
                        exclude(READER_CONSTRUCT, p, "active-interpretation", AnalysisStage.STRUCTURAL, context.name(),
                                ExclusionRule.ESTABLISHED_READER_SUPPRESSION, "Suppressed operand is not active semantics", owner, anchor);
                    }
                }
                case QUOTE -> readerQuote(p, context, true, owner, anchor);
                case EXCLAMATION, COMMA, DOT -> {
                    if (inert(context) || localInert) {
                        exclude(READER_CONSTRUCT, p, "reader-context", AnalysisStage.STRUCTURAL, context.name(),
                                inert(context) ? exclusion(context) : ExclusionRule.ESTABLISHED_INERT_CONTEXT,
                                inert(context) ? "Established inert context excludes active reader interpretation"
                                        : "Established operand-local quotation or suppression excludes active reader effects",
                                owner, anchor);
                    } else {
                        var expression = expressions.get(p);
                        var declaration = declarations.get(Root.of(p));
                        boolean behavioralContext = context == DeclarationContext.UNSUPPORTED_NESTED
                                && declaration != null && switch (declaration.kind()) {
                                    case ROUTINE, GLOBAL, CONSTANT, PROPDEF -> true;
                                    default -> false;
                                };
                        if (behavioralContext && (type == TokenType.COMMA || type == TokenType.DOT)) {
                            emit(READER_CONSTRUCT, p, "reader-context", SUPPORTED, AnalysisStage.STRUCTURAL, context.name(),
                                    "Accepted reader syntax in explicitly excluded behavioral context", owner, anchor, Optional.empty());
                            exclude(READER_CONSTRUCT, p, "value-evaluation", AnalysisStage.STRUCTURAL, context.name(),
                                    ExclusionRule.BEHAVIORAL_EVALUATION, "Behavioral variable interpretation is outside the profile", owner, anchor);
                            return;
                        }
                        boolean supported = context != DeclarationContext.READER_EVALUATION && expression != null
                                && (type == TokenType.COMMA && expression.kind() == ExpressionKind.GLOBAL_VALUE
                                    || type == TokenType.DOT && expression.kind() == ExpressionKind.LOCAL_VALUE);
                        emit(READER_CONSTRUCT, p, "reader-context", supported ? SUPPORTED : RECOGNIZED_UNSUPPORTED,
                                supported ? AnalysisStage.STATIC_SEMANTIC : AnalysisStage.STRUCTURAL, context.name(),
                                supported ? "Accepted direct symbolic expression annotation"
                                        : "Reader operation lacks established support in this context", owner, anchor, Optional.empty());
                    }
                }
                default -> throw new IllegalStateException("Unexpected accepted unary reader marker: " + type);
            }
        }

        private static boolean contains(SourceProvenance enclosing, SourceProvenance nested) {
            return Root.of(enclosing).equals(Root.of(nested))
                    && enclosing.span().start().offset() <= nested.span().start().offset()
                    && enclosing.span().end().offset() >= nested.span().end().offset();
        }

        private static boolean inert(DeclarationContext context) {
            return context == DeclarationContext.SUPPRESSED || context == DeclarationContext.DIRECTLY_QUOTED;
        }

        private static ExclusionRule exclusion(DeclarationContext context) {
            return context == DeclarationContext.SUPPRESSED ? ExclusionRule.ESTABLISHED_READER_SUPPRESSION
                    : ExclusionRule.ESTABLISHED_INERT_CONTEXT;
        }

        private Optional<DeclarationId> owner(SourceProvenance p) {
            return Optional.ofNullable(declarations.get(Root.of(p))).map(Declaration::id);
        }

        private void exclude(CoverageObligationKind kind, SourceProvenance p, String role, AnalysisStage stage,
                             String context, ExclusionRule rule, String rationale, Optional<DeclarationId> owner,
                             Optional<SemanticEvidence> anchor) {
            emit(kind, p, role, rule.disposition(), stage, context, rationale, owner, anchor, Optional.of(rule));
        }

        private void emit(CoverageObligationKind kind, SourceProvenance p, String role, ConstructDisposition disposition,
                          AnalysisStage stage, String context, String rationale, Optional<DeclarationId> owner,
                          Optional<SemanticEvidence> anchor, Optional<ExclusionRule> exclusion) {
            var location = new CoverageLocation.SourceOccurrenceLocation(p);
            var id = new CoverageObligationId(kind, location, role);
            admitOutcome();
            var evidence = evidence(id, stage, context, rationale, owner, anchor, diagnosticsWithin(p.span()));
            add(new ObligationOutcome.Classified(id, disposition, List.of(evidence), rationale, exclusion));
        }

        private void occurrenceGap(CoverageObligationKind kind, SourceProvenance p, String role, AnalysisStage stage, String rationale,
                                   Optional<DeclarationId> owner, Optional<SemanticEvidence> anchor) {
            missingEvidence = true;
            var id = new CoverageObligationId(kind, new CoverageLocation.SourceOccurrenceLocation(p), role);
            admitOutcome();
            var evidence = evidence(id, stage, "MISSING_OCCURRENCE_EVIDENCE", rationale,
                    owner, anchor, diagnosticsWithin(p.span()));
            add(new ObligationOutcome.EvidenceGap(id, List.of(evidence), rationale));
        }

        private void prerequisiteGap(AnalysisStage stage, CoverageObligationKind kind, String role,
                                     Optional<SourcePath> path, String rationale) {
            missingEvidence = true;
            var id = new CoverageObligationId(kind, new CoverageLocation.PrerequisiteLocation(stage, path), role);
            admitOutcome();
            // No fabricated span/index: available diagnostic records retain
            // their original source locations without inventing an AST anchor.
            var linked = new ArrayList<SourceDiagnostic>();
            for (var diagnostic : diagnostics) {
                charge(1);
                boolean applicable = path.isPresent()
                        ? diagnostic instanceof IncludeDiagnostic include && include.missingTarget().equals(path)
                        : stage == AnalysisStage.DEPENDENCY || diagnostic instanceof SemanticDiagnostic;
                if (applicable) {
                    chargeLink();
                    linked.add(diagnostic);
                }
            }
            var evidence = evidence(id, stage, "MISSING_PREREQUISITE", rationale,
                    Optional.empty(), Optional.empty(), linked);
            add(new ObligationOutcome.EvidenceGap(id, List.of(evidence), rationale));
        }

        private CoverageEvidence evidence(CoverageObligationId id, AnalysisStage stage, String context,
                                          String rationale, Optional<DeclarationId> owner, Optional<SemanticEvidence> anchor,
                                          List<SourceDiagnostic> linked) {
            return new CoverageEvidence(identity, scope.manifest(), stage, id.location(), id.kind().contractId() + "." + id.role(),
                    context, rationale, owner, anchor, linked);
        }

        /** Exact immutable diagnostic records within the obligation's span. Use
         * binary search rather than scanning the entire diagnostic population per
         * occurrence; inherited integrity diagnostics are not classification rules. */
        private List<SourceDiagnostic> diagnosticsWithin(SourceSpan span) {
            var list = byDocument.getOrDefault(span.sourcePath(), List.of());
            int lo = 0, hi = list.size();
            while (lo < hi) {
                int mid = lo + (hi - lo) / 2;
                if (list.get(mid).span().start().offset() < span.start().offset()) lo = mid + 1;
                else hi = mid;
            }
            var matches = new ArrayList<SourceDiagnostic>();
            for (int i = lo; i < list.size(); i++) {
                var diagnostic = list.get(i);
                if (diagnostic.span().start().offset() >= span.end().offset()) break;
                charge(1);
                if (diagnostic.span().end().offset() <= span.end().offset()) {
                    chargeLink();
                    matches.add(diagnostic);
                }
            }
            return matches;
        }

        private void charge(long amount) {
            if (amount > units) throw new BudgetExhausted(RecognitionStatus.TRAVERSAL_LIMIT_EXCEEDED,
                    "Recognition traversal budget exhausted");
            units -= amount;
        }

        private void admitOutcome() {
            if (remainingOutcomes == 0) throw new BudgetExhausted(RecognitionStatus.OUTCOME_LIMIT_EXCEEDED,
                    "Recognition occurrence budget exhausted");
            remainingOutcomes--;
        }

        private void chargeLink() {
            if (remainingLinks == 0) throw new BudgetExhausted(RecognitionStatus.DIAGNOSTIC_LINK_LIMIT_EXCEEDED,
                    "Recognition diagnostic-link budget exhausted");
            remainingLinks--;
        }

        private void add(ObligationOutcome outcome) {
            if (outcomes.putIfAbsent(outcome.id(), outcome) != null) {
                throw new IllegalStateException("Overlapping recognition paths supplied the same obligation");
            }
        }
    }

    private static final class BudgetExhausted extends RuntimeException {
        private final RecognitionStatus status;
        BudgetExhausted(RecognitionStatus status, String message) {
            super(message);
            this.status = status;
        }
    }
}
