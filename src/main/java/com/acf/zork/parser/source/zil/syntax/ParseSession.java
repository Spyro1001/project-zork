package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Mutable, invocation-local working state for the future stateless Parser.
 * Grammar, recursion guard and source-level recovery are implemented in
 * Tasks 4c and 4d; this class never pretends to parse unexamined input.
 */
final class ParseSession {
    private final LexResult input;
    private final TokenCursor cursor;
    private final List<SyntaxDiagnostic> diagnostics = new ArrayList<>();

    ParseSession(LexResult input) {
        cursor = new TokenCursor(input);
        this.input = input;
    }

    TokenCursor cursor() {
        return cursor;
    }

    void report(SyntaxDiagnostic diagnostic) {
        ParseResult.requireDiagnosticWithin(cursor.extent(), diagnostic);
        diagnostics.add(diagnostic);
    }

    boolean hasErrors() {
        return input.hasErrors() || ParseResult.containsErrors(diagnostics);
    }

    /**
     * Complete analysis only after reaching the terminal EOF. A grammar may
     * construct a candidate document during recovery, but it is never published
     * if either stage reports errors. Clean analysis requires a complete document.
     */
    ParseResult finish(Optional<SyntaxDocument> candidate) {
        Objects.requireNonNull(candidate, "candidate");
        if (!cursor.isAtEnd()) {
            throw new IllegalStateException("Cannot finish before reaching EOF");
        }
        return new ParseResult(input, hasErrors() ? Optional.empty() : candidate, diagnostics);
    }
}
