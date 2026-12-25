package com.acf.zork.parser.source.zil.verification;

/** Internal control flow for one expected external-input failure. */
final class VerificationException extends Exception {
    private final SourceVerificationFailure failure;

    VerificationException(SourceVerificationFailure failure) {
        super(failure.detail());
        this.failure = failure;
    }

    SourceVerificationFailure failure() {
        return failure;
    }
}
