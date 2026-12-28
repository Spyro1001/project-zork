package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.semantic.ReferenceFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.key;
import static com.acf.zork.parser.source.zil.semantic.SymbolDomain.*;
import static org.junit.jupiter.api.Assertions.*;

class ReferenceResolutionTest {
    @TempDir Path root;

    @ParameterizedTest @ValueSource(strings = {"CHECK", "check", "Check", "CHECK-OTHER", "MISSING"})
    void exactCaseAndDomainLookup(String name) throws Exception {
        var result = analyze(root, "<OBJECT OBSERVER (ACTION " + name + ")> <ROUTINE CHECK ()> "
                + "<GLOBAL " + name + " 0>");
        assertEquals(1, result.referencesExamined());
        var a = result.references().getFirst();
        assertEquals(Optional.of(new SymbolName(name)), a.reference().name());
        assertEquals(ROUTINE, a.reference().domain());
        if (name.equals("CHECK")) {
            assertInstanceOf(ResolvedReference.class, a.resolution());
            assertTrue(result.semanticDiagnostics().isEmpty());
        } else {
            assertInstanceOf(UnresolvedReference.class, a.resolution());
            assertEquals(List.of(UNRESOLVED_REFERENCE), result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
        }
    }

    @Test void forwardBackwardSelfAndCyclicReferencesDoNotTraverseTargets() throws Exception {
        var result = analyze(root, "<OBJECT A (IN B) (IN A)> <OBJECT B (IN C)> <ROOM C (IN A)>");
        assertTrue(result.successful());
        assertEquals(List.of("B", "A", "C", "A"), result.references().stream()
                .map(a -> assertInstanceOf(ResolvedReference.class, a.resolution()).target().name().value()).toList());
        assertTrue(result.semanticDiagnostics().isEmpty());
        assertSame(result.declarations().getFirst().symbols().getFirst(),
                assertInstanceOf(ResolvedReference.class, result.references().get(1).resolution()).target());
    }

    @Test void crossDocumentOrderIncludesRepeatedAndSharedEdgesOnlyOnce() throws Exception {
        var input = classified(root, Map.of(
                "test.zil", "<OBJECT OBSERVER (ACTION CHECK) (IN UNIT)> <INSERT-FILE \"zeta\"> <INSERT-FILE \"alpha\"> <INSERT-FILE \"zeta\">",
                "zeta.zil", "<OBJECT UNIT (ACTION CHECK)> <INSERT-FILE \"shared\">",
                "shared.zil", "<ROUTINE CHECK ()>",
                "alpha.zil", "<INSERT-FILE \"shared\"> <ROOM UNIT>",
                "unused.zil", "<ROUTINE CHECK ()>"));
        var result = new ReferencePass().analyze(input);
        assertTrue(result.successful());
        assertSame(input.source(), result.source());
        assertSame(input.symbolIndex().orElseThrow(), result.symbolIndex().orElseThrow());
        assertEquals(List.of("test.zil", "test.zil", "zeta.zil"), result.references().stream()
                .map(a -> a.reference().provenance().span().sourcePath().value()).toList());
        var one = assertInstanceOf(ResolvedReference.class, result.references().getFirst().resolution());
        var two = assertInstanceOf(AmbiguousReference.class, result.references().get(1).resolution());
        var three = assertInstanceOf(ResolvedReference.class, result.references().get(2).resolution());
        assertSame(one.target(), three.target());
        assertEquals("shared.zil", one.target().provenance().span().sourcePath().value());
        var group = input.symbolIndex().orElseThrow().group(key(ENTITY, "UNIT")).orElseThrow();
        assertSame(group, two.candidates());
        assertEquals(List.of("zeta.zil", "alpha.zil"), group.occurrences().stream()
                .map(s -> s.provenance().span().sourcePath().value()).toList());
        assertEquals(List.of(AMBIGUOUS_REFERENCE, DUPLICATE_DECLARATION).stream().sorted().toList(),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).sorted().toList());
        for (var finding : input.diagnostics()) assertTrue(result.diagnostics().stream().anyMatch(f -> f == finding));
        for (int i = 0; i < input.declarations().size(); i++) assertSame(input.declarations().get(i), result.declarations().get(i));
    }

