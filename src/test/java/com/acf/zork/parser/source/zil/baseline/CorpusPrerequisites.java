package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Function;

/** Execution boundary: reject incomplete verification before any downstream processing. */
final class CorpusPrerequisites {
    static final String REVISION_PROPERTY = "zork.importer.revision";
    static final String RESULTS_PROPERTY = "zork.corpus.results.directory";

    private CorpusPrerequisites() {}

    static Path root(String value) {
        try {
            return HistoricalBaseline.requireRoot(value);
        } catch (IllegalArgumentException failure) {
            throw new IllegalArgumentException("Historical corpus requires a valid explicit -D"
                    + HistoricalBaseline.ROOT_PROPERTY + " directory");
        }
    }

    static ToolIdentity tool(String revision) {
        if (revision == null || revision.isBlank()) {
            throw new IllegalArgumentException("Historical corpus requires -D" + REVISION_PROPERTY);
        }
        return new ToolIdentity(ToolIdentity.TOOL_NAME, ToolIdentity.INITIAL_VERSION, new GitRevision(revision));
    }

    static SourceManifest reviewedManifest() throws IOException {
        return HistoricalBaseline.loadReviewed();
    }

    /** The function is called once, only with a successful complete snapshot.
     * Repeat byte verification before returning any publishable result. */
    static CorpusReport characterize(Path root, SourceManifest manifest,
                                     Function<VerifiedSource, CorpusReport> analyze) {
        Objects.requireNonNull(analyze);
        var original = HistoricalSourceChecks.accept(root, manifest);
        var report = Objects.requireNonNull(analyze.apply(original));
        HistoricalBaseline.require(report.manifest().equals(manifest), "Report manifest differs");
        var current = HistoricalSourceChecks.accept(root, manifest);
        HistoricalBaseline.require(original.equals(current), "Post-execution verified snapshot differs");
        return report;
    }
}
