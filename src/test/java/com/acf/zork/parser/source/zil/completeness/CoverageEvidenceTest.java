package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.syntax.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.List;
import java.util.Optional;
import static com.acf.zork.parser.source.zil.completeness.CoverageFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static org.junit.jupiter.api.Assertions.*;

class CoverageEvidenceTest {
    @ParameterizedTest @EnumSource(ConstructDisposition.class)
    void fiveDistinctClassifications(ConstructDisposition disposition) {
        var value = classified(FORM, disposition);
        assertEquals(disposition, value.disposition());
        assertEquals(List.of(evidence(FORM.location())), value.evidence());
        assertFalse(value.rationale().isBlank());
    }
    @ParameterizedTest @EnumSource(ConstructDisposition.class)
    void classificationRequiresAnchoredEvidence(ConstructDisposition disposition) {
        var outcome = classified(FORM, disposition);
        assertThrows(IllegalArgumentException.class, () -> new ObligationOutcome.Classified(FORM, disposition,
                List.of(), outcome.rationale(), outcome.exclusion()));
        assertThrows(IllegalArgumentException.class, () -> new ObligationOutcome.Classified(FORM, disposition,
                List.of(evidence(REF.location())), outcome.rationale(), outcome.exclusion()));
    }
    @ParameterizedTest @EnumSource(ConstructDisposition.class)
    void exclusionCannotBeImplicitOrInvented(ConstructDisposition disposition) {
        if (disposition == OUT_OF_SCOPE || disposition == SUPPRESSED) {
            assertThrows(IllegalArgumentException.class, () -> new ObligationOutcome.Classified(FORM, disposition,
                    List.of(evidence(FORM.location())), "rationale", Optional.empty()));
            var wrong = disposition == OUT_OF_SCOPE ? ExclusionRule.ESTABLISHED_READER_SUPPRESSION : ExclusionRule.BEHAVIORAL_EVALUATION;
            assertThrows(IllegalArgumentException.class, () -> new ObligationOutcome.Classified(FORM, disposition,
                    List.of(evidence(FORM.location())), "rationale", Optional.of(wrong)));
        } else {
            assertThrows(IllegalArgumentException.class, () -> new ObligationOutcome.Classified(FORM, disposition,
                    List.of(evidence(FORM.location())), "rationale", Optional.of(ExclusionRule.BEHAVIORAL_EVALUATION)));
        }
    }
    @ParameterizedTest @EnumSource(ConstructDisposition.class)
    void prerequisiteNonSupportIsEvidenceGap(ConstructDisposition disposition) {
        var id = new CoverageObligationId(CoverageObligationKind.PREREQUISITE_EVIDENCE,
                prerequisite(AnalysisStage.STATIC_SEMANTIC), "availability");
        if (disposition == SUPPORTED) assertEquals(SUPPORTED, classified(id, disposition).disposition());
        else assertThrows(IllegalArgumentException.class, () -> classified(id, disposition));
    }
    @Test void missingEvidenceIsNotUnclassified() {
        ObligationOutcome gap = new ObligationOutcome.EvidenceGap(FORM, List.of(), "Required evidence missing");
        assertInstanceOf(ObligationOutcome.EvidenceGap.class, gap);
        assertNotEquals(gap, classified(FORM, UNCLASSIFIED));
        assertEquals(List.of(), gap.evidence());
        assertThrows(IllegalArgumentException.class, () -> new ObligationOutcome.EvidenceGap(FORM, List.of(), " "));
    }
    @Test void evidenceRequiresContextObservationAndRule() {
        assertThrows(IllegalArgumentException.class, () -> new CoverageEvidence(IDENTITY, MANIFEST,
                AnalysisStage.STATIC_SEMANTIC, FORM.location(), "", "context", "observation",
                Optional.empty(), Optional.empty(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new CoverageEvidence(IDENTITY, MANIFEST,
                AnalysisStage.STATIC_SEMANTIC, FORM.location(), "rule", " ", "observation",
                Optional.empty(), Optional.empty(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new CoverageEvidence(IDENTITY, MANIFEST,
                AnalysisStage.STATIC_SEMANTIC, FORM.location(), "rule", "context", " ",
                Optional.empty(), Optional.empty(), List.of()));
    }
    @Test void declarationAnchorMustContainOccurrence() {
        var owner = new DeclarationId(new SourceProvenance(0, span(ROOT, 0, 10)));
        var ev = new CoverageEvidence(IDENTITY, MANIFEST, AnalysisStage.STATIC_SEMANTIC,
                FORM.location(), "rule", "context", "observation", Optional.of(owner), Optional.empty(), List.of());
        assertEquals(Optional.of(owner), ev.declaration());
        for (var wrong : List.of(new DeclarationId(new SourceProvenance(0, span(DEP, 0, 10))),
                new DeclarationId(new SourceProvenance(1, span(ROOT, 0, 10))),
                new DeclarationId(new SourceProvenance(0, span(ROOT, 1, 10))),
                new DeclarationId(new SourceProvenance(0, span(ROOT, 0, 1))))) {
            assertThrows(IllegalArgumentException.class, () -> new CoverageEvidence(IDENTITY, MANIFEST,
                    AnalysisStage.STATIC_SEMANTIC, FORM.location(), "rule", "context", "observation",
                    Optional.of(wrong), Optional.empty(), List.of()));
        }
    }
    @Test void stagePrerequisiteMustMatchEvidenceOrigin() {
        assertThrows(IllegalArgumentException.class, () -> new CoverageEvidence(IDENTITY, MANIFEST,
                AnalysisStage.STATIC_SEMANTIC, prerequisite(AnalysisStage.LEXICAL), "rule", "context",
                "observation", Optional.empty(), Optional.empty(), List.of()));
    }
    @Test void retainsTypedUpstreamSemanticObservationsWithoutReclassification() {
        var ast = new Parser().parse(new Lexer().lex(ROOT, "<OBJECT SENSOR (CALIBRATION)> SENSOR"))
                .document().orElseThrow();
        var form = (FormNode) ast.expressions().getFirst();
        var declaration = new DeclarationCandidate(DeclarationKind.OBJECT, DeclarationContext.ACTIVE_TOP_LEVEL,
                SourceProvenance.of(0, form), form);
        var propertyNode = (ListNode) form.children().get(2);
        var property = new PropertyOccurrence((AtomNode) propertyNode.children().getFirst(), List.of(),
                SourceProvenance.of(0, propertyNode), propertyNode,
                new PropertyClassification(PropertyRole.UNKNOWN, PropertyDisposition.REVIEW_REQUIRED));
        var symbol = ast.expressions().get(1);
        var expression = new SymbolicExpression(SourceProvenance.of(1, symbol), symbol);
        var reference = new SymbolReference(SymbolDomain.ENTITY, expression.exactName(), expression);
        var analysis = new ReferenceAnalysis(reference, new UnresolvedReference());
        for (var anchor : List.of(new SemanticEvidence.Declaration(declaration), new SemanticEvidence.Property(property),
                new SemanticEvidence.Expression(expression), new SemanticEvidence.ReferenceSite(reference),
                new SemanticEvidence.AnalyzedReference(analysis))) {
            var location = new CoverageLocation.SourceOccurrenceLocation(anchor.provenance());
            var evidence = new CoverageEvidence(IDENTITY, MANIFEST, AnalysisStage.STATIC_SEMANTIC, location,
                    "semantic.role", "synthetic context", "original observation", Optional.empty(), Optional.of(anchor), List.of());
            assertSame(anchor, evidence.semanticEvidence().orElseThrow());
            assertThrows(IllegalArgumentException.class, () -> new CoverageEvidence(IDENTITY, MANIFEST,
                    AnalysisStage.STATIC_SEMANTIC, REF.location(), "semantic.role", "context", "observation",
                    Optional.empty(), Optional.of(anchor), List.of()));
        }
        assertEquals(PropertyDisposition.REVIEW_REQUIRED, property.classification().disposition());
    }
}
