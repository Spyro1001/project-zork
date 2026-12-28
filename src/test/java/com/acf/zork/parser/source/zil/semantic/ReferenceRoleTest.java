package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.semantic.ReferenceFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SymbolDomain.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static org.junit.jupiter.api.Assertions.*;

class ReferenceRoleTest {
    @TempDir Path root;
    private static final String DEFINITIONS = "<OBJECT UNIT> <ROOM CHAMBER> <ROUTINE CHECK ()> "
            + "<CONSTANT LIMIT 4> <GLOBAL READY 0> <DIRECTIONS ACROSS> <PROPDEF SETTING 0> ";

    private static Signature r(SymbolDomain d, String name) { return new Signature(d, name, "resolved"); }
    private static Signature u(SymbolDomain d, String name) { return new Signature(d, name, "unresolved"); }
    private static Signature v(SymbolDomain d, String name) { return new Signature(d, name, "review"); }

    static Stream<Arguments> recognizedSites() {
        return Stream.of(
                Arguments.of("(DESC \"UNIT CHECK READY\")", List.of()),
                Arguments.of("(SIZE 7)", List.of()),
                Arguments.of("(CAPACITY LIMIT)", List.of(r(CONSTANT, "LIMIT"))),
                Arguments.of("(VALUE LIMIT)", List.of(r(CONSTANT, "LIMIT"))),
                Arguments.of("(TVALUE LIMIT)", List.of(r(CONSTANT, "LIMIT"))),
                Arguments.of("(SIZE LIMIT)", List.of(r(CONSTANT, "LIMIT"))),
                Arguments.of("(SIZE READY)", List.of(u(CONSTANT, "READY"))),
                Arguments.of("(ACTION CHECK)", List.of(r(ROUTINE, "CHECK"))),
                Arguments.of("(ACTION CHAMBER)", List.of(u(ROUTINE, "CHAMBER"))),
                Arguments.of("(IN UNIT)", List.of(r(ENTITY, "UNIT"))),
                Arguments.of("(IN CHAMBER)", List.of(r(ENTITY, "CHAMBER"))),
                Arguments.of("(IN CHECK)", List.of(u(ENTITY, "CHECK"))),
                Arguments.of("(FLAGS UNIT CHECK READY)", List.of()),
                Arguments.of("(ADJECTIVE CHECK)", List.of()),
                Arguments.of("(SYNONYM UNIT)", List.of()),
                Arguments.of("(SETTING UNIT CHECK READY)", List.of(r(PROPERTY_DEFAULT, "SETTING"))),
                Arguments.of("(SETTING ,READY)", List.of(r(PROPERTY_DEFAULT, "SETTING"), r(VARIABLE, "READY"))),
                Arguments.of("(SETTING ,LIMIT)", List.of(r(PROPERTY_DEFAULT, "SETTING"), u(VARIABLE, "LIMIT"))),
                Arguments.of("(SETTING .READY)", List.of(r(PROPERTY_DEFAULT, "SETTING"))),
                Arguments.of("(SETTING 'READY <UNKNOWN ,READY>)", List.of(r(PROPERTY_DEFAULT, "SETTING"))),
                Arguments.of("(MYSTERY UNIT)", List.of()),
                Arguments.of("(MYSTERY ,READY)", List.of(v(VARIABLE, "READY"))),
                Arguments.of("(MYSTERY 'READY <UNKNOWN ,READY>)", List.of()),
                Arguments.of("(ACROSS TO CHAMBER)", List.of(r(DIRECTION, "ACROSS"), r(ENTITY, "CHAMBER"))),
                Arguments.of("(ACROSS TO UNIT IF READY)", List.of(r(DIRECTION, "ACROSS"), r(ENTITY, "UNIT"), r(VARIABLE, "READY"))),
                Arguments.of("(ACROSS TO CHAMBER IF READY ELSE \"Message\")",
                        List.of(r(DIRECTION, "ACROSS"), r(ENTITY, "CHAMBER"), r(VARIABLE, "READY"))),
                Arguments.of("(ACROSS TO CHAMBER IF UNIT IS OPEN)",
                        List.of(r(DIRECTION, "ACROSS"), r(ENTITY, "CHAMBER"), r(ENTITY, "UNIT"))),
                Arguments.of("(ACROSS TO UNIT IF CHAMBER IS OPEN ELSE \"Message\")",
                        List.of(r(DIRECTION, "ACROSS"), r(ENTITY, "UNIT"), r(ENTITY, "CHAMBER"))),
                Arguments.of("(ACROSS PER CHECK)", List.of(r(DIRECTION, "ACROSS"), r(ROUTINE, "CHECK"))),
                Arguments.of("(ACROSS \"UNIT\")", List.of(r(DIRECTION, "ACROSS"))),
                Arguments.of("(ACROSS TO CHECK)", List.of(r(DIRECTION, "ACROSS"), u(ENTITY, "CHECK"))),
                Arguments.of("(ACROSS TO UNIT IF LIMIT)", List.of(r(DIRECTION, "ACROSS"), r(ENTITY, "UNIT"), u(VARIABLE, "LIMIT"))),
                Arguments.of("(ACROSS PER READY)", List.of(r(DIRECTION, "ACROSS"), u(ROUTINE, "READY"))),
                Arguments.of("(ACROSS TO ;UNIT CHAMBER IF ;CHECK READY ELSE \"CHECK\")",
                        List.of(r(DIRECTION, "ACROSS"), r(ENTITY, "CHAMBER"), r(VARIABLE, "READY"))),
                Arguments.of("(IN ;CHECK UNIT)", List.of(r(ENTITY, "UNIT"))),
                Arguments.of("(ACTION ;UNIT CHECK)", List.of(r(ROUTINE, "CHECK")))
        );
    }

