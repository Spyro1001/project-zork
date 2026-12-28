package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SymbolEligibility.*;

class DeclarationIdentifierTest {
    @TempDir Path root;

    static Stream<Arguments> spellings() {
        return Stream.of("A", "a", "A-1", "A.B", "A_B", "A+1", "-A", "I", "i")
                .map(name -> Arguments.of(name, ORDINARY));
    }

    static Stream<Arguments> reviewSpellings() {
        return Stream.of("A!-B", "A!-", "!-B", "A!-B!-C", "A\\ B", "A\\<B", "A\\\\B", "\\A", "A\\!-B")
                .map(name -> Arguments.of(name, REVIEW_REQUIRED));
    }

    @ParameterizedTest @MethodSource({"spellings","reviewSpellings"})
    void exactSymbolEligibility(String name, SymbolEligibility expected) throws Exception {
        var text = "<OBJECT " + name + ">";
        var src = source(root, Map.of("test.zil", text));
        var result = new DeclarationPass().analyze(src);
        assertTrue(result.successful());
        var declaration = result.declarations().getFirst();
        var symbol = declaration.symbols().getFirst();
        assertEquals(name, symbol.name().value());
        assertEquals(expected, symbol.eligibility());
        assertSame(declaration.sourceNode().children().get(1),symbol.sourceNode());
        assertEquals(name,text.substring(symbol.provenance().span().start().offset(),symbol.provenance().span().end().offset()));
        assertEquals(expected == ORDINARY ? List.of(symbol) : List.of(),
                result.symbolIndex().orElseThrow().lookup(key(SymbolDomain.ENTITY,name)));
        if (expected == REVIEW_REQUIRED) {
            assertEquals(1,result.semanticDiagnostics().size());
            var diagnostic = result.semanticDiagnostics().getFirst();
            assertEquals(SemanticDiagnosticCode.UNSUPPORTED_IDENTIFIER,diagnostic.code());
            assertEquals(symbol.provenance().span(),diagnostic.span());
        } else assertTrue(result.semanticDiagnostics().isEmpty());
    }

    @Test void mixedDirectionMembersAndDuplicates() throws Exception {
        var result = new DeclarationPass().analyze(source(root, Map.of("test.zil",
                "<DIRECTIONS A A!-B A A!-B>")));
        var symbols = result.declarations().getFirst().symbols();
        assertEquals(List.of(ORDINARY, REVIEW_REQUIRED, ORDINARY, REVIEW_REQUIRED),
                symbols.stream().map(DeclaredSymbol::eligibility).toList());
        assertEquals(List.of(symbols.get(0),symbols.get(2)),result.symbolIndex().orElseThrow().lookup(key(SymbolDomain.DIRECTION,"A")));
        assertTrue(result.symbolIndex().orElseThrow().lookup(key(SymbolDomain.DIRECTION,"A!-B")).isEmpty());
        assertEquals(List.of(SemanticDiagnosticCode.UNSUPPORTED_IDENTIFIER,SemanticDiagnosticCode.DUPLICATE_DECLARATION,
                SemanticDiagnosticCode.UNSUPPORTED_IDENTIFIER),result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

    @Test void invalidRoutineReportsIdentifierReviewBeforeStructuralError() throws Exception {
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil","<ROUTINE A!-B 42>")));
        assertFalse(result.successful());
        assertEquals(1,result.unacceptedCandidates().size());
        assertEquals(List.of(SemanticDiagnosticCode.UNSUPPORTED_IDENTIFIER,SemanticDiagnosticCode.INVALID_DECLARATION),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

    @Test void malformedDirectionsReportsTypeErrorBeforeAnyIdentifierReview() throws Exception {
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil","<DIRECTIONS A!-B 42 C>")));
        assertFalse(result.successful());
        assertTrue(result.declarations().isEmpty());
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(SemanticDiagnosticCode.INVALID_DECLARATION,result.semanticDiagnostics().getFirst().code());
    }
}
