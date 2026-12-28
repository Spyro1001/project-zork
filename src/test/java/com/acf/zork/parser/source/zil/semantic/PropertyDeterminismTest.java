package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

import static com.acf.zork.parser.source.zil.semantic.PropertyFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class PropertyDeterminismTest {
    @TempDir Path root;

    private record Signature(String name, PropertyClassification classification, List<ExpressionKind> kinds) {}
    private static List<Signature> signature(PropertyPassResult result) {
        return properties(result).stream().map(p -> new Signature(p.name().value(),p.classification(),
                p.expressions().stream().map(SemanticExpression::kind).toList())).toList();
    }

    @Test void whitespaceCrLfAndHarmlessSuppressionChangeProvenanceNotClassification() throws Exception {
        var a=analyze(root.resolve("a"),"<ROOM A (SIZE 2) (CROSS TO B) (CUSTOM ,OFFSET)>\n<DIRECTIONS CROSS>");
        var b=analyze(root.resolve("b"),"<ROOM\r\n ;HEADER A ;(SIZE 9)\r\n (SIZE ;3 2) (CROSS TO ;X B) (CUSTOM ,OFFSET)>\r\n<DIRECTIONS CROSS>");
        assertEquals(signature(a),signature(b));
        assertNotEquals(a.declarations().getFirst().provenance(),b.declarations().getFirst().provenance());
        assertEquals(3,a.propertyCandidatesExamined());
        assertEquals(3,b.propertyCandidatesExamined());
        assertEquals(4,a.expressionsAnnotated());
        assertEquals(4,b.expressionsAnnotated());
        assertEquals(List.of(PropertyRole.NUMERIC,PropertyRole.DIRECT_DESTINATION,PropertyRole.UNKNOWN),
                properties(b).stream().map(p -> p.classification().role()).toList());
    }

    @Test void directionAndDefaultDeclarationReorderingPreservesPropertyInterpretation() throws Exception {
        var a=analyze(root.resolve("a"),"<ROOM A (CROSS TO B) (CUSTOM X)> <DIRECTIONS CROSS> <PROPDEF CUSTOM 0>");
        var b=analyze(root.resolve("b"),"<PROPDEF CUSTOM 0> <DIRECTIONS CROSS> <ROOM A (CROSS TO B) (CUSTOM X)>");
        assertEquals(signature(a),signature(b));
        assertEquals(List.of(PropertyRole.DIRECT_DESTINATION,PropertyRole.DECLARED_DEFAULT),
                properties(b).stream().map(p -> p.classification().role()).toList());
        assertNotEquals(properties(a).getFirst().provenance(),properties(b).getFirst().provenance());
    }

    @Test void repeatedIncludeEdgesDoNotDuplicateProperties() throws Exception {
        var pass=new PropertyPass();
        var a=pass.analyze(new DeclarationPass().analyze(source(root.resolve("a"),Map.of(
                "test.zil","<INSERT-FILE \"part\">","part.zil","<OBJECT A (SIZE 2)>"))));
        var b=pass.analyze(new DeclarationPass().analyze(source(root.resolve("b"),Map.of(
                "test.zil","<INSERT-FILE \"part\"> <INSERT-FILE \"part\">","part.zil","<OBJECT A (SIZE 2)>"))));
        assertEquals(signature(a),signature(b));
        assertEquals(1,b.propertyCandidatesExamined());
        assertEquals(1,b.expressionsAnnotated());
        assertEquals(properties(a).getFirst().provenance(),properties(b).getFirst().provenance());
    }

    @Test void independentlyGeneratedSeed42FixturesConserveCountsRolesAndWarnings() throws Exception {
        var random=new Random(42L);
        StringBuilder text=new StringBuilder("<OBJECT GEN ");
        var expected=new ArrayList<Signature>();
        int annotations=0,warnings=0;
        for (int i=0;i<200;i++) {
            switch(random.nextInt(5)) {
                case 0 -> { text.append("(SIZE ").append(random.nextInt(100)).append(") ");
                    expected.add(new Signature("SIZE",new PropertyClassification(PropertyRole.NUMERIC,PropertyDisposition.SUPPORTED),List.of(ExpressionKind.INTEGER_LITERAL))); annotations++; }
                case 1 -> { text.append("(FLAGS A B) ");
                    expected.add(new Signature("FLAGS",new PropertyClassification(PropertyRole.FLAGS,PropertyDisposition.SUPPORTED),List.of(ExpressionKind.SYMBOLIC_IDENTIFIER,ExpressionKind.SYMBOLIC_IDENTIFIER))); annotations+=2; }
                case 2 -> { text.append("(CUSTOM ,OFFSET) ");
                    expected.add(new Signature("CUSTOM",new PropertyClassification(PropertyRole.UNKNOWN,PropertyDisposition.REVIEW_REQUIRED),List.of(ExpressionKind.GLOBAL_VALUE))); annotations++; warnings++; }
                case 3 -> text.append(";(SIZE 100) ");
                default -> { text.append("(CROSS TO DEST IF READY) ");
                    expected.add(new Signature("CROSS",new PropertyClassification(PropertyRole.CONDITIONAL_DESTINATION,PropertyDisposition.SUPPORTED),Collections.nCopies(4,ExpressionKind.SYMBOLIC_IDENTIFIER))); annotations+=4; }
            }
        }
        text.append("> <DIRECTIONS CROSS>");
        var result=analyze(root,text.toString());
        assertTrue(result.successful());
        assertEquals(expected,signature(result));
        assertEquals(expected.size(),result.propertyCandidatesExamined());
        assertEquals(annotations,result.expressionsAnnotated());
        assertEquals(warnings,result.semanticDiagnostics().size());
    }

    @Test void concurrentSharedAndFreshPassesIsolateSuccessInvalidAndResourceFailure() throws Exception {
        var valid=input(root.resolve("valid"),"<OBJECT A (DESC \"Sensor\") (UNKNOWN ,OFFSET)>");
        var invalid=input(root.resolve("invalid"),"<OBJECT A () (SIZE 2)>");
        var pass=new PropertyPass();
        var tight=new PropertyLimits(100,1,0,10);
        var expected=List.of(pass.analyze(valid),pass.analyze(invalid),pass.analyze(valid,tight));
        assertTrue(expected.get(0).successful());
        assertFalse(expected.get(1).successful());
        assertFalse(expected.get(2).traversalComplete());
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()) {
            var futures=new ArrayList<Future<PropertyPassResult>>();
            for(int i=0;i<60;i++) {
                int kind=i%3;
                boolean shared=i%2==0;
                futures.add(executor.submit(() -> {
                    var selected=shared?pass:new PropertyPass();
                    return switch(kind){
                        case 0 -> selected.analyze(valid);
                        case 1 -> selected.analyze(invalid);
                        default -> selected.analyze(valid,tight);
                    };
                }));
            }
            for(int i=0;i<futures.size();i++) assertEquals(expected.get(i%3),futures.get(i).get());
        }
        assertEquals(expected.getFirst(),pass.analyze(valid));
        assertTrue(valid.declarations().getFirst().properties().isEmpty());
    }
}
