package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.*;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.semantic.*;
import java.util.*;

import static com.acf.zork.parser.source.zil.review.ProcessingAccounting.Limit.*;
import static com.acf.zork.parser.source.zil.review.ReviewFindingKind.*;

/** Policy-neutral aggregation of original producer evidence. No source walk,
 * policy selection, eligibility decision or downstream artifact construction. */
public final class ReviewFindingAggregator {
    public ReviewReport aggregate(ReviewAggregationInput input) {
        return aggregate(input, ReviewAggregationLimits.DEFAULT);
    }

    public ReviewReport aggregate(ReviewAggregationInput input, ReviewAggregationLimits limits) {
        return new Session(Objects.requireNonNull(input, "input"),
                Objects.requireNonNull(limits, "limits")).run();
    }

    private static final class Session {
        private final ReviewAggregationInput input;
        private final ReviewAggregationLimits limits;
        private final EvidenceSnapshot observed;
        private final Map<EvidenceId, EvidenceAnchor> anchors = new LinkedHashMap<>();
        private final Map<FindingId, Finding> findings = new LinkedHashMap<>();
        private final Map<String, List<SourceDiagnostic>> diagnosticVariants = new HashMap<>();
        private final Map<CoverageObligationId, EvidenceAnchor.Construct> assessmentOutcomes = new LinkedHashMap<>();
        private Set<SourceDiagnostic> assessmentDiagnostics = Set.of();
        private final Set<CoverageObligationKind> proofs = EnumSet.noneOf(CoverageObligationKind.class);
        private final Map<EvidenceSnapshot, String> origins = new IdentityHashMap<>();
        private long visited;
        private long work;
        private boolean exhaustive = true;
        private ProcessingAccounting.Limit exhausted;
        private boolean identityConflict;

        Session(ReviewAggregationInput input, ReviewAggregationLimits limits) {
            this.input = input;
            this.limits = limits;
            observed = input.context().observed();
        }

        ReviewReport run() {
            try {
                compare(input.context(), "requested", EnumSet.allOf(EvidenceAnchor.IdentityField.class));
                // Producer order is contractual. Within a producer, original
                // canonical occurrence order (or a bounded canonical batch).
                input.verificationFailure().ifPresent(failure -> {
                    exhaustive = false;
                    for (var item : failure.failures()) {
                        visit();
                        String key = scoped(observed, ReviewKeys.key("verification", item.code().name(),
                                item.path().map(p -> p.value()).orElse("")));
                        var anchor = new EvidenceAnchor.Stage(ReviewKeys.evidence(key), observed,
                                new EvidenceAnchor.StageObservation.VerificationFailure(item));
                        retain(key, anchor, UPSTREAM_PREREQUISITE);
                    }
                    if (input.assessment().filter(a -> a.executionStatus() == AssessmentExecutionStatus.COMPLETE)
                            .isPresent()) contradiction(observed, AnalysisStage.SOURCE_IDENTITY,
                            "verification-conflict", "Completed assessment conflicts with supplied verification failure");
                });
                input.assessment().ifPresentOrElse(this::assessment, () ->
                        unavailable(observed, AnalysisStage.COMPLETENESS, BlockingReason.MISSING_EVIDENCE,
                                "assessment", "Completeness assessment unavailable"));
                input.recognition().ifPresent(this::recognition);
                input.dependency().ifPresent(this::dependency);
                input.semantic().ifPresent(this::semantic);
                if (input.assessment().isEmpty()) {
                    if (input.verificationFailure().isEmpty() && input.recognition().isEmpty()
                            && input.dependency().isEmpty() && input.semantic().isEmpty()) {
                        unavailable(observed, AnalysisStage.SOURCE_IDENTITY, BlockingReason.MISSING_EVIDENCE,
                                "verification", "Source verification evidence unavailable");
                    }
                    if (input.semantic().isEmpty() && input.dependency().filter(IncludeResolutionResult.Success.class::isInstance).isEmpty()
                            && input.recognition().filter(r -> r.scope().established()).isEmpty()) {
                        unavailable(observed, AnalysisStage.LEXICAL, BlockingReason.MISSING_EVIDENCE,
                                "lexical", "Accepted lexical population unavailable");
                        unavailable(observed, AnalysisStage.STRUCTURAL, BlockingReason.MISSING_EVIDENCE,
                                "structural", "Accepted structural population unavailable");
                    }
                    if (input.recognition().isEmpty()) unavailable(observed, AnalysisStage.COMPLETENESS,
                            BlockingReason.MISSING_EVIDENCE, "recognition", "Recognition result unavailable");
                    if (input.semantic().isEmpty()) unavailable(observed, AnalysisStage.STATIC_SEMANTIC,
                            BlockingReason.MISSING_EVIDENCE, "semantic", "Static semantic evidence unavailable");
                    if (input.dependency().isEmpty() && input.semantic().isEmpty()) unavailable(observed,
                            AnalysisStage.DEPENDENCY, BlockingReason.MISSING_EVIDENCE, "dependency",
                            "Dependency evidence unavailable");
                }
            } catch (LimitReached limit) {
                exhausted = limit.limit;
                exhaustive = false;
            } catch (IdentityConflict conflict) {
                identityConflict = true;
                exhaustive = false;
            }
            var retained = findings.values().stream().map(Finding::freeze).toList();
            String rationale = exhausted != null ? "Review aggregation limit exhausted: " + exhausted.name()
                    : identityConflict ? "Review identity collision; retained evidence is incomplete"
                    : exhaustive ? "Original supplied review populations reconciled"
                    : "Available evidence aggregated; coherent exhaustive population not established";
            return new ReviewReport(observed, input.assessment().map(UpstreamCoverage::from),
                    identityConflict ? EvaluationExecutionStatus.FAILED : exhausted == null
                            ? EvaluationExecutionStatus.COMPLETE : EvaluationExecutionStatus.INCOMPLETE,
                    exhaustive, List.copyOf(anchors.values()), retained,
                    new ProcessingAccounting(visited, 0, work, Optional.ofNullable(exhausted)), rationale);
        }

