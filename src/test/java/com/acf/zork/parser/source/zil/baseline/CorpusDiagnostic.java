package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.location.SourceSpan;

import java.util.Objects;
import java.util.Optional;

/** Metadata-only projection: intentionally never retains a diagnostic message. */
sealed interface CorpusDiagnostic permits CorpusDiagnostic.Lexical, CorpusDiagnostic.Syntax {
    enum Stage { LEXICAL, SYNTAX }

    Stage stage();
    Enum<?> code();
    DiagnosticSeverity severity();
    SourceSpan span();
    Optional<SourceSpan> relatedSpan();

    static CorpusDiagnostic from(SourceDiagnostic diagnostic) {
        return switch (diagnostic) {
            case Diagnostic lexical -> new Lexical(lexical.code(), lexical.span());
            case SyntaxDiagnostic syntax -> new Syntax(syntax.code(), syntax.span(), syntax.relatedSpan());
            default -> throw new AssertionError("Unexpected diagnostic stage");
        };
    }

    record Lexical(DiagnosticCode code, SourceSpan span) implements CorpusDiagnostic {
        public Lexical {
            Objects.requireNonNull(code);
            Objects.requireNonNull(span);
        }
        public Stage stage() { return Stage.LEXICAL; }
        public DiagnosticSeverity severity() { return code.severity(); }
        public Optional<SourceSpan> relatedSpan() { return Optional.empty(); }
    }

    record Syntax(SyntaxDiagnosticCode code, SourceSpan span,
                  Optional<SourceSpan> relatedSpan) implements CorpusDiagnostic {
        public Syntax {
            Objects.requireNonNull(code);
            Objects.requireNonNull(span);
            Objects.requireNonNull(relatedSpan);
            if (relatedSpan.isPresent() && !span.sourcePath().equals(relatedSpan.get().sourcePath())) {
                throw new IllegalArgumentException("Related span must share source path");
            }
        }
        public Stage stage() { return Stage.SYNTAX; }
        public DiagnosticSeverity severity() { return code.severity(); }
    }
}
