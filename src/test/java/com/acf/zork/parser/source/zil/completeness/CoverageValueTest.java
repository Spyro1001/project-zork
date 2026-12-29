package com.acf.zork.parser.source.zil.completeness;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageFixtures.*;

class CoverageValueTest {
    @Test void explicitProfileAndIndependentVersion() {
        assertEquals("zil-restricted-static-coverage", CoverageProfileIdentity.INITIAL.name());
        assertEquals("1.0.0", CoverageProfileIdentity.INITIAL.version());
        assertEquals(CoverageProfileIdentity.INITIAL, new CoverageProfileIdentity("zil-restricted-static-coverage", "1.0.0"));
        assertNotEquals(identity("2"), identity("3"));
        assertNotEquals(CoverageProfileIdentity.INITIAL, new CoverageProfileIdentity("zil-restricted-static-coverage", "1.1.0"));
    }
    @ParameterizedTest @ValueSource(strings = {"", " ", "1", "1.0", "1.0.0-SNAPSHOT", "01.0.0", "1.00.0", "1.0.00", "v1.0.0", " 1.0.0", "1.0.0 ", "-1.0.0"})
    void invalidVersions(String version) {
        assertThrows(IllegalArgumentException.class, () -> new CoverageProfileIdentity(CoverageProfileIdentity.PROFILE_NAME, version));
    }
    @ParameterizedTest @ValueSource(strings = {"", " ", "unknown", "ZIL-restricted-static-coverage"})
    void invalidNames(String name) {
        assertThrows(IllegalArgumentException.class, () -> new CoverageProfileIdentity(name, "1.0.0"));
    }
    @Test void nullIdentityFields() {
        assertThrows(NullPointerException.class, () -> new CoverageProfileIdentity(null, "1.0.0"));
        assertThrows(NullPointerException.class, () -> new CoverageProfileIdentity(CoverageProfileIdentity.PROFILE_NAME, null));
    }
    @Test void contractIdentifiersAreExplicit() {
        assertEquals(List.of("CO-01","CO-02","CO-03","CO-04","CO-05","CO-06","CO-07","CO-08","CO-09"),
                Arrays.stream(CoverageObligationKind.values()).map(CoverageObligationKind::contractId).toList());
        assertEquals(List.of("SUPPORTED","RECOGNIZED_UNSUPPORTED","UNCLASSIFIED","OUT_OF_SCOPE","SUPPRESSED"),
                Arrays.stream(ConstructDisposition.values()).map(Enum::name).toList());
        assertEquals(List.of("COMPLETE","INCOMPLETE","FAILED"),
                Arrays.stream(AssessmentExecutionStatus.values()).map(Enum::name).toList());
        assertEquals(List.of("COMPLETE","PARTIAL","UNDETERMINED"),
                Arrays.stream(LanguageCoverageStatus.values()).map(Enum::name).toList());
    }
}
