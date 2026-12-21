package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import java.util.Objects;

/** A leaf retaining its original lexical classification and spelling. */
public record AtomNode(Token token) implements SyntaxNode {
    public AtomNode {
        Objects.requireNonNull(token, "token");
        if (!SyntaxInvariants.isAtomic(token.type())) {
            throw new IllegalArgumentException("Expected an atomic token, got " + token.type());
        }
    }

    @Override
    public SourceSpan span() {
        return token.span();
    }
}
