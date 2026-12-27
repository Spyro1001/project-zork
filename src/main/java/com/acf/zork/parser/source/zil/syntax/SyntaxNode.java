package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourceSpan;

/** A source-preserving expression, independent of evaluation and world semantics. */
public sealed interface SyntaxNode permits AtomNode, CompoundNode, PrefixNode, TypedNode {
    SourceSpan span();
}
