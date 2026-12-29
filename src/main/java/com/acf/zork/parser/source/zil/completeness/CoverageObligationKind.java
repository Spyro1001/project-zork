package com.acf.zork.parser.source.zil.completeness;

/** Stable contractual identifiers; never encode enum ordinals in canonical metadata. */
public enum CoverageObligationKind {
    ACTIVE_TOP_LEVEL_FORM("CO-01"),
    DECLARATION_KIND_AND_CONTEXT("CO-02"),
    DECLARATION_PROPERTY("CO-03"),
    PROPERTY_VALUE_EXPRESSION("CO-04"),
    SYMBOLIC_REFERENCE("CO-05"),
    READER_CONSTRUCT("CO-06"),
    SOURCE_DEPENDENCY("CO-07"),
    UNCLASSIFIED_ACTIVE_CONSTRUCT("CO-08"),
    PREREQUISITE_EVIDENCE("CO-09");

    private final String contractId;
    CoverageObligationKind(String contractId) { this.contractId = contractId; }
    public String contractId() { return contractId; }
}
