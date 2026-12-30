package com.acf.zork.parser.source.zil.baseline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.util.function.UnaryOperator;

import static com.acf.zork.parser.source.zil.baseline.CompletenessCorpusIT.Inventory.*;

/** Strict opt-in verification; no characterization publication or baseline write path. */
class CompletenessBaselineIT {
    @Test
    @Timeout(value = 600, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void verifyReviewedInventory() {
        String stage = "reviewed scope prerequisite";
        try {
            requireReviewedScope(System.getProperty(CompletenessCorpusIT.SCOPE_PROPERTY, "zork1"), System::getProperty);
            stage = "reviewed completeness record prerequisite";
            var reviewed = CompletenessBaseline.loadReviewed();
            stage = "source root and importer prerequisites";
            var root = CorpusPrerequisites.root(System.getProperty(HistoricalBaseline.ROOT_PROPERTY));
            var tool = CorpusPrerequisites.tool(System.getProperty(CorpusPrerequisites.REVISION_PROPERTY));
            stage = "reviewed manifest prerequisite";
            var manifest = HistoricalBaseline.loadReviewed();
            ZORK1.checkPin(manifest);
            CompletenessBaseline.requireReviewedManifest(reviewed, manifest);
            stage = "independent repeated assessment";
            var actual = CompletenessCorpusReport.characterize(ZORK1.id, root, manifest, tool);
            stage = "reviewed fingerprint comparison";
            CompletenessBaseline.verify(reviewed, actual, tool);
            System.out.printf("Completeness corpus VERIFY: %s / %s; reviewed report SHA-256 %s; actual report SHA-256 %s; importer revision %s%n",
                    actual.execution(), actual.coverage(), reviewed.reportSha256(), actual.sha256(),
                    tool.implementationRevision().value());
        } catch (IOException | RuntimeException | StackOverflowError | AssertionError failure) {
            throw new AssertionError("Completeness verification failed during " + stage + ": "
                    + failure.getClass().getSimpleName());
        }
    }

    static void requireReviewedScope(String scope, UnaryOperator<String> property) {
        if (!"zork1".equals(scope)) {
            throw new IllegalArgumentException("Only the individually reviewed inventory has a verification gate");
        }
        for (var inventory : new CompletenessCorpusIT.Inventory[]{ZORK2, ZORK3}) {
            for (var suffix : new String[]{"root", "manifest", "manifest.sha256"}) {
                var value = property.apply(inventory.property(suffix));
                if (value != null && !value.isBlank()) {
                    throw new IllegalArgumentException("Unreviewed inventory inputs cannot be accepted");
                }
            }
        }
    }
}
