package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;

import java.util.Objects;

/** Immutable text decoded from the exact bytes verified against one manifest entry. */
public final class VerifiedSourceFile {
    private final SourceFileEntry entry;
    private final String text;

    // Only the verification package can create verified evidence.
    VerifiedSourceFile(SourceFileEntry entry, String text) {
        this.entry = Objects.requireNonNull(entry, "entry");
        this.text = Objects.requireNonNull(text, "text");
    }

    public SourceFileEntry entry() {
        return entry;
    }

    public SourcePath path() {
        return entry.path();
    }

    public String text() {
        return text;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof VerifiedSourceFile file
                && entry.equals(file.entry) && text.equals(file.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entry, text);
    }

    @Override
    public String toString() {
        return "VerifiedSourceFile[entry=" + entry + "]";
    }
}
