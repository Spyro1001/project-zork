package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import java.util.List;

/** A delimited expression with an immutable, source-ordered sequence of children. */
public sealed interface CompoundNode extends SyntaxNode permits FormNode, ListNode {
    Token opening();

    List<SyntaxNode> children();

    Token closing();

    @Override
    default SourceSpan span() {
        return SyntaxInvariants.covering(opening().span(), closing().span());
    }
}