    @ParameterizedTest @MethodSource("recognizedSites")
    void onlyApprovedReferenceSitesAreCollected(String property, List<Signature> expected) throws Exception {
        var input = classified(root, "<OBJECT OBSERVER " + property + "> " + DEFINITIONS);
        var result = new ReferencePass().analyze(input);
        assertTrue(result.successful());
        assertEquals(expected, signatures(result));
        assertEquals(expected.size(), result.referencesExamined());
        assertEquals(expected.stream().filter(s -> s.disposition().equals("unresolved")).count(),
                result.semanticDiagnostics().stream().filter(f -> f.code() == UNRESOLVED_REFERENCE).count());
        assertEquals(expected.stream().filter(s -> s.disposition().equals("review")).count(),
                result.semanticDiagnostics().stream().filter(f -> f.code() == UNSUPPORTED_REFERENCE).count());
        for (var analysis : result.references()) {
            var reference = analysis.reference();
            var p = input.declarations().getFirst().properties().getFirst();
            if (reference.expression().sourceNode() == p.nameNode()) {
                assertEquals(p.nameNode().span(), reference.provenance().span());
            } else {
                assertTrue(p.expressions().stream().anyMatch(e -> e == reference.expression()));
            }
            if (analysis.resolution() instanceof ResolvedReference resolved) {
                assertSame(input.symbolIndex().orElseThrow().lookup(reference.key().orElseThrow()).getFirst(),
                        resolved.target());
            }
        }
    }

