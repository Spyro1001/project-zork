package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.LexResult;

/** Shared independent occurrence conservation for parser and corpus tests. */
final class ParserTreeAssertions {
    private ParserTreeAssertions() {}

    static void assertTokenIdentity(LexResult lexical, SyntaxDocument document) {
        CorpusConservationChecks.assertTokenIdentity(lexical, document);
    }
}
