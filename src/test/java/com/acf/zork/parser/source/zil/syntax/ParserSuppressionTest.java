package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static com.acf.zork.parser.source.zil.syntax.ParserTreeAssertions.assertTokenIdentity;
import static org.junit.jupiter.api.Assertions.*;

class ParserSuppressionTest {
    private final Parser parser = new Parser();

    static Stream<Arguments> cases() {
        return Stream.of("", " ", "\n", "\r\n")
                .flatMap(gap -> Stream.of("X", "\"line 1\r\nline ; 2\"", "<A (B)>",
                                "(A <B>)", "'<A>", "!,X", "%%<A>")
                        .map(operand -> Arguments.of(gap, operand)));
    }

    @ParameterizedTest
    @MethodSource("cases")
    void retainsSuppressionAndExactlyOneOperand(String gap, String operand) {
        var lexical = input("<BEFORE ;" + gap + operand + " AFTER>");
        var document = parser.parse(lexical).document().orElseThrow();
        var form = (FormNode) document.expressions().getFirst();
        assertEquals(3, form.children().size());
        assertEquals("BEFORE", ((AtomNode) form.children().getFirst()).token().lexeme());
        var suppressed = (PrefixNode) form.children().get(1);
        assertEquals(TokenType.SEMICOLON, suppressed.prefix().type());
        assertEquals(9 + gap.length(), suppressed.operand().span().start().offset());
        assertEquals(9 + gap.length() + operand.length(), suppressed.span().end().offset());
        assertEquals("AFTER", ((AtomNode) form.children().getLast()).token().lexeme());
        assertTokenIdentity(lexical, document);
    }

    @Test
    void suppressionIsNotLineCommentAndCanContainFurtherSuppressionInCompound() {
        var lexical = input(";<A ;(B C) D> E ;F G");
        var document = parser.parse(lexical).document().orElseThrow();
        assertEquals(4, document.expressions().size());
        var outer = (PrefixNode) document.expressions().getFirst();
        var form = (FormNode) outer.operand();
        assertEquals(3, form.children().size());
        var inner = (PrefixNode) form.children().get(1);
        assertEquals(TokenType.SEMICOLON, inner.prefix().type());
        assertTrue(inner.operand() instanceof ListNode);
        assertEquals("E", ((AtomNode) document.expressions().get(1)).token().lexeme());
        assertEquals("G", ((AtomNode) document.expressions().getLast()).token().lexeme());
        assertTokenIdentity(lexical, document);
    }

    @ParameterizedTest
    @ValueSource(strings = {";;X Y", "';X Y", ",;X Y", ".;X Y", "%;X Y", "% ;<A> B", ";;<A> B",
            ";';X Y"})
    void diagnosesAmbiguousSuppressionRatherThanGuessingEnclosingReaderBinding(String source) {
        var lexical = input(source);
        var result = parser.parse(lexical);
        assertTrue(result.document().isEmpty());
        assertFalse(result.hasLexicalErrors());
        assertEquals(1, result.syntaxDiagnostics().size());
        var finding = result.syntaxDiagnostics().getFirst();
        assertEquals(UNSUPPORTED_SYNTAX, finding.code());
        int offset = source.lastIndexOf(';');
        assertEquals(offset, finding.span().start().offset());
        assertEquals(1, finding.span().length());
        assertSame(lexical, result.lexResult());
    }
}