        private void assessment(CompletenessAssessment assessment) {
            var snapshot = actual(assessment.identity(), Optional.of(assessment.profile()),
                    Optional.of(assessment.scope()), "assessment");
            assessmentDiagnostics = diagnostics(snapshot, assessment.upstreamDiagnostics());
            // The immutable Task 7 result has already checked outcome uniqueness,
            // category counts and scope. Preserve each observation, not just totals.
            for (var outcome : assessment.outcomes()) {
                visit();
                var anchor = construct(snapshot, outcome.id(), Optional.of(outcome), "assessment");
                assessmentOutcomes.put(outcome.id(), anchor);
                if (outcome instanceof ObligationOutcome.EvidenceGap) exhaustive = false;
            }
            for (var id : assessment.inventory().obligations()) {
                visit();
                if (!assessmentOutcomes.containsKey(id)) {
                    exhaustive = false;
                    assessmentOutcomes.put(id, construct(snapshot, id, Optional.empty(), "assessment"));
                }
            }
            for (var proof : assessment.inventory().exhaustiveCategories()) {
                visit();
                visitMany(proof.evidence().diagnostics().size());
                String key = scoped(snapshot, ReviewKeys.key("population", proof.kind().contractId()));
                retain(key, new EvidenceAnchor.Stage(ReviewKeys.evidence(key), snapshot,
                        new EvidenceAnchor.StageObservation.Population(proof)), null);
                proofs.add(proof.kind());
            }
            for (var kind : CoverageObligationKind.values()) {
                if (!proofs.contains(kind)) unavailable(snapshot, AnalysisStage.COMPLETENESS,
                        BlockingReason.MISSING_EVIDENCE, "population." + kind.contractId(),
                        "No exhaustive category evidence: " + kind.contractId());
            }
            if (assessment.executionStatus() != AssessmentExecutionStatus.COMPLETE) {
                unavailable(snapshot, AnalysisStage.COMPLETENESS,
                        assessment.executionStatus() == AssessmentExecutionStatus.FAILED
                                ? BlockingReason.FAILED_STAGE : BlockingReason.INCOMPLETE_STAGE,
                        "assessment-status", assessment.executionRationale());
            }
            if (!assessment.scope().established() || assessment.coverageStatus() == LanguageCoverageStatus.UNDETERMINED) {
                unavailable(snapshot, AnalysisStage.COMPLETENESS, BlockingReason.MISSING_EVIDENCE,
                        "coverage-population", "Coverage population is not established");
            }
        }

