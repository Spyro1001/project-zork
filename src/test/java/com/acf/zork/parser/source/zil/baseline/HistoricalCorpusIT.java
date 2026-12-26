package com.acf.zork.parser.source.zil.baseline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.nio.file.Path;

/** Explicit profile only; never run against historical input in ordinary tests. */
class HistoricalCorpusIT {
    @Test
    @Timeout(value = 180, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void characterizeCompleteReviewedInventory() {
        var writer = new CorpusReportWriter();
        String stage = "report preparation";
        try {
            var destination = writer.prepare(Path.of(System.getProperty(CorpusPrerequisites.RESULTS_PROPERTY,
                    "target/historical-corpus-results")));
            stage = "source root prerequisite (-D" + HistoricalBaseline.ROOT_PROPERTY + ")";
            var root = CorpusPrerequisites.root(System.getProperty(HistoricalBaseline.ROOT_PROPERTY));
            stage = "importer identity prerequisite (-D" + CorpusPrerequisites.REVISION_PROPERTY + ")";
            var tool = CorpusPrerequisites.tool(System.getProperty(CorpusPrerequisites.REVISION_PROPERTY));
            stage = "reviewed manifest validation";
            var manifest = CorpusPrerequisites.reviewedManifest();
            stage = "verification and characterization";
            var report = CorpusPrerequisites.characterize(root, manifest,
                    source -> new CorpusRunner().run(source, tool));
            HistoricalBaseline.require(HistoricalBaseline.MANIFEST_SHA256.equals(report.manifestSha256().value()),
                    "Report manifest fingerprint differs from reviewed golden");
            stage = "report publication";
            writer.publish(destination, report);
            System.out.printf("Historical corpus: %s; %d files, %d accepted, %d rejected, %d diagnostics%n",
                    report.status(), report.files().size(), report.acceptedFiles(), report.rejectedFiles(),
                    report.diagnostics().count());
        } catch (IOException | RuntimeException | StackOverflowError failure) {
            // Do not include exception messages, paths, source text or causes in Surefire output.
            throw new AssertionError("Historical corpus execution failed during " + stage
                    + ": " + failure.getClass().getSimpleName());
        }
    }
}