    static Stream<Arguments> unsupportedSites() {
        return Stream.of(
                Arguments.of("(ACTION <COMPUTE CHECK>)", List.of(v(ROUTINE, ""))),
                Arguments.of("(ACTION 'CHECK)", List.of(v(ROUTINE, ""))),
                Arguments.of("(ACTION <QUOTE CHECK>)", List.of(v(ROUTINE, ""))),
                Arguments.of("(ACTION ,CHECK)", List.of(v(ROUTINE, "CHECK"))),
                Arguments.of("(ACTION .CHECK)", List.of(v(ROUTINE, "CHECK"))),
                Arguments.of("(ACTION (CHECK))", List.of(v(ROUTINE, ""))),
                Arguments.of("(ACTION #TYPE CHECK)", List.of(v(ROUTINE, ""))),
                Arguments.of("(ACTION CHECK!-ENV)", List.of(v(ROUTINE, "CHECK!-ENV"))),
                Arguments.of("(ACTION CHE\\CK)", List.of(v(ROUTINE, "CHE\\CK"))),
                Arguments.of("(ACTION %CHECK)", List.of(v(ROUTINE, ""))),
                Arguments.of("(ACTION ;%IGNORED CHECK)", List.of(v(ROUTINE, "CHECK"))),
                Arguments.of("(ACTION ;CHECK CHECK)", List.of(r(ROUTINE, "CHECK"))),
                Arguments.of("(SIZE <COMPUTE LIMIT>)", List.of(v(CONSTANT, ""))),
                Arguments.of("(IN 'UNIT)", List.of(v(ENTITY, ""))),
                Arguments.of("(ACROSS TO <COMPUTE UNIT>)", List.of(v(DIRECTION, "ACROSS"), v(ENTITY, ""))),
                Arguments.of("(ACROSS TO UNIT IF %READY)", List.of(v(DIRECTION, "ACROSS"), v(ENTITY, "UNIT"), v(VARIABLE, ""))),
                Arguments.of("(ACROSS TO UNIT IF UNIT IS CLOSED)", List.of(v(DIRECTION, "ACROSS"), v(ENTITY, "UNIT"), v(ENTITY, "UNIT"))),
                Arguments.of("(ACROSS TO UNIT CONTINUE)", List.of(v(DIRECTION, "ACROSS"), v(ENTITY, "UNIT"))),
                Arguments.of("(ACROSS UNKNOWN)", List.of(v(DIRECTION, "ACROSS"))),
                Arguments.of("(IN TO UNIT)", List.of(v(DIRECTION, "IN"))),
                Arguments.of("(SETTING ,<COMPUTE READY>)", List.of(r(PROPERTY_DEFAULT, "SETTING"), v(VARIABLE, ""))),
                Arguments.of("(SETTING ,READY!-ENV)", List.of(r(PROPERTY_DEFAULT, "SETTING"), v(VARIABLE, "READY!-ENV"))),
                Arguments.of("(SETTING %READY)", List.of(v(PROPERTY_DEFAULT, "SETTING"))),
                Arguments.of("(MYSTERY ,READY!-ENV)", List.of(v(VARIABLE, "READY!-ENV")))
        );
    }

    @ParameterizedTest @MethodSource("unsupportedSites")
    void unsupportedSyntaxNeverGuessesBindings(String property, List<Signature> expected) throws Exception {
        var result = analyze(root, "<OBJECT OBSERVER " + property + "> " + DEFINITIONS);
        assertTrue(result.successful());
        assertEquals(expected, signatures(result));
        assertEquals(expected.stream().filter(s -> s.disposition().equals("review")).count(),
                result.semanticDiagnostics().stream().filter(f -> f.code() == UNSUPPORTED_REFERENCE).count());
    }

    @Test void registeredInDisambiguatesContainmentFromDirectionalRole() throws Exception {
        var result = analyze(root, "<DIRECTIONS IN> <OBJECT UNIT> <OBJECT OBSERVER (IN UNIT) (IN TO UNIT)>");
        assertEquals(List.of(r(ENTITY, "UNIT"), r(DIRECTION, "IN"), r(ENTITY, "UNIT")), signatures(result));
    }

    @Test void propertyDomainConflictsDoNotSilentlyBind() throws Exception {
        var result = analyze(root, "<DIRECTIONS ACTION> <ROUTINE CHECK ()> <OBJECT OBSERVER (ACTION CHECK)>");
        assertEquals(List.of(v(ROUTINE, "CHECK")), signatures(result));
    }

    @Test void inactiveDeclarationsAndNonPropertyBodiesRemainUninterpreted() throws Exception {
        var result = analyze(root, ";<OBJECT HIDDEN (ACTION CHECK)> '<ROOM QUOTED (ACTION CHECK)> "
                + "<GLOBAL A ,READY> <CONSTANT B LIMIT> <ROUTINE CHECK () <COMPUTE READY>> "
                + "<PROPDEF P ,READY> <OBJECT ACTIVE ;(ACTION CHECK) (DESC \"CHECK\")> "
                + "<GLOBAL READY 0> <CONSTANT LIMIT 4>");
        assertTrue(result.successful());
        assertTrue(result.references().isEmpty());
    }
}
