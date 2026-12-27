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

/** Invocation-local structural recognition and delimiter-aware recovery. */
final class RecursiveDescentParser {
    // One shared budget for compounds and individual reader marker tokens.
    static final int MAX_NESTING_DEPTH = 128;

    private final ParseSession session;
    private final TokenCursor cursor;
    private final Set<SourceSpan> diagnosedUnknowns = new HashSet<>();
    // Two delimiter families suffice for constant-time ancestor ownership.
    private int activeForms;
    private int activeLists;
    private boolean aborted;

    RecursiveDescentParser(ParseSession session) {
        this.session = session;
        this.cursor = session.cursor();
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
        // EOF remains unconsumed. Never publish any repaired or partial tree.
        var document = session.hasErrors() ? Optional.<SyntaxDocument>empty()
                : Optional.of(new SyntaxDocument(expressions, cursor.peek()));
        return session.finish(document);
    }

    /** Each invocation consumes at least one token, even if it cannot return a node. */
    private Optional<SyntaxNode> parseExpression(int depth) {
        int before = cursor.position();
        Optional<SyntaxNode> expression = switch (cursor.peek().type()) {
            case COMMA, DOT, QUOTE, SEMICOLON, EXCLAMATION, PERCENT, HASH -> parseReaders(depth);
            default -> parseTerminal(depth);
        };
        requireProgress(before);
        return expression;
    }

    private sealed interface PendingReader permits PendingPrefix, PendingTyped {
        Token marker();
        SyntaxNode wrap(SyntaxNode operand);
    }

    private record PendingPrefix(Token marker) implements PendingReader {
        @Override public SyntaxNode wrap(SyntaxNode operand) {
            return new PrefixNode(marker, operand);
        }
    }

    private record PendingTyped(Token marker, Token designator) implements PendingReader {
        @Override public SyntaxNode wrap(SyntaxNode operand) {
            return new TypedNode(marker, designator, operand);
        }
    }

    /** Collect reader wrappers horizontally, then bind one complete terminal expression. */
    private Optional<SyntaxNode> parseReaders(int depth) {
        List<PendingReader> readers = new ArrayList<>();
        while (cursor.check(TokenType.HASH) || SyntaxInvariants.isUnaryPrefix(cursor.peek().type())) {
            Token marker = cursor.peek();
            if (depth >= MAX_NESTING_DEPTH) {
                abortDepth(marker);
                return Optional.empty();
            }
            if (marker.type() == TokenType.EXCLAMATION && !isSegmentStart(marker)) {
                unsupported(marker, "Unsupported exclamation reader context");
                return Optional.empty();
            }
            if (marker.type() == TokenType.SEMICOLON && !readers.isEmpty()) {
                // Comment elimination could change a pending reader's operand.
                unsupported(marker, "Suppression inside a pending reader prefix is not supported");
                return Optional.empty();
            }
            cursor.advance();
            if (marker.type() == TokenType.HASH) {
                Token designator = cursor.peek();
                if (isCloser(designator.type()) || designator.type() == TokenType.EOF) {
                    reportRelated(SyntaxDiagnosticCode.MISSING_TYPE_DESIGNATOR,
                            "Expected a symbol type designator after hash", designator, marker);
                    return Optional.empty();
                }
                if (designator.type() == TokenType.UNKNOWN) {
                    // Reuse the existing lexical-recovery policy without a duplicate finding.
                    parseTerminal(depth);
                    return Optional.empty();
                }
                if (designator.type() != TokenType.SYMBOL) {
                    reportRelated(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX,
                            "Unsupported type designator category: " + designator.type(), designator, marker);
                    // Hash was consumed; preserve lookahead for diagnostic-only synchronization.
                    return Optional.empty();
                }
                readers.add(new PendingTyped(marker, cursor.advance()));
            } else {
                readers.add(new PendingPrefix(marker));
            }
            depth++;
        }

        Token boundary = cursor.peek();
        if (isCloser(boundary.type()) || boundary.type() == TokenType.EOF) {
            PendingReader pending = readers.getLast();
            if (pending instanceof PendingTyped) {
                reportRelated(SyntaxDiagnosticCode.MISSING_TYPED_OPERAND,
                        "Expected an expression after type designator", boundary, pending.marker());
            } else {
                reportRelated(SyntaxDiagnosticCode.MISSING_PREFIX_OPERAND,
                        "Expected an expression after reader prefix " + pending.marker().lexeme(),
                        boundary, pending.marker());
            }
            // The current sequence owns its closer/EOF. Do not consume it here.
            return Optional.empty();
        }

        var terminal = parseTerminal(depth);
        if (terminal.isEmpty()) {
            // Its own failure is sufficient; no cascading missing-operand errors.
            return Optional.empty();
        }
        SyntaxNode operand = terminal.orElseThrow();
        for (int i = readers.size() - 1; i >= 0; i--) {
            operand = readers.get(i).wrap(operand);
        }
        return Optional.of(operand);
    }

