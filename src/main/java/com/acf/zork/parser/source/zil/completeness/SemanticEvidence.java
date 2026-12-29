package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.semantic.DeclarationCandidate;
import com.acf.zork.parser.source.zil.semantic.PropertyOccurrence;
import com.acf.zork.parser.source.zil.semantic.ReferenceAnalysis;
import com.acf.zork.parser.source.zil.semantic.SemanticExpression;
import com.acf.zork.parser.source.zil.semantic.SourceProvenance;
import com.acf.zork.parser.source.zil.semantic.SymbolReference;
import java.util.Objects;

/** Typed, shared upstream semantic observations. No new recognition or AST is performed. */
public sealed interface SemanticEvidence permits SemanticEvidence.Declaration,
        SemanticEvidence.Property, SemanticEvidence.Expression, SemanticEvidence.ReferenceSite,
        SemanticEvidence.AnalyzedReference {
    SourceProvenance provenance();

    record Declaration(DeclarationCandidate value) implements SemanticEvidence {
        public Declaration { Objects.requireNonNull(value, "value"); }
        @Override public SourceProvenance provenance() { return value.provenance(); }
    }

    record Property(PropertyOccurrence value) implements SemanticEvidence {
        public Property { Objects.requireNonNull(value, "value"); }
        @Override public SourceProvenance provenance() { return value.provenance(); }
    }

    record Expression(SemanticExpression value) implements SemanticEvidence {
        public Expression { Objects.requireNonNull(value, "value"); }
        @Override public SourceProvenance provenance() { return value.provenance(); }
    }

    record ReferenceSite(SymbolReference value) implements SemanticEvidence {
        public ReferenceSite { Objects.requireNonNull(value, "value"); }
        @Override public SourceProvenance provenance() { return value.provenance(); }
    }

    record AnalyzedReference(ReferenceAnalysis value) implements SemanticEvidence {
        public AnalyzedReference { Objects.requireNonNull(value, "value"); }
        @Override public SourceProvenance provenance() { return value.reference().provenance(); }
    }
}
