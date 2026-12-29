package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnostic;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

final class CoverageValues {
    private CoverageValues() {}
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:-]*");

    static String nonblank(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return value;
    }

    static String identifier(String value, String field) {
        nonblank(value, field);
        if (!IDENTIFIER.matcher(value).matches()) {
            throw new IllegalArgumentException("Expected stable identifier for " + field);
        }
        return value;
    }

    // Only existing immutable diagnostic records may be published, preserving the
    // exact upstream instances and their stable tie order.
    static List<SourceDiagnostic> diagnostics(List<SourceDiagnostic> findings) {
        var copy = List.copyOf(findings);
        copy.forEach(CoverageValues::diagnosticStage);
        return copy.stream().sorted(Comparator
                .comparing((SourceDiagnostic d) -> d.span().sourcePath().value())
                .thenComparingInt(d -> d.span().start().offset())
                .thenComparingInt(d -> d.span().end().offset())
                .thenComparingInt(CoverageValues::diagnosticStage)).toList();
    }

    private static int diagnosticStage(SourceDiagnostic d) {
        return switch (d) {
            case Diagnostic ignored -> 0;
            case SyntaxDiagnostic ignored -> 1;
            case IncludeDiagnostic ignored -> 2;
            case SemanticDiagnostic ignored -> 3;
            default -> throw new IllegalArgumentException("Unknown diagnostic implementation");
        };
    }
}
