package com.acf.zork.parser.source.zil;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** External definitions only. Source directives retain their original order. */
public record ZilBuildOptions(Map<String, String> definitions) {
    public ZilBuildOptions {
        Objects.requireNonNull(definitions, "definitions");
        // Snapshot first, including null checks; sort independently of the caller's map order.
        var snapshot = new TreeMap<>(Map.copyOf(definitions));
        for (String key : snapshot.keySet()) {
            if (key.isBlank()) {
                throw new IllegalArgumentException("External definition names must not be blank");
            }
        }
        definitions = Collections.unmodifiableMap(snapshot);
    }
}
