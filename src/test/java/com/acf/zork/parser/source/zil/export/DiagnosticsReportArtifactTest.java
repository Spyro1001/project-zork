package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.zil.completeness.AnalysisStage;
import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.export.ArtifactFixtures.*;

class DiagnosticsReportArtifactTest {
    private static final ArtifactOriginId ORIGIN = origin().id();
    private static final ArtifactLocation.SpanLocation SITE = at(ROOT,0,1,4);
    private static ArtifactDiagnostic lexical(int ordinal) {
        return ArtifactDiagnostic.of(ORIGIN,SITE,new ArtifactDiagnostic.Lexical(DiagnosticCode.UNKNOWN_CHARACTER),ordinal);
    }
    private static ArtifactEvidence.Anchor anchor(String id,ArtifactLocation location) {
        return new ArtifactEvidence.Anchor(new EvidenceId(id),ORIGIN,location);
    }
    private static ArtifactEvidence stage(ArtifactDiagnostic d) {
        return new ArtifactEvidence.Stage(anchor("e-1",SITE),AnalysisStage.LEXICAL,
                new ArtifactEvidence.DiagnosticObservation(List.of(d.id()),false));
    }
    private static DiagnosticsReportArtifact report(List<ArtifactDiagnostic> ds,List<ArtifactEvidence> es,List<ArtifactFinding> fs,List<ArtifactDecision> decisions) {
        return DiagnosticsReportArtifact.of(header(ArtifactKind.DIAGNOSTICS_REPORT),ds,es,fs,decisions);
    }
    @Test void multiplicityAndPermutationPreserved() {
        var a = lexical(0); var b=lexical(1);
        assertNotEquals(a.id(),b.id());
        var r = report(List.of(b,a),List.of(),List.of(),List.of());
        assertEquals(List.of(a,b),r.diagnostics());
        assertEquals(r,report(List.of(a,b),List.of(),List.of(),List.of()));
        assertEquals(r.hashCode(),report(List.of(a,b),List.of(),List.of(),List.of()).hashCode());
    }
    @Test void equalDiagnosticsCannotBeSilentlyDeduplicated() {
        assertThrows(IllegalArgumentException.class, () -> report(List.of(lexical(0),lexical(0)),List.of(),List.of(),List.of()));
    }
    @Test void ordinalGapRejected() {
        assertThrows(IllegalArgumentException.class, () -> report(List.of(lexical(0),lexical(2)),List.of(),List.of(),List.of()));
    }
    @Test void ordinalCannotBeNegative() {
        assertThrows(IllegalArgumentException.class, () -> lexical(-1));
    }
    @Test void codeAndLocationAffectIdentity() {
        assertNotEquals(lexical(0).id(),ArtifactDiagnostic.of(ORIGIN,SITE,new ArtifactDiagnostic.Lexical(DiagnosticCode.DANGLING_ESCAPE),0).id());
        assertNotEquals(lexical(0).id(),ArtifactDiagnostic.of(ORIGIN,at(ROOT,0,2,4),lexical(0).detail(),0).id());
    }
    @Test void inconsistentDiagnosticIdRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ArtifactDiagnostic(lexical(1).id(),ORIGIN,SITE,lexical(0).detail(),0));
    }
    @Test void diagnosticRequiresOriginalSpan() {
        assertThrows(IllegalArgumentException.class, () -> ArtifactDiagnostic.of(ORIGIN,new ArtifactLocation.DocumentLocation(ROOT),lexical(0).detail(),0));
    }
    @Test void evidenceAndFindingsLinkOriginalOccurrences() {
        var d = lexical(0); var e=stage(d);
        var f=new ArtifactFinding(new FindingId("f-1"),ReviewFindingKind.UPSTREAM_PREREQUISITE,e.id(),List.of(e.id()));
        var r=report(List.of(d),List.of(e),List.of(f),List.of());
        assertEquals(List.of(f),r.findings()); assertEquals(List.of(e),r.evidence());
        assertThrows(UnsupportedOperationException.class, () -> r.evidence().clear());
    }
    @Test void danglingDiagnosticEvidenceRejected() {
        assertThrows(IllegalArgumentException.class, () -> report(List.of(),List.of(stage(lexical(0))),List.of(),List.of()));
    }
    @Test void wrongStageEvidenceRejected() {
        var d=lexical(0);
        var e = new ArtifactEvidence.Stage(anchor("e-1",SITE),AnalysisStage.STRUCTURAL,new ArtifactEvidence.DiagnosticObservation(List.of(d.id()),false));
        assertThrows(IllegalArgumentException.class, () -> report(List.of(d),List.of(e),List.of(),List.of()));
    }
    @Test void typedAlternativesPreserveMultiplicity() {
        var a=lexical(0); var b=lexical(1);
        var e = new ArtifactEvidence.Stage(anchor("e-1",SITE),AnalysisStage.LEXICAL,new ArtifactEvidence.DiagnosticObservation(List.of(b.id(),a.id()),true));
        assertEquals(2,report(List.of(b,a),List.of(e),List.of(),List.of()).diagnostics().size());
        assertThrows(IllegalArgumentException.class, () -> new ArtifactEvidence.DiagnosticObservation(List.of(a.id()),true));
    }
    @Test void findingsNeedPrimaryEvidence() {
        assertThrows(IllegalArgumentException.class, () -> new ArtifactFinding(new FindingId("f-1"),ReviewFindingKind.UPSTREAM_PREREQUISITE,new EvidenceId("e-1"),List.of(new EvidenceId("e-2"))));
    }
    @Test void integrityMustReferToSemanticDiagnostic() {
        var d=lexical(0); var e = new ArtifactEvidence.Integrity(anchor("e-1",SITE),d.id(),Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> report(List.of(d),List.of(e),List.of(),List.of()));
        var semantic=ArtifactDiagnostic.of(ORIGIN,SITE,new ArtifactDiagnostic.Semantic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE),0);
        var valid=new ArtifactEvidence.Integrity(anchor("e-1",SITE),semantic.id(),Optional.empty());
        assertEquals(List.of(valid),report(List.of(semantic),List.of(valid),List.of(),List.of()).evidence());
    }
    @Test void contradictoryOriginsAreRetainedAsObservations() {
        var e = new ArtifactEvidence.Identity(anchor("e-1",unavailable(ArtifactLocation.UnavailableReason.IDENTITY_COMPARISON)),unknown().id(),EvidenceAnchor.IdentityField.SOURCE);
        var h = new ArtifactHeader(ArtifactKind.DIAGNOSTICS_REPORT,1,List.of(unknown(),origin()));
        assertEquals(List.of(e),DiagnosticsReportArtifact.of(h,List.of(),List.of(e),List.of(),List.of()).evidence());
        assertThrows(IllegalArgumentException.class, () -> report(List.of(),List.of(e),List.of(),List.of()));
    }
    private static ArtifactDecision blocked(List<RequirementId> pending, List<ArtifactDecision.Outcome> outcomes, List<ArtifactDecision.Effect> effects,
                                           List<EvidenceId> evidence,List<FindingId> findings) {
        return new ArtifactDecision(Optional.of(StrictStaticReferencePolicy.ID),Optional.of(StrictStaticReferencePolicy.ID),ORIGIN,ORIGIN,
                Optional.empty(),EvaluationExecutionStatus.INCOMPLETE,false,ACCOUNTING,EvaluationExecutionStatus.INCOMPLETE,EligibilityStatus.BLOCKED,
                true,ACCOUNTING,evidence,findings,outcomes,pending,effects,List.of(BlockingReason.MISSING_EVIDENCE));
    }
    private static List<RequirementId> requirements() { return StrictStaticReferencePolicy.POLICY.requirements().stream().map(EligibilityRequirement::id).toList(); }
    @Test void pendingRequirementsConserveKnownContract() {
        var d = blocked(requirements(),List.of(),List.of(),List.of(),List.of());
        assertEquals(List.of(d),report(List.of(),List.of(),List.of(),List.of(d)).decisions());
        assertThrows(IllegalArgumentException.class, () -> blocked(requirements().subList(1,requirements().size()),List.of(),List.of(),List.of(),List.of()));
    }
    @Test void contradictoryPositiveStatusRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ArtifactDecision(Optional.of(StrictStaticReferencePolicy.ID),Optional.of(StrictStaticReferencePolicy.ID),
                ORIGIN,ORIGIN,Optional.of(COVERAGE),EvaluationExecutionStatus.COMPLETE,true,ACCOUNTING,EvaluationExecutionStatus.INCOMPLETE,
                EligibilityStatus.ELIGIBLE,true,ACCOUNTING,List.of(),List.of(),List.of(),requirements(),List.of(),List.of()));
    }
    private static ArtifactDecision positive(List<EvidenceId> evidence, List<FindingId> findings) {
        var outcomes = requirements().stream().map(r -> new ArtifactDecision.Outcome(r,RequirementDisposition.SATISFIED,List.of(evidence.getFirst()),
                Optional.empty(),Optional.empty())).toList();
        return new ArtifactDecision(Optional.of(StrictStaticReferencePolicy.ID),Optional.of(StrictStaticReferencePolicy.ID),ORIGIN,ORIGIN,
                Optional.of(COVERAGE),EvaluationExecutionStatus.COMPLETE,true,ACCOUNTING,EvaluationExecutionStatus.COMPLETE,
                EligibilityStatus.ELIGIBLE,true,ACCOUNTING,evidence,findings,outcomes,List.of(),List.of(),List.of());
    }
    private static ArtifactEvidence stageProof() {
        var loc = unavailable(ArtifactLocation.UnavailableReason.STAGE_PREREQUISITE);
        var proof = new ArtifactEvidence.Proof(AnalysisStage.LEXICAL,loc,"fixture.accepted","FIXTURE",Optional.empty(),Optional.empty(),List.of());
        return new ArtifactEvidence.Stage(anchor("e-positive",loc),AnalysisStage.LEXICAL,new ArtifactEvidence.StageProof(proof));
    }
    @Test void structurallyPositiveReportIsRepresentableNotAuthorization() {
        var e=stageProof(); var d=positive(List.of(e.id()),List.of());
        assertEquals(EligibilityStatus.ELIGIBLE,report(List.of(),List.of(e),List.of(),List.of(d)).decisions().getFirst().eligibility());
    }
    @Test void positiveReportCannotContainRetainedStageError() {
        var p=stageProof(); var d=lexical(0); var e=stage(d);
        var decision=positive(List.of(p.id(),e.id()),List.of());
        assertThrows(IllegalArgumentException.class, () -> report(List.of(d),List.of(p,e),List.of(),List.of(decision)));
    }
    @Test void positiveReportCannotContainRetainedIntegrityFinding() {
        var p=stageProof();
        var d=ArtifactDiagnostic.of(ORIGIN,SITE,new ArtifactDiagnostic.Semantic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE),0);
        var e=new ArtifactEvidence.Integrity(anchor("e-1",SITE),d.id(),Optional.empty());
        var f=new ArtifactFinding(new FindingId("finding-1"),ReviewFindingKind.UNRESOLVED_REFERENCE,e.id(),List.of(e.id()));
        var decision=positive(List.of(p.id(),e.id()),List.of(f.id()));
        assertThrows(IllegalArgumentException.class, () -> report(List.of(d),List.of(p,e),List.of(f),List.of(decision)));
    }
    @Test void outcomesAndEffectsReferOnlyWithinOriginalReview() {
        var d=lexical(0); var e=stage(d); var f=new ArtifactFinding(new FindingId("f-1"),ReviewFindingKind.UPSTREAM_PREREQUISITE,e.id(),List.of(e.id()));
        var req=requirements().getFirst(); var outcome=new ArtifactDecision.Outcome(req,RequirementDisposition.UNDETERMINED,List.of(e.id()),Optional.empty(),Optional.of(BlockingReason.MISSING_EVIDENCE));
        var effect=new ArtifactDecision.Effect(req,f.id(),List.of(e.id()));
        var decision=blocked(requirements().subList(1,requirements().size()),List.of(outcome),List.of(effect),List.of(e.id()),List.of(f.id()));
        assertEquals(List.of(decision),report(List.of(d),List.of(e),List.of(f),List.of(decision)).decisions());
        assertThrows(IllegalArgumentException.class, () -> report(List.of(d),List.of(e),List.of(),List.of(decision)));
    }
}
