package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.PropertyFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static org.junit.jupiter.api.Assertions.*;

class PropertyPassTest {
    @TempDir Path root;

    @Test void multiDocumentEnrichmentConservesInputIdentityAndPriorFindings() throws Exception {
        var source = source(root,Map.of(
                "test.zil","<ROOM A (CROSS TO B) (SIZE 2)> <INSERT-FILE \"zeta\"> <INSERT-FILE \"alpha\"> <INSERT-FILE \"zeta\"> ;<ROOM INERT>",
                "zeta.zil","<OBJECT B (DESC \"A sensor\") (CUSTOM ,OFFSET)> <DIRECTIONS CROSS CROSS> <INSERT-FILE \"shared\">",
                "shared.zil","<ROOM C (IN B)> <GLOBAL OFFSET 2>",
                "alpha.zil","<INSERT-FILE \"shared\"> <OBJECT B (ACTION CALLBACK)> <PROPDEF CUSTOM 0> <ROUTINE CALLBACK ()>",
                "unused.zil","<OBJECT NEVER (SIZE 42)>"));
        var first = new DeclarationPass().analyze(source);
        assertTrue(first.successful());
        var result = new PropertyPass().analyze(first);
        assertTrue(result.successful());
        assertSame(source,result.source());
        assertSame(first.symbolIndex().orElseThrow(),result.symbolIndex().orElseThrow());
        assertEquals(first.unacceptedCandidates(),result.unacceptedCandidates());
        assertSame(first.unacceptedCandidates().getFirst(),result.unacceptedCandidates().getFirst());
        assertEquals(List.of("A","B","CROSS","C","OFFSET","B","CUSTOM","CALLBACK"),
                result.declarations().stream().map(d -> d.symbols().getFirst().name().value()).toList());
        assertEquals(List.of("CROSS","SIZE","DESC","CUSTOM","IN","ACTION"),
                properties(result).stream().map(p -> p.name().value()).toList());
        assertEquals(6,result.propertyCandidatesExamined());
        assertEquals(7,result.expressionsAnnotated());
        assertEquals(0,result.malformedProperties());
        assertEquals(2,result.semanticDiagnostics().size());
        for (var prior : first.diagnostics()) assertTrue(result.diagnostics().stream().anyMatch(f -> f == prior));
        for (int i=0;i<first.declarations().size();i++) {
            var before = first.declarations().get(i);
            var after = result.declarations().get(i);
            assertTrue(before.properties().isEmpty());
            assertSame(before.candidate(),after.candidate());
            assertEquals(before.id(),after.id());
            assertSame(before.sourceNode(),after.sourceNode());
            for (int j=0;j<before.symbols().size();j++) assertSame(before.symbols().get(j),after.symbols().get(j));
            for (var p : after.properties()) {
                assertEquals(after.provenance().expressionIndex(),p.provenance().expressionIndex());
                assertTrue(after.sourceNode().children().stream().anyMatch(child -> child == p.sourceNode()));
                assertSame(p.sourceNode().children().getFirst(),p.nameNode());
                for (var e : p.expressions()) assertTrue(p.sourceNode().children().stream().anyMatch(child -> child == e.sourceNode()));
            }
            if (before.kind()!=DeclarationKind.ROOM && before.kind()!=DeclarationKind.OBJECT) assertSame(before,after);
        }
        assertThrows(UnsupportedOperationException.class,result.declarations()::clear);
        assertThrows(UnsupportedOperationException.class,result.unacceptedCandidates()::clear);
        assertThrows(UnsupportedOperationException.class,result.semanticDiagnostics()::clear);
        assertThrows(UnsupportedOperationException.class,properties(result).getFirst().expressions()::clear);
        assertThrows(UnsupportedOperationException.class,result.declarations().getFirst().properties()::clear);
    }

    @Test void noReacquisitionOrReparseAfterDeclarationCollection() throws Exception {
        var input = input(root,"<OBJECT A (SIZE 1) (DESC \"Sensor\")>");
        var pass = new PropertyPass();
        var expected = pass.analyze(input);
        Files.delete(root.resolve("test.zil"));
        assertEquals(expected,pass.analyze(input));
        assertSame(input.source(),expected.source());
    }

