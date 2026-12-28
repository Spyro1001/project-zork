package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourceSpan;

import java.util.Objects;

/** Location-bearing semantic finding, including zero-width resource-limit locations. */
public record SemanticDiagnostic(SemanticDiagnosticCode code, String message, SourceSpan span)
        implements SourceDiagnostic {
    public SemanticDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(span, "span");
        if (message.isBlank()) throw new IllegalArgumentException("Diagnostic message must not be blank");
    }

    @Override public DiagnosticSeverity severity() { return code.severity(); }
}
