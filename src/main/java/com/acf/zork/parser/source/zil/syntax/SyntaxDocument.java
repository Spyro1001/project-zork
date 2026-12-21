package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;

/** The ordered expressions of one source file and its original EOF token. */
public record SyntaxDocument(List<SyntaxNode> expressions, Token eof) {
    private static final SourcePosition ORIGIN = new SourcePosition(0, 1, 1);

    public SyntaxDocument {
        expressions = List.copyOf(expressions);
        SyntaxInvariants.requireType(eof, TokenType.EOF);
        SourceSpan origin = new SourceSpan(eof.span().sourcePath(), ORIGIN, ORIGIN);
        SyntaxInvariants.requireOrdered(origin, expressions, eof.span());
    }

    /** Full decoded-source extent, including leading and trailing whitespace. */
    public SourceSpan span() {
        return new SourceSpan(eof.span().sourcePath(), ORIGIN, eof.span().end());
    }
}
