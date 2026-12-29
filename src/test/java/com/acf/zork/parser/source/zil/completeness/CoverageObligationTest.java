package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.semantic.SourceProvenance;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.completeness.CoverageFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static org.junit.jupiter.api.Assertions.*;

class CoverageObligationTest {
    @Test void independentlyAllocatedIdentityEqual() {
        var equivalent = id(ACTIVE_TOP_LEVEL_FORM, ROOT, 0, "form");
        assertEquals(FORM, equivalent);
        assertEquals(FORM.hashCode(), equivalent.hashCode());
        assertNotEquals(FORM, PROPERTY);
        assertNotEquals(FORM, id(ACTIVE_TOP_LEVEL_FORM, ROOT, 0, "another-role"));
        assertNotEquals(FORM, id(ACTIVE_TOP_LEVEL_FORM, DEP, 0, "form"));
        assertNotEquals(FORM, new CoverageObligationId(ACTIVE_TOP_LEVEL_FORM, location(ROOT, 1, 0, 2), "form"));
    }
    @ParameterizedTest @EnumSource(CoverageObligationKind.class)
    void allKindsCanBeLocated(CoverageObligationKind kind) {
        var id = id(kind, ROOT, 0, "first-slot");
        assertEquals(kind, id.kind());
        assertEquals(Optional.of(ROOT), id.location().sourcePath());
    }
    @ParameterizedTest @EnumSource(CoverageObligationKind.class)
    void nonOccurrenceIdentityOnlyForPrerequisiteOrDependency(CoverageObligationKind kind) {
        if (kind == PREREQUISITE_EVIDENCE || kind == SOURCE_DEPENDENCY) {
            var id = new CoverageObligationId(kind, prerequisite(AnalysisStage.DEPENDENCY), "input");
            assertEquals(Optional.empty(), id.location().sourcePath());
        } else {
            assertThrows(IllegalArgumentException.class, () -> new CoverageObligationId(kind,
                    prerequisite(AnalysisStage.DEPENDENCY), "input"));
        }
    }
    @ParameterizedTest @ValueSource(strings = {"", " ", "with space", "/tmp/local", "../slot", "slot\n"})
    void rejectsUnstableRoleTokens(String role) {
        assertThrows(IllegalArgumentException.class, () -> id(ACTIVE_TOP_LEVEL_FORM, ROOT, 0, role));
    }
    @Test void unlocatedStageHasExplicitReason() {
        var loc = new CoverageLocation.PrerequisiteLocation(AnalysisStage.LEXICAL, Optional.of(ROOT));
        assertEquals(Optional.of(ROOT), loc.sourcePath());
        assertFalse(loc.spanUnavailableReason().isBlank());
        assertNotEquals(loc, new CoverageLocation.PrerequisiteLocation(AnalysisStage.STRUCTURAL, Optional.of(ROOT)));
    }
    @Test void requiresProvenanceAndNonemptySpan() {
        assertThrows(NullPointerException.class, () -> new CoverageLocation.SourceOccurrenceLocation(null));
        assertThrows(IllegalArgumentException.class, () -> new SourceProvenance(-1, span(ROOT, 0, 2)));
        assertThrows(IllegalArgumentException.class, () -> new SourceProvenance(0, span(ROOT, 1, 1)));
        assertThrows(NullPointerException.class, () -> new CoverageLocation.PrerequisiteLocation(null, Optional.empty()));
        assertThrows(NullPointerException.class, () -> new CoverageLocation.PrerequisiteLocation(AnalysisStage.LEXICAL, null));
        assertThrows(NullPointerException.class, () -> new CoverageObligationId(null, FORM.location(), "form"));
        assertThrows(NullPointerException.class, () -> new CoverageObligationId(ACTIVE_TOP_LEVEL_FORM, null, "form"));
        assertThrows(NullPointerException.class, () -> new CoverageObligationId(ACTIVE_TOP_LEVEL_FORM, FORM.location(), null));
    }
}
