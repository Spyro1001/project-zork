package com.acf.zork.parser.source.zil.semantic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Stream;

/** Single-invocation accumulation; immutable candidate groups are frozen once. */
final class SymbolIndexBuilder {
    private final LinkedHashMap<SymbolKey, List<DeclaredSymbol>> groups = new LinkedHashMap<>();

    void add(Declaration declaration) {
        for (var symbol : declaration.symbols()) {
            if (symbol.eligibility() == SymbolEligibility.ORDINARY) {
                groups.computeIfAbsent(symbol.key(), ignored -> new ArrayList<>()).add(symbol);
            }
        }
    }

    Stream<DeclaredSymbol> duplicates() {
        return groups.values().stream().flatMap(group -> group.stream().skip(1));
    }

    SymbolIndex freeze() {
        var entries = new LinkedHashMap<SymbolKey, SymbolCandidates>();
        groups.forEach((key, group) -> entries.put(key, new SymbolCandidates(key, group)));
        return new SymbolIndex(entries);
    }
}
