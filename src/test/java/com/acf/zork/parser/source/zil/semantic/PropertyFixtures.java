package com.acf.zork.parser.source.zil.semantic;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.List;

import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

/** Synthetic end-to-end fixtures, with expectations supplied by each test. */
final class PropertyFixtures {
    private PropertyFixtures() {}

    static DeclarationPassResult input(Path root, String text) throws IOException {
        var input = new DeclarationPass().analyze(source(root, Map.of("test.zil", text)));
        assertTrue(input.successful(), () -> input.semanticDiagnostics().toString());
        return input;
    }

    static PropertyPassResult analyze(Path root, String text) throws IOException {
        return new PropertyPass().analyze(input(root, text));
    }

    static List<PropertyOccurrence> properties(PropertyPassResult result) {
        return result.declarations().stream().flatMap(d -> d.properties().stream()).toList();
    }

    static void expect(PropertyPassResult result, PropertyRole role, PropertyDisposition disposition) {
        assertEquals(1, result.propertyCandidatesExamined());
        assertEquals(0, result.malformedProperties());
        var property = properties(result).getFirst();
        assertEquals(new PropertyClassification(role, disposition), property.classification());
        assertEquals(1, properties(result).size());
        assertEquals(property.expressions().size(), result.expressionsAnnotated());
        assertTrue(result.traversalComplete());
        assertEquals(disposition != PropertyDisposition.INVALID, result.successful());
    }
}
