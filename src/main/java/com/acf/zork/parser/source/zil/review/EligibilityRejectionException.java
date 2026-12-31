package com.acf.zork.parser.source.zil.review;

/** Protected operation was not entered because reference eligibility was not established. */
public final class EligibilityRejectionException extends IllegalStateException {
    public EligibilityRejectionException(String message) { super(message); }
}
