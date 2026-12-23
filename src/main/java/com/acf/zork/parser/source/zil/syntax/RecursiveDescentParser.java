package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Invocation-local recognition of the core LL(1) grammar. */
final class RecursiveDescentParser {
    // Depth counts enclosing compounds, not atoms or siblings.
    // Reader wrappers must count toward the same budget when added.
    static final int MAX_NESTING_DEPTH = 128;

    private final ParseSession session;
    private final TokenCursor cursor;
    private final Set<SourceSpan> diagnosedUnknowns = new HashSet<>();
    private boolean aborted;

    RecursiveDescentParser(ParseSession session) {
        this.session = session;
        this.cursor = session.cursor();
        // Index matching lexical findings once, rather than rescanning all
        // diagnostics on each recovery token. Do not silently accept a
        // caller-provided UNKNOWN without a matching lexical error.
        for (var diagnostic : session.input().diagnostics()) {
            if (diagnostic.code() == DiagnosticCode.UNKNOWN_CHARACTER) {
                diagnosedUnknowns.add(diagnostic.span());
            }
        }
    }

    ParseResult parseDocument() {
        List<SyntaxNode> expressions = new ArrayList<>();
        while (!cursor.isAtEnd()) {
            parseExpression(0).ifPresent(expressions::add);
        }
        // EOF remains unconsumed. Do not build or publish a partial document.
        var document = session.hasErrors() ? Optional.<SyntaxDocument>empty()
                : Optional.of(new SyntaxDocument(expressions, cursor.peek()));
        return session.finish(document);
    }

    /** Recognize one expression or consume an explicitly diagnosed recovery token. */
    private Optional<SyntaxNode> parseExpression(int depth) {
        int before = cursor.position();
        Token token = cursor.peek();
        Optional<SyntaxNode> expression = switch (token.type()) {
            case SYMBOL, INTEGER, STRING, CHARACTER -> Optional.of(new AtomNode(cursor.advance()));
            case FORM_OPEN, LIST_OPEN -> {
                if (depth >= MAX_NESTING_DEPTH) {
                    abort(new SyntaxDiagnostic(SyntaxDiagnosticCode.NESTING_DEPTH_EXCEEDED,
                            "Maximum nesting depth of " + MAX_NESTING_DEPTH + " exceeded", token.span()));
                    yield Optional.empty();
                }
                yield token.type() == TokenType.FORM_OPEN ? parseForm(depth + 1) : parseList(depth + 1);
            }
            case FORM_CLOSE, LIST_CLOSE -> {
                // Child sequences intercept closers before invoking this method.
                session.report(new SyntaxDiagnostic(SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER,
                        "Unexpected closing delimiter " + token.lexeme(), token.span()));
                cursor.advance();
                yield Optional.empty();
            }
            case UNKNOWN -> {
                if (!diagnosedUnknowns.contains(token.span())) {
                    session.report(new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX,
                            "Unknown token without a matching lexical finding", token.span()));
                }
                cursor.advance();
                yield Optional.empty();
            }
            case COMMA, DOT, QUOTE, EXCLAMATION, HASH, SEMICOLON, PERCENT -> {
                // Reader operands have not been implemented. Skipping only the
                // marker could misrepresent the meaning of following expressions.
                abort(new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX,
                        "Reader construct not supported by core grammar: " + token.lexeme(), token.span()));
                yield Optional.empty();
            }
            case EOF -> throw new IllegalStateException("Cannot parse EOF as an expression");
        };
        requireProgress(before);
        return expression;
    }

    private Optional<SyntaxNode> parseForm(int depth) {
        Token opening = cursor.advance();
        var children = parseChildren(opening, TokenType.FORM_CLOSE, depth);
        if (aborted) {
            return Optional.empty();
        }
        return Optional.of(new FormNode(opening, children, cursor.advance()));
    }

    private Optional<SyntaxNode> parseList(int depth) {
        Token opening = cursor.advance();
        var children = parseChildren(opening, TokenType.LIST_CLOSE, depth);
        if (aborted) {
            return Optional.empty();
        }
        return Optional.of(new ListNode(opening, children, cursor.advance()));
    }

    /** Iterate siblings, recurse only for nested expressions. Leave the matching closer to the caller. */
    private List<SyntaxNode> parseChildren(Token opening, TokenType expected, int depth) {
        List<SyntaxNode> children = new ArrayList<>();
        while (!aborted && !cursor.check(expected)) {
            Token token = cursor.peek();
            if (token.type() == TokenType.EOF) {
                abort(new SyntaxDiagnostic(SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER,
                        "Expected " + expected + " before EOF", token.span(), Optional.of(opening.span())));
            } else if (token.type() == TokenType.FORM_CLOSE || token.type() == TokenType.LIST_CLOSE) {
                abort(new SyntaxDiagnostic(SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER,
                        "Expected " + expected + " but found " + token.lexeme(),
                        token.span(), Optional.of(opening.span())));
            } else {
                parseExpression(depth).ifPresent(children::add);
            }
        }
        return children;
    }

    /**
     * Conservative 4c recovery: report the first fatal structural problem,
     * drain the rest of the stream iteratively, and unwind without constructing
     * incomplete compounds. All original tokens remain in the LexResult.
     */
    private void abort(SyntaxDiagnostic diagnostic) {
        session.report(diagnostic);
        aborted = true;
        while (!cursor.isAtEnd()) {
            int before = cursor.position();
            cursor.advance();
            requireProgress(before);
        }
    }

    private void requireProgress(int before) {
        if (cursor.position() <= before) {
            throw new IllegalStateException("Parser failed to advance at token " + before);
        }
    }
}
