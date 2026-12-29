package com.acf.zork.parser.source.zil.completeness;

/** Explicit exclusions authorized by LANGUAGE_COVERAGE sections 1, 3 and 4.
 * Applicability to a particular role/context is established by the producer. */
public enum ExclusionRule {
    BEHAVIORAL_EVALUATION(ConstructDisposition.OUT_OF_SCOPE),
    ESTABLISHED_INERT_CONTEXT(ConstructDisposition.OUT_OF_SCOPE),
    ESTABLISHED_READER_SUPPRESSION(ConstructDisposition.SUPPRESSED);

    private final ConstructDisposition disposition;
    ExclusionRule(ConstructDisposition disposition) { this.disposition = disposition; }
    public ConstructDisposition disposition() { return disposition; }
}
