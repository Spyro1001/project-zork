package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.location.SourcePath;

import java.util.Objects;
import java.util.Optional;

/** A finding scoped to a manifest path or to the entire inventory, never a local absolute path. */
public record SourceVerificationFailure(SourceVerificationCode code, Optional<SourcePath> path, String detail) {
    public SourceVerificationFailure {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(detail, "detail");
        if (code.rootScoped() == path.isPresent()) {
            throw new IllegalArgumentException("Verification failure has incorrect scope");
        }
        if (detail.isBlank()) {
            throw new IllegalArgumentException("Verification failure detail must not be blank");
        }
    }

    static SourceVerificationFailure root(SourceVerificationCode code, String detail) {
        return new SourceVerificationFailure(code, Optional.empty(), detail);
    }

    static SourceVerificationFailure file(SourceVerificationCode code, SourcePath path, String detail) {
        return new SourceVerificationFailure(code, Optional.of(path), detail);
    }
}
