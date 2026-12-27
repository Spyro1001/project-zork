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
            // Node vocabulary only; the parser checks reader context and never evaluates it.
            case COMMA, DOT, QUOTE, SEMICOLON, EXCLAMATION, PERCENT -> true;
            default -> false;
        };
    }

    /** Segment notation uses one logical marker made of adjacent characters. */
    static boolean isSegmentOperandStart(TokenType type) {
        return switch (type) {
            case FORM_OPEN, COMMA, DOT -> true;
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

    /** Find the terminal expression without recursive calls across reader wrappers. */
    static SourceSpan terminalSpan(SyntaxNode node) {
        SyntaxNode terminal = node;
        while (true) {
            switch (terminal) {
                case PrefixNode prefix -> terminal = prefix.operand();
                case TypedNode typed -> terminal = typed.operand();
                default -> { return terminal.span(); }
            }
        }
    }

    /** Get the first token in O(1), even for a nested prefix. */
    static Token leadingToken(SyntaxNode node) {
        return switch (node) {
            case AtomNode atom -> atom.token();
            case CompoundNode compound -> compound.opening();
            case PrefixNode prefix -> prefix.prefix();
            case TypedNode typed -> typed.marker();
        };
    }
}
