package com.acf.zork.parser.source.zil.semantic;

/** Deterministic independent classification allowances, not wall-clock limits. */
public record PropertyLimits(long maxTraversalUnits, int maxProperties, int maxExpressions, int maxDiagnostics) {
    public static final PropertyLimits DEFAULT = new PropertyLimits(1_049_600L, 32_768, 65_536, 32_768);

    public PropertyLimits {
        if (maxTraversalUnits < 0 || maxProperties < 0 || maxExpressions < 0 || maxDiagnostics < 0) {
            throw new IllegalArgumentException("Property limits must be nonnegative");
        }
    }
}
