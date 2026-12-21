package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;

/** A parenthesis-delimited expression. Empty lists are structurally representable. */
public record ListNode(Token opening, List<SyntaxNode> children, Token closing)
        implements CompoundNode {
    public ListNode {
        children = List.copyOf(children);
        SyntaxInvariants.requireCompound(opening, TokenType.LIST_OPEN, children,
                closing, TokenType.LIST_CLOSE);
    }
}
