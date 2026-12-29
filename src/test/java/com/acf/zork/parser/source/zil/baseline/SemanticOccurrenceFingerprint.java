package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.semantic.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.IdentityHashMap;

/** Regression fingerprint over ordered occurrence metadata and binding
 * identities. No literal, identifier spelling, AST, relationship list or
 * source text is published. Index groups are visited once, even when
 * thousands of references share the same ambiguous group. */
final class SemanticOccurrenceFingerprint {
    private final MessageDigest digest;

    private SemanticOccurrenceFingerprint() {
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException("SHA-256 unavailable", failure);
        }
    }

    static String of(SemanticModel model) {
        return new SemanticOccurrenceFingerprint().compute(model);
    }

    private String compute(SemanticModel model) {
        text("semantic-occurrence-metadata-v1");
        number(model.declarations().size());
        for (var declaration : model.declarations()) {
            provenance(declaration.provenance());
            text(declaration.kind().name());
            number(declaration.symbols().size());
            for (var symbol : declaration.symbols()) {
                provenance(symbol.provenance());
                text(symbol.domain().name());
                text(symbol.eligibility().name());
            }
            number(declaration.properties().size());
            for (var property : declaration.properties()) {
                provenance(property.provenance());
                text(property.classification().role().name());
                text(property.classification().disposition().name());
                number(property.expressions().size());
                for (var expression : property.expressions()) {
                    provenance(expression.provenance());
                    text(expression.kind().name());
                }
            }
        }
        number(model.unacceptedCandidates().size());
        for (var candidate : model.unacceptedCandidates()) {
            provenance(candidate.provenance());
            text(candidate.kind().name());
            text(candidate.context().name());
        }
        var ordinals = new IdentityHashMap<SymbolCandidates, Integer>();
        number(model.symbolIndex().entries().size());
        for (var group : model.symbolIndex().entries().values()) {
            ordinals.put(group, ordinals.size());
            text(group.key().domain().name());
            number(group.occurrences().size());
            for (var occurrence : group.occurrences()) provenance(occurrence.provenance());
        }
        number(model.references().size());
        for (var reference : model.references()) {
            provenance(reference.reference().provenance());
            text(reference.reference().domain().name());
            text(reference.reference().expression().kind().name());
            switch (reference.resolution()) {
                case ResolvedReference resolved -> {
                    text("RESOLVED");
                    provenance(resolved.target().provenance());
                }
                case UnresolvedReference ignored -> text("UNRESOLVED");
                case AmbiguousReference ambiguous -> {
                    text("AMBIGUOUS");
                    var ordinal = ordinals.get(ambiguous.candidates());
                    if (ordinal == null) throw new IllegalStateException("Ambiguity group missing from index");
                    number(ordinal);
                }
                case ReviewRequiredReference ignored -> text("REVIEW_REQUIRED");
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private void provenance(SourceProvenance value) {
        var span = value.span();
        text(span.sourcePath().value());
        number(value.expressionIndex());
        number(span.start().offset());
        number(span.end().offset());
    }

    private void text(String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        number(bytes.length);
        digest.update(bytes);
    }

    private void number(int value) {
        digest.update((byte) (value >>> 24));
        digest.update((byte) (value >>> 16));
        digest.update((byte) (value >>> 8));
        digest.update((byte) value);
    }
}
