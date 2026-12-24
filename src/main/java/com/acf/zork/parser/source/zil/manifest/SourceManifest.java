package com.acf.zork.parser.source.zil.manifest;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ZilParseRequest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Source evidence independent of the importer. Inventory order is not inclusion order. */
public record SourceManifest(int schemaVersion, ZilParseRequest source, List<SourceFileEntry> files) {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int MAX_FILES = 10_000;

    public SourceManifest {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported manifest schema version: " + schemaVersion);
        }
        Objects.requireNonNull(source, "source");
        var snapshot = new ArrayList<>(List.copyOf(Objects.requireNonNull(files, "files")));
        if (snapshot.isEmpty() || snapshot.size() > MAX_FILES) {
            throw new IllegalArgumentException("File inventory must contain 1 to " + MAX_FILES + " entries");
        }
        Set<SourcePath> paths = new HashSet<>();
        for (var file : snapshot) {
            if (!paths.add(file.path())) {
                throw new IllegalArgumentException("Duplicate source file path: " + file.path().value());
            }
        }
        if (!paths.contains(source.entryPath())) {
            throw new IllegalArgumentException("Entry point '" + source.entryPath().value()
                    + "' is absent from the file inventory");
        }
        snapshot.sort(Comparator.comparing(file -> file.path().value()));
        files = List.copyOf(snapshot);
    }
}
