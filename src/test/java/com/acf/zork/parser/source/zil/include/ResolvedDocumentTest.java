package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.syntax.SyntaxDocument;
import com.acf.zork.parser.source.zil.lexer.Token;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class ResolvedDocumentTest {
    @TempDir Path root;

    @ParameterizedTest @ValueSource(strings = {"", "  ", "<OTHER>", "<OTHER>\r\n<INSERT-FILE \"ALPHA\">", ";\"comment\""})
    void retainsOriginalVerifiedEntryAndParse(String text) throws IOException {
        var file = verified(root, "a.zil", Map.of("a.zil", text)).entryPoint();
        var parsed = parse(file);
        var document = new ResolvedDocument(file, parsed);
        assertSame(file.entry(), document.entry());
        assertSame(parsed, document.parseResult());
        assertSame(parsed.document().orElseThrow(), document.document());
        assertSame(parsed.lexResult().tokens().getLast(), document.document().eof());
        assertEquals(text.length(), document.document().span().length());
        assertEquals(path("a.zil"), document.path());
    }

    @ParameterizedTest @ValueSource(strings = {"<", ")", "\"unclosed"})
    void rejectsFailedParse(String text) throws IOException {
        var file = verified(root, "a.zil", Map.of("a.zil", text)).entryPoint();
        var parsed = parse(file);
        assertTrue(parsed.hasErrors());
        assertThrows(IllegalArgumentException.class, () -> new ResolvedDocument(file, parsed));
    }

    @Test void rejectsWrongPathEvenWhenTextMatches() throws IOException {
        var file = verified(root, "a.zil", Map.of("a.zil", "<OTHER>")).entryPoint();
        assertThrows(IllegalArgumentException.class, () -> new ResolvedDocument(file, parse(path("b.zil"), file.text())));
    }

    @Test void rejectsWrongExtent() throws IOException {
        var file = verified(root, "a.zil", Map.of("a.zil", "<OTHER>")).entryPoint();
        assertThrows(IllegalArgumentException.class, () -> new ResolvedDocument(file, parse(file.path(), "")));
    }

    @Test void rejectsDifferentTokenSpellingAtSamePathAndExtent() throws IOException {
        var file = verified(root, "a.zil", Map.of("a.zil", "<OTHER>")).entryPoint();
        assertThrows(IllegalArgumentException.class, () -> new ResolvedDocument(file, parse(file.path(), "<FAKER>")));
    }

    @Test void rejectsCopiedEofEvenWithEqualValue() throws IOException {
        var file = verified(root, "a.zil", Map.of("a.zil", "<OTHER>")).entryPoint();
        var parsed = parse(file);
        var original = parsed.document().orElseThrow();
        var eof = original.eof();
        var copied = new Token(eof.type(), eof.lexeme(), eof.span());
        var altered = new ParseResult(parsed.lexResult(),
                Optional.of(new SyntaxDocument(original.expressions(), copied)), parsed.syntaxDiagnostics());
        assertThrows(IllegalArgumentException.class, () -> new ResolvedDocument(file, altered));
    }

    @Test void rejectsNullInputs() throws IOException {
        var file = verified(root, "a.zil", Map.of("a.zil", "")).entryPoint();
        assertThrows(NullPointerException.class, () -> new ResolvedDocument(null, parse(file)));
        assertThrows(NullPointerException.class, () -> new ResolvedDocument(file, null));
    }

    @Test void summaryDoesNotPrintSourceText() throws IOException {
        var doc = document(verified(root, "a.zil", Map.of("a.zil", "<PRIVATE-SYNTHETIC>")), "a.zil");
        assertFalse(doc.toString().contains("PRIVATE-SYNTHETIC"));
    }
}
