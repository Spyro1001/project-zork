package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import com.acf.zork.parser.source.zil.completeness.CoverageProfileIdentity;
import com.acf.zork.parser.source.zil.completeness.CoverageScope;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import java.util.Objects;
import java.util.Optional;

/** Claimed identities of one evidence population; absence is not a fabricated
 * identity. The digest is an identity value, not proof of verified bytes.
 * Computing and checking the evidence digest belongs to later processing. */
public record EvidenceSnapshot(Optional<ZilParseRequest> source, Optional<ToolIdentity> importer,
                               Optional<CoverageProfileIdentity> profile, Optional<CoverageScope> scope,
                               Optional<Sha256Digest> evidenceDigest) {
    public EvidenceSnapshot {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(importer, "importer");
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(evidenceDigest, "evidenceDigest");
    }

    public static EvidenceSnapshot of(ImportIdentity identity, CoverageProfileIdentity profile,
                                      CoverageScope scope, Sha256Digest evidenceDigest) {
        return new EvidenceSnapshot(Optional.of(identity.source()), Optional.of(identity.tool()),
                Optional.of(profile), Optional.of(scope), Optional.of(evidenceDigest));
    }

    /** Only structural availability and agreement, not acceptance or verification. */
    public boolean fullyIdentified() {
        return source.isPresent() && importer.isPresent() && profile.isPresent()
                && evidenceDigest.isPresent() && scope.filter(s -> s.established()
                && s.manifest().source().equals(source.orElseThrow())).isPresent();
    }
}
