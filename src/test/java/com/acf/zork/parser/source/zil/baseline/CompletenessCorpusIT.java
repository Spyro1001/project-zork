package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Opt-in metadata characterization; no source acquisition and no baseline update mode. */
class CompletenessCorpusIT {
    static final String SCOPE_PROPERTY = "zork.completeness.scope";
    static final String RESULTS_PROPERTY = "zork.completeness.results.directory";
    static final String INDEX_NAME = "coverage-candidate-index.json";

    enum Inventory {
        ZORK1("zork1", 119, "880429", "97b7b3d68c075dd9af7da499c3e9690ada3471fd"),
        ZORK2("zork2", 63, "860811", "3da9661098809788a99cef00f00c865c6c204f96"),
        ZORK3("zork3", 25, "860811", "3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8");

        final String id;
        final int release;
        final String serial;
        final String revision;

        Inventory(String id, int release, String serial, String revision) {
            this.id = id;
            this.release = release;
            this.serial = serial;
            this.revision = revision;
        }

        String property(String suffix) { return "zork.completeness." + id + "." + suffix; }
        String reportName() { return id + "-coverage-candidate.json"; }

        static List<Inventory> select(String scope) {
            return switch (scope) {
                case "zork1" -> List.of(ZORK1);
                case "trilogy" -> List.of(ZORK1, ZORK2, ZORK3);
                case null, default -> throw new IllegalArgumentException("Expected zork1 or trilogy characterization scope");
            };
        }

        void checkPin(SourceManifest manifest) {
            var source = manifest.source();
            var identity = source.sourceRevision();
            if (!identity.repository().equals("https://github.com/historicalsource/" + id)
                    || !identity.revision().value().equals(revision)
                    || source.release() != release || !source.serial().equals(serial)) {
                throw new IllegalArgumentException("Manifest does not identify the pinned " + id + " inventory");
            }
        }

        SourceManifest manifest(String path, String digest) throws IOException {
            if (this == ZORK1) return HistoricalBaseline.loadReviewed();
            if (path == null || path.isBlank() || digest == null || digest.isBlank()) {
                throw new IllegalArgumentException("Additional inventory requires its independent reviewed manifest and SHA-256");
            }
            var manifest = SemanticCorpusIT.manifest(path, digest);
            checkPin(manifest);
            return manifest;
        }
    }

    private record Input(Inventory inventory, Path root, SourceManifest manifest) {}

    @Test
    @Timeout(value = 600, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void characterizeVerifiedInventories() {
        String stage = "candidate output preparation";
        try {
            var directory = Path.of(System.getProperty(RESULTS_PROPERTY, "target/completeness-corpus-results"));
            prepare(directory);
            stage = "scope prerequisite";
            var selected = Inventory.select(System.getProperty(SCOPE_PROPERTY, "zork1"));
            // Do not silently ignore additional inputs in a single-inventory run.
            if (selected.size() == 1) {
                for (var inventory : List.of(Inventory.ZORK2, Inventory.ZORK3)) {
                    for (var suffix : List.of("root", "manifest", "manifest.sha256")) {
                        if (!System.getProperty(inventory.property(suffix), "").isBlank()) {
                            throw new IllegalArgumentException("Additional inputs require trilogy scope");
                        }
                    }
                }
            }
            stage = "importer identity prerequisite";
            var tool = CorpusPrerequisites.tool(System.getProperty(CorpusPrerequisites.REVISION_PROPERTY));

            var inputs = new ArrayList<Input>();
            for (var inventory : selected) {
                stage = inventory.id + " root prerequisite";
                var root = CorpusPrerequisites.root(System.getProperty(inventory == Inventory.ZORK1
                        ? HistoricalBaseline.ROOT_PROPERTY : inventory.property("root")));
                stage = inventory.id + " reviewed manifest prerequisite";
                var manifest = inventory.manifest(System.getProperty(inventory.property("manifest")),
                        System.getProperty(inventory.property("manifest.sha256")));
                inventory.checkPin(manifest);
                inputs.add(new Input(inventory, root, manifest));
            }

            var candidates = new ArrayList<CompletenessCorpusReport.Candidate>();
            for (var input : inputs) {
                stage = input.inventory().id + " verification and characterization";
                candidates.add(CompletenessCorpusReport.characterize(input.inventory().id,
                        input.root(), input.manifest(), tool));
            }
            stage = "candidate publication";
            // Individual canonical reports retain their source identity and
            // occurrence-level evidence. The consolidated index appears last.
            for (var candidate : candidates) {
                SemanticCorpusIT.publish(directory.resolve(candidate.fileName()), candidate.reportBytes());
                System.out.printf("Coverage candidate %s: %s / %s; SHA-256 %s%n",
                        candidate.id(), candidate.execution(), candidate.coverage(), candidate.sha256());
            }
            SemanticCorpusIT.publish(directory.resolve(INDEX_NAME), CompletenessCorpusReport.index(candidates));
            stage = "exhaustive accounting gate";
            HistoricalBaseline.require(candidates.stream().allMatch(CompletenessCorpusReport.Candidate::accounted),
                    "Incomplete characterization; inspect unreviewed metadata");
            System.out.println("Completeness corpus: UNREVIEWED_CANDIDATE; inventories " + candidates.size());
        } catch (IOException | RuntimeException | StackOverflowError | AssertionError failure) {
            // Neither upstream exception messages nor assertion values may expose source text.
            throw new AssertionError("Completeness corpus execution failed during " + stage + ": "
                    + failure.getClass().getSimpleName());
        }
    }

    static void prepare(Path directory) throws IOException {
        Files.createDirectories(directory);
        // Only these candidate paths can be removed; no reviewed resource is a destination.
        Files.deleteIfExists(directory.resolve(INDEX_NAME));
        for (var inventory : Inventory.values()) Files.deleteIfExists(directory.resolve(inventory.reportName()));
    }
}
