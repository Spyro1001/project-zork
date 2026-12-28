package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;

class DeclarationShapeTest {
    static Stream<Arguments> valid() {
        return Stream.of(
                Arguments.of(DeclarationKind.ROOM, "<ROOM A>", List.of("A")),
                Arguments.of(DeclarationKind.ROOM, "<;X ROOM ;Y A (SIZE 4)>", List.of("A")),
                Arguments.of(DeclarationKind.OBJECT, "<OBJECT A>", List.of("A")),
                Arguments.of(DeclarationKind.OBJECT, "<OBJECT A 12 (SIZE)>", List.of("A")), // body deferred
                Arguments.of(DeclarationKind.ROUTINE, "<ROUTINE A ()>", List.of("A")),
                Arguments.of(DeclarationKind.ROUTINE, "<ROUTINE ;X A ;Y (ARG) <CALL ARG>>", List.of("A")),
                Arguments.of(DeclarationKind.GLOBAL, "<GLOBAL A 7>", List.of("A")),
                Arguments.of(DeclarationKind.GLOBAL, "<GLOBAL A ;X <CALL> ;Y>", List.of("A")),
                Arguments.of(DeclarationKind.CONSTANT, "<CONSTANT A \"text\">", List.of("A")),
                Arguments.of(DeclarationKind.CONSTANT, "<CONSTANT A 'B>", List.of("A")),
                Arguments.of(DeclarationKind.DIRECTIONS, "<DIRECTIONS A>", List.of("A")),
                Arguments.of(DeclarationKind.DIRECTIONS, "<;X DIRECTIONS A ;Y B A ;Z>", List.of("A","B","A")),
                Arguments.of(DeclarationKind.PROPDEF, "<PROPDEF A #TYPE 1>", List.of("A")),
                Arguments.of(DeclarationKind.PROPDEF, "<PROPDEF ;X A ;Y () ;Z>", List.of("A")));
    }

    @ParameterizedTest @MethodSource("valid")
    void recognizesValidHeader(DeclarationKind kind, String text, List<String> names) {
        var node = form(text);
        var shape = new DeclarationShape(node);
        assertEquals(kind, shape.kind().orElseThrow());
        var header = assertInstanceOf(DeclarationShape.Header.class, shape.assess(kind));
        assertTrue(header.structuralFinding().isEmpty());
        assertEquals(names, header.symbols().stream().map(a -> a.token().lexeme()).toList());
        for (var atom : header.symbols()) assertTrue(node.children().stream().anyMatch(child -> child == atom));
    }

    static Stream<Arguments> invalidArity() {
        return Stream.concat(Stream.of(DeclarationKind.values()).map(kind ->
                        Arguments.of(kind, "<" + kind + " ;X>")),
                Stream.of(DeclarationKind.ROUTINE, DeclarationKind.GLOBAL, DeclarationKind.CONSTANT, DeclarationKind.PROPDEF)
                        .flatMap(kind -> Stream.of(Arguments.of(kind, "<" + kind + " A>"),
                                Arguments.of(kind, "<" + kind + " A ;X>"))));
    }

    @ParameterizedTest @MethodSource("invalidArity")
    void missingArityDiagnosesEntireForm(DeclarationKind kind, String text) {
        var form = form(text);
        var shape = new DeclarationShape(form);
        var rejected = assertInstanceOf(DeclarationShape.Rejected.class, shape.assess(kind));
        assertEquals(SemanticDiagnosticCode.INVALID_DECLARATION, rejected.diagnostic().code());
        assertEquals(form.span(), rejected.diagnostic().span());
    }

    @ParameterizedTest @EnumSource(value=DeclarationKind.class, names={"GLOBAL","CONSTANT","PROPDEF"})
    void excessBeforeIdentifierType(DeclarationKind kind) {
        var form = form("<" + kind + " 42 1 2>");
        var rejected = assertInstanceOf(DeclarationShape.Rejected.class, new DeclarationShape(form).assess(kind));
        assertEquals(form.span(), rejected.diagnostic().span());
    }

    static Stream<Arguments> badIdentifier() {
        return Stream.of(DeclarationKind.values()).flatMap(kind ->
                Stream.of("42", "\"text\"", "!\\A", ",A", "'A", "(A)", "<A>", "#T A").map(operand -> {
                    String tail = switch (kind) {
                        case ROUTINE -> " ()";
                        case GLOBAL, CONSTANT, PROPDEF -> " 1";
                        default -> "";
                    };
                    return Arguments.of(kind, "<" + kind + " " + operand + tail + ">");
                }));
    }

    @ParameterizedTest @MethodSource("badIdentifier")
    void rejectsNonSymbolIdentifiers(DeclarationKind kind, String text) {
        var form = form(text);
        var rejected = assertInstanceOf(DeclarationShape.Rejected.class, new DeclarationShape(form).assess(kind));
        assertEquals(form.children().get(1).span(), rejected.diagnostic().span());
    }

    @ParameterizedTest @ValueSource(strings={"42","\"text\"","<A>","A",",A","#T ()","'()"})
    void routineRequiresStructuralList(String parameter) {
        var form = form("<ROUTINE A " + parameter + ">");
        var header = assertInstanceOf(DeclarationShape.Header.class, new DeclarationShape(form).assess(DeclarationKind.ROUTINE));
        assertEquals(form.children().get(2).span(), header.structuralFinding().orElseThrow().span());
    }

    @ParameterizedTest @ValueSource(strings={"<>","<;ROOM>","<room A>","<Room A>","<ROOM!- A>","<\"ROOM\" A>","<42 A>","<,ROOM A>","<UNKNOWN A>","<;X (ROOM) A>"})
    void ignoresNonCandidates(String text) {
        assertTrue(new DeclarationShape(form(text)).kind().isEmpty());
    }

    @ParameterizedTest @ValueSource(strings={"<QUOTE A>","<;X QUOTE ;Y A ;Z>"})
    void preciseDirectQuote(String text) {
        assertTrue(new DeclarationShape(form(text)).isDirectQuote());
    }

    @ParameterizedTest @ValueSource(strings={"<QUOTE>","<QUOTE A B>","<quote A>","<\"QUOTE\" A>","<;QUOTE A>"})
    void rejectsImpreciseQuote(String text) {
        assertFalse(new DeclarationShape(form(text)).isDirectQuote());
    }

    @Test void directionsRejectsLaterInvalidMember() {
        var form = form("<DIRECTIONS A B 42 C>");
        var rejected = assertInstanceOf(DeclarationShape.Rejected.class,
                new DeclarationShape(form).assess(DeclarationKind.DIRECTIONS));
        assertEquals(form.children().get(3).span(), rejected.diagnostic().span());
    }
}
