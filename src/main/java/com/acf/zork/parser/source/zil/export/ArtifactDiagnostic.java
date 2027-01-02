package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.diagnostic.*;
import com.acf.zork.parser.source.location.*;
import com.acf.zork.parser.source.zil.completeness.AnalysisStage;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode;
import com.acf.zork.parser.source.zil.verification.SourceVerificationCode;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** Typed diagnostic occurrence, without diagnostic text. Multiplicity is a
 * zero-based ordinal among indistinguishable projected occurrences. */
public record ArtifactDiagnostic(ArtifactDiagnosticId id, ArtifactOriginId origin, ArtifactLocation location,
                                 Detail detail, int multiplicity) {
    public sealed interface Detail permits Lexical, Structural, Dependency, Semantic, Verification {
        AnalysisStage stage();
        String code();
        Optional<DiagnosticSeverity> severity();
    }
    public record Lexical(DiagnosticCode type) implements Detail {
        public Lexical { Objects.requireNonNull(type); }
        @Override public AnalysisStage stage() { return AnalysisStage.LEXICAL; }
        @Override public String code() { return type.name(); }
        @Override public Optional<DiagnosticSeverity> severity() { return Optional.of(type.severity()); }
    }
    public record Structural(SyntaxDiagnosticCode type, Optional<SourceSpan> relatedSpan) implements Detail {
        public Structural { Objects.requireNonNull(type); Objects.requireNonNull(relatedSpan).ifPresent(ArtifactValues::span); }
        @Override public AnalysisStage stage() { return AnalysisStage.STRUCTURAL; }
        @Override public String code() { return type.name(); }
        @Override public Optional<DiagnosticSeverity> severity() { return Optional.of(type.severity()); }
    }
    public record Dependency(IncludeDiagnosticCode type, Optional<SourcePath> missingTarget,
                             Optional<IncludeCycle> cycle) implements Detail {
        public Dependency {
            Objects.requireNonNull(type);
            Objects.requireNonNull(missingTarget).ifPresent(ArtifactValues::path);
            Objects.requireNonNull(cycle);
            require((type == IncludeDiagnosticCode.INCLUDE_TARGET_NOT_FOUND) == missingTarget.isPresent()
                    && (type == IncludeDiagnosticCode.INCLUDE_CYCLE) == cycle.isPresent(), "Dependency diagnostic payload differs from code");
            cycle.ifPresent(c -> {
                cap(c.occurrences().size(), ArtifactModelLimits.DEFAULT.maxRecords(), ArtifactLimitException.Limit.RECORDS);
                for (var o : c.occurrences()) {
                    span(o.directiveSpan()); span(o.targetSpan()); path(o.targetPath()); o.modeSpan().ifPresent(ArtifactValues::span);
                }
            });
        }
        @Override public AnalysisStage stage() { return AnalysisStage.DEPENDENCY; }
        @Override public String code() { return type.name(); }
        @Override public Optional<DiagnosticSeverity> severity() { return Optional.of(type.severity()); }
    }
    public record Semantic(SemanticDiagnosticCode type) implements Detail {
        public Semantic { Objects.requireNonNull(type); }
        @Override public AnalysisStage stage() { return AnalysisStage.STATIC_SEMANTIC; }
        @Override public String code() { return type.name(); }
        @Override public Optional<DiagnosticSeverity> severity() { return Optional.of(type.severity()); }
    }
    public record Verification(SourceVerificationCode type) implements Detail {
        public Verification { Objects.requireNonNull(type); }
        @Override public AnalysisStage stage() { return AnalysisStage.SOURCE_IDENTITY; }
        @Override public String code() { return type.name(); }
        @Override public Optional<DiagnosticSeverity> severity() { return Optional.empty(); }
    }
    public ArtifactDiagnostic {
        Objects.requireNonNull(id); Objects.requireNonNull(origin); Objects.requireNonNull(location); Objects.requireNonNull(detail);
        require(multiplicity >= 0, "Negative diagnostic multiplicity");
        if (detail instanceof Verification v) {
            require(v.type().rootScoped() ? location instanceof ArtifactLocation.UnavailableLocation u
                    && u.reason() == ArtifactLocation.UnavailableReason.ROOT_SCOPE
                    : location instanceof ArtifactLocation.DocumentLocation, "Incorrect verification diagnostic scope");
        } else {
            require(location instanceof ArtifactLocation.SpanLocation, "Stage diagnostic requires original span");
            var span = ((ArtifactLocation.SpanLocation)location).span();
            if (detail instanceof Structural s) s.relatedSpan().ifPresent(r ->
                    require(r.sourcePath().equals(span.sourcePath()), "Related diagnostic span differs in source"));
            if (detail instanceof Dependency d) d.cycle().ifPresent(c ->
                    require(c.closingOccurrence().directiveSpan().equals(span), "Cycle must locate closing occurrence"));
        }
        require(id.equals(identity(origin,location,detail,multiplicity)), "Diagnostic identity mismatch");
    }
    public static ArtifactDiagnostic of(ArtifactOriginId origin, ArtifactLocation location, Detail detail, int multiplicity) {
        return new ArtifactDiagnostic(identity(origin, location, detail, multiplicity),origin,location,detail,multiplicity);
    }
    private static ArtifactDiagnosticId identity(ArtifactOriginId origin, ArtifactLocation location, Detail detail, int multiplicity) {
        return new ArtifactDiagnosticId("d1:" + ArtifactKeys.digest("artifact-diagnostic-v1", e -> {
            encode(e,origin,location,detail); e.count(multiplicity);
        }));
    }
    private static void encode(ArtifactKeys.Encoder e, ArtifactOriginId origin, ArtifactLocation location, Detail detail) {
        e.field(origin.value()); e.location(location); e.field(detail.stage().name()); e.field(detail.code());
        e.optional(detail.severity(), s -> e.field(s.name()));
        if (detail instanceof Structural s) e.optional(s.relatedSpan(), e::span);
        if (detail instanceof Dependency d) {
            e.optional(d.missingTarget(), e::path);
            e.optional(d.cycle(), c -> e.sequence(c.occurrences(), o -> {
                e.count(o.expressionIndex()); e.span(o.directiveSpan()); e.span(o.targetSpan());
                e.path(o.targetPath()); e.field(o.loadMode().name()); e.optional(o.modeSpan(), e::span);
            }));
        }
    }
    record Group(ArtifactOriginId origin, ArtifactLocation location, Detail detail) {}
    Group group() { return new Group(origin,location,detail); }
    void charge(Budget b) {
        b.records(1); b.string(id.value()); b.location(location); b.string(detail.stage().name()); b.string(detail.code());
        detail.severity().ifPresent(s -> b.string(s.name()));
        if (detail instanceof Structural s) s.relatedSpan().ifPresent(r -> { b.records(1); b.path(r.sourcePath()); });
        if (detail instanceof Dependency d) {
            d.missingTarget().ifPresent(b::path);
            d.cycle().ifPresent(c -> {
                b.records(c.occurrences().size());
                for (var o : c.occurrences()) {
                    b.path(o.directiveSpan().sourcePath()); b.path(o.targetSpan().sourcePath());
                    b.path(o.targetPath()); b.string(o.loadMode().name()); o.modeSpan().ifPresent(s -> b.path(s.sourcePath()));
                }
            });
        }
    }
}
