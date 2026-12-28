package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;

class DeclarationDeterminismTest {
    @TempDir Path root;

    private Map<SymbolKey,Integer> multiplicities(DeclarationPassResult result) {
        var counts = new HashMap<SymbolKey,Integer>();
        result.symbolIndex().orElseThrow().entries().forEach((key,group) -> counts.put(key,group.occurrences().size()));
        return counts;
    }

    static Stream<Arguments> transformations() {
        return Stream.of(
                Arguments.of("<ROOM X> <GLOBAL X 1> <OBJECT X> <DIRECTIONS A B A>"),
                Arguments.of("  < ROOM X >\r\n<GLOBAL\tX 1>\n<OBJECT X> <DIRECTIONS A B A>"),
                Arguments.of("<;NOTE ROOM ;NOTE X> <GLOBAL X ;NOTE 1> ;<ROOM INERT> <OBJECT X> <DIRECTIONS A ;NOTE B A>"),
                Arguments.of("<DIRECTIONS A B A><OBJECT X><GLOBAL X 1><ROOM X>"));
    }

    @ParameterizedTest @MethodSource("transformations")
    void metamorphicSemanticMembership(String text) throws Exception {
        var result = new DeclarationPass().analyze(source(root,Map.of("test.zil",text)));
        assertTrue(result.successful());
        assertEquals(Map.of(key(SymbolDomain.ENTITY,"X"),2,key(SymbolDomain.VARIABLE,"X"),1,
                key(SymbolDomain.DIRECTION,"A"),2,key(SymbolDomain.DIRECTION,"B"),1),multiplicities(result));
    }

    @Test void independentGeneratedConservationAndReordering() throws Exception {
        var random = new Random(42L);
        var forms = new ArrayList<String>();
        var expected = new HashMap<SymbolKey,Integer>();
        var allowed = List.of("A","B","C","a","b","c");
        for (int i=0;i<500;i++) {
            String name=allowed.get(random.nextInt(allowed.size()));
            switch (random.nextInt(5)) {
                case 0 -> { forms.add("<ROOM "+name+">");expected.merge(key(SymbolDomain.ENTITY,name),1,Integer::sum); }
                case 1 -> { forms.add("<OBJECT "+name+">");expected.merge(key(SymbolDomain.ENTITY,name),1,Integer::sum); }
                case 2 -> { forms.add("<GLOBAL "+name+" 1>");expected.merge(key(SymbolDomain.VARIABLE,name),1,Integer::sum); }
                case 3 -> { forms.add("<DIRECTIONS "+name+" "+name+">");expected.merge(key(SymbolDomain.DIRECTION,name),2,Integer::sum); }
                case 4 -> forms.add(";<ROOM "+name+">");
            }
        }
        var pass = new DeclarationPass();
        var first = pass.analyze(source(root,Map.of("test.zil",String.join("\n",forms))));
        Collections.shuffle(forms,new Random(42L));
        var second = pass.analyze(source(root,Map.of("test.zil",String.join(" ",forms))));
        assertEquals(expected,multiplicities(first));
        assertEquals(expected,multiplicities(second));
        assertEquals(forms.size(),first.candidatesExamined());
        assertEquals(forms.size(),second.candidatesExamined());
        int duplicates = expected.values().stream().mapToInt(n -> n-1).sum();
        assertEquals(duplicates,first.semanticDiagnostics().size());
        assertEquals(duplicates,second.semanticDiagnostics().size());
    }

    @Test void repeatIncludeDoesNotCreateAdditionalSymbolOccurrences() throws Exception {
        var pass = new DeclarationPass();
        var one = pass.analyze(source(root,Map.of("test.zil","<INSERT-FILE \"part\">", "part.zil","<ROOM A>")));
        var two = pass.analyze(source(root,Map.of("test.zil","<INSERT-FILE \"part\"> <INSERT-FILE \"part\">", "part.zil","<ROOM A>")));
        assertEquals(one.declarations(),two.declarations());
        assertEquals(one.symbolIndex(),two.symbolIndex());
        assertEquals(1,two.candidatesExamined());
    }

    @Test void concurrentSharedPassIsolatedAcrossSuccessFailureAndExhaustion() throws Exception {
        var valid = source(root,Map.of("test.zil","<ROOM A> <OBJECT A> <DIRECTIONS B B>"));
        var invalid = source(root,Map.of("test.zil","<GLOBAL> <ROOM C>"));
        var tiny = new DeclarationLimits(100,0,0,0);
        var pass = new DeclarationPass();
        var good = pass.analyze(valid);
        var bad = pass.analyze(invalid);
        var limit = pass.analyze(valid,tiny);
        try(var pool=Executors.newFixedThreadPool(4)) {
            var tasks = new ArrayList<Callable<DeclarationPassResult>>();
            for (int i=0;i<48;i++) {
                switch (i%3) {
                    case 0 -> tasks.add(() -> pass.analyze(valid));
                    case 1 -> tasks.add(() -> pass.analyze(invalid));
                    case 2 -> tasks.add(() -> pass.analyze(valid,tiny));
                }
            }
            var futures=pool.invokeAll(tasks);
            for (int i=0;i<futures.size();i++) assertEquals(List.of(good,bad,limit).get(i%3),futures.get(i).get());
        }
        assertEquals(good,new DeclarationPass().analyze(valid));
        assertEquals(good,pass.analyze(valid));
    }
}
