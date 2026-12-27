package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.syntax.SyntaxDocument;
import com.acf.zork.parser.source.zil.verification.VerifiedSourceFile;

import java.util.Objects;

/** One accepted source document, retaining the verified entry and original parse result.
 * Construction checks local model consistency, not semantic content or source acquisition. */
public final class ResolvedDocument {
    private final SourceFileEntry entry;
    private final ParseResult parseResult;

    ResolvedDocument(VerifiedSourceFile source, ParseResult parseResult) {
        Objects.requireNonNull(source, "source");
        this.parseResult = Objects.requireNonNull(parseResult, "parseResult");
        if (parseResult.hasErrors() || parseResult.document().isEmpty()) {
            throw new IllegalArgumentException("Resolved document requires a successful parse");
        }
        this.entry = source.entry();
        requireMatchingSource(source);
    }

    void requireMatchingSource(VerifiedSourceFile source) {
        SyntaxDocument document = parseResult.document().orElseThrow();
        if (!entry.equals(source.entry()) || !document.span().sourcePath().equals(source.path())
                || document.span().length() != source.text().length()
                || document.eof() != parseResult.lexResult().tokens().getLast()) {
            throw new IllegalArgumentException("Verified file and original syntax document are inconsistent");
        }
        // The accepted lexer preserves raw token spelling. Check those exact
        // slices without allocating substrings or retaining a second source text.
        for (var token : parseResult.lexResult().tokens()) {
            if (!source.text().regionMatches(token.span().start().offset(),
                    token.lexeme(), 0, token.lexeme().length())) {
                throw new IllegalArgumentException("Token spelling differs from verified source");
            }
        }
    }

    public SourceFileEntry entry() {
        return entry;
    }

    public SourcePath path() {
        return entry.path();
    }

    public ParseResult parseResult() {
        return parseResult;
    }

    public SyntaxDocument document() {
        return parseResult.document().orElseThrow();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ResolvedDocument document
                && entry.equals(document.entry) && parseResult.equals(document.parseResult);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entry, parseResult);
    }

    @Override
    public String toString() {
        return "ResolvedDocument[path=" + path().value() + ", expressions="
                + document().expressions().size() + "]";
    }
}
