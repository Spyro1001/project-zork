package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.*;
import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static org.junit.jupiter.api.Assertions.*;

class CoverageDeterminismTest {
    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 17, 42, 119, -1, 1000, 9999})
    void permutationDoesNotChangeAssessment(int seed) {
        var ids = new ArrayList<>(List.of(FORM, PROPERTY, REF));
        var outcomes = new ArrayList<ObligationOutcome>(List.of(classified(FORM, SUPPORTED),
                classified(PROPERTY, RECOGNIZED_UNSUPPORTED), classified(REF, SUPPORTED)));
        var base = assessment(SCOPE, inventory(ids, true), outcomes, AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.PARTIAL);
        Collections.shuffle(ids, new Random(seed));
        Collections.shuffle(outcomes, new Random(seed + 7L));
        var proof = new ArrayList<>(inventory(ids, true).exhaustiveCategories());
        Collections.shuffle(proof, new Random(seed + 3L));
        var actual = assessment(SCOPE, new ObligationInventory(ids, proof), outcomes,
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.PARTIAL);
        assertEquals(base, actual);
        assertEquals(base.hashCode(), actual.hashCode());
        assertEquals(List.of(FORM, PROPERTY, REF), actual.inventory().obligations());
    }
    @Test void defensiveSnapshotsAndNestedCollectionsCannotBeMutated() {
        var reachable = new ArrayList<>(List.of(ROOT, DEP));
        var unreferenced = new ArrayList<>(List.of(OTHER));
        var unavailable = new ArrayList<com.acf.zork.parser.source.location.SourcePath>();
        var scope = new CoverageScope(MANIFEST, reachable, Optional.of(unreferenced), unavailable);
        var ids = new ArrayList<>(List.of(FORM));
        var proofs = new ArrayList<>(inventory(ids, true).exhaustiveCategories());
        var inventory = new ObligationInventory(ids, proofs);
        var diagnostics = new ArrayList<SourceDiagnostic>();
        var evidence = new CoverageEvidence(IDENTITY, MANIFEST, AnalysisStage.STATIC_SEMANTIC, FORM.location(),
                "rule", "context", "observation", Optional.empty(), Optional.empty(), diagnostics);
        var observations = new ArrayList<>(List.of(evidence));
        var classified = new ObligationOutcome.Classified(FORM, SUPPORTED, observations, "rationale", Optional.empty());
        var outcomes = new ArrayList<ObligationOutcome>(List.of(classified));
        var result = new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IDENTITY, scope, inventory, outcomes, diagnostics,
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE, "normal");
        var snapshotHash = result.hashCode();
        reachable.clear(); unreferenced.clear(); unavailable.add(MISSING);
        ids.clear(); proofs.clear(); observations.clear(); outcomes.clear();
        diagnostics.add(new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "late change", span(ROOT, 0, 2)));
        assertEquals(snapshotHash, result.hashCode());
        assertEquals(SCOPE, result.scope());
        assertEquals(List.of(FORM), result.inventory().obligations());
        assertEquals(9, result.inventory().exhaustiveCategories().size());
        assertEquals(List.of(classified), result.outcomes());
        assertEquals(List.of(evidence), classified.evidence());
        assertTrue(evidence.diagnostics().isEmpty());
        assertTrue(result.upstreamDiagnostics().isEmpty());
        for (var list : List.of(result.scope().reachableDocuments(), result.scope().unreferencedDocuments().orElseThrow(),
                result.scope().unavailableRequiredDocuments(), result.inventory().obligations(),
                result.inventory().exhaustiveCategories(), result.outcomes(), classified.evidence())) {
            assertThrows(UnsupportedOperationException.class, () -> list.add(null));
        }
    }
    @Test void upstreamDiagnosticStageOrderAndStableEmissionTies() {
        var span = span(ROOT, 0, 2);
        var first = new SemanticDiagnostic(SemanticDiagnosticCode.UNSUPPORTED_PROPERTY_FORM, "first", span);
        var second = new SemanticDiagnostic(SemanticDiagnosticCode.UNSUPPORTED_PROPERTY_FORM, "second", span);
        var lexical = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "lexical", span);
        var syntax = new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX, "syntax", span, Optional.empty());
        var include = new com.acf.zork.parser.source.zil.include.IncludeDiagnostic(
                com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.INVALID_INCLUDE_DIRECTIVE, "include", span);
        List<SourceDiagnostic> incoming = List.of(first, include, syntax, lexical, second);
        var result = new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IDENTITY, SCOPE, inventory(List.of(), false),
                List.of(), incoming, AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED, "upstream unavailable");
        assertEquals(List.of(lexical, syntax, include, first, second), result.upstreamDiagnostics());
        assertSame(first, result.upstreamDiagnostics().get(3));
        assertSame(second, result.upstreamDiagnostics().get(4));
        assertEquals(List.of(first, include, syntax, lexical, second), incoming);
    }
    @Test void sourcePathsAreRelativeAndIndependentOfCheckout() {
        var source = new com.acf.zork.parser.source.location.SourcePath("src/root.zil");
        var firstCheckout = java.nio.file.Path.of("/one/checkout").resolve(source.value());
        var secondCheckout = java.nio.file.Path.of("/other/checkout").resolve(source.value());
        assertNotEquals(firstCheckout, secondCheckout);
        var first = id(CoverageObligationKind.ACTIVE_TOP_LEVEL_FORM,
                new com.acf.zork.parser.source.location.SourcePath(java.nio.file.Path.of("/one/checkout").relativize(firstCheckout).toString().replace(java.io.File.separatorChar, '/')), 0, "form");
        var second = id(CoverageObligationKind.ACTIVE_TOP_LEVEL_FORM,
                new com.acf.zork.parser.source.location.SourcePath(java.nio.file.Path.of("/other/checkout").relativize(secondCheckout).toString().replace(java.io.File.separatorChar, '/')), 0, "form");
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
