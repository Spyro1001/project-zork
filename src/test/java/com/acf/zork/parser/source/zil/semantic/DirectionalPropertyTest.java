package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.semantic.PropertyFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.PropertyRole.*;
import static com.acf.zork.parser.source.zil.semantic.PropertyDisposition.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static org.junit.jupiter.api.Assertions.*;

class DirectionalPropertyTest {
    @TempDir Path root;

    static Stream<Arguments> supported() {
        return Stream.of(
                Arguments.of("TO DEST",DIRECT_DESTINATION),
                Arguments.of("TO DEST IF READY",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF READY ELSE \"Wait\"",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS OPEN",OBJECT_STATE_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS OPEN ELSE \"Wait\"",OBJECT_STATE_DESTINATION),
                Arguments.of("PER MOVE-CALLBACK",ROUTINE_DIRECTION),
                Arguments.of("\"Not available\"",MESSAGE_DIRECTION),
                Arguments.of(";X TO ;Y DEST ;Z IF ;A READY ;B ELSE ;C \"Wait\"",CONDITIONAL_DESTINATION));
    }

    @ParameterizedTest @MethodSource("supported")
    void classifiesDirectionIntroducedLaterWithoutBinding(String operands, PropertyRole role) throws Exception {
        var result = analyze(root,"<ROOM ORIGIN (CROSS "+operands+")> <DIRECTIONS CROSS>");
        expect(result,role,SUPPORTED);
        assertTrue(result.semanticDiagnostics().isEmpty()); // no premature missing destination etc.
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                Arguments.of("",DIRECTIONAL), Arguments.of("TO",DIRECT_DESTINATION),
                Arguments.of("TO 42",DIRECT_DESTINATION), Arguments.of("TO \"DEST\"",DIRECT_DESTINATION),
                Arguments.of("TO DEST IF",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF 42",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF READY ELSE",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF READY ELSE 42",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF READY ELSE \"A\" EXTRA",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS",OBJECT_STATE_DESTINATION),
                Arguments.of("TO DEST IF 42 IS OPEN",OBJECT_STATE_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS OPEN ELSE",OBJECT_STATE_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS OPEN ELSE 42",OBJECT_STATE_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS OPEN ELSE \"A\" EXTRA",OBJECT_STATE_DESTINATION),
                Arguments.of("PER",ROUTINE_DIRECTION),Arguments.of("PER 42",ROUTINE_DIRECTION),
                Arguments.of("PER FN EXTRA",ROUTINE_DIRECTION));
    }

    @ParameterizedTest @MethodSource("invalid")
    void knownIncompleteOrIncompatiblePatternIsInvalid(String operands, PropertyRole role) throws Exception {
        var result = analyze(root,"<DIRECTIONS CROSS> <ROOM ORIGIN (CROSS "+operands+")>");
        expect(result,role,INVALID);
        assertEquals(INVALID_PROPERTY_DECLARATION,result.semanticDiagnostics().getFirst().code());
        assertEquals(1,result.semanticDiagnostics().size());
    }

    static Stream<Arguments> review() {
        return Stream.of(
                Arguments.of("to DEST",DIRECTIONAL),Arguments.of("OTHER",DIRECTIONAL),
                Arguments.of("42",DIRECTIONAL),Arguments.of("TO <COMPUTE>",DIRECT_DESTINATION),
                Arguments.of("TO ,DEST",DIRECT_DESTINATION),Arguments.of("TO A!-B",DIRECT_DESTINATION),
                Arguments.of("TO DEST WHEN READY",DIRECT_DESTINATION),
                Arguments.of("TO DEST IF <CHECK>",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF .LOCAL",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF READY ELSE <COMPUTE>",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF READY UNLESS X",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS CLOSED",OBJECT_STATE_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS OPEN OTHERWISE X",OBJECT_STATE_DESTINATION),
                Arguments.of("PER <COMPUTE>",ROUTINE_DIRECTION),Arguments.of("PER ,HANDLER",ROUTINE_DIRECTION),
                Arguments.of("PER %<COMPUTE>",ROUTINE_DIRECTION),Arguments.of("TO DEST IF %READY",CONDITIONAL_DESTINATION),
                Arguments.of("TO DEST IF HATCH IS %STATE",OBJECT_STATE_DESTINATION));
    }

    @ParameterizedTest @MethodSource("review")
    void unfamiliarPatternOrComputedOperandRetainsKnownRole(String operands, PropertyRole role) throws Exception {
        var result = analyze(root,"<DIRECTIONS CROSS> <ROOM ORIGIN (CROSS "+operands+")>");
        expect(result,role,REVIEW_REQUIRED);
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(UNSUPPORTED_PROPERTY_FORM,result.semanticDiagnostics().getFirst().code());
    }

    @Test void containmentVersusDirectionWithSameExactNameAndDuplicateMembership() throws Exception {
        var result = analyze(root,"<DIRECTIONS IN IN> <ROOM A (IN STORAGE) (IN TO DEST) (IN PER CALLBACK)"
                +" (IN \"Wait\") (IN TO)>");
        assertFalse(result.successful());
        assertEquals(List.of(CONTAINMENT,DIRECT_DESTINATION,ROUTINE_DIRECTION,MESSAGE_DIRECTION,DIRECT_DESTINATION),
                properties(result).stream().map(p -> p.classification().role()).toList());
        assertEquals(List.of(SUPPORTED,SUPPORTED,SUPPORTED,SUPPORTED,INVALID),
                properties(result).stream().map(p -> p.classification().disposition()).toList());
        assertEquals(List.of(DUPLICATE_DECLARATION,INVALID_PROPERTY_DECLARATION),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

    @Test void exactEligibleMembershipAndCollisionsOnly() throws Exception {
        var result = analyze(root,"<DIRECTIONS CROSS ACTION A!-B> <OBJECT A (cross TO DEST) (CROSS TO DEST)"
                +" (ACTION RUN) (IN TO DEST) (A!-B TO DEST)>");
        assertTrue(result.successful());
        assertEquals(List.of(UNKNOWN,DIRECT_DESTINATION,ACTION,DIRECTIONAL,UNKNOWN),
                properties(result).stream().map(p -> p.classification().role()).toList());
        assertEquals(List.of(REVIEW_REQUIRED,SUPPORTED,REVIEW_REQUIRED,REVIEW_REQUIRED,REVIEW_REQUIRED),
                properties(result).stream().map(p -> p.classification().disposition()).toList());
        assertEquals(5,result.semanticDiagnostics().size());
    }
}