        private void recognition(RecognitionResult recognition) {
            var snapshot = actual(recognition.identity(), Optional.of(recognition.profile()),
                    Optional.of(recognition.scope()), "recognition");
            var recognitionDiagnostics = diagnostics(snapshot, recognition.upstreamDiagnostics());
            reconcileDiagnostics(snapshot, recognitionDiagnostics, "recognition");
            // Recognition sorts by source coordinates except possible tied
            // supplied coordinates. Canonicalize a bounded batch before admission.
            var ordered = orderedOutcomes(snapshot, recognition.outcomes());
            var seen = new HashSet<CoverageObligationId>();
            for (var outcome : ordered) {
                seen.add(outcome.id());
                var anchor = construct(snapshot, outcome.id(), Optional.of(outcome), "recognition");
                var prior = assessmentOutcomes.get(outcome.id());
                if (input.assessment().isPresent() && (prior == null || !prior.snapshot().equals(snapshot)
                        || !prior.outcome().equals(anchor.outcome()))) {
                    exhaustive = false;
                    String key = scoped(snapshot, ReviewKeys.key("reconciliation", ReviewKeys.obligation(outcome.id())));
                    addFinding(key, CONTRADICTORY_EVIDENCE, anchor.id());
                    if (prior != null) addFinding(key, CONTRADICTORY_EVIDENCE, prior.id());
                }
                if (outcome instanceof ObligationOutcome.EvidenceGap) exhaustive = false;
            }
            if (input.assessment().isPresent() && recognition.completed()) {
                for (var prior : assessmentOutcomes.values()) {
                    charge(1);
                    if (prior.snapshot().equals(snapshot) && !seen.contains(prior.obligation())
                            && !assessorOwned(prior.obligation())) {
                        exhaustive = false;
                        addFinding(scoped(snapshot, ReviewKeys.key("recognition-missing",
                                ReviewKeys.obligation(prior.obligation()))), MISSING_EVIDENCE, prior.id());
                    }
                }
            }
            if (!recognition.completed()) {
                unavailable(snapshot, AnalysisStage.COMPLETENESS,
                        recognition.status() == RecognitionStatus.MISSING_EVIDENCE
                                ? BlockingReason.MISSING_EVIDENCE : BlockingReason.INCOMPLETE_STAGE,
                        "recognition-status", recognition.rationale());
            }
        }

        private static boolean assessorOwned(CoverageObligationId id) {
            return id.kind() == CoverageObligationKind.PREREQUISITE_EVIDENCE
                    && id.location() instanceof CoverageLocation.PrerequisiteLocation p
                    && p.sourcePath().isEmpty() && switch (p.stage()) {
                case SOURCE_IDENTITY -> id.role().equals("source-identity");
                case LEXICAL -> id.role().equals("lexical-evidence");
                case STRUCTURAL -> id.role().equals("structural-evidence");
                case DEPENDENCY -> id.role().equals("dependency-population");
                case STATIC_SEMANTIC -> id.role().equals("static-semantic-evidence");
                case COMPLETENESS -> id.role().equals("recognition-evidence") || id.role().equals("assessment-evidence");
            };
        }

