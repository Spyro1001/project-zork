package com.acf.zork.parser.source.zil.export;

/** Model construction ceilings, independent of projection and serialized byte limits.
 * Smaller budgets permit boundary testing; no caller can relax the hard maxima. */
public record ArtifactModelLimits(int maxOrigins, int maxManifestEntries, int maxNodes,
                                  int maxRelationships, long maxRecords, long maxLinks,
                                  int maxStringUnits, long maxTotalStringUnits, long maxWorkUnits) {
    public static final ArtifactModelLimits DEFAULT = new ArtifactModelLimits(
            1_024, 10_000, 262_144, 524_288, 4_194_304, 4_194_304,
            65_536, 134_217_728, 67_108_864);

    public ArtifactModelLimits {
        check(maxOrigins, 1_024); check(maxManifestEntries, 10_000);
        check(maxNodes, 262_144); check(maxRelationships, 524_288);
        check(maxRecords, 4_194_304); check(maxLinks, 4_194_304);
        check(maxStringUnits, 65_536); check(maxTotalStringUnits, 134_217_728);
        check(maxWorkUnits, 67_108_864);
    }
    private static void check(long value, long hard) {
        if (value < 0 || value > hard) throw new IllegalArgumentException("Invalid model allowance");
    }
}
