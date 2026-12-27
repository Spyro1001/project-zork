package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static org.junit.jupiter.api.Assertions.*;

class ParserCompoundTest {
    private final Parser parser = new Parser();

    // Hand-authored shape descriptions: F=form, L=list; leaves use token categories.
    static Stream<Arguments> structures() {
        return Stream.of(
                Arguments.of("<>", "F[]"),
                Arguments.of("()", "L[]"),
                Arguments.of("<A>", "F[SYMBOL]"),
                Arguments.of("(A)", "L[SYMBOL]"),
                Arguments.of("<42>", "F[INTEGER]"),
                Arguments.of("(42)", "L[INTEGER]"),
                Arguments.of("<\"S\">", "F[STRING]"),
                Arguments.of("(\"S\")", "L[STRING]"),
                Arguments.of("<!\\>>", "F[CHARACTER]"),
                Arguments.of("(!\\))", "L[CHARACTER]"),
                Arguments.of("<A 1 \"S\" !\\X>", "F[SYMBOL,INTEGER,STRING,CHARACTER]"),
                Arguments.of("(A 1 \"S\" !\\X)", "L[SYMBOL,INTEGER,STRING,CHARACTER]"),
                Arguments.of("<()>", "F[L[]]"),
                Arguments.of("(<>)", "L[F[]]"),
                Arguments.of("<<>>", "F[F[]]"),
                Arguments.of("(())", "L[L[]]"),
                Arguments.of("<A (B <C (D)>)>", "F[SYMBOL,L[SYMBOL,F[SYMBOL,L[SYMBOL]]]]"),
                Arguments.of("(A <B (C <D>)>)", "L[SYMBOL,F[SYMBOL,L[SYMBOL,F[SYMBOL]]]]"),
                Arguments.of("<(A)(B)(C)>", "F[L[SYMBOL],L[SYMBOL],L[SYMBOL]]"),
                Arguments.of("(<A><B><C>)", "L[F[SYMBOL],F[SYMBOL],F[SYMBOL]]"),
                Arguments.of("<A <> B () C>", "F[SYMBOL,F[],SYMBOL,L[],SYMBOL]"),
                Arguments.of("(A () B <> C)", "L[SYMBOL,L[],SYMBOL,F[],SYMBOL]"),
                Arguments.of("<<A><B> <C>>", "F[F[SYMBOL],F[SYMBOL],F[SYMBOL]]"),
                Arguments.of("((A)(B) (C))", "L[L[SYMBOL],L[SYMBOL],L[SYMBOL]]"),
                Arguments.of("<\r\n ( \t <\"<>\"> ) -1\r\n>", "F[L[F[STRING]],INTEGER]"),
                Arguments.of("( <> () <()> (<>) )", "L[F[],L[],F[L[]],L[F[]]]"));
    }

    @ParameterizedTest
    @MethodSource("structures")
    void recognizesGrammarAndPreservesOuterDelimiters(String source, String expectedShape) {
        var lexical = input(source);
        var result = parser.parse(lexical);
        assertFalse(result.hasErrors());
        var document = result.document().orElseThrow();
        assertEquals(1, document.expressions().size());
        var root = (CompoundNode) document.expressions().getFirst();
        assertEquals(expectedShape, shape(root));
        assertSame(lexical.tokens().getFirst(), root.opening());
        assertSame(lexical.tokens().get(lexical.tokens().size() - 2), root.closing());
        assertSame(lexical.tokens().getLast(), document.eof());
        assertEquals(source.length(), root.span().length());
    }

    private static String shape(SyntaxNode node) {
        return switch (node) {
            case AtomNode atom -> atom.token().type().name();
            case FormNode form -> "F" + childShapes(form.children());
            case ListNode list -> "L" + childShapes(list.children());
            case PrefixNode prefix -> throw new AssertionError("Compound-only fixture unexpectedly produced a reader node");
            case TypedNode typed -> throw new AssertionError("Compound-only fixture unexpectedly produced a typed node");
        };
    }

    private static String childShapes(List<SyntaxNode> children) {
        return "[" + String.join(",", children.stream().map(ParserCompoundTest::shape).toList()) + "]";
    }
}
