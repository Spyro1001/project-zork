package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.location.*;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.completeness.CoverageProfileIdentity;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import java.security.*;
import java.util.*;
import java.util.function.Consumer;

/** Version-1 domain-separated, length-framed SHA-256 over typed fields.
 * Each string has a 32-bit big-endian UTF-16 code-unit count, then big-endian
 * code units. Optional presence and list cardinality are explicitly framed.
 * No charset substitution, locale, object toString or JSON is involved. */
final class ArtifactKeys {
    private ArtifactKeys() {}
    static String digest(String domain, Consumer<Encoder> body) {
        var e = new Encoder(); e.field(domain); body.accept(e);
        return HexFormat.of().formatHex(e.digest.digest());
    }
    static Sha256Digest buildOptions(ZilBuildOptions options) {
        Objects.requireNonNull(options);
        ArtifactValues.cap(options.definitions().size(), ArtifactModelLimits.DEFAULT.maxRecords(), ArtifactLimitException.Limit.RECORDS);
        return new Sha256Digest(digest("artifact-build-options-v1", e -> {
            e.count(options.definitions().size());
            options.definitions().forEach((key,value) -> { e.field(key); e.field(value); });
        }));
    }
    static ArtifactOriginId origin(Optional<ArtifactSourceIdentity> source, Optional<ToolIdentity> importer,
                                   Optional<CoverageProfileIdentity> profile, Optional<Sha256Digest> manifest,
                                   Optional<Sha256Digest> evidence, Optional<ArtifactScope> scope) {
        return new ArtifactOriginId("o1:" + digest("artifact-origin-v1", e -> {
            e.optional(source, e::source);
            e.optional(importer, t -> { e.field(t.name()); e.field(t.version()); e.field(t.implementationRevision().value()); });
            e.optional(profile, p -> { e.field(p.name()); e.field(p.version()); });
            e.optional(manifest, d -> e.field(d.value())); e.optional(evidence, d -> e.field(d.value()));
            e.optional(scope, e::scope);
        }));
    }
    static GraphNodeId node(ArtifactOriginId origin, GraphNode.Kind kind, ArtifactLocation location,
                            Optional<GraphNodeId> owner, Optional<String> classification) {
        return new GraphNodeId("g1n:" + digest("artifact-graph-node-v1", e -> {
            e.field(origin.value()); e.field(kind.name()); e.location(location);
            e.optional(owner, id -> e.field(id.value())); e.optional(classification, e::field);
        }));
    }
    static GraphRelationshipId relationship(ArtifactOriginId origin, GraphRelationship.Kind kind,
                                            GraphNodeId from, GraphNodeId to, ArtifactLocation location) {
        return new GraphRelationshipId("g1r:" + digest("artifact-graph-relationship-v1", e -> {
            e.field(origin.value()); e.field(kind.name()); e.field(from.value()); e.field(to.value()); e.location(location);
        }));
    }
    static GraphObservationId observation(ArtifactOriginId origin, GraphObservation.Kind kind,
                                          GraphNodeId from, Optional<GraphNodeId> to, ArtifactLocation location) {
        return new GraphObservationId("g1o:" + digest("artifact-graph-observation-v1", e -> {
            e.field(origin.value()); e.field(kind.name()); e.field(from.value());
            e.optional(to, id -> e.field(id.value())); e.location(location);
        }));
    }

    static final class Encoder {
        private final MessageDigest digest;
        private long stringUnits;
        Encoder() {
            try { digest = MessageDigest.getInstance("SHA-256"); }
            catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
        }
        void count(int n) { field(Integer.toString(n)); }
        void field(String text) {
            Objects.requireNonNull(text);
            ArtifactValues.cap(text.length(), ArtifactModelLimits.DEFAULT.maxStringUnits(), ArtifactLimitException.Limit.STRING);
            ArtifactValues.cap(text.length(), ArtifactModelLimits.DEFAULT.maxTotalStringUnits() - stringUnits,
                    ArtifactLimitException.Limit.TOTAL_STRINGS);
            stringUnits += text.length();
            int n = text.length();
            for (int i = 24; i >= 0; i -= 8) digest.update((byte)(n >>> i));
            for (int i = 0; i < n; i++) {
                char c = text.charAt(i); digest.update((byte)(c >>> 8)); digest.update((byte)c);
            }
        }
        <T> void optional(Optional<T> value, Consumer<T> write) {
            field(value.isPresent() ? "present" : "absent"); value.ifPresent(write);
        }
        <T> void sequence(List<T> values, Consumer<T> write) {
            count(values.size()); values.forEach(write);
        }
        void path(SourcePath p) { field(p.value()); }
        void position(SourcePosition p) { count(p.offset()); count(p.line()); count(p.column()); }
        void span(SourceSpan s) { path(s.sourcePath()); position(s.start()); position(s.end()); }
        void location(ArtifactLocation a) {
            switch (a) {
                case ArtifactLocation.DocumentLocation d -> { field("DOCUMENT"); path(d.document()); }
                case ArtifactLocation.SpanLocation s -> {
                    field("SOURCE_SPAN"); span(s.span());
                    field(s.expressionIndex().isPresent() ? "present" : "absent");
                    if (s.expressionIndex().isPresent()) count(s.expressionIndex().getAsInt());
                }
                case ArtifactLocation.UnavailableLocation u -> { field("UNAVAILABLE"); field(u.reason().name()); }
            }
        }
        void source(ArtifactSourceIdentity s) {
            field(s.revision().repository()); field(s.revision().revision().value());
            count(s.release()); field(s.serial()); path(s.entryPath()); field(s.encoding().name());
            field(s.buildOptionsSha256().value());
        }
        void scope(ArtifactScope s) {
            count(s.manifestSchemaVersion()); source(s.manifestSource());
            sequence(s.files(), f -> { path(f.path()); field(Long.toString(f.byteLength())); field(f.sha256().value()); });
            sequence(s.reachableDocuments(), this::path);
            optional(s.unreferencedDocuments(), p -> sequence(p, this::path));
            sequence(s.unavailableRequiredDocuments(), this::path);
        }
    }
}
