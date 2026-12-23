package com.acf.zork.parser.source.diagnostic;

import com.acf.zork.parser.source.location.SourceSpan;
import java.util.Objects;
import java.util.Optional;

/**
 * A structural parsing finding with an optional same-source secondary location,
 * such as the opening delimiter associated with an unexpected closing token.
 * The primary span may be zero-width (for example, at EOF).
 */
public record SyntaxDiagnostic(SyntaxDiagnosticCode code, String message, SourceSpan span,
                               Optional<SourceSpan> relatedSpan) implements SourceDiagnostic {
    public SyntaxDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(span, "span");
        Objects.requireNonNull(relatedSpan, "relatedSpan");

        if (message.isBlank()) {
            throw new IllegalArgumentException("Diagnostic message must not be blank");
        }
        if (relatedSpan.isPresent() && !span.sourcePath().equals(relatedSpan.get().sourcePath())) {
            throw new IllegalArgumentException("Related diagnostic span must share the source path");
        }
    }

    public SyntaxDiagnostic(SyntaxDiagnosticCode code, String message, SourceSpan span) {
        this(code, message, span, Optional.empty());
    }

    @Override
    public DiagnosticSeverity severity() {
        return code.severity();
    }
}
