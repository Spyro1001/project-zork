package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.include.ResolvedSource;

import java.util.Objects;

/** Stateless sequential facade over the restricted, non-evaluating semantic
 * passes. Only an accepted source graph is an input; no source is acquired
 * or reparsed here. Only a complete, error-free analysis publishes a model. */
public final class StaticSemanticAnalyzer {
    public SemanticAnalysisResult analyze(ResolvedSource source) {
        return analyze(source, SemanticAnalysisLimits.DEFAULT);
    }

    public SemanticAnalysisResult analyze(ResolvedSource source, SemanticAnalysisLimits limits) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(limits, "limits");
        var budget = new SemanticBudget(limits.maxTraversalUnits(), limits.maxDiagnostics());

        var declarations = new DeclarationPass().analyze(source, limits.declarations(), budget);
        if (!declarations.successful()) {
            return new SemanticAnalysisResult.Failure(source, declarations.semanticDiagnostics());
        }

        var properties = new PropertyPass().analyze(declarations, limits.properties(), budget);
        if (!properties.successful()) {
            return new SemanticAnalysisResult.Failure(source, properties.semanticDiagnostics());
        }

        var references = new ReferencePass().analyze(properties, limits.references(), budget);
        if (!references.successful()) {
            return new SemanticAnalysisResult.Failure(source, references.semanticDiagnostics());
        }

        return new SemanticAnalysisResult.Success(new SemanticModel(source, references.declarations(),
                references.unacceptedCandidates(), references.symbolIndex().orElseThrow(),
                references.references(), references.semanticDiagnostics()));
    }
}
