package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.LexResult;

/**
 * Stateless structural parser of a single lexical stream. Each invocation
 * owns its grammar recognizer, cursor and findings. No reader evaluation or
 * semantic validation is performed.
 */
public final class Parser {
    /**
     * Recognize the supported syntax, retaining the original lexical result.
     * Malformed source produces diagnostics, not a certified partial tree.
     * Null or structurally inconsistent caller-provided streams are rejected
     * by the existing token-stream contract.
     */
    public ParseResult parse(LexResult input) {
        var session = new ParseSession(input);
        return new RecursiveDescentParser(session).parseDocument();
    }
}