        private List<ObligationOutcome> orderedOutcomes(EvidenceSnapshot snapshot, List<ObligationOutcome> outcomes) {
            batch(outcomes.size());
            var order = ReviewReport.evidenceOrder(observed);
            record Entry(ObligationOutcome outcome, EvidenceAnchor.Construct anchor) {}
            return outcomes.stream().map(o -> {
                chargeText(o.id().role());
                o.id().location().sourcePath().ifPresent(p -> chargeText(p.value()));
                var key = scoped(snapshot, ReviewKeys.obligation(o.id()));
                return new Entry(o, new EvidenceAnchor.Construct(ReviewKeys.evidence(key), snapshot,
                        o.id(), Optional.empty()));
            }).sorted(Comparator.comparing(Entry::anchor, order)).map(Entry::outcome).toList();
        }

        private void dependency(IncludeResolutionResult result) {
            Optional<CoverageScope> scope;
            if (result instanceof IncludeResolutionResult.Success success) {
                scope = Optional.of(scope(success.source()));
            } else {
                charge(result.diagnostics().size() + (long) result.manifest().files().size());
                var missing = result.diagnostics().stream().filter(IncludeDiagnostic.class::isInstance)
                        .map(IncludeDiagnostic.class::cast).flatMap(d -> d.missingTarget().stream()).distinct().toList();
                scope = Optional.of(new CoverageScope(result.manifest(), List.of(), Optional.empty(), missing));
            }
            var snapshot = actual(result.identity(), Optional.empty(), scope, "dependency");
            if (result instanceof IncludeResolutionResult.Failure) {
                unavailable(snapshot, AnalysisStage.DEPENDENCY, BlockingReason.FAILED_STAGE,
                        "dependency-status", "Dependency result failed");
            }
            diagnostics(snapshot, result.diagnostics());
            // Dependency diagnostics are a stage subset of semantic diagnostics,
            // so do not compare the dependency list to the entire assessment.
            if (result instanceof IncludeResolutionResult.Failure && input.assessment().isPresent()
                    && snapshot.equals(observed) && input.assessment().orElseThrow().scope().established()) {
                contradiction(snapshot, AnalysisStage.DEPENDENCY, "dependency-conflict",
                        "Accepted dependency population conflicts with supplied dependency failure");
            }
        }

        private void semantic(SemanticAnalysisResult result) {
            var snapshot = actual(result.identity(), Optional.empty(), Optional.of(scope(result.source())), "semantic");
            if (result instanceof SemanticAnalysisResult.Failure) {
                unavailable(snapshot, AnalysisStage.STATIC_SEMANTIC, BlockingReason.FAILED_STAGE,
                        "semantic-status", "Semantic result failed");
            }
            var supplied = diagnostics(snapshot, result.diagnostics());
            reconcileDiagnostics(snapshot, supplied, "semantic");
            if (result instanceof SemanticAnalysisResult.Failure && input.assessment().isPresent()
                    && snapshot.equals(observed) && input.assessment().orElseThrow().executionStatus() == AssessmentExecutionStatus.COMPLETE) {
                contradiction(snapshot, AnalysisStage.STATIC_SEMANTIC, "semantic-conflict",
                        "Completed assessment conflicts with supplied semantic failure");
            }
        }

        private void reconcileDiagnostics(EvidenceSnapshot snapshot, Set<SourceDiagnostic> supplied, String producer) {
            if (input.assessment().isEmpty() || !snapshot.equals(observed)) return;
            charge(assessmentDiagnostics.size() + (long) supplied.size());
            if (!assessmentDiagnostics.equals(supplied)) contradiction(snapshot, AnalysisStage.COMPLETENESS,
                    producer + "-diagnostics", "Producer diagnostic populations disagree with the assessment");
        }

        private CoverageScope scope(ResolvedSource source) {
            charge(source.manifest().files().size() + (long) source.documents().size());
            return CoverageScope.fromResolved(source);
        }

