package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.completeness.CoverageProfileIdentity;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import java.util.Objects;
import java.util.Optional;

/** Identity claims and available scope; a complete descriptor is not proof of truth. */
public record ArtifactOrigin(ArtifactOriginId id, Optional<ArtifactSourceIdentity> source,
                             Optional<ToolIdentity> importer, Optional<CoverageProfileIdentity> coverageProfile,
                             Optional<Sha256Digest> manifestSha256, Optional<Sha256Digest> evidenceSha256,
                             Optional<ArtifactScope> scope) {
    public ArtifactOrigin {
        Objects.requireNonNull(id); Objects.requireNonNull(source); Objects.requireNonNull(importer);
        Objects.requireNonNull(coverageProfile); Objects.requireNonNull(manifestSha256);
        Objects.requireNonNull(evidenceSha256); Objects.requireNonNull(scope);
        importer.ifPresent(t -> ArtifactValues.text(t.version()));
        coverageProfile.ifPresent(p -> ArtifactValues.text(p.version()));
        ArtifactValues.require(id.equals(ArtifactKeys.origin(source, importer, coverageProfile,
                manifestSha256, evidenceSha256, scope)), "Origin identity differs from its typed descriptor");
    }
    public static ArtifactOrigin of(Optional<ArtifactSourceIdentity> source, Optional<ToolIdentity> importer,
                                    Optional<CoverageProfileIdentity> coverageProfile,
                                    Optional<Sha256Digest> manifestSha256, Optional<Sha256Digest> evidenceSha256,
                                    Optional<ArtifactScope> scope) {
        return new ArtifactOrigin(ArtifactKeys.origin(source, importer, coverageProfile, manifestSha256,
                evidenceSha256, scope), source, importer, coverageProfile, manifestSha256, evidenceSha256, scope);
    }
    public boolean fullyIdentified() {
        return source.isPresent() && importer.isPresent() && coverageProfile.isPresent()
                && manifestSha256.isPresent() && evidenceSha256.isPresent()
                && scope.filter(s -> s.established() && source.orElseThrow().equals(s.manifestSource())).isPresent();
    }
    void charge(ArtifactValues.Budget b) {
        b.records(1); b.string(id.value());
        source.ifPresent(s -> s.charge(b));
        importer.ifPresent(t -> { b.records(1); b.string(t.name()); b.string(t.version()); b.string(t.implementationRevision().value()); });
        coverageProfile.ifPresent(p -> { b.records(1); b.string(p.name()); b.string(p.version()); });
        manifestSha256.ifPresent(d -> b.string(d.value())); evidenceSha256.ifPresent(d -> b.string(d.value()));
        scope.ifPresent(s -> s.charge(b));
    }
}
