package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable result of structural analysis of a single lexical stream.
 * A document is present exactly when neither stage reports errors. Retaining
 * the LexResult allows diagnostic provenance and later token conservation checks
 * even when no document is available. Successful parsing is not semantic
 * validation or certification of the source revision.
 */
public record ParseResult(LexResult lexResult, Optional<SyntaxDocument> document,
                          List<SyntaxDiagnostic> syntaxDiagnostics) {
    public ParseResult {
        Objects.requireNonNull(lexResult, "lexResult");
        Objects.requireNonNull(document, "document");
        syntaxDiagnostics = List.copyOf(syntaxDiagnostics);
        SourceSpan extent = TokenStreamInvariants.requireValid(lexResult);
        for (var diagnostic : syntaxDiagnostics) {
            requireDiagnosticWithin(extent, diagnostic);
        }

        boolean errors = lexResult.hasErrors() || containsErrors(syntaxDiagnostics);
        if (errors == document.isPresent()) {
            throw new IllegalArgumentException("Document must be present exactly when no errors exist");
        }
        if (document.isPresent() && !lexResult.tokens().getLast().equals(document.get().eof())) {
            throw new IllegalArgumentException("Document EOF must match lexical EOF");
        }
    }

    public boolean hasLexicalErrors() {
        return lexResult.hasErrors();
    }

    public boolean hasSyntaxErrors() {
        return containsErrors(syntaxDiagnostics);
    }

    public boolean hasErrors() {
        return hasLexicalErrors() || hasSyntaxErrors();
    }

    /**
     * Immutable consolidated view in ascending start and end offset order.
     * Equal primary spans retain lexical-before-syntax stage precedence and
     * original emission order within each stage, via a stable sort.
     */
    public List<SourceDiagnostic> diagnostics() {
        List<SourceDiagnostic> combined = new ArrayList<>(lexResult.diagnostics());
        combined.addAll(syntaxDiagnostics);
        combined.sort(Comparator
                .comparingInt((SourceDiagnostic diagnostic) -> diagnostic.span().start().offset())
                .thenComparingInt(diagnostic -> diagnostic.span().end().offset()));
        return List.copyOf(combined);
    }

    static boolean containsErrors(List<SyntaxDiagnostic> diagnostics) {
        return diagnostics.stream()
                .anyMatch(diagnostic -> diagnostic.severity() == DiagnosticSeverity.ERROR);
    }

    static void requireDiagnosticWithin(SourceSpan extent, SyntaxDiagnostic diagnostic) {
        Objects.requireNonNull(diagnostic, "diagnostic");
        TokenStreamInvariants.requireWithin(extent, diagnostic.span());
        diagnostic.relatedSpan().ifPresent(span -> TokenStreamInvariants.requireWithin(extent, span));
    }
}
