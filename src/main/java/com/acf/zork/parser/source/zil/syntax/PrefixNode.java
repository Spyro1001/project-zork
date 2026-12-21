package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import java.util.Objects;

/**
 * A supported reader marker followed by one expression. This is a structural
 * representation only: even a suppressed operand remains present in the tree.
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
        SyntaxInvariants.requireBefore(prefix.span(), SyntaxInvariants.leadingSpan(operand));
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
