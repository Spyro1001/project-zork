package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ParserStateIsolationTest {
    @ParameterizedTest
    @ValueSource(strings = {"<A (B)> 42", "<(A>", "<[ A) B", ";<A>", "", "<A> (B)"})
    void repeatedAndIndependentInstancesProduceEquivalentResults(String source) {
        var parser = new Parser();
        var lexical = input(source);
        var first = parser.parse(lexical);
        assertEquals(first, parser.parse(lexical));
        assertEquals(first, new Parser().parse(lexical));
    }

    @Test
    void alternatesFatalInvalidLexicalAndValidInputsWithoutLeakingState() {
        var parser = new Parser();
        var valid = input("<A (B)>");
        var expected = parser.parse(valid);
        for (String source : List.of("<)", "]", ";X", "<".repeat(129), "(A", ">")) {
            var bad = parser.parse(input(source));
            assertTrue(bad.hasErrors());
            assertTrue(bad.document().isEmpty());
            assertEquals(expected, parser.parse(valid));
        }
    }

    @Test
    void preservesDifferentSourceIdentities() {
        var parser = new Parser();
        var lexer = new Lexer();
        var a = lexer.lex(new SourcePath("a.zil"), "<A>");
        var b = lexer.lex(new SourcePath("b.zil"), "<A>");
        assertNotEquals(parser.parse(a), parser.parse(b));
        assertEquals(a.tokens().getFirst().span().sourcePath(),
                parser.parse(a).document().orElseThrow().span().sourcePath());
        assertEquals(b.tokens().getFirst().span().sourcePath(),
                parser.parse(b).document().orElseThrow().span().sourcePath());
    }

    @ParameterizedTest
    @ValueSource(strings = {"valid", "mixed"})
    void sharesFacadeSafelyAcrossConcurrentInvocations(String kind) throws Exception {
        var parser = new Parser();
        var lexer = new Lexer();
        var inputs = IntStream.range(0, 120).mapToObj(i -> lexer.lex(new SourcePath("fixture-" + i + ".zil"),
                kind.equals("valid") || i % 3 == 0 ? "<A (" + i + ")>" : i % 3 == 1 ? "<)" : "<[>"))
                .toList();
        var expected = inputs.stream().map(new Parser()::parse).toList();
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tasks = inputs.stream().<Callable<ParseResult>>map(lexical -> () -> parser.parse(lexical)).toList();
            var futures = executor.invokeAll(tasks);
            for (int i = 0; i < inputs.size(); i++) {
                var actual = futures.get(i).get();
                assertEquals(expected.get(i), actual);
                assertSame(inputs.get(i), actual.lexResult());
            }
        }
    }
}
