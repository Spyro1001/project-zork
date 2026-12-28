package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.include.ResolvedSource;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;

import java.util.List;
import java.util.Objects;

/** Only a successful result exposes a completed model. Failure retains
 * accepted structural evidence and diagnostics, never a partial model. */
public sealed interface SemanticAnalysisResult
        permits SemanticAnalysisResult.Success, SemanticAnalysisResult.Failure {
    ResolvedSource source();
    List<SourceDiagnostic> diagnostics();

    default SourceManifest manifest() { return source().manifest(); }
    default ImportIdentity identity() { return source().identity(); }

    record Success(SemanticModel model) implements SemanticAnalysisResult {
        public Success { Objects.requireNonNull(model, "model"); }
        @Override public ResolvedSource source() { return model.source(); }
        @Override public List<SourceDiagnostic> diagnostics() { return model.diagnostics(); }
    }

    record Failure(ResolvedSource source, List<SemanticDiagnostic> semanticDiagnostics)
            implements SemanticAnalysisResult {
        public Failure {
            Objects.requireNonNull(source, "source");
            semanticDiagnostics = SemanticDiagnostics.ordered(source, semanticDiagnostics);
            if (semanticDiagnostics.stream().noneMatch(finding -> finding.severity() == DiagnosticSeverity.ERROR)) {
                throw new IllegalArgumentException("Failure requires at least one semantic error");
            }
        }
        @Override public List<SourceDiagnostic> diagnostics() {
            return SemanticDiagnostics.combined(source, semanticDiagnostics);
        }
    }
}
