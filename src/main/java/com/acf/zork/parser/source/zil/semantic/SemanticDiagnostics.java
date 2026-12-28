package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.include.ResolvedSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class SemanticDiagnostics {
    private SemanticDiagnostics() {}

    private static final Comparator<SourceDiagnostic> ORDER = Comparator
            .comparing((SourceDiagnostic finding) -> finding.span().sourcePath().value())
            .thenComparingInt(finding -> finding.span().start().offset())
            .thenComparingInt(finding -> finding.span().end().offset())
            .thenComparingInt(SemanticDiagnostics::stage);

    static List<SemanticDiagnostic> ordered(ResolvedSource source, List<SemanticDiagnostic> findings) {
        var snapshot = List.copyOf(findings);
        for (var finding : snapshot) {
            var document = source.document(finding.span().sourcePath()).orElseThrow(() ->
                    new IllegalArgumentException("Finding must locate a resolved document"));
            ModelInvariants.requireWithin(document.document().span(), finding.span());
        }
        return snapshot.stream().sorted(ORDER).toList();
    }

    static List<SourceDiagnostic> combined(ResolvedSource source, List<SemanticDiagnostic> semantic) {
        List<SourceDiagnostic> findings = new ArrayList<>(source.diagnostics());
        findings.addAll(semantic);
        return orderedAll(findings);
    }

    /** Stable diagnostic publication across all stages, retaining identities. */
    static List<SourceDiagnostic> orderedAll(List<SourceDiagnostic> findings) {
        var snapshot = List.copyOf(findings);
        snapshot.forEach(SemanticDiagnostics::stage);
        return snapshot.stream().sorted(ORDER).toList();
    }

    private static int stage(SourceDiagnostic finding) {
        return switch (finding) {
            case Diagnostic ignored -> 0;
            case SyntaxDiagnostic ignored -> 1;
            case IncludeDiagnostic ignored -> 2;
            case SemanticDiagnostic ignored -> 3;
            default -> throw new IllegalArgumentException("Unknown diagnostic implementation");
        };
    }
}