    private boolean isSegmentStart(Token marker) {
        Token next = cursor.peek(1);
        return SyntaxInvariants.isSegmentOperandStart(next.type())
                && marker.span().end().equals(next.span().start());
    }

    private Optional<SyntaxNode> parseTerminal(int depth) {
        Token token = cursor.peek();
        return switch (token.type()) {
            case SYMBOL, INTEGER, STRING, CHARACTER -> Optional.of(new AtomNode(cursor.advance()));
            case FORM_OPEN, LIST_OPEN -> {
                if (depth >= MAX_NESTING_DEPTH) {
                    abortDepth(token);
                    yield Optional.empty();
                }
                yield parseCompound(depth + 1);
            }
            case FORM_CLOSE, LIST_CLOSE -> {
                // Compound sequences intercept these before parsing a child.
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
            case COMMA, DOT, QUOTE, SEMICOLON, EXCLAMATION, PERCENT, HASH, EOF ->
                    throw new IllegalStateException("Not a terminal expression: " + token.type());
        };
    }

    private Optional<SyntaxNode> parseCompound(int depth) {
        Token opening = cursor.advance();
        boolean form = opening.type() == TokenType.FORM_OPEN;
        TokenType expected = form ? TokenType.FORM_CLOSE : TokenType.LIST_CLOSE;
        if (form) {
            activeForms++;
        } else {
            activeLists++;
        }
        try {
            return parseChildren(opening, expected, depth);
        } finally {
            if (form) {
                activeForms--;
            } else {
                activeLists--;
            }
        }
    }

    /** Iterate children; only nesting recurses. Unwind on an ancestor's closer. */
    private Optional<SyntaxNode> parseChildren(Token opening, TokenType expected, int depth) {
        List<SyntaxNode> children = new ArrayList<>();
        boolean complete = true;
        while (!aborted) {
            Token token = cursor.peek();
            if (token.type() == expected) {
                Token closing = cursor.advance();
                if (!complete) {
                    return Optional.empty();
                }
                return Optional.of(expected == TokenType.FORM_CLOSE
                        ? new FormNode(opening, children, closing)
                        : new ListNode(opening, children, closing));
            }
            if (token.type() == TokenType.EOF) {
                reportRelated(SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER,
                        "Expected " + expected + " before EOF", token, opening);
                return Optional.empty();
            }
            if (isCloser(token.type())) {
                reportRelated(SyntaxDiagnosticCode.MISMATCHED_CLOSING_DELIMITER,
                        "Expected " + expected + " but found " + token.lexeme(), token, opening);
                if (isAncestorCloser(token.type())) {
                    // The wrong delimiter is a valid closer for an outer compound.
                    // Returning unwinds one frame; the ancestor will consume it.
                    return Optional.empty();
                }
                // No active compound owns this delimiter. Skip it; keep looking
                // for this compound's closer. Its subtree is no longer complete.
                int before = cursor.position();
                cursor.advance();
                requireProgress(before);
                complete = false;
            } else {
                var child = parseExpression(depth);
                if (child.isPresent()) {
                    children.add(child.orElseThrow());
                } else {
                    complete = false;
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isCloser(TokenType type) {
        return type == TokenType.FORM_CLOSE || type == TokenType.LIST_CLOSE;
    }

    /** Called only for a wrong closer, so a matching active frame is an ancestor. */
    private boolean isAncestorCloser(TokenType type) {
        return type == TokenType.FORM_CLOSE ? activeForms > 0 : activeLists > 0;
    }

    private void reportRelated(SyntaxDiagnosticCode code, String message, Token primary, Token related) {
        session.report(new SyntaxDiagnostic(code, message, primary.span(), Optional.of(related.span())));
    }

    /** Do not guess the unsupported construct's operand or produce a node for it.
     * Resume diagnostic-only structural recognition after the marker. */
    private void unsupported(Token token, String message) {
        session.report(new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX,
                message + ": " + token.lexeme(), token.span()));
        cursor.advance();
    }

    /** Depth exhaustion is the only fatal recovery. Drain iteratively and unwind. */
    private void abortDepth(Token token) {
        session.report(new SyntaxDiagnostic(SyntaxDiagnosticCode.NESTING_DEPTH_EXCEEDED,
                "Maximum nesting depth of " + MAX_NESTING_DEPTH + " exceeded", token.span()));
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
