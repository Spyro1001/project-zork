package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourceSpan;

import java.util.Objects;
import java.util.Optional;

/** One resolved directive occurrence, not a deduplicated source-target pair.
 * The index is zero-based in the original document's top-level expressions. */
public record IncludeOccurrence(int expressionIndex, SourceSpan directiveSpan,
                                SourceSpan targetSpan, SourcePath targetPath,
                                IncludeLoadMode loadMode, Optional<SourceSpan> modeSpan) {
    public IncludeOccurrence {
        if (expressionIndex < 0) {
            throw new IllegalArgumentException("Negative expression index");
        }
        Objects.requireNonNull(directiveSpan, "directiveSpan");
        Objects.requireNonNull(targetSpan, "targetSpan");
        Objects.requireNonNull(targetPath, "targetPath");
        Objects.requireNonNull(loadMode, "loadMode");
        Objects.requireNonNull(modeSpan, "modeSpan");
        requireInterior(directiveSpan, targetSpan);
        if ((loadMode == IncludeLoadMode.OMITTED) != modeSpan.isEmpty()) {
            throw new IllegalArgumentException("Mode span must be present exactly for an explicit mode");
        }
        if (modeSpan.isPresent()) {
            SourceSpan mode = modeSpan.get();
            requireInterior(directiveSpan, mode);
            // Also checks line/column coherence when the operands are adjacent.
            new SourceSpan(directiveSpan.sourcePath(), targetSpan.end(), mode.start());
        }
    }

    public SourcePath includingPath() {
        return directiveSpan.sourcePath();
    }

    private static void requireInterior(SourceSpan outer, SourceSpan inner) {
        if (!outer.sourcePath().equals(inner.sourcePath()) || inner.length() == 0
                || inner.start().offset() <= outer.start().offset()
                || inner.end().offset() >= outer.end().offset()) {
            throw new IllegalArgumentException("Operand span must be nonempty and interior to the same directive");
        }
        // Validate coordinates between the endpoints, not just the offsets.
        new SourceSpan(outer.sourcePath(), outer.start(), inner.start());
        new SourceSpan(outer.sourcePath(), inner.end(), outer.end());
    }
}
