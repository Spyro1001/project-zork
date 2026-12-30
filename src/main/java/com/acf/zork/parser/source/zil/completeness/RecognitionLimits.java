package com.acf.zork.parser.source.zil.completeness;

/** Independent deterministic allowances. Traversal units charge each admitted
 * document's UTF-16 length plus one and each consulted upstream annotation or
 * diagnostic. Outcomes and attached diagnostic links have separate bounds. */
public record RecognitionLimits(long maxTraversalUnits, int maxOutcomes, int maxDiagnosticLinks) {
    public static final RecognitionLimits DEFAULT = new RecognitionLimits(4_194_304L, 524_288, 262_144);

    public RecognitionLimits {
        if (maxTraversalUnits < 0 || maxOutcomes < 0 || maxDiagnosticLinks < 0) {
            throw new IllegalArgumentException("Recognition allowances must be nonnegative");
        }
    }
}
