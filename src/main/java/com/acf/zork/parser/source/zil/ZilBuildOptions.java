package com.acf.zork.parser.source.zil;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** External definitions only. Source directives retain their original order. */
public record ZilBuildOptions(Map<String, String> definitions) {
    public ZilBuildOptions {
        definitions = Collections.unmodifiableMap(new TreeMap<>(Map.copyOf(definitions)));
    }
}