        private EvidenceSnapshot actual(ImportIdentity identity, Optional<CoverageProfileIdentity> profile,
                                        Optional<CoverageScope> scope, String producer) {
            // A raw producer has no coverage profile/digest claim. Compare
            // only the fields it actually supplies; never certify a digest.
            var fields = EnumSet.of(EvidenceAnchor.IdentityField.SOURCE, EvidenceAnchor.IdentityField.IMPORTER);
            if (profile.isPresent()) fields.add(EvidenceAnchor.IdentityField.COVERAGE_PROFILE);
            if (scope.isPresent()) fields.add(EvidenceAnchor.IdentityField.EVIDENCE_SCOPE);
            charge(scope.map(s -> (long) s.manifest().files().size()).orElse(0L));
            if (observed.source().equals(Optional.of(identity.source()))
                    && observed.importer().equals(Optional.of(identity.tool()))
                    && (profile.isEmpty() || observed.profile().equals(profile))
                    && (scope.isEmpty() || observed.scope().equals(scope))) return observed;
            var snapshot = new EvidenceSnapshot(Optional.of(identity.source()), Optional.of(identity.tool()),
                    profile, scope, Optional.empty());
            compare(new EligibilityContext(observed, snapshot), producer, fields);
            return snapshot;
        }

        private void compare(EligibilityContext context, String producer, Set<EvidenceAnchor.IdentityField> fields) {
            for (var field : fields) {
                visit();
                String key = scoped(context.observed(), ReviewKeys.key("identity", producer, field.name()));
                var anchor = new EvidenceAnchor.Identity(ReviewKeys.evidence(key), context, field);
                ReviewFindingKind kind = null;
                if (!anchor.fieldMatches()) {
                    exhaustive = false;
                    kind = hasField(context.expected(), field) && hasField(context.observed(), field)
                            ? IDENTITY_MISMATCH : MISSING_EVIDENCE;
                }
                retain(key, anchor, kind);
            }
        }

        private static boolean hasField(EvidenceSnapshot snapshot, EvidenceAnchor.IdentityField field) {
            return switch (field) {
                case SOURCE -> snapshot.source().isPresent();
                case IMPORTER -> snapshot.importer().isPresent();
                case COVERAGE_PROFILE -> snapshot.profile().isPresent();
                case EVIDENCE_SCOPE -> snapshot.scope().isPresent();
                case EVIDENCE_DIGEST -> snapshot.evidenceDigest().isPresent();
            };
        }

        private EvidenceAnchor.Construct construct(EvidenceSnapshot snapshot, CoverageObligationId id,
                                                  Optional<ObligationOutcome> outcome, String producer) {
            chargeText(id.role());
            id.location().sourcePath().ifPresent(p -> chargeText(p.value()));
            var key = scoped(snapshot, ReviewKeys.obligation(id));
            outcome.ifPresent(o -> {
                visitMany(o.evidence().size());
                for (var ev : o.evidence()) visitMany(ev.diagnostics().size());
            });
            var anchor = new EvidenceAnchor.Construct(ReviewKeys.evidence(key), snapshot, id, outcome);
            var previous = anchors.get(anchor.id());
            if (previous != null && !previous.equals(anchor)) {
                if (!(previous instanceof EvidenceAnchor.Construct prior)
                        || !scoped(prior.snapshot(), ReviewKeys.obligation(prior.obligation())).equals(key)) {
                    throw new IdentityConflict();
                }
                anchor = new EvidenceAnchor.Construct(ReviewKeys.evidence(ReviewKeys.key(key, producer)),
                        snapshot, id, outcome);
            }
            retain(key, anchor, kind(id, outcome));
            // Link independent integrity findings to the original coverage
            // evidence that explicitly retained the diagnostic. Never infer
            // a relationship by overlapping source locations alone.
            for (var value : outcome.stream().toList()) {
                for (var ev : value.evidence()) {
                    for (var diagnostic : ev.diagnostics()) {
                        if (diagnostic instanceof SemanticDiagnostic semantic && integrity(semantic) != null) {
                            String diagnosticKey = scoped(snapshot, ReviewKeys.diagnostic(diagnostic));
                            var finding = findings.get(ReviewKeys.finding(diagnosticKey, integrity(semantic)));
                            if (finding != null) addFinding(diagnosticKey, integrity(semantic), anchor.id());
                        }
                    }
                }
            }
            return anchor;
        }

