package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;

/** An angle-delimited expression. Empty forms are structurally representable. */
public record FormNode(Token opening, List<SyntaxNode> children, Token closing)
        implements CompoundNode {
    public FormNode {
        children = List.copyOf(children);
        SyntaxInvariants.requireCompound(opening, TokenType.FORM_OPEN, children,
                closing, TokenType.FORM_CLOSE);
    }
}
