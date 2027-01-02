package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.location.SourcePath;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

public record ArtifactHeader(ArtifactKind kind, int schemaVersion, List<ArtifactOrigin> origins) {
    public ArtifactHeader {
        Objects.requireNonNull(kind); Objects.requireNonNull(origins);
        require(schemaVersion == 1, "Unsupported artifact schema version");
        cap(origins.size(), ArtifactModelLimits.DEFAULT.maxOrigins(), ArtifactLimitException.Limit.ORIGINS);
        origins = sortedUnique(origins, ArtifactOrigin::id, Comparator.comparing(ArtifactOrigin::id));
    }
    Map<ArtifactOriginId,ArtifactOrigin> validate(ArtifactKind expected, Budget b) {
        require(kind == expected, "Artifact kind does not match payload");
        b.records(1); b.string(kind.tag()); b.origins(origins.size()); b.sort(origins.size());
        origins.forEach(o -> o.charge(b));
        return index(origins, ArtifactOrigin::id);
    }
    static ArtifactOrigin origin(Map<ArtifactOriginId,ArtifactOrigin> byId, ArtifactOriginId id, Budget b) {
        b.links(1); b.string(id.value());
        var value = byId.get(id);
        require(value != null, "Unknown artifact origin");
        return value;
    }
    static Comparator<ArtifactLocation> locationOrder(ArtifactOrigin origin) {
        return ArtifactValues.locationOrder(origin.scope().map(ArtifactScope::reachableDocuments).orElse(List.of()));
    }
}
