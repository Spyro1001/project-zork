package com.acf.zork.parser.source.diagnostic;

import com.acf.zork.parser.source.location.SourceSpan;
import java.util.Objects;

/** An immutable source analysis finding with a precise source location. */
public record Diagnostic(DiagnosticCode code, String message, SourceSpan span) implements SourceDiagnostic {
    public Diagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(span, "span");

        if (message.isBlank()) {
            throw new IllegalArgumentException("Diagnostic message must not be blank");
        }
    }

    @Override
    public DiagnosticSeverity severity() {
        return code.severity();
    }
}
