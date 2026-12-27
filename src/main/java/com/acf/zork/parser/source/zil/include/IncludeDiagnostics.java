package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Shared immutable diagnostic publication contract for the three analysis stages. */
final class IncludeDiagnostics {
    private IncludeDiagnostics() {}

    static List<SourceDiagnostic> ordered(SourceManifest manifest, List<SourceDiagnostic> findings) {
        Set<SourcePath> paths = new HashSet<>();
        manifest.files().forEach(entry -> paths.add(entry.path()));
        var snapshot = List.copyOf(findings);
        for (SourceDiagnostic finding : snapshot) {
            stage(finding); // Reject unknown (potentially mutable) implementations.
            if (!paths.contains(finding.span().sourcePath())) {
                throw new IllegalArgumentException("Diagnostic must locate a manifest member");
            }
            if (finding instanceof IncludeDiagnostic include) {
                if (include.missingTarget().filter(paths::contains).isPresent()) {
                    throw new IllegalArgumentException("Missing target is present in the manifest");
                }
                include.cycle().ifPresent(cycle -> {
                    for (IncludeOccurrence occurrence : cycle.occurrences()) {
                        if (!paths.contains(occurrence.includingPath()) || !paths.contains(occurrence.targetPath())) {
                            throw new IllegalArgumentException("Cycle witness must reference manifest members");
                        }
                    }
                });
            }
        }
        // Stream sorting is stable; findings retain their original instances.
        return snapshot.stream().sorted(ORDER).toList();
    }

    static final Comparator<SourceDiagnostic> ORDER = Comparator
            .comparing((SourceDiagnostic finding) -> finding.span().sourcePath().value())
            .thenComparingInt(finding -> finding.span().start().offset())
            .thenComparingInt(finding -> finding.span().end().offset())
            .thenComparingInt(IncludeDiagnostics::stage);

    private static int stage(SourceDiagnostic finding) {
        return switch (finding) {
            case Diagnostic ignored -> 0;
            case SyntaxDiagnostic ignored -> 1;
            case IncludeDiagnostic ignored -> 2;
            default -> throw new IllegalArgumentException("Unknown source diagnostic implementation");
        };
    }
}
