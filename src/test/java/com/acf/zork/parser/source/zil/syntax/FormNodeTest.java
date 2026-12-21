package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import org.junit.jupiter.api.Test;

import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class FormNodeTest {
    @Test
    void retainsAngleDelimitersAndAllowsEmptyForm() {
        var tokens = lex("<>");
        var form = new FormNode(tokens.get(0), List.of(), tokens.get(1));
        assertSame(tokens.get(0), form.opening());
        assertSame(tokens.get(1), form.closing());
        assertTrue(form.children().isEmpty());
        assertEquals(span(0, 2), form.span());
    }

    @Test
    void preservesMixedChildrenAndRecordEquality() {
        var tokens = lex("<F (42) <>>");
        var list = new ListNode(tokens.get(2), List.of(new AtomNode(tokens.get(3))), tokens.get(4));
        var inner = new FormNode(tokens.get(5), List.of(), tokens.get(6));
        var children = List.<SyntaxNode>of(new AtomNode(tokens.get(1)), list, inner);
        var outer = new FormNode(tokens.get(0), children, tokens.get(7));
        var equal = new FormNode(tokens.get(0), List.copyOf(children), tokens.get(7));
        assertEquals(children, outer.children());
        assertSame(list, outer.children().get(1));
        assertEquals(span(0, 11), outer.span());
        assertEquals(equal, outer);
        assertEquals(equal.hashCode(), outer.hashCode());
    }
}
