package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourceSpan;

import java.util.Objects;
import java.util.Optional;

/** Immutable include finding; only missing-target and cycle codes have payloads. */
public record IncludeDiagnostic(IncludeDiagnosticCode code, String message, SourceSpan span,
                                Optional<SourcePath> missingTarget, Optional<IncludeCycle> cycle)
        implements SourceDiagnostic {
    public IncludeDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(span, "span");
        Objects.requireNonNull(missingTarget, "missingTarget");
        Objects.requireNonNull(cycle, "cycle");
        if (message.isBlank()) {
            throw new IllegalArgumentException("Diagnostic message must not be blank");
        }
        if ((code == IncludeDiagnosticCode.INCLUDE_TARGET_NOT_FOUND) != missingTarget.isPresent()) {
            throw new IllegalArgumentException("Missing-target payload must match the diagnostic code");
        }
        if ((code == IncludeDiagnosticCode.INCLUDE_CYCLE) != cycle.isPresent()) {
            throw new IllegalArgumentException("Cycle payload must match the diagnostic code");
        }
        if (cycle.isPresent() && !span.equals(cycle.get().closingOccurrence().directiveSpan())) {
            throw new IllegalArgumentException("Cycle diagnostic must locate the closing directive");
        }
    }

    public IncludeDiagnostic(IncludeDiagnosticCode code, String message, SourceSpan span) {
        this(code, message, span, Optional.empty(), Optional.empty());
    }

    @Override
    public DiagnosticSeverity severity() {
        return code.severity();
    }
}
