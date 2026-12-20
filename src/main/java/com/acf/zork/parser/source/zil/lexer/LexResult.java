package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import java.util.List;

/**
 * An immutable snapshot of lexical analysis results.
 * Tokens retain source order and terminate with exactly one EOF.
 * Diagnostics retain emission order, even when errors occur.
 */
public record LexResult(List<Token> tokens, List<Diagnostic> diagnostics) {
    public LexResult {
        tokens = List.copyOf(tokens);
        diagnostics = List.copyOf(diagnostics);

        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("Token stream must contain EOF");
        }
        if (tokens.getLast().type() != TokenType.EOF) {
            throw new IllegalArgumentException("Token stream must end with EOF");
        }
        for (int i = 0; i < tokens.size() - 1; i++) {
            if (tokens.get(i).type() == TokenType.EOF) {
                throw new IllegalArgumentException(
                        "EOF must appear only at the end of the token stream");
            }
        }
    }

    public boolean hasErrors() {
        return diagnostics.stream()
                .anyMatch(diagnostic -> diagnostic.severity() == DiagnosticSeverity.ERROR);
    }
}
