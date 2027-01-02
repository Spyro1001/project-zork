package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.semantic.*;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** One observed population and an explicitly established or unestablished
 * breakdown. An independent total, not a sum inferred from a supplied list. */
public record InventoryPopulation(ArtifactOriginId origin, Key key, PopulationCount total,
                                  boolean partitionEstablished, List<Component> components) {
    public enum Kind {
        MANIFEST_FILES(AnalysisStage.SOURCE_IDENTITY), REACHABLE_DOCUMENTS(AnalysisStage.DEPENDENCY),
        UNREFERENCED_DOCUMENTS(AnalysisStage.DEPENDENCY), UNAVAILABLE_REQUIRED_DOCUMENTS(AnalysisStage.DEPENDENCY),
        ACCEPTED_DOCUMENTS(AnalysisStage.STRUCTURAL), TOP_LEVEL_EXPRESSIONS(AnalysisStage.STRUCTURAL),
        ACCEPTED_DECLARATIONS(AnalysisStage.STATIC_SEMANTIC), UNACCEPTED_CANDIDATES(AnalysisStage.STATIC_SEMANTIC),
        INTRODUCED_SYMBOLS(AnalysisStage.STATIC_SEMANTIC), PROPERTIES(AnalysisStage.STATIC_SEMANTIC),
        EXPRESSIONS(AnalysisStage.STATIC_SEMANTIC), REFERENCES(AnalysisStage.STATIC_SEMANTIC),
        COVERAGE_OBLIGATIONS(AnalysisStage.COMPLETENESS);
        private final AnalysisStage stage;
        Kind(AnalysisStage stage) { this.stage = stage; }
        public AnalysisStage stage() { return stage; }
    }
    public record Key(Kind kind, Optional<CoverageObligationKind> coverageCategory) {
        public Key {
            Objects.requireNonNull(kind); Objects.requireNonNull(coverageCategory);
            require(coverageCategory.isEmpty() || kind == Kind.COVERAGE_OBLIGATIONS, "Unexpected coverage category");
        }
        public Key(Kind kind) { this(kind, Optional.empty()); }
        String orderKey() { return kind.name() + ":" + coverageCategory.map(CoverageObligationKind::contractId).orElse(""); }
    }
    public sealed interface Facet permits DeclarationFacet, SymbolFacet, PropertyFacet,
            ExpressionFacet, ReferenceFacet, CoverageFacet {
        String orderKey();
    }
    public record DeclarationFacet(DeclarationKind kind) implements Facet {
        public DeclarationFacet { Objects.requireNonNull(kind); }
        @Override public String orderKey() { return kind.name(); }
    }
    public record SymbolFacet(SymbolDomain domain) implements Facet {
        public SymbolFacet { Objects.requireNonNull(domain); }
        @Override public String orderKey() { return domain.name(); }
    }
    public record PropertyFacet(PropertyRole role, PropertyDisposition disposition) implements Facet {
        public PropertyFacet { new PropertyClassification(role, disposition); }
        @Override public String orderKey() { return role.name() + ":" + disposition.name(); }
    }
    public record ExpressionFacet(ExpressionKind kind) implements Facet {
        public ExpressionFacet { Objects.requireNonNull(kind); }
        @Override public String orderKey() { return kind.name(); }
    }
    public enum ReferenceFacet implements Facet {
        RESOLVED, UNRESOLVED, AMBIGUOUS, REVIEW_REQUIRED;
        @Override public String orderKey() { return name(); }
    }
    public enum CoverageFacet implements Facet {
        SUPPORTED, RECOGNIZED_UNSUPPORTED, UNCLASSIFIED, OUT_OF_SCOPE, SUPPRESSED, EVIDENCE_GAP, PENDING;
        @Override public String orderKey() { return name(); }
    }
    public record Component(Facet facet, PopulationCount count) {
        public Component { Objects.requireNonNull(facet); Objects.requireNonNull(count); }
    }
    public InventoryPopulation {
        Objects.requireNonNull(origin); Objects.requireNonNull(key); Objects.requireNonNull(total);
        components = sortedUnique(components, Component::facet, Comparator.comparing(c -> c.facet().orderKey()));
        for (var c : components) require(supports(key.kind(), c.facet()), "Incompatible inventory classification");
        if (partitionEstablished) require(total instanceof PopulationCount.EstablishedCount
                && !allowedFacets(key.kind()).isEmpty() && components.stream().allMatch(c -> c.count() instanceof PopulationCount.EstablishedCount)
                && components.stream().map(Component::facet).collect(java.util.stream.Collectors.toSet())
                        .equals(allowedFacets(key.kind())), "Established partition requires all applicable established buckets");
        long remaining = total.observed().orElse(Long.MAX_VALUE);
        for (var c : components) {
            if (c.count().observed().isPresent()) {
                long n = c.count().observed().getAsLong();
                require(n <= remaining, "Inventory component counts overflow or exceed observed population");
                remaining -= n;
            }
            require(!(total instanceof PopulationCount.UnavailableCount)
                    || c.count() instanceof PopulationCount.UnavailableCount, "Unavailable total cannot claim a known breakdown");
        }
        if (partitionEstablished) require(remaining == 0, "Established inventory partition does not conserve total");
    }
    private static boolean supports(Kind kind, Facet facet) {
        return switch (kind) {
            case ACCEPTED_DECLARATIONS, UNACCEPTED_CANDIDATES -> facet instanceof DeclarationFacet;
            case INTRODUCED_SYMBOLS -> facet instanceof SymbolFacet;
            case PROPERTIES -> facet instanceof PropertyFacet;
            case EXPRESSIONS -> facet instanceof ExpressionFacet;
            case REFERENCES -> facet instanceof ReferenceFacet;
            case COVERAGE_OBLIGATIONS -> facet instanceof CoverageFacet;
            default -> false;
        };
    }
    private static Set<Facet> allowedFacets(Kind kind) {
        Set<Facet> facets = new HashSet<>();
        switch (kind) {
            case ACCEPTED_DECLARATIONS, UNACCEPTED_CANDIDATES -> {
                for (var k : DeclarationKind.values()) facets.add(new DeclarationFacet(k));
            }
            case INTRODUCED_SYMBOLS -> {
                for (var d : SymbolDomain.values()) facets.add(new SymbolFacet(d));
            }
            case PROPERTIES -> {
                for (var r : PropertyRole.values()) for (var d : PropertyDisposition.values())
                    if ((r == PropertyRole.UNCLASSIFIED) == (d == PropertyDisposition.NOT_CLASSIFIED)
                            && (r != PropertyRole.UNKNOWN || d == PropertyDisposition.REVIEW_REQUIRED)) facets.add(new PropertyFacet(r,d));
            }
            case EXPRESSIONS -> {
                for (var k : ExpressionKind.values()) facets.add(new ExpressionFacet(k));
            }
            case REFERENCES -> facets.addAll(List.of(ReferenceFacet.values()));
            case COVERAGE_OBLIGATIONS -> facets.addAll(List.of(CoverageFacet.values()));
            default -> { }
        }
        return facets;
    }
    void charge(Budget b) {
        b.records(1 + (long)components.size()); b.sort(components.size());
        b.string(key.orderKey()); components.forEach(c -> b.string(c.facet().orderKey()));
    }
}