        private static ReviewFindingKind kind(CoverageObligationId id, Optional<ObligationOutcome> outcome) {
            if (outcome.isEmpty() || outcome.orElseThrow() instanceof ObligationOutcome.EvidenceGap) {
                return id.kind() == CoverageObligationKind.PREREQUISITE_EVIDENCE
                        ? UPSTREAM_PREREQUISITE : MISSING_EVIDENCE;
            }
            var classified = (ObligationOutcome.Classified) outcome.orElseThrow();
            return switch (classified.disposition()) {
                case OUT_OF_SCOPE, SUPPRESSED -> JUSTIFIED_EXCLUSION;
                case UNCLASSIFIED -> UNCLASSIFIED_CONSTRUCT;
                case SUPPORTED -> computed(classified) ? COMPUTED_EXPRESSION : null;
                case RECOGNIZED_UNSUPPORTED -> {
                    if (id.kind() == CoverageObligationKind.READER_CONSTRUCT
                            && (id.role().equals("reader-evaluation") || classified.evidence().stream().anyMatch(
                            e -> e.context().equals(DeclarationContext.READER_EVALUATION.name())))) yield READER_EVALUATION;
                    if (computed(classified)) yield COMPUTED_EXPRESSION;
                    // No Task 7 macro/conditional role exists. Unknown forms
                    // must remain unclassified, never classified by spelling.
                    yield UNSUPPORTED_CAPABILITY;
                }
            };
        }

        private static boolean computed(ObligationOutcome.Classified classified) {
            return classified.evidence().stream().flatMap(e -> e.semanticEvidence().stream())
                    .anyMatch(e -> e instanceof SemanticEvidence.Expression expression
                            && expression.value().kind() == ExpressionKind.COMPUTED);
        }

        private Set<SourceDiagnostic> diagnostics(EvidenceSnapshot snapshot, List<SourceDiagnostic> diagnostics) {
            batch(diagnostics.size());
            // Stable source order and typed coordinate keys; prose is only a
            // deterministic tie-breaker for otherwise indistinguishable payloads,
            // not a classification or contractual identity.
            record Entry(String key, SourceDiagnostic diagnostic, EvidenceAnchor anchor) {}
            var values = new ArrayList<Entry>(diagnostics.size());
            for (var diagnostic : diagnostics) {
                chargeText(diagnostic.message());
                chargeText(diagnostic.span().sourcePath().value());
                if (diagnostic instanceof IncludeDiagnostic include) {
                    charge(include.cycle().map(c -> (long) c.occurrences().size()).orElse(0L));
                }
                var key = scoped(snapshot, ReviewKeys.diagnostic(diagnostic));
                values.add(new Entry(key, diagnostic, diagnosticAnchor(ReviewKeys.evidence(key), snapshot, diagnostic)));
            }
            values.sort(Comparator.comparing(Entry::anchor, ReviewReport.evidenceOrder(observed))
                    .thenComparing(e -> e.diagnostic().message()));
            var supplied = new HashSet<SourceDiagnostic>();
            for (var value : values) {
                supplied.add(value.diagnostic());
                var variants = diagnosticVariants.computeIfAbsent(value.key(), ignored -> new ArrayList<>());
                charge(variants.size());
                if (variants.contains(value.diagnostic())) continue;
                if (variants.isEmpty()) {
                    retain(value.key(), value.anchor(), diagnosticKind(value.diagnostic()));
                } else {
                    // One stable coordinate-level alternative-group identity
                    // irrespective of how many messages or their spelling.
                    int nextSize = variants.size() + 1;
                    charge(nextSize * finalizationAllowance(nextSize));
                    var payloads = new ArrayList<>(variants);
                    payloads.add(value.diagnostic());
                    var group = new EvidenceAnchor.Stage(
                            ReviewKeys.evidence(ReviewKeys.key(value.key(), "diagnostic-alternatives")), snapshot,
                            new EvidenceAnchor.StageObservation.DiagnosticAlternatives(payloads));
                    var previous = anchors.get(group.id());
                    if (previous == null) {
                        retain(value.key(), group, diagnosticKind(value.diagnostic()));
                    } else {
                        // Explicit monotone union; never silently select one
                        // of the competing original representations.
                        if (!(previous instanceof EvidenceAnchor.Stage stage
                                && stage.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticAlternatives old
                                && previous.snapshot().equals(group.snapshot()))) throw new IdentityConflict();
                        charge(old.diagnostics().size() * (long) payloads.size());
                        if (!payloads.containsAll(old.diagnostics())) throw new IdentityConflict();
                        anchors.put(group.id(), group);
                    }
                }
                variants.add(value.diagnostic());
            }
            return supplied;
        }

