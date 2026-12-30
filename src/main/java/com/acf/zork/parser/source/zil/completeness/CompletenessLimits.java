package com.acf.zork.parser.source.zil.completeness;

/** Independent assessment and canonical-report allowances, not recognition limits. */
public record CompletenessLimits(long maxWorkUnits, int maxObligations, int maxReportBytes) {
    public static final CompletenessLimits DEFAULT = new CompletenessLimits(4_194_304L, 1_048_576, 128 * 1024 * 1024);

    public CompletenessLimits {
        if (maxWorkUnits < 0 || maxObligations < 0 || maxReportBytes < 0) {
            throw new IllegalArgumentException("Completeness allowances must be nonnegative");
        }
    }
}
