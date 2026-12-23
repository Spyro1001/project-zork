package com.acf.zork.parser.source.zil.syntax;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.*;
import static org.junit.jupiter.api.Assertions.*;

class ParseResultImmutabilityTest {
    @Test
    void snapshotsSyntaxListWithoutReorderingOrDeduplication() {
        var first = syntax("first", 2, 3);
        var second = syntax("second", 0, 1);
        var diagnostics = new ArrayList<>(List.of(first, second, first));
        var result = new ParseResult(input("ABC"), Optional.empty(), diagnostics);
        diagnostics.clear();
        assertEquals(List.of(first, second, first), result.syntaxDiagnostics());
        assertSame(first, result.syntaxDiagnostics().getFirst());
    }

    @Test
    void rejectsMutationOfSyntaxDiagnostics() {
        var result = new ParseResult(input("A"), Optional.empty(), List.of(syntax("one", 0, 1)));
        assertThrows(UnsupportedOperationException.class,
                () -> result.syntaxDiagnostics().add(syntax("two", 0, 1)));
        assertThrows(UnsupportedOperationException.class, () -> result.syntaxDiagnostics().clear());
    }

    @Test
    void rejectsMutationOfConsolidatedView() {
        var result = new ParseResult(input("["), Optional.empty(), List.of(syntax("unsupported", 0, 1)));
        assertThrows(UnsupportedOperationException.class, () -> result.diagnostics().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> result.diagnostics().set(0, syntax("replace", 0, 1)));
    }

    @Test
    void retainsLexResultWithoutCopyingTokensOrDiagnostics() {
        var input = input("[ A");
        var result = new ParseResult(input, Optional.empty(), List.of());
        assertSame(input, result.lexResult());
        assertSame(input.tokens(), result.lexResult().tokens());
        assertSame(input.diagnostics(), result.lexResult().diagnostics());
        assertThrows(UnsupportedOperationException.class, () -> result.lexResult().tokens().clear());
    }

    @Test
    void cleanDocumentKeepsImmutableExpressionSnapshot() {
        var input = input("A");
        var expressions = new ArrayList<SyntaxNode>(List.of(new AtomNode(input.tokens().getFirst())));
        var document = new SyntaxDocument(expressions, input.tokens().getLast());
        var result = new ParseResult(input, Optional.of(document), List.of());
        expressions.clear();
        assertEquals(1, result.document().orElseThrow().expressions().size());
        assertThrows(UnsupportedOperationException.class, () -> result.document().orElseThrow().expressions().clear());
    }

    @Test
    void emptyViewIsImmutable() {
        var input = input("");
        var result = new ParseResult(input, Optional.of(emptyDocument(input)), List.of());
        assertThrows(UnsupportedOperationException.class, () -> result.diagnostics().add(syntax("new", 0, 0)));
    }
}
