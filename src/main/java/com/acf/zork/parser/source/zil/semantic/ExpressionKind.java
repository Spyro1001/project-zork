package com.acf.zork.parser.source.zil.semantic;

/** Static annotation categories from the restricted declaration profile. */
public enum ExpressionKind {
    STRING_LITERAL, INTEGER_LITERAL, CHARACTER_LITERAL,
    SYMBOLIC_IDENTIFIER, GLOBAL_VALUE, LOCAL_VALUE,
    QUOTED_DATA, COMPUTED, STRUCTURED, TYPE_DESIGNATED, REQUIRES_REVIEW
}
