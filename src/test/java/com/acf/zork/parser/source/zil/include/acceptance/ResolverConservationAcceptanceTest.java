package com.acf.zork.parser.source.zil.include.acceptance;

import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.include.IncludeLoadMode;
import com.acf.zork.parser.source.zil.include.IncludeOccurrence;
import com.acf.zork.parser.source.zil.include.IncludeResolver;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.CompoundNode;
import com.acf.zork.parser.source.zil.syntax.Parser;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;
import com.acf.zork.parser.source.zil.syntax.TypedNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.include.acceptance.AcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class ResolverConservationAcceptanceTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();

    @ParameterizedTest @ValueSource(strings = {"\n", "\r\n", "\r"})
    void completeDocumentAndTokenConservationAcrossLineEndings(String newline) throws IOException {
        String entry = String.join(newline, "  ", "\"雪😀 text;<>\"", ";<INSERT-FILE \"decoy\">",
                "#TYPE (<X !\\A> '<Y> ,Z .W)", "<;COMMENT INSERT-FILE ;X \"ALPHA\" ;Y T>",
                "<INSERT-FILE \"BETA\" <;NOTE>>", "'<INSERT-FILE \"decoy\">", "(A %<B> %%<C>)", "  ");
        String alpha = String.join(newline, "\"a\" <INSERT-FILE \"leaf\">", "<OTHER ;<NOTE> (X Y)>", " ");
        String beta = "  <INSERT-FILE \"LEAF\"> <INSERT-FILE \"LEAF\" T>  ";
        String leaf = " \t\"😀\"" + newline + "<DATA #TYPE (X Y)> " + newline;
        Map<String, String> text = Map.of("pkg/entry.zil", entry, "pkg/alpha.zil", alpha,
                "pkg/beta.zil", beta, "pkg/leaf.zil", leaf, "pkg/unreferenced.zil", "<");
        var source = verify(root, "pkg/entry.zil", text);
        var graph = success(resolver.resolve(source, TOOL));
        assertEquals(List.of(path("pkg/entry.zil"), path("pkg/alpha.zil"), path("pkg/leaf.zil"), path("pkg/beta.zil")),
                graph.documents().stream().map(d -> d.path()).toList());
        assertEquals(new ImportIdentity(source.manifest().source(), TOOL), graph.identity());
        assertSame(source.manifest(), graph.manifest());
        assertEquals(List.of(entry("pkg/unreferenced.zil", "<")), graph.unreferencedFiles());
        assertEquals(5, graph.occurrences().size());
        assertEquals(List.of(IncludeLoadMode.EXPLICIT_TRUE, IncludeLoadMode.EXPLICIT_FALSE, IncludeLoadMode.OMITTED,
                IncludeLoadMode.OMITTED, IncludeLoadMode.EXPLICIT_TRUE),
                graph.occurrences().stream().map(IncludeOccurrence::loadMode).toList());

        for (var document : graph.documents()) {
            String file = document.path().value();
            String original = text.get(file);
            assertEquals(entry(file, original), document.entry());
            assertEquals(original.getBytes(StandardCharsets.UTF_8).length, document.entry().byteLength());
            assertEquals(original, source.file(document.path()).orElseThrow().text());
            var independentLex = new Lexer().lex(document.path(), original);
            var independentParse = new Parser().parse(independentLex);
            assertEquals(independentLex, document.parseResult().lexResult());
            assertEquals(independentParse, document.parseResult());
            assertEquals(independentParse.document().orElseThrow(), document.document());
            var flattened = new ArrayList<Token>();
            for (SyntaxNode node : document.document().expressions()) flatten(node, flattened);
            flattened.add(document.document().eof());
            var tokens = document.parseResult().lexResult().tokens();
            assertEquals(tokens.size(), flattened.size());
            assertEquals(TokenType.EOF, tokens.getLast().type());
            assertSame(tokens.getLast(), document.document().eof());
            assertEquals(span(file, original, 0, original.length()), document.document().span());
            int previous = 0;
            for (int i = 0; i < tokens.size(); i++) {
                var token = tokens.get(i);
                assertSame(token, flattened.get(i));
                int start = token.span().start().offset();
                int end = token.span().end().offset();
                assertTrue(start >= previous);
                assertEquals(token.lexeme(), original.substring(start, end));
                assertEquals(span(file, original, start, end), token.span());
                assertTrue(original.substring(previous, start).chars().allMatch(Character::isWhitespace));
                previous = end;
            }
            assertEquals(original.length(), previous);
        }

        var first = graph.occurrences().getFirst();
        assertEquals(3, first.expressionIndex());
        // Whitespace is not an expression; the typed expression precedes the directive.
        // There are STRING, suppression, and typed expression at indices 0..2.
        assertEquals(spanOf("pkg/entry.zil", entry, "<;COMMENT INSERT-FILE ;X \"ALPHA\" ;Y T>"), first.directiveSpan());
        assertEquals(spanOf("pkg/entry.zil", entry, "\"ALPHA\""), first.targetSpan());
        int mode = entry.indexOf(";Y T>") + 3;
        assertEquals(Optional.of(span("pkg/entry.zil", entry, mode, mode + 1)), first.modeSpan());
        var second = graph.occurrences().get(1);
        assertEquals(spanOf("pkg/entry.zil", entry, "<;NOTE>"), second.modeSpan().orElseThrow());
        for (var occurrence : graph.occurrences()) {
            var document = graph.document(occurrence.includingPath()).orElseThrow();
            assertEquals(document.document().expressions().get(occurrence.expressionIndex()).span(), occurrence.directiveSpan());
            assertTrue(graph.document(occurrence.targetPath()).isPresent());
        }
    }

    /** Test-only recursive token traversal over small fixtures; no production AST walker used. */
    private static void flatten(SyntaxNode node, List<Token> tokens) {
        switch (node) {
            case AtomNode atom -> tokens.add(atom.token());
            case CompoundNode compound -> {
                tokens.add(compound.opening());
                for (SyntaxNode child : compound.children()) flatten(child, tokens);
                tokens.add(compound.closing());
            }
            case PrefixNode prefix -> {
                tokens.add(prefix.prefix());
                flatten(prefix.operand(), tokens);
            }
            case TypedNode typed -> {
                tokens.add(typed.marker());
                tokens.add(typed.designator());
                flatten(typed.operand(), tokens);
            }
        }
    }

    @Test void graphAndDocumentCollectionsCannotBeMutatedThroughPublicApi() throws IOException {
        var source = verify(root, "main.zil", Map.of("main.zil", "<INSERT-FILE \"A\">", "a.zil", "", "unused.zil", ""));
        var graph = success(resolver.resolve(source, TOOL));
        assertThrows(UnsupportedOperationException.class, () -> graph.documents().clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.occurrences().clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.outgoing(path("main.zil")).clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.unreferencedFiles().clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.entryPoint().document().expressions().clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.entryPoint().parseResult().lexResult().tokens().clear());
        assertTrue(graph.document(path("unused.zil")).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> graph.outgoing(path("unused.zil")));
        assertEquals(graph, success(resolver.resolve(source, TOOL)));
    }
}
