package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import java.util.Objects;

/** Shared constructor checks for local structure and source boundaries. */
final class SyntaxInvariants {
    private SyntaxInvariants() {
    }

    static boolean isAtomic(TokenType type) {
        return switch (type) {
            case SYMBOL, INTEGER, STRING, CHARACTER -> true;
            default -> false;
        };
    }

    static boolean isUnaryPrefix(TokenType type) {
        return switch (type) {
            // Semicolon retains the suppressed expression for source fidelity;
            // evaluation and contextual reader grammar belong to later stages.
            case COMMA, DOT, QUOTE, SEMICOLON -> true;
            default -> false;
        };
    }

    static void requireType(Token token, TokenType expected) {
        Objects.requireNonNull(token, "token");
        if (token.type() != expected) {
            throw new IllegalArgumentException("Expected " + expected + ", got " + token.type());
        }
    }

    static void requireCompound(Token opening, TokenType openType,
                                List<SyntaxNode> children, Token closing, TokenType closeType) {
        requireType(opening, openType);
        requireType(closing, closeType);
        requireOrdered(opening.span(), children, closing.span());
    }

    static void requireOrdered(SourceSpan opening, List<SyntaxNode> children, SourceSpan closing) {
        SourceSpan previous = opening;
        for (SyntaxNode child : children) {
            SourceSpan current = child.span();
            requireBefore(previous, current);
            previous = current;
        }
        requireBefore(previous, closing);
    }

    /**
     * Requires compatible source identity, non-overlapping order and feasible
     * line/column progression, including agreement at a shared boundary.
     * Whitespace gaps are allowed; token conservation is a separate parser obligation.
     */
    static void requireBefore(SourceSpan earlier, SourceSpan later) {
        requireSameSource(earlier, later);
        // Reuse the existing half-open interval coordinate invariant for the gap.
        new SourceSpan(earlier.sourcePath(), earlier.end(), later.start());
    }

    static SourceSpan covering(SourceSpan first, SourceSpan last) {
        requireSameSource(first, last);
        return new SourceSpan(first.sourcePath(), first.start(), last.end());
    }

    private static void requireSameSource(SourceSpan first, SourceSpan second) {
        if (!first.sourcePath().equals(second.sourcePath())) {
            throw new IllegalArgumentException("Syntax components must share a source path");
        }
    }

    /** Get the first token's span in O(1), even for a nested prefix. */
    static SourceSpan leadingSpan(SyntaxNode node) {
        return switch (node) {
            case AtomNode atom -> atom.token().span();
            case CompoundNode compound -> compound.opening().span();
            case PrefixNode prefix -> prefix.prefix().span();
        };
    }
}
