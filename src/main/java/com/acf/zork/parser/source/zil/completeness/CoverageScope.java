package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.include.ResolvedSource;
import com.acf.zork.parser.source.zil.include.ResolvedDocument;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Comparator;

/** Available reachable documents are supplied in first-discovery order.
 * Unreferenced inventory is absent until that partition is established.
 * A missing required include need not itself be present in the manifest. */
public record CoverageScope(SourceManifest manifest, List<SourcePath> reachableDocuments,
                            Optional<List<SourcePath>> unreferencedDocuments,
                            List<SourcePath> unavailableRequiredDocuments) {
    public CoverageScope {
        Objects.requireNonNull(manifest, "manifest");
        reachableDocuments = List.copyOf(reachableDocuments);
        unavailableRequiredDocuments = sortedUnique(unavailableRequiredDocuments);
        unreferencedDocuments = Objects.requireNonNull(unreferencedDocuments, "unreferencedDocuments")
                .map(CoverageScope::sortedUnique);
        var inventory = new HashSet<>(manifest.files().stream().map(SourceFileEntry::path).toList());
        var reachable = new HashSet<>(reachableDocuments);
        if (reachable.size() != reachableDocuments.size() || !inventory.containsAll(reachable)
                || (!reachableDocuments.isEmpty() && !reachableDocuments.getFirst().equals(manifest.source().entryPath()))) {
            throw new IllegalArgumentException("Reachable population must consist of unique manifest documents, entry first");
        }
        if (unavailableRequiredDocuments.stream().anyMatch(reachable::contains)) {
            throw new IllegalArgumentException("Available reachable and unavailable documents cannot overlap");
        }
        if (unreferencedDocuments.isPresent()) {
            var unreferenced = unreferencedDocuments.orElseThrow();
            Set<SourcePath> partition = new HashSet<>(reachable);
            if (reachableDocuments.isEmpty() || !unavailableRequiredDocuments.isEmpty()
                    || unreferenced.stream().anyMatch(reachable::contains)) {
                throw new IllegalArgumentException("Established partition requires available entry and disjoint populations");
            }
            partition.addAll(unreferenced);
            if (!partition.equals(inventory)) {
                throw new IllegalArgumentException("Established reachable/unreferenced partition must conserve manifest inventory");
            }
        }
    }

    /** Snapshot the already verified graph population; repeated edges do not duplicate documents. */
    public static CoverageScope fromResolved(ResolvedSource source) {
        Objects.requireNonNull(source, "source");
        return new CoverageScope(source.manifest(), source.documents().stream().map(ResolvedDocument::path).toList(),
                Optional.of(source.unreferencedFiles().stream().map(SourceFileEntry::path).toList()), List.of());
    }

    public boolean established() { return unreferencedDocuments.isPresent(); }

    private static List<SourcePath> sortedUnique(List<SourcePath> paths) {
        var copy = List.copyOf(paths);
        if (new HashSet<>(copy).size() != copy.size()) {
            throw new IllegalArgumentException("Duplicate document path");
        }
        return copy.stream().sorted(Comparator.comparing(SourcePath::value)).toList();
    }
}