    @Test void invalidPropertyAndUnsupportedPropertyKeepIndependentSiblingFindings() throws Exception {
        var result = analyze(root,"<OBJECT A (SIZE) () (UNKNOWN X) (ACTION CHECK)> <ROOM B (DESC 4) (SIZE 2)>");
        assertTrue(result.traversalComplete());
        assertFalse(result.successful());
        assertEquals(6,result.propertyCandidatesExamined());
        assertEquals(1,result.malformedProperties());
        assertEquals(4,result.expressionsAnnotated());
        assertEquals(5,properties(result).size());
        assertEquals(List.of(INVALID_PROPERTY_DECLARATION,INVALID_PROPERTY_DECLARATION,UNSUPPORTED_PROPERTY_FORM,INVALID_PROPERTY_DECLARATION),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
    }

    @Test void unsuccessfulFirstPassAndInvalidResultContractsRejected() throws Exception {
        var pass = new PropertyPass();
        var first = new DeclarationPass().analyze(source(root,Map.of("test.zil","<ROOM>")));
        assertFalse(first.successful());
        assertThrows(IllegalArgumentException.class,() -> pass.analyze(first));
        assertThrows(NullPointerException.class,() -> pass.analyze(null));
        var valid = input(root,"<OBJECT A (SIZE 1)>");
        assertThrows(NullPointerException.class,() -> pass.analyze(valid,null));
        var result=pass.analyze(valid);
        assertThrows(IllegalArgumentException.class,() -> new PropertyPassResult(result.source(),result.declarations(),
                List.of(),Optional.empty(),List.of(),1,0,1,true));
        assertThrows(IllegalArgumentException.class,() -> new PropertyPassResult(result.source(),result.declarations(),
                List.of(),result.symbolIndex(),List.of(),0,0,1,true));
        assertThrows(IllegalArgumentException.class,() -> new PropertyPassResult(result.source(),result.declarations(),
                List.of(),result.symbolIndex(),List.of(),1,0,0,true));
        assertThrows(IllegalArgumentException.class,() -> new PropertyPassResult(result.source(),result.declarations(),
                List.of(),result.symbolIndex(),List.of(),1,0,1,false));
        var p=properties(result).getFirst();
        var unclassified=new PropertyOccurrence(p.nameNode(),p.expressions(),p.provenance(),p.sourceNode());
        var d=result.declarations().getFirst();
        assertThrows(IllegalArgumentException.class,() -> new PropertyPassResult(result.source(),
                List.of(new Declaration(d.candidate(),d.symbols(),List.of(unclassified))),
                List.of(),result.symbolIndex(),List.of(),1,0,1,true));
    }

    @Test void noPropertiesOfInactiveOrOtherDeclarationKinds() throws Exception {
        var result = analyze(root,";<ROOM A (SIZE)> '<OBJECT B (DESC)> <ROUTINE C () (BAD)> "
                +"<GLOBAL G (BAD)> <CONSTANT D (BAD)> <PROPDEF CUSTOM (BAD)> <DIRECTIONS CROSS>");
        assertTrue(result.successful());
        assertTrue(properties(result).isEmpty());
        assertEquals(5,result.declarations().size());
        assertEquals(2,result.unacceptedCandidates().size());
        assertTrue(result.semanticDiagnostics().isEmpty());
    }
    @Test void sameSpanPriorFindingPrecedesNewStageFindingByIdentity() throws Exception {
        var first=input(root,"<OBJECT A (SIZE <ROOM NESTED>)>");
        assertEquals(1,first.semanticDiagnostics().size());
        var result=new PropertyPass().analyze(first);
        assertTrue(result.successful());
        assertEquals(List.of(UNSUPPORTED_DECLARATION_CONTEXT,UNSUPPORTED_PROPERTY_FORM),
                result.semanticDiagnostics().stream().map(SemanticDiagnostic::code).toList());
        assertSame(first.semanticDiagnostics().getFirst(),result.semanticDiagnostics().getFirst());
        assertEquals(result.semanticDiagnostics().get(0).span(),result.semanticDiagnostics().get(1).span());
    }

    @Test void classifiedPropertySnapshotsAreDefensivelyCopiedAndValueEqual() throws Exception {
        var result=analyze(root,"<OBJECT A (SIZE 2)>");
        var original=properties(result).getFirst();
        var mutable=new java.util.ArrayList<>(original.expressions());
        var snapshot=new PropertyOccurrence(original.nameNode(),mutable,original.provenance(),original.sourceNode(),
                original.classification());
        mutable.clear();
        assertEquals(original,snapshot);
        assertEquals(original.hashCode(),snapshot.hashCode());
        assertEquals(1,snapshot.expressions().size());
        assertThrows(UnsupportedOperationException.class,snapshot.expressions()::clear);
    }

}
