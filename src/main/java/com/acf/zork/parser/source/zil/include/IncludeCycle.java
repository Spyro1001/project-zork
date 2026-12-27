package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.location.SourcePath;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Ordered, closed simple cycle witness; the final occurrence is the back edge.
 * A one-edge self-cycle is valid diagnostic evidence. */
public record IncludeCycle(List<IncludeOccurrence> occurrences) {
    public IncludeCycle {
        occurrences = List.copyOf(Objects.requireNonNull(occurrences, "occurrences"));
        if (occurrences.isEmpty()) {
            throw new IllegalArgumentException("Cycle witness must not be empty");
        }
        Set<SourcePath> sources = new HashSet<>();
        for (int i = 0; i < occurrences.size(); i++) {
            IncludeOccurrence current = occurrences.get(i);
            IncludeOccurrence next = occurrences.get((i + 1) % occurrences.size());
            if (!current.targetPath().equals(next.includingPath())) {
                throw new IllegalArgumentException("Cycle witness is not a closed dependency chain");
            }
            if (!sources.add(current.includingPath())) {
                throw new IllegalArgumentException("Cycle witness repeats an intermediate vertex");
            }
        }
    }

    public IncludeOccurrence closingOccurrence() {
        return occurrences.getLast();
    }
}
