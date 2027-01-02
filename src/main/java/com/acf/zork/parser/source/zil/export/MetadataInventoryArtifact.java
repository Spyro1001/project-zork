package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.completeness.AnalysisStage;
import com.acf.zork.parser.source.zil.completeness.CoverageObligationKind;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** A passive, immutable population report. It does not inspect producer objects. */
public final class MetadataInventoryArtifact implements Artifact {
    private record StageKey(ArtifactOriginId origin, AnalysisStage stage) {}
    private record PopulationKey(ArtifactOriginId origin, InventoryPopulation.Key key) {}
    private final ArtifactHeader header;
    private final List<InventoryStage> stages;
    private final List<InventoryPopulation> populations;

    private MetadataInventoryArtifact(ArtifactHeader header, List<InventoryStage> stages,
                                      List<InventoryPopulation> populations) {
        this.header = header; this.stages = stages; this.populations = populations;
    }
    public static MetadataInventoryArtifact of(ArtifactHeader header, List<InventoryStage> stages,
                                               List<InventoryPopulation> populations) {
        return of(header, stages, populations, ArtifactModelLimits.DEFAULT);
    }
    public static MetadataInventoryArtifact of(ArtifactHeader header, List<InventoryStage> stages,
                                               List<InventoryPopulation> populations, ArtifactModelLimits limits) {
        var b = new Budget(limits);
        var origins = Objects.requireNonNull(header).validate(ArtifactKind.METADATA_INVENTORY,b);
        b.records(stages.size()); b.records(populations.size()); b.sort(stages.size()); b.sort(populations.size());
        var stageValues = sortedUnique(stages, s -> new StageKey(s.origin(), s.stage()),
                Comparator.comparing(InventoryStage::origin).thenComparing(s -> s.stage().name()));
        var populationValues = sortedUnique(populations, p -> new PopulationKey(p.origin(),p.key()),
                Comparator.comparing(InventoryPopulation::origin).thenComparing(p -> p.key().orderKey()));
        var byStage = index(stageValues, s -> new StageKey(s.origin(), s.stage()));
        var byPopulation = index(populationValues, p -> new PopulationKey(p.origin(),p.key()));
        for (var s : stageValues) {
            ArtifactHeader.origin(origins,s.origin(),b); b.string(s.stage().name()); b.string(s.status().name());
            s.coverage().ifPresent(c -> { b.records(1); b.string(c.execution().name()); b.string(c.coverage().name()); });
            s.accounting().ifPresent(a -> { b.records(1); a.exhaustedLimit().ifPresent(l -> b.string(l.name())); });
        }
        for (var p : populationValues) {
            var origin = ArtifactHeader.origin(origins, p.origin(),b); p.charge(b);
            var stage = byStage.get(new StageKey(p.origin(),p.key().kind().stage()));
            require(stage != null, "Inventory population must identify its stage");
            var kind = p.key().kind();
            if (p.total() instanceof PopulationCount.EstablishedCount) {
                // Manifest is a claim; coverage population can be independently
                // established before assessment execution finishes.
                if (kind != InventoryPopulation.Kind.MANIFEST_FILES && kind != InventoryPopulation.Kind.COVERAGE_OBLIGATIONS)
                    require(stage.status() == InventoryStage.Status.COMPLETE, "Established population lacks complete stage");
                else require(stage.status() != InventoryStage.Status.UNAVAILABLE, "Established population lacks observed stage");
            }
            var scope = origin.scope();
            if (kind == InventoryPopulation.Kind.MANIFEST_FILES) {
                if (p.total() instanceof PopulationCount.EstablishedCount c)
                    require(scope.isPresent() && c.count() == scope.orElseThrow().files().size(), "Manifest population differs from scope");
            } else if (kind == InventoryPopulation.Kind.REACHABLE_DOCUMENTS
                    || kind == InventoryPopulation.Kind.UNREFERENCED_DOCUMENTS
                    || kind == InventoryPopulation.Kind.UNAVAILABLE_REQUIRED_DOCUMENTS) {
                if (p.total() instanceof PopulationCount.EstablishedCount c) {
                    require(scope.isPresent() && scope.orElseThrow().established(), "Dependency partition unavailable");
                    var actual = scope.orElseThrow();
                    int count = switch (kind) {
                        case REACHABLE_DOCUMENTS -> actual.reachableDocuments().size();
                        case UNREFERENCED_DOCUMENTS -> actual.unreferencedDocuments().orElseThrow().size();
                        case UNAVAILABLE_REQUIRED_DOCUMENTS -> actual.unavailableRequiredDocuments().size();
                        default -> throw new AssertionError();
                    };
                    require(c.count() == count, "Dependency count differs from established scope");
                }
            }
        }
        // A full established category partition, when present, must conserve the
        // independently supplied coverage total as well as its local buckets.
        for (var origin : origins.values()) {
            var total = byPopulation.get(new PopulationKey(origin.id(), new InventoryPopulation.Key(InventoryPopulation.Kind.COVERAGE_OBLIGATIONS)));
            if (total == null || !(total.total() instanceof PopulationCount.EstablishedCount c)) continue;
            long remaining = c.count(); boolean complete = true;
            for (var category : CoverageObligationKind.values()) {
                b.work(1);
                var part = byPopulation.get(new PopulationKey(origin.id(), new InventoryPopulation.Key(
                        InventoryPopulation.Kind.COVERAGE_OBLIGATIONS, Optional.of(category))));
                if (part == null || !(part.total() instanceof PopulationCount.EstablishedCount count)) { complete = false; continue; }
                require(count.count() <= remaining, "Coverage categories exceed total"); remaining -= count.count();
            }
            require(!complete || remaining == 0, "Coverage categories do not conserve total");
        }
        return new MetadataInventoryArtifact(header, stageValues, populationValues);
    }
    @Override public ArtifactHeader header() { return header; }
    public List<InventoryStage> stages() { return stages; }
    public List<InventoryPopulation> populations() { return populations; }
    @Override public boolean equals(Object other) {
        return other instanceof MetadataInventoryArtifact a && header.equals(a.header)
                && stages.equals(a.stages) && populations.equals(a.populations);
    }
    @Override public int hashCode() { return Objects.hash(header, stages, populations); }
}
