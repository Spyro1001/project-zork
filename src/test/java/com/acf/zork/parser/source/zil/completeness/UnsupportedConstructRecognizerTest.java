package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.RecognitionFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class UnsupportedConstructRecognizerTest {
    @TempDir Path root;

    @ParameterizedTest @ValueSource(strings = {
            "", "<OBJECT SENSOR (DESC \"An instrument\")>", "<GLOBAL MEASURE 1>",
            "<CONSTANT LIMIT 3> <OBJECT SENSOR (SIZE LIMIT)>",
            "<ROUTINE CHECK (ARG) <DO-WORK .ARG>> <OBJECT SENSOR (ACTION CHECK)>",
            "<OBJECT SENSOR (ACTION 0)>",
            "<PROPDEF CALIBRATION 0> <OBJECT SENSOR (CALIBRATION 23)>",
            "<PROPDEF SAMPLE 0> <OBJECT SENSOR (SAMPLE '<COMPUTE !,X>)>"
    })
    void supportedStaticObservationsDoNotInventUnsupportedBehavior(String text) throws Exception {
        var result = recognize(root, text);
        assertTrue(result.completed());
        assertTrue(gaps(result).isEmpty(), () -> gaps(result).toString());
    }

    @ParameterizedTest @ValueSource(strings = {"<MYSTERY A>", "<mystery A>", "<>", "<(HEAD) X>"})
    void unknownActiveFormIsExplicitlyUnclassified(String text) throws Exception {
        var result = recognize(root, text);
        var findings = classified(result, ACTIVE_TOP_LEVEL_FORM, "form-role");
        assertEquals(1, findings.size());
        assertEquals(UNCLASSIFIED, findings.getFirst().disposition());
        assertEquals(0, provenance(findings.getFirst()).span().start().offset());
        assertEquals(text.length(), provenance(findings.getFirst()).span().end().offset());
    }

    @ParameterizedTest @ValueSource(strings = {"SYMBOL", "\"<OBJECT SENSOR>\"", "(OBJECT SENSOR)", "42", "#TYPE 7"})
    void nonFormResidualIsAccountedForWithoutInventingDeclaration(String text) throws Exception {
        var result = recognize(root, text);
        assertEquals(UNCLASSIFIED, classified(result, UNCLASSIFIED_ACTIVE_CONSTRUCT, "residual").getFirst().disposition());
        assertTrue(classified(result, DECLARATION_KIND_AND_CONTEXT, "header").isEmpty());
    }

    @Test void unknownPropertyAndKnownOperandAnnotationAreIndependent() throws Exception {
        var result = recognize(root, "<OBJECT SENSOR (CALIBRATION 23) (DESC \"Instrument\")>");
        var properties = classified(result, DECLARATION_PROPERTY, "role");
        assertEquals(List.of(RECOGNIZED_UNSUPPORTED, SUPPORTED),
                properties.stream().map(ObligationOutcome.Classified::disposition).toList());
        assertEquals(List.of(UNCLASSIFIED, SUPPORTED), classified(result, PROPERTY_VALUE_EXPRESSION, "property-shape")
                .stream().map(ObligationOutcome.Classified::disposition).toList());
        assertEquals(List.of(SUPPORTED, SUPPORTED), classified(result, PROPERTY_VALUE_EXPRESSION, "expression-classification")
                .stream().map(ObligationOutcome.Classified::disposition).toList());
        var evidence = properties.getFirst().evidence().getFirst();
        assertInstanceOf(SemanticEvidence.Property.class, evidence.semanticEvidence().orElseThrow());
        assertTrue(evidence.diagnostics().stream().anyMatch(d -> d instanceof SemanticDiagnostic s
                && s.code() == SemanticDiagnosticCode.UNSUPPORTED_PROPERTY_FORM));
    }

    @Test void unresolvedAndAmbiguousReferenceTargetsAreNotCoverageGaps() throws Exception {
        var result = recognize(root, "<ROUTINE CHECK ()> <ROUTINE CHECK ()> <OBJECT SENSOR (ACTION CHECK) (ACTION MISSING)>");
        assertTrue(gaps(result).isEmpty());
        var references = classified(result, SYMBOLIC_REFERENCE, "reference.ROUTINE");
        assertEquals(2, references.size());
        assertTrue(references.stream().allMatch(o -> o.disposition() == SUPPORTED));
        assertEquals(3, result.upstreamDiagnostics().size());
        assertTrue(result.upstreamDiagnostics().stream().allMatch(d -> d instanceof SemanticDiagnostic s
                && List.of(SemanticDiagnosticCode.DUPLICATE_DECLARATION, SemanticDiagnosticCode.UNRESOLVED_REFERENCE,
                SemanticDiagnosticCode.AMBIGUOUS_REFERENCE).contains(s.code())));
    }

    @Test void unsupportedReferenceAndNestedDeclarationRetainSeparateEvidenceAtSameSpan() throws Exception {
        var result = recognize(root, "<OBJECT SENSOR (ACTION <OBJECT NESTED>)>");
        var nested = classified(result, DECLARATION_KIND_AND_CONTEXT, "header").getLast();
        var reference = classified(result, SYMBOLIC_REFERENCE, "reference.ROUTINE").getFirst();
        assertEquals(RECOGNIZED_UNSUPPORTED, nested.disposition());
        assertEquals(RECOGNIZED_UNSUPPORTED, reference.disposition());
        assertEquals(nested.id().location(), reference.id().location());
        assertNotEquals(nested.id(), reference.id());
        assertEquals(3, result.upstreamDiagnostics().size());
        assertEquals(3, reference.evidence().getFirst().diagnostics().size());
        reference.evidence().getFirst().diagnostics().forEach(d ->
                assertTrue(result.upstreamDiagnostics().stream().anyMatch(original -> original == d)));
    }

    static Stream<Arguments> contexts() {
        return Stream.of(
                Arguments.of(";<OBJECT SENSOR>", SUPPRESSED),
                Arguments.of("'<OBJECT SENSOR>", OUT_OF_SCOPE),
                Arguments.of("<QUOTE <OBJECT SENSOR>>", OUT_OF_SCOPE),
                Arguments.of("<;X QUOTE ;Y <OBJECT SENSOR> ;Z>", OUT_OF_SCOPE),
                Arguments.of("<OUTER <OBJECT SENSOR>>", RECOGNIZED_UNSUPPORTED),
                Arguments.of("(<OBJECT SENSOR>)", RECOGNIZED_UNSUPPORTED),
                Arguments.of("<OUTER '<OBJECT SENSOR>>", RECOGNIZED_UNSUPPORTED),
                Arguments.of("<OUTER <QUOTE <OBJECT SENSOR>>>", RECOGNIZED_UNSUPPORTED),
                Arguments.of("<QUOTE <OBJECT SENSOR> EXTRA>", RECOGNIZED_UNSUPPORTED),
                Arguments.of("<quote <OBJECT SENSOR>>", RECOGNIZED_UNSUPPORTED),
                Arguments.of("'%<OBJECT SENSOR>", RECOGNIZED_UNSUPPORTED),
                Arguments.of(";%<OBJECT SENSOR>", RECOGNIZED_UNSUPPORTED),
                Arguments.of(";<OUTER %%<OBJECT SENSOR>>", RECOGNIZED_UNSUPPORTED),
                Arguments.of("%<OUTER ;<OBJECT SENSOR>>", RECOGNIZED_UNSUPPORTED),
                Arguments.of("#TYPE <OBJECT SENSOR>", RECOGNIZED_UNSUPPORTED),
                Arguments.of("'#TYPE <OBJECT SENSOR>", OUT_OF_SCOPE),
                Arguments.of("<ROUTINE CHECK () <OBJECT SENSOR>>", RECOGNIZED_UNSUPPORTED)
        );
    }

    @ParameterizedTest @MethodSource("contexts")
    void declarationCandidateContextIsPreserved(String text, ConstructDisposition expected) throws Exception {
        var input = success(root, text);
        var result = new UnsupportedConstructRecognizer().recognize(input);
        var candidate = input.model().unacceptedCandidates().getFirst();
        var outcomes = classified(result, DECLARATION_KIND_AND_CONTEXT, "header").stream()
                .filter(o -> provenance(o).equals(candidate.provenance())).toList();
        assertEquals(1, outcomes.size());
        assertEquals(expected, outcomes.getFirst().disposition());
        assertSame(candidate, assertInstanceOf(SemanticEvidence.Declaration.class,
                outcomes.getFirst().evidence().getFirst().semanticEvidence().orElseThrow()).value());
        assertEquals(text.indexOf("<OBJECT"), provenance(outcomes.getFirst()).span().start().offset());
    }

    @ParameterizedTest @ValueSource(strings = {"%X", "%%X", ";%X", "'%%X", "<QUOTE %X>", "<ROUTINE CHECK () %X>"})
    void percentNotationsProduceOneReaderFindingEvenInOtherwiseInertContexts(String text) throws Exception {
        var result = recognize(root, text);
        var reader = classified(result, READER_CONSTRUCT, "reader-evaluation");
        assertEquals(1, reader.size());
        assertEquals(RECOGNIZED_UNSUPPORTED, reader.getFirst().disposition());
        assertEquals(text.indexOf('%'), provenance(reader.getFirst()).span().start().offset());
    }

    @Test void twoSeparateReaderOccurrencesRemainSeparate() throws Exception {
        var result = recognize(root, ";%X ;%%Y");
        var reader = classified(result, READER_CONSTRUCT, "reader-evaluation");
        assertEquals(2, reader.size());
        assertNotEquals(reader.get(0).id(), reader.get(1).id());
    }

    @Test void directQuoteIsNotAnActiveDeclarationAndHasReaderEvidence() throws Exception {
        var result = recognize(root, "<QUOTE <OBJECT SENSOR>>");
        assertEquals(OUT_OF_SCOPE, classified(result, ACTIVE_TOP_LEVEL_FORM, "form-role").getFirst().disposition());
        assertEquals(SUPPORTED, classified(result, READER_CONSTRUCT, "quotation-context").getFirst().disposition());
        assertTrue(gaps(result).isEmpty());
    }

    @Test void typedSyntaxDoesNotClaimTypeEvaluation() throws Exception {
        var result = recognize(root, "'#TYPE 7");
        assertEquals(SUPPORTED, classified(result, READER_CONSTRUCT, "typed-syntax").getFirst().disposition());
        assertEquals(OUT_OF_SCOPE, classified(result, READER_CONSTRUCT, "type-evaluation").getFirst().disposition());
        assertTrue(gaps(result).isEmpty());
    }

    @Test void escapedIdentifierIsRecognizedButNotSupported() throws Exception {
        var result = recognize(root, "<OBJECT SENSOR!-NAMESPACE>");
        assertEquals(RECOGNIZED_UNSUPPORTED, classified(result, DECLARATION_KIND_AND_CONTEXT, "identifier")
                .getFirst().disposition());
    }

    @Test void noArbitraryTextSearchForDeclarationOrReaderMarkers() throws Exception {
        var result = recognize(root, "<OBJECT SENSOR (DESC \"% <OBJECT NESTED>\")>");
        assertEquals(1, classified(result, DECLARATION_KIND_AND_CONTEXT, "header").size());
        assertTrue(classified(result, READER_CONSTRUCT, "reader-evaluation").isEmpty());
        assertTrue(gaps(result).isEmpty());
    }
}
