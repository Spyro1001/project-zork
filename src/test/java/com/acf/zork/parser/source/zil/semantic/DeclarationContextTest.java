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
import static com.acf.zork.parser.source.zil.semantic.DeclarationContext.*;

class DeclarationContextTest {
    @TempDir Path root;

    static Stream<Arguments> contexts() {
        return Stream.of(
                Arguments.of(";<ROOM A>", SUPPRESSED),
                Arguments.of("'<ROOM A>", DIRECTLY_QUOTED),
                Arguments.of("<QUOTE <ROOM A>>", DIRECTLY_QUOTED),
                Arguments.of("<;X QUOTE ;Y <ROOM A> ;Z>", DIRECTLY_QUOTED),
                Arguments.of("<COND (T <ROOM A>)>", UNSUPPORTED_NESTED),
                Arguments.of("(<ROOM A>)", UNSUPPORTED_NESTED),
                Arguments.of(",<ROOM A>", UNSUPPORTED_NESTED),
                Arguments.of(".<ROOM A>", UNSUPPORTED_NESTED),
                Arguments.of("!<ROOM A>", UNSUPPORTED_NESTED),
                Arguments.of("#TYPE <ROOM A>", UNSUPPORTED_NESTED),
                Arguments.of("<OUTER '<ROOM A>>", UNSUPPORTED_NESTED),
                Arguments.of("<OUTER <QUOTE <ROOM A>>>", UNSUPPORTED_NESTED),
                Arguments.of("<QUOTE <ROOM A> B>", UNSUPPORTED_NESTED),
                Arguments.of("<quote <ROOM A>>", UNSUPPORTED_NESTED),
                Arguments.of("'<OUTER <ROOM A>>", DIRECTLY_QUOTED),
                Arguments.of("'<OUTER ;<ROOM A>>", SUPPRESSED),
                Arguments.of(";<OUTER '<ROOM A>>", SUPPRESSED),
                Arguments.of(";<OUTER <QUOTE <ROOM A>>>", SUPPRESSED),
                Arguments.of("<OUTER ;<ROOM A>>", SUPPRESSED),
                Arguments.of("%<ROOM A>", READER_EVALUATION),
                Arguments.of("%%<ROOM A>", READER_EVALUATION),
                Arguments.of(";%<ROOM A>", READER_EVALUATION),
                Arguments.of("'%<ROOM A>", READER_EVALUATION),
                Arguments.of("<QUOTE %<ROOM A>>", READER_EVALUATION),
                Arguments.of("%<OUTER ;<ROOM A>>", READER_EVALUATION),
                Arguments.of("%<OUTER '<ROOM A>>", READER_EVALUATION),
                Arguments.of(";'<OUTER %%<ROOM A>>", READER_EVALUATION),
                Arguments.of("'#TYPE <ROOM A>", DIRECTLY_QUOTED),
                Arguments.of(";%#TYPE <ROOM A>", READER_EVALUATION),
                Arguments.of("<;X OUTER ;%<ROOM A>>", READER_EVALUATION));
    }

    @ParameterizedTest @MethodSource("contexts")
    void contextAndConservation(String text, DeclarationContext expected) throws Exception {
        var src = source(root, Map.of("test.zil", text));
        var result = new DeclarationPass().analyze(src);
        assertTrue(result.successful());
        assertTrue(result.declarations().isEmpty());
        assertEquals(1, result.candidatesExamined());
        var candidate = result.unacceptedCandidates().getFirst();
        assertEquals(expected, candidate.context());
        assertEquals(0, candidate.provenance().expressionIndex());
        assertEquals(text.indexOf("<ROOM"), candidate.provenance().span().start().offset());
        assertTrue(result.symbolIndex().orElseThrow().entries().isEmpty());
        if (expected == SUPPRESSED || expected == DIRECTLY_QUOTED) {
            assertTrue(result.semanticDiagnostics().isEmpty());
        } else {
            var diagnostic = result.semanticDiagnostics().getFirst();
            assertEquals(1, result.semanticDiagnostics().size());
            assertEquals(SemanticDiagnosticCode.UNSUPPORTED_DECLARATION_CONTEXT, diagnostic.code());
            assertEquals(candidate.provenance().span(), diagnostic.span());
        }
    }

    @ParameterizedTest @ValueSource(strings={";<ROOM>","'<ROUTINE 12>","<QUOTE <GLOBAL>>"})
    void inertMalformedCandidateDoesNotValidateHeader(String text) throws Exception {
        var result = new DeclarationPass().analyze(source(root, Map.of("test.zil",text)));
        assertTrue(result.successful());
        assertEquals(1, result.unacceptedCandidates().size());
        assertTrue(result.semanticDiagnostics().isEmpty());
    }

    @Test void malformedParentDoesNotPruneItsDescendants() throws Exception {
        var result = new DeclarationPass().analyze(source(root, Map.of("test.zil",
                "<GLOBAL <ROOM A> 1> ;<OBJECT %<CONSTANT B 7>> <ROOM C>")));
        assertFalse(result.successful());
        assertTrue(result.traversalComplete());
        assertEquals(List.of(DeclarationContext.ACTIVE_TOP_LEVEL, UNSUPPORTED_NESTED, SUPPRESSED, READER_EVALUATION),
                result.unacceptedCandidates().stream().map(DeclarationCandidate::context).toList());
        assertEquals(5, result.candidatesExamined());
        assertEquals("C", result.declarations().getFirst().symbols().getFirst().name().value());
        assertEquals(List.of(SemanticDiagnosticCode.INVALID_DECLARATION,
                SemanticDiagnosticCode.UNSUPPORTED_DECLARATION_CONTEXT,
                SemanticDiagnosticCode.UNSUPPORTED_DECLARATION_CONTEXT),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }
}