    @Test void directionAndDefaultDuplicatesRetainExactIndexedGroup() throws Exception {
        var result = analyze(root, "<DIRECTIONS ACROSS ACROSS> <PROPDEF SETTING 0> <PROPDEF SETTING 1>"
                + " <OBJECT SOURCE (ACROSS \"No\") (SETTING)> <GLOBAL ACROSS 0>");
        var index = result.symbolIndex().orElseThrow();
        assertEquals(2, result.referencesExamined());
        for (var a : result.references()) {
            assertSame(index.group(a.reference().key().orElseThrow()).orElseThrow(),
                    assertInstanceOf(AmbiguousReference.class, a.resolution()).candidates());
        }
    }

    @Test void separateOccurrencesShareTargetButNotProvenance() throws Exception {
        String text = "<OBJECT OBSERVER (ACTION CHECK) (ACTION CHECK)> <ROUTINE CHECK ()>";
        var result = analyze(root, text);
        var a = result.references().get(0);
        var b = result.references().get(1);
        assertNotEquals(a.reference().provenance(), b.reference().provenance());
        assertEquals(text.indexOf("CHECK"), a.reference().provenance().span().start().offset());
        assertEquals(text.indexOf("CHECK", text.indexOf("CHECK") + 1), b.reference().provenance().span().start().offset());
        assertSame(assertInstanceOf(ResolvedReference.class, a.resolution()).target(),
                assertInstanceOf(ResolvedReference.class, b.resolution()).target());
        assertEquals(0, a.reference().provenance().expressionIndex());
    }

    @Test void noReacquisitionOrMutationAndSnapshotsAreImmutable() throws Exception {
        var input = classified(root, "<OBJECT OBSERVER (ACTION CHECK)> <ROUTINE CHECK ()>");
        var pass = new ReferencePass();
        var expected = pass.analyze(input);
        Files.delete(root.resolve("test.zil"));
        assertEquals(expected, pass.analyze(input));
        assertSame(input.declarations().getFirst(), expected.declarations().getFirst());
        assertSame(input.symbolIndex().orElseThrow(), expected.symbolIndex().orElseThrow());
        assertThrows(UnsupportedOperationException.class, expected.references()::clear);
        assertThrows(UnsupportedOperationException.class, expected.declarations()::clear);
        assertThrows(UnsupportedOperationException.class, expected.semanticDiagnostics()::clear);
        assertTrue(input.semanticDiagnostics().isEmpty());
    }

    @Test void unsuccessfulPropertyPassIsRejected() throws Exception {
        var first = new DeclarationPass().analyze(SemanticFixtures.source(root,
                Map.of("test.zil", "<OBJECT A (ACTION)>")));
        var failed = new PropertyPass().analyze(first);
        assertFalse(failed.successful());
        var pass = new ReferencePass();
        assertThrows(IllegalArgumentException.class, () -> pass.analyze(failed));
        assertThrows(NullPointerException.class, () -> pass.analyze(null));
        var good = classified(root.resolve("good"), "<OBJECT A>");
        assertThrows(NullPointerException.class, () -> pass.analyze(good, null));
    }

