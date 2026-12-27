package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.location.SourcePath;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** Pure mapping of a raw string token into the declared entry-point namespace. */
final class IncludeTargetMapper {
    private IncludeTargetMapper() {}

    static Optional<SourcePath> map(SourcePath entryPath, String raw) {
        Objects.requireNonNull(entryPath, "entryPath");
        Objects.requireNonNull(raw, "raw");
        int end = raw.length() - 1;
        if (end < 2 || raw.charAt(0) != '"' || raw.charAt(end) != '"'
                || !asciiAlphanumeric(raw.charAt(1))) {
            return Optional.empty();
        }
        for (int i = 2; i < end; i++) {
            char c = raw.charAt(i);
            if (!asciiAlphanumeric(c) && c != '-' && c != '_') {
                return Optional.empty();
            }
        }
        String entry = entryPath.value();
        String namespace = entry.substring(0, entry.lastIndexOf('/') + 1);
        return Optional.of(new SourcePath(namespace + raw.substring(1, end).toLowerCase(Locale.ROOT) + ".zil"));
    }

    private static boolean asciiAlphanumeric(char c) {
        return c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9';
    }
}
