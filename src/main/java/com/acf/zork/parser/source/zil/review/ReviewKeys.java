package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.*;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnostic;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Versioned length-delimited typed coordinates. No diagnostic prose, list
 * insertion index, JVM hash code, absolute local path or snapshot digest. */
final class ReviewKeys {
    private ReviewKeys() {}

    static String key(String... parts) {
        var out = new StringBuilder();
        for (String part : parts) out.append(part.length()).append(':').append(part);
        return out.toString();
    }

    static String digest(String key) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            // Encode UTF-16 code units explicitly, including isolated
            // surrogates; charset replacement would make distinct keys collide.
            for (int i = 0; i < key.length(); i++) {
                char c = key.charAt(i);
                digest.update((byte) (c >>> 8));
                digest.update((byte) c);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("Java SHA-256 unavailable", impossible);
        }
    }

    static EvidenceId evidence(String key) { return new EvidenceId("e1:" + digest(key)); }
    static FindingId finding(String key, ReviewFindingKind kind) {
        return new FindingId("f1:" + digest(key(key, kind.name())));
    }

    static String origin(EvidenceSnapshot snapshot) {
        var source = snapshot.source().map(ReviewKeys::source).orElse("");
        var tool = snapshot.importer().map(t -> key(t.name(), t.version(), t.implementationRevision().value())).orElse("");
        var profile = snapshot.profile().map(p -> key(p.name(), p.version())).orElse("");
        var scope = snapshot.scope().map(s -> {
            var coordinates = new StringBuilder();
            s.manifest().files().forEach(f -> coordinates.append(key("file", f.path().value(),
                    Long.toString(f.byteLength()), f.sha256().value())));
            s.reachableDocuments().forEach(p -> coordinates.append(key("reachable", p.value())));
            s.unreferencedDocuments().ifPresent(paths -> paths.forEach(p ->
                    coordinates.append(key("unreferenced", p.value()))));
            s.unavailableRequiredDocuments().forEach(p -> coordinates.append(key("unavailable", p.value())));
            return key(Integer.toString(s.manifest().schemaVersion()), source(s.manifest().source()), Boolean.toString(s.established()),
                    coordinates.toString());
        }).orElse("");
        return digest(key(source, tool, profile, scope));
    }

    private static String source(ZilParseRequest source) {
        var definitions = new StringBuilder();
        source.buildOptions().definitions().forEach((k, v) -> definitions.append(key(k, v)));
        return key(source.sourceRevision().repository(), source.sourceRevision().revision().value(),
                Integer.toString(source.release()), source.serial(), source.entryPath().value(),
                source.encoding().name(), definitions.toString());
    }

    static String span(SourceSpan span) {
        var a = span.start();
        var b = span.end();
        return key(span.sourcePath().value(), Integer.toString(a.offset()), Integer.toString(b.offset()),
                Integer.toString(a.line()), Integer.toString(a.column()),
                Integer.toString(b.line()), Integer.toString(b.column()));
    }

    static String obligation(CoverageObligationId id) {
        var location = switch (id.location()) {
            case CoverageLocation.SourceOccurrenceLocation occurrence ->
                    key("occurrence", Integer.toString(occurrence.provenance().expressionIndex()),
                            span(occurrence.provenance().span()));
            case CoverageLocation.PrerequisiteLocation prerequisite ->
                    key("prerequisite", prerequisite.stage().name(),
                            prerequisite.sourcePath().map(p -> p.value()).orElse(""));
        };
        return key("obligation", id.kind().contractId(), id.role(), location);
    }

    static String diagnostic(SourceDiagnostic diagnostic) {
        String detail = switch (diagnostic) {
            case Diagnostic d -> key("lexical", d.code().name());
            case SyntaxDiagnostic d -> key("structural", d.code().name(), d.relatedSpan().map(ReviewKeys::span).orElse(""));
            case IncludeDiagnostic d -> {
                var witness = new StringBuilder();
                d.cycle().ifPresent(c -> c.occurrences().forEach(o -> witness.append(key(
                        Integer.toString(o.expressionIndex()), span(o.directiveSpan()), span(o.targetSpan()),
                        o.targetPath().value(), o.loadMode().name(), o.modeSpan().map(ReviewKeys::span).orElse("")))));
                yield key("dependency", d.code().name(), d.missingTarget().map(p -> p.value()).orElse(""), witness.toString());
            }
            case SemanticDiagnostic d -> key("semantic", d.code().name());
            default -> throw new IllegalArgumentException("Unrecognized immutable upstream diagnostic");
        };
        return key("diagnostic", span(diagnostic.span()), detail);
    }
}
