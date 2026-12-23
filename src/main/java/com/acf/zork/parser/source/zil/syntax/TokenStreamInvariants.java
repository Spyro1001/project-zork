package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import java.util.Objects;

/** Checks caller-provided source geometry, not ZIL grammar or lexical spelling. */
final class TokenStreamInvariants {
    private static final SourcePosition ORIGIN = new SourcePosition(0, 1, 1);

    private TokenStreamInvariants() {
    }

    /**
     * LexResult already guarantees immutable, non-null tokens and a unique
     * terminal EOF. Validate the remaining structural prerequisites in O(n + d).
     * Return the full decoded-source extent inferred from EOF.
     */
    static SourceSpan requireValid(LexResult input) {
        Objects.requireNonNull(input, "input");
        var eof = input.tokens().getLast();
        var extent = new SourceSpan(eof.span().sourcePath(), ORIGIN, eof.span().end());
        var previous = new SourceSpan(extent.sourcePath(), ORIGIN, ORIGIN);
        for (var token : input.tokens()) {
            SyntaxInvariants.requireBefore(previous, token.span());
            previous = token.span();
        }
        for (var diagnostic : input.diagnostics()) {
            requireWithin(extent, diagnostic.span());
        }
        return extent;
    }

    /** Verify same-source containment and feasible coordinate gaps. */
    static void requireWithin(SourceSpan extent, SourceSpan span) {
        var start = new SourceSpan(extent.sourcePath(), extent.start(), extent.start());
        var end = new SourceSpan(extent.sourcePath(), extent.end(), extent.end());
        SyntaxInvariants.requireBefore(start, span);
        SyntaxInvariants.requireBefore(span, end);
    }
}