        private static EvidenceAnchor diagnosticAnchor(EvidenceId id, EvidenceSnapshot snapshot,
                                                       SourceDiagnostic diagnostic) {
            if (diagnostic instanceof SemanticDiagnostic semantic && integrity(semantic) != null) {
                return new EvidenceAnchor.Integrity(id, snapshot, semantic, Optional.empty());
            }
            return new EvidenceAnchor.Stage(id, snapshot, new EvidenceAnchor.StageObservation.DiagnosticFinding(diagnostic));
        }

        private static ReviewFindingKind integrity(SemanticDiagnostic diagnostic) {
            return switch (diagnostic.code()) {
                case DUPLICATE_DECLARATION -> DUPLICATE_DECLARATION;
                case UNRESOLVED_REFERENCE -> UNRESOLVED_REFERENCE;
                case AMBIGUOUS_REFERENCE -> AMBIGUOUS_REFERENCE;
                default -> null;
            };
        }

        private static ReviewFindingKind diagnosticKind(SourceDiagnostic diagnostic) {
            if (diagnostic instanceof SemanticDiagnostic semantic && integrity(semantic) != null) return integrity(semantic);
            return diagnostic.severity() == DiagnosticSeverity.ERROR ? UPSTREAM_PREREQUISITE : null;
        }

        private void contradiction(EvidenceSnapshot snapshot, AnalysisStage stage, String slot, String rationale) {
            visit();
            exhaustive = false;
            String key = scoped(snapshot, ReviewKeys.key("contradiction", stage.name(), slot));
            retain(key, new EvidenceAnchor.Stage(ReviewKeys.evidence(key), snapshot,
                    new EvidenceAnchor.StageObservation.Unavailable(stage, Optional.empty(),
                            BlockingReason.CONTRADICTORY_EVIDENCE, rationale)), CONTRADICTORY_EVIDENCE);
        }

        private void unavailable(EvidenceSnapshot snapshot, AnalysisStage stage, BlockingReason reason,
                                 String slot, String rationale) {
            visit();
            exhaustive = false;
            String key = scoped(snapshot, ReviewKeys.key("unavailable", stage.name(), slot));
            retain(key, new EvidenceAnchor.Stage(ReviewKeys.evidence(key), snapshot,
                    new EvidenceAnchor.StageObservation.Unavailable(stage, Optional.empty(), reason, rationale)),
                    reason == BlockingReason.MISSING_EVIDENCE ? MISSING_EVIDENCE : UPSTREAM_PREREQUISITE);
        }

        private String scoped(EvidenceSnapshot snapshot, String key) {
            return ReviewKeys.key(origins.computeIfAbsent(snapshot, value -> {
                charge(value.scope().map(s -> s.manifest().files().size() + (long) s.reachableDocuments().size()
                        + s.unavailableRequiredDocuments().size()
                        + s.unreferencedDocuments().map(List::size).orElse(0)).orElse(0L));
                value.source().ifPresent(this::chargeSource);
                value.scope().ifPresent(scope -> {
                    chargeSource(scope.manifest().source());
                    scope.manifest().files().forEach(f -> chargeText(f.path().value()));
                    scope.reachableDocuments().forEach(p -> chargeText(p.value()));
                    scope.unavailableRequiredDocuments().forEach(p -> chargeText(p.value()));
                    scope.unreferencedDocuments().ifPresent(paths -> paths.forEach(p -> chargeText(p.value())));
                });
                return ReviewKeys.origin(value);
            }), key);
        }

