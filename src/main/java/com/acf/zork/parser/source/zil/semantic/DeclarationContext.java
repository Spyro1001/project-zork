package com.acf.zork.parser.source.zil.semantic;

/** Context supplied by later recognition; only ACTIVE_TOP_LEVEL is indexable. */
public enum DeclarationContext {
    ACTIVE_TOP_LEVEL,
    SUPPRESSED,
    DIRECTLY_QUOTED,
    UNSUPPORTED_NESTED,
    READER_EVALUATION
}
