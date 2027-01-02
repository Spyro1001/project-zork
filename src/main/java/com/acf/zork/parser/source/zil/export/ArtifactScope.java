package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** Original manifest metadata and observed partition, not an assertion of verification.
 * The manifest source claim remains separate from a possibly conflicting origin claim. */
public record ArtifactScope(int manifestSchemaVersion, ArtifactSourceIdentity manifestSource,
                            List<SourceFileEntry> files, List<SourcePath> reachableDocuments,
                            Optional<List<SourcePath>> unreferencedDocuments,
                            List<SourcePath> unavailableRequiredDocuments) {
    public ArtifactScope {
        require(manifestSchemaVersion == 1, "Unsupported manifest schema");
        Objects.requireNonNull(manifestSource); Objects.requireNonNull(files);
        cap(files.size(), ArtifactModelLimits.DEFAULT.maxManifestEntries(), ArtifactLimitException.Limit.MANIFEST_ENTRIES);
        require(!files.isEmpty(), "Manifest inventory is empty");
        files = sortedUnique(files, SourceFileEntry::path, Comparator.comparing(f -> f.path().value()));
        files.forEach(f -> path(f.path()));
        reachableDocuments = paths(reachableDocuments, true);
        unavailableRequiredDocuments = paths(unavailableRequiredDocuments, false);
        unreferencedDocuments = Objects.requireNonNull(unreferencedDocuments).map(p -> paths(p, false));
        var inventory = new HashSet<>(files.stream().map(SourceFileEntry::path).toList());
        var reachable = new HashSet<>(reachableDocuments);
        require(inventory.contains(manifestSource.entryPath()) && inventory.containsAll(reachable),
                "Entry and reachable documents must belong to the manifest");
        require(reachableDocuments.isEmpty() || reachableDocuments.getFirst().equals(manifestSource.entryPath()),
                "Entry must be first reachable document");
        require(Collections.disjoint(reachable, unavailableRequiredDocuments), "Unavailable document is reachable");
        if (unreferencedDocuments.isPresent()) {
            var unused = unreferencedDocuments.orElseThrow();
            require(!reachableDocuments.isEmpty() && unavailableRequiredDocuments.isEmpty()
                            && Collections.disjoint(reachable, unused),
                    "Established scope requires complete disjoint populations");
            reachable.addAll(unused);
            require(reachable.equals(inventory), "Established partition does not conserve manifest");
        }
    }
    public boolean established() { return unreferencedDocuments.isPresent(); }
    void charge(ArtifactValues.Budget b) {
        b.records(1); manifestSource.charge(b); b.manifest(files.size()); b.records(files.size());
        b.sort(files.size()); b.sort(unavailableRequiredDocuments.size());
        files.forEach(f -> { b.path(f.path()); b.string(f.sha256().value()); });
        b.links(reachableDocuments.size()); reachableDocuments.forEach(b::path);
        b.links(unavailableRequiredDocuments.size()); unavailableRequiredDocuments.forEach(b::path);
        unreferencedDocuments.ifPresent(p -> { b.links(p.size()); b.sort(p.size()); p.forEach(b::path); });
    }
}
