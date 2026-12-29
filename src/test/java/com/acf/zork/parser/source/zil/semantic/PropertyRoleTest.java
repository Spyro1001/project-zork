package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.semantic.PropertyFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.PropertyRole.*;
import static com.acf.zork.parser.source.zil.semantic.PropertyDisposition.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static org.junit.jupiter.api.Assertions.*;

class PropertyRoleTest {
    @TempDir Path root;

    static Stream<Arguments> supported() {
        return Stream.of(
                Arguments.of("(DESC \"sensor\")",DESCRIPTION), Arguments.of("(DESC \"\")",DESCRIPTION),
                Arguments.of("(ACTION CHECK)",ACTION), Arguments.of("(ACTION 0)",ACTION),
                Arguments.of("(ACTION ;OLD 0)",ACTION), Arguments.of("(IN STORAGE)",CONTAINMENT),
                Arguments.of("(FLAGS ENABLED)",FLAGS), Arguments.of("(FLAGS READY READY ACTIVE)",FLAGS),
                Arguments.of("(SYNONYM SENSOR PROBE)",VOCABULARY), Arguments.of("(ADJECTIVE BRASS)",VOCABULARY),
                Arguments.of("(SIZE 0)",NUMERIC), Arguments.of("(SIZE -1234567890123456789012345)",NUMERIC),
                Arguments.of("(CAPACITY LIMIT)",NUMERIC), Arguments.of("(VALUE 1)",NUMERIC),
                Arguments.of("(TVALUE VALUE-NAME)",NUMERIC), Arguments.of("(;OLD DESC ;OLD \"new\")",DESCRIPTION));
    }

    @ParameterizedTest @MethodSource("supported")
    void recognizesSupportedContractWithoutResolvingNames(String property, PropertyRole role) throws Exception {
        var result = analyze(root,"<OBJECT X "+property+">");
        expect(result,role,SUPPORTED);
        assertTrue(result.semanticDiagnostics().isEmpty());
    }

    static Stream<Arguments> invalid() {
        return Stream.concat(Stream.of(
                Arguments.of("(DESC)",DESCRIPTION),Arguments.of("(DESC \"A\" \"B\")",DESCRIPTION),
                Arguments.of("(DESC 1)",DESCRIPTION),Arguments.of("(DESC !\\A)",DESCRIPTION),
                Arguments.of("(ACTION)",ACTION),Arguments.of("(ACTION A B)",ACTION),
                Arguments.of("(ACTION 1)",ACTION),Arguments.of("(ACTION \"A\")",ACTION),
                Arguments.of("(ACTION -1)",ACTION),Arguments.of("(ACTION 00)",ACTION),
                Arguments.of("(ACTION -0)",ACTION),Arguments.of("(ACTION \"0\")",ACTION),
                Arguments.of("(ACTION 0 CHECK)",ACTION),
                Arguments.of("(IN)",CONTAINMENT),Arguments.of("(IN A B)",CONTAINMENT),
                Arguments.of("(IN 1)",CONTAINMENT),Arguments.of("(IN \"place\")",CONTAINMENT),
                Arguments.of("(FLAGS)",FLAGS),Arguments.of("(FLAGS A 1)",FLAGS),
                Arguments.of("(FLAGS \"FLAG\")",FLAGS),Arguments.of("(SYNONYM)",VOCABULARY),
                Arguments.of("(ADJECTIVE)",VOCABULARY),Arguments.of("(SYNONYM 1)",VOCABULARY),
                Arguments.of("(ADJECTIVE !\\A)",VOCABULARY)),
                Arrays.stream(new String[]{"SIZE","CAPACITY","VALUE","TVALUE"}).flatMap(name ->
                        Stream.of("", " 1 2", " \"text\"", " !\\A").map(t -> Arguments.of("("+name+t+")",NUMERIC))));
    }

    @ParameterizedTest @MethodSource("invalid")
    void demonstrablyMalformedSupportedPatternIsFatal(String property, PropertyRole role) throws Exception {
        var result = analyze(root,"<OBJECT X "+property+">");
        expect(result,role,INVALID);
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(INVALID_PROPERTY_DECLARATION,result.semanticDiagnostics().getFirst().code());
        assertTrue(result.symbolIndex().isEmpty());
    }

