package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.Objects;

/**
 * A supported reader marker followed by one expression. This is a structural
 * representation only: even a suppressed operand remains present in the tree.
 * Adjacent percent markers retain their individual tokens as nested wrappers;
 * two adjacent percent tokens are a single double-percent reader notation,
 * not a claim that two evaluations occur. A segment marker must be adjacent
 * to its form, dot, or comma operand.
 */
public record PrefixNode(Token prefix, SyntaxNode operand) implements SyntaxNode {
    public PrefixNode {
        Objects.requireNonNull(prefix, "prefix");
        Objects.requireNonNull(operand, "operand");
        if (!SyntaxInvariants.isUnaryPrefix(prefix.type())) {
            throw new IllegalArgumentException("Expected a supported unary prefix, got " + prefix.type());
        }
        // The operand has already validated its own structure. Checking only its
        // first token keeps construction constant-time, even for prefix chains.
        Token leading = SyntaxInvariants.leadingToken(operand);
        SyntaxInvariants.requireBefore(prefix.span(), leading.span());
        if (prefix.type() == TokenType.EXCLAMATION
                && (!SyntaxInvariants.isSegmentOperandStart(leading.type())
                || !prefix.span().end().equals(leading.span().start()))) {
            throw new IllegalArgumentException("Segment marker requires adjacent form, dot, or comma");
        }
    }

    @Override
    public SourceSpan span() {
        // Derive the terminal boundary without recursive span calls or a cached,
        // redundant record component. Each prefix has already checked its operand.
        SyntaxNode terminal = operand;
        while (terminal instanceof PrefixNode nested) {
            terminal = nested.operand();
        }
        return SyntaxInvariants.covering(prefix.span(), terminal.span());
    }
}
