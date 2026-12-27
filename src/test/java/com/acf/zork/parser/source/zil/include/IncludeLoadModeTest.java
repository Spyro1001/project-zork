package com.acf.zork.parser.source.zil.include;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncludeLoadModeTest {
    @Test void stableSyntacticStates() {
        assertEquals(List.of(IncludeLoadMode.OMITTED, IncludeLoadMode.EXPLICIT_TRUE,
                IncludeLoadMode.EXPLICIT_FALSE), List.of(IncludeLoadMode.values()));
    }

    @ParameterizedTest @EnumSource(IncludeLoadMode.class)
    void roundTripsName(IncludeLoadMode mode) {
        assertSame(mode, IncludeLoadMode.valueOf(mode.name()));
    }
}