    static Stream<Arguments> review() {
        return Stream.of(
                Arguments.of("(DESC DESCRIPTION-SYMBOL)",DESCRIPTION),Arguments.of("(DESC <COMPUTE>)",DESCRIPTION),
                Arguments.of("(DESC ,GLOBAL)",DESCRIPTION),Arguments.of("(DESC 'A)",DESCRIPTION),
                Arguments.of("(SIZE <+ 1 2>)",NUMERIC),Arguments.of("(SIZE ,LIMIT)",NUMERIC),
                Arguments.of("(SIZE .LIMIT)",NUMERIC),Arguments.of("(SIZE #BYTE 2)",NUMERIC),
                Arguments.of("(ACTION <COMPUTE>)",ACTION),Arguments.of("(ACTION ,HANDLER)",ACTION),
                Arguments.of("(ACTION '0)",ACTION),Arguments.of("(ACTION %0)",ACTION),
                Arguments.of("(ACTION X!-OBLIST)",ACTION),Arguments.of("(ACTION A\\ B)",ACTION),
                Arguments.of("(IN <COMPUTE>)",CONTAINMENT),Arguments.of("(IN ,CONTAINER)",CONTAINMENT),
                Arguments.of("(FLAGS A ,B)",FLAGS),Arguments.of("(FLAGS X!-OBLIST)",FLAGS),
                Arguments.of("(SYNONYM 'WORD)",VOCABULARY),Arguments.of("(ADJECTIVE (WORD))",VOCABULARY),
                Arguments.of("(UNKNOWN)",UNKNOWN),Arguments.of("(unknown 4)",UNKNOWN),
                Arguments.of("(CALIBRATION ,OFFSET)",UNKNOWN),Arguments.of("(desc \"text\")",UNKNOWN),
                Arguments.of("(SIZE!-PROPS 3)",UNKNOWN),Arguments.of("(S\\IZE 3)",UNKNOWN));
    }

    @ParameterizedTest @MethodSource("review")
    void unsupportedRepresentationDoesNotBecomeMalformedOrBound(String property, PropertyRole role) throws Exception {
        var result = analyze(root,"<OBJECT X "+property+">");
        expect(result,role,REVIEW_REQUIRED);
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(UNSUPPORTED_PROPERTY_FORM,result.semanticDiagnostics().getFirst().code());
    }

    @ParameterizedTest @ValueSource(strings={"(CALIBRATION)", "(CALIBRATION 7)", "(CALIBRATION A B)",
            "(CALIBRATION <COMPUTE>)", "(CALIBRATION ,OFFSET)"})
    void declaredDefaultMembershipDoesNotImposeTypeOrCardinality(String property) throws Exception {
        var result = analyze(root,"<OBJECT X "+property+"> <PROPDEF CALIBRATION 0>");
        expect(result,DECLARED_DEFAULT,SUPPORTED);
        assertTrue(result.semanticDiagnostics().isEmpty());
    }

    @Test void duplicateDefaultAndReservedDefaultDoNotOverrideTheRole() throws Exception {
        var result = analyze(root,"<PROPDEF CALIBRATION 0> <PROPDEF CALIBRATION 1> <PROPDEF SIZE 9>"
                +" <OBJECT A (CALIBRATION A B) (SIZE 2)>");
        assertTrue(result.successful());
        assertEquals(java.util.List.of(DECLARED_DEFAULT,NUMERIC),
                properties(result).stream().map(p -> p.classification().role()).toList());
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(DUPLICATE_DECLARATION,result.semanticDiagnostics().getFirst().code());
    }

    @Test void classificationInvariantsAndModelOnlyDefault() {
        assertThrows(NullPointerException.class,() -> new PropertyClassification(null,SUPPORTED));
        assertThrows(NullPointerException.class,() -> new PropertyClassification(DESCRIPTION,null));
        assertThrows(IllegalArgumentException.class,() -> new PropertyClassification(UNCLASSIFIED,SUPPORTED));
        assertThrows(IllegalArgumentException.class,() -> new PropertyClassification(DESCRIPTION,NOT_CLASSIFIED));
        assertThrows(IllegalArgumentException.class,() -> new PropertyClassification(UNKNOWN,SUPPORTED));
        assertThrows(IllegalArgumentException.class,() -> new PropertyClassification(UNKNOWN,INVALID));
        var node = SemanticFixtures.list("(SIZE)");
        var head = (com.acf.zork.parser.source.zil.syntax.AtomNode) node.children().getFirst();
        var property = new PropertyOccurrence(head,java.util.List.of(),SemanticFixtures.provenance(node),node);
        assertEquals(PropertyClassification.UNCLASSIFIED,property.classification());
        assertThrows(NullPointerException.class,() -> new PropertyOccurrence(head,java.util.List.of(),
                SemanticFixtures.provenance(node),node,null));
    }
    @Test void readerReviewPreservesDeclaredDefaultRole() throws Exception {
        var result=analyze(root,"<OBJECT X (CUSTOM %OFFSET)> <PROPDEF CUSTOM 0>");
        expect(result,DECLARED_DEFAULT,REVIEW_REQUIRED);
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(UNSUPPORTED_PROPERTY_FORM,result.semanticDiagnostics().getFirst().code());
    }

    @Test void qualifiedDefaultDoesNotEstablishOrdinaryMembership() throws Exception {
        var result=analyze(root,"<PROPDEF CUSTOM!-OBLIST 0> <OBJECT X (CUSTOM 1)>");
        expect(result,UNKNOWN,REVIEW_REQUIRED);
        assertEquals(java.util.List.of(UNSUPPORTED_IDENTIFIER,UNSUPPORTED_PROPERTY_FORM),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

}
