package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;

import java.util.List;
import java.util.Objects;

/** Authoritative graph only on success; failure carries metadata and original findings. */
public sealed interface IncludeResolutionResult
        permits IncludeResolutionResult.Success, IncludeResolutionResult.Failure {
    SourceManifest manifest();

    ImportIdentity identity();

    List<SourceDiagnostic> diagnostics();

    record Success(ResolvedSource source) implements IncludeResolutionResult {
        public Success {
            Objects.requireNonNull(source, "source");
        }

        @Override public SourceManifest manifest() { return source.manifest(); }

        @Override public ImportIdentity identity() { return source.identity(); }

        @Override public List<SourceDiagnostic> diagnostics() { return source.diagnostics(); }
    }

    record Failure(SourceManifest manifest, ToolIdentity toolIdentity, List<SourceDiagnostic> diagnostics)
            implements IncludeResolutionResult {
        public Failure {
            Objects.requireNonNull(manifest, "manifest");
            Objects.requireNonNull(toolIdentity, "toolIdentity");
            diagnostics = IncludeDiagnostics.ordered(manifest, Objects.requireNonNull(diagnostics, "diagnostics"));
            if (diagnostics.stream().noneMatch(finding -> finding.severity() == DiagnosticSeverity.ERROR)) {
                throw new IllegalArgumentException("Failure requires at least one error");
            }
        }

        @Override public ImportIdentity identity() { return new ImportIdentity(manifest.source(), toolIdentity); }

        @Override public String toString() {
            return "IncludeResolutionResult.Failure[diagnostics=" + diagnostics.size() + "]";
        }
    }
}
