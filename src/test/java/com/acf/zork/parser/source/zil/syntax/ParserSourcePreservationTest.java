package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.PATH;
import static org.junit.jupiter.api.Assertions.*;

class ParserSourcePreservationTest {
    private final Parser parser = new Parser();

    @ParameterizedTest
    @ValueSource(strings = {" ", "\t", "\n", "\r", "\r\n", " \r\n\t", "\f"})
    void preservesNestedTokenIdentitiesAndSiblingOrderingAcrossWhitespace(String gap) {
        var lexical = input(gap + "<A" + gap + "(0042" + gap + "<\"😀\">)" + gap + "a>" + gap + "B");
        var document = parser.parse(lexical).document().orElseThrow();
        var form = (FormNode) document.expressions().get(0);
        var list = (ListNode) form.children().get(1);
        var inner = (FormNode) list.children().get(1);
        // Independent token indices for this specific fixture; exhaustive
        // independent conservation across arbitrary trees is Task 4e.
        var tokens = lexical.tokens();
        assertSame(tokens.get(0), form.opening());
        assertSame(tokens.get(1), ((AtomNode) form.children().get(0)).token());
        assertSame(tokens.get(2), list.opening());
        assertSame(tokens.get(3), ((AtomNode) list.children().get(0)).token());
        assertSame(tokens.get(4), inner.opening());
        assertSame(tokens.get(5), ((AtomNode) inner.children().getFirst()).token());
        assertSame(tokens.get(6), inner.closing());
        assertSame(tokens.get(7), list.closing());
        assertSame(tokens.get(8), ((AtomNode) form.children().get(2)).token());
        assertSame(tokens.get(9), form.closing());
        assertSame(tokens.get(10), ((AtomNode) document.expressions().get(1)).token());
        assertSame(tokens.get(11), document.eof());
        assertEquals(2, document.expressions().size());
        assertEquals(3, form.children().size());
        assertEquals(2, list.children().size());
        assertEquals(1, inner.children().size());
    }

    @Test
    void verifiesIndependentUtf16AndCrLfCoordinates() {
        var document = parser.parse(input(" \r\n<(\r\"😀\")>\t")).document().orElseThrow();
        var form = (FormNode) document.expressions().getFirst();
        var list = (ListNode) form.children().getFirst();
        var atom = (AtomNode) list.children().getFirst();
        assertEquals(new SourceSpan(PATH, new SourcePosition(3, 2, 1), new SourcePosition(12, 3, 7)),
                form.span());
        assertEquals(new SourceSpan(PATH, new SourcePosition(4, 2, 2), new SourcePosition(11, 3, 6)),
                list.span());
        assertEquals(new SourceSpan(PATH, new SourcePosition(6, 3, 1), new SourcePosition(10, 3, 5)),
                atom.span());
        assertEquals(new SourceSpan(PATH, new SourcePosition(0, 1, 1), new SourcePosition(13, 3, 8)),
                document.span());
    }

    @Test
    void returnsImmutableChildrenAndDocumentExpressions() {
        var document = parser.parse(input("<A (B)>")).document().orElseThrow();
        var root = (FormNode) document.expressions().getFirst();
        var list = (ListNode) root.children().getLast();
        assertThrows(UnsupportedOperationException.class, () -> document.expressions().clear());
        assertThrows(UnsupportedOperationException.class, () -> root.children().clear());
        assertThrows(UnsupportedOperationException.class, () -> list.children().clear());
    }

    @Test
    void distinguishesCaseAndRawNumericSpelling() {
        var document = parser.parse(input("<A 42> <A 0042> <a 42>")).document().orElseThrow();
        var spellings = document.expressions().stream()
                .map(node -> ((FormNode) node).children().stream()
                        .map(child -> ((AtomNode) child).token().lexeme()).toList()).toList();
        assertEquals(List.of(List.of("A", "42"), List.of("A", "0042"), List.of("a", "42")), spellings);
    }
}