    @Test void modelRejectsInconsistentCountsAndRepeatedOccurrences() throws Exception {
        var result = analyze(root, "<OBJECT OBSERVER (ACTION CHECK)> <ROUTINE CHECK ()>");
        var refs = result.references();
        assertThrows(IllegalArgumentException.class, () -> new ReferencePassResult(result.source(), result.declarations(),
                result.unacceptedCandidates(), result.symbolIndex(), refs, result.semanticDiagnostics(), 0, true));
        assertThrows(IllegalArgumentException.class, () -> new ReferencePassResult(result.source(), result.declarations(),
                result.unacceptedCandidates(), result.symbolIndex(), List.of(refs.getFirst(), refs.getFirst()),
                result.semanticDiagnostics(), 2, true));
        assertThrows(IllegalArgumentException.class, () -> new ReferencePassResult(result.source(), result.declarations(),
                result.unacceptedCandidates(), Optional.empty(), refs, result.semanticDiagnostics(), 1, true));
        var wrong = new ReferenceAnalysis(refs.getFirst().reference(), new UnresolvedReference());
        assertThrows(IllegalArgumentException.class, () -> new ReferencePassResult(result.source(), result.declarations(),
                result.unacceptedCandidates(), result.symbolIndex(), List.of(wrong), result.semanticDiagnostics(), 1, true));
        var mutable = new java.util.ArrayList<>(refs);
        var snapshot = new ReferencePassResult(result.source(), result.declarations(), result.unacceptedCandidates(),
                result.symbolIndex(), mutable, result.semanticDiagnostics(), 1, true);
        mutable.clear();
        assertEquals(result, snapshot);
        assertEquals(result.hashCode(), snapshot.hashCode());
    }

    @Test void modelRejectsReorderedOccurrencesAndCopiedAmbiguityGroups() throws Exception {
        var result = analyze(root, "<OBJECT OBSERVER (ACTION CHECK) (ACTION CHECK)> <ROUTINE CHECK ()> <ROUTINE CHECK ()>");
        var refs = result.references();
        assertThrows(IllegalArgumentException.class, () -> new ReferencePassResult(result.source(), result.declarations(),
                result.unacceptedCandidates(), result.symbolIndex(), refs.reversed(), result.semanticDiagnostics(), 2, true));
        var group = assertInstanceOf(AmbiguousReference.class, refs.getFirst().resolution()).candidates();
        var copy = new SymbolCandidates(group.key(), group.occurrences());
        assertEquals(group, copy);
        assertNotSame(group, copy);
        var copied = new ReferenceAnalysis(refs.getFirst().reference(), new AmbiguousReference(copy));
        assertThrows(IllegalArgumentException.class, () -> new ReferencePassResult(result.source(), result.declarations(),
                result.unacceptedCandidates(), result.symbolIndex(), List.of(copied, refs.get(1)),
                result.semanticDiagnostics(), 2, true));
    }

    @Test void sameSpanPriorDiagnosticPrecedesReferenceFindingByIdentity() throws Exception {
        var input = classified(root, "<OBJECT OBSERVER (ACTION <ROOM NESTED>)>");
        var result = new ReferencePass().analyze(input);
        assertTrue(result.successful());
        assertEquals(List.of(UNSUPPORTED_DECLARATION_CONTEXT, UNSUPPORTED_PROPERTY_FORM, UNSUPPORTED_REFERENCE),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
        assertSame(input.semanticDiagnostics().getFirst(), result.semanticDiagnostics().getFirst());
        assertSame(input.semanticDiagnostics().get(1), result.semanticDiagnostics().get(1));
        assertEquals(1, result.semanticDiagnostics().stream().map(SemanticDiagnostic::span).distinct().count());
    }

    @Test void completedEvidenceSatisfiesExistingImmutableSemanticModelContract() throws Exception {
        var input = classified(root, Map.of("test.zil", "<OBJECT OBSERVER (ACTION CHECK) (SETTING ,MISSING)> <INSERT-FILE \"part\">",
                "part.zil", "<ROUTINE CHECK ()> <ROUTINE CHECK ()> <PROPDEF SETTING 0>"));
        var result = new ReferencePass().analyze(input);
        var model = new SemanticModel(result.source(), result.declarations(), result.unacceptedCandidates(),
                result.symbolIndex().orElseThrow(), result.references(), result.semanticDiagnostics());
        assertEquals(result.references(), model.references());
        assertSame(result.symbolIndex().orElseThrow(), model.symbolIndex());
        assertSame(result.source(), model.source());
        assertEquals(result.diagnostics(), model.diagnostics());
        assertEquals(List.of("ambiguous", "resolved", "unresolved"), signatures(result).stream().map(Signature::disposition).toList());
    }
}
