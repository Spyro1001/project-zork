package com.acf.zork.parser.source.zil.semantic;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.source;
import static org.junit.jupiter.api.Assertions.*;

/** Synthetic reference tests use the real lexer, parser and accepted preceding passes. */
final class ReferenceFixtures {
    private ReferenceFixtures() {}

    static PropertyPassResult classified(Path root, Map<String, String> text) throws IOException {
        var first = new DeclarationPass().analyze(source(root, text));
        assertTrue(first.successful(), () -> first.semanticDiagnostics().toString());
        var result = new PropertyPass().analyze(first);
        assertTrue(result.successful(), () -> result.semanticDiagnostics().toString());
        return result;
    }

    static PropertyPassResult classified(Path root, String text) throws IOException {
        return classified(root, Map.of("test.zil", text));
    }

    static ReferencePassResult analyze(Path root, String text) throws IOException {
        return new ReferencePass().analyze(classified(root, text));
    }

    record Signature(SymbolDomain domain, String name, String disposition) {}

    static List<Signature> signatures(ReferencePassResult result) {
        return result.references().stream().map(a -> new Signature(a.reference().domain(),
                a.reference().name().map(SymbolName::value).orElse(""),
                switch (a.resolution()) {
                    case ResolvedReference ignored -> "resolved";
                    case UnresolvedReference ignored -> "unresolved";
                    case AmbiguousReference ignored -> "ambiguous";
                    case ReviewRequiredReference ignored -> "review";
                })).toList();
    }
}
