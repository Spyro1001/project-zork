package com.acf.zork.parser.source.zil.semantic;

/** Restricted static property roles, not evaluated values or runtime behavior. */
public enum PropertyRole {
    UNCLASSIFIED, UNKNOWN, DESCRIPTION, NUMERIC, ACTION, CONTAINMENT,
    FLAGS, VOCABULARY, DECLARED_DEFAULT, DIRECTIONAL,
    DIRECT_DESTINATION, CONDITIONAL_DESTINATION, OBJECT_STATE_DESTINATION,
    ROUTINE_DIRECTION, MESSAGE_DIRECTION
}