        private void chargeSource(com.acf.zork.parser.source.zil.ZilParseRequest source) {
            chargeText(source.sourceRevision().repository());
            chargeText(source.entryPath().value());
            source.buildOptions().definitions().forEach((k, v) -> {
                chargeText(k);
                chargeText(v);
            });
        }

        private void chargeText(String text) {
            charge(1L + text.length() / 64);
        }

        private void retain(String key, EvidenceAnchor anchor, ReviewFindingKind kind) {
            charge(1);
            var previous = anchors.get(anchor.id());
            if (previous != null && !previous.equals(anchor)) throw new IdentityConflict();
            if (previous == null && anchors.size() == limits.maxEvidenceAnchors()) throw new LimitReached(EVIDENCE_COUNT);
            if (kind != null) {
                var id = ReviewKeys.finding(key, kind);
                if (!findings.containsKey(id) && findings.size() == limits.maxFindings()) throw new LimitReached(FINDING_COUNT);
            }
            if (previous == null) charge(finalizationAllowance(anchors.size() + 1));
            if (kind != null) reserveFinding(key, kind);
            anchors.putIfAbsent(anchor.id(), anchor);
            if (kind != null) linkFinding(key, kind, anchor.id());
        }

        private static long finalizationAllowance(int max) {
            return max <= 1 ? 1 : 1L + 32 - Integer.numberOfLeadingZeros(max - 1);
        }

        private void reserveFinding(String key, ReviewFindingKind kind) {
            if (!findings.containsKey(ReviewKeys.finding(key, kind))) {
                if (findings.size() == limits.maxFindings()) throw new LimitReached(FINDING_COUNT);
                charge(finalizationAllowance(findings.size() + 1));
            }
            charge(finalizationAllowance(anchors.size() + 1));
        }

        private void addFinding(String key, ReviewFindingKind kind, EvidenceId evidence) {
            reserveFinding(key, kind);
            linkFinding(key, kind, evidence);
        }

        private void linkFinding(String key, ReviewFindingKind kind, EvidenceId evidence) {
            var id = ReviewKeys.finding(key, kind);
            var finding = findings.get(id);
            if (finding == null) {
                if (findings.size() == limits.maxFindings()) throw new LimitReached(FINDING_COUNT);
                finding = new Finding(id, key, kind, evidence);
                findings.put(id, finding);
            }
            if (!finding.key.equals(key) || finding.kind != kind) throw new IdentityConflict();
            finding.evidence.add(evidence);
        }

        private void visit() { visitMany(1); }

        private void visitMany(long count) {
            if (count > limits.maxEvidenceVisited() - visited) throw new LimitReached(EVIDENCE_TRAVERSAL);
            charge(count);
            visited += count;
        }

        private void batch(int size) {
            if (size > limits.maxEvidenceVisited() - visited) throw new LimitReached(EVIDENCE_TRAVERSAL);
            // Charge a deterministic upper-bound allowance for sorting rather
            // than data/order-dependent comparator invocation counts.
            long levels = size <= 1 ? 1 : 1L + (32 - Integer.numberOfLeadingZeros(size - 1));
            charge(size * levels);
            visited += size;
        }

        private void charge(long units) {
            if (units > limits.maxWorkUnits() - work) throw new LimitReached(EVALUATION_WORK);
            work += units;
        }
    }

    private static final class Finding {
        final FindingId id;
        final String key;
        final ReviewFindingKind kind;
        final EvidenceId primary;
        final Set<EvidenceId> evidence = new TreeSet<>();
        Finding(FindingId id, String key, ReviewFindingKind kind, EvidenceId primary) {
            this.id = id;
            this.key = key;
            this.kind = kind;
            this.primary = primary;
        }
        ReviewFinding freeze() {
            return new ReviewFinding(id, kind, primary, List.copyOf(evidence),
                    "Original typed review observation: " + kind.name());
        }
    }

    private static final class IdentityConflict extends RuntimeException {}

    private static final class LimitReached extends RuntimeException {
        final ProcessingAccounting.Limit limit;
        LimitReached(ProcessingAccounting.Limit limit) { this.limit = limit; }
    }
}
