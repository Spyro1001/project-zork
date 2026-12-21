package com.acf.zork.parser.source.zil.syntax;

import java.util.List;
import org.junit.jupiter.api.Test;

import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class ListNodeTest {
    @Test
    void retainsParenthesesAndAllowsEmptyList() {
        var tokens = lex("()");
        var list = new ListNode(tokens.get(0), List.of(), tokens.get(1));
        assertSame(tokens.get(0), list.opening());
        assertSame(tokens.get(1), list.closing());
        assertTrue(list.children().isEmpty());
        assertEquals(span(0, 2), list.span());
    }

    @Test
    void preservesNestedFormAndPrefixOperands() {
        var tokens = lex("(<A> ,B)");
        var form = new FormNode(tokens.get(1), List.of(new AtomNode(tokens.get(2))), tokens.get(3));
        var prefix = new PrefixNode(tokens.get(4), new AtomNode(tokens.get(5)));
        var list = new ListNode(tokens.get(0), List.of(form, prefix), tokens.get(6));
        assertEquals(List.of(form, prefix), list.children());
        assertEquals(span(0, 8), list.span());
        var equal = new ListNode(tokens.get(0), List.of(form, prefix), tokens.get(6));
        assertEquals(equal, list);
        assertEquals(equal.hashCode(), list.hashCode());
    }
}
