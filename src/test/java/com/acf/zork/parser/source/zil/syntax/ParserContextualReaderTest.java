package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static com.acf.zork.parser.source.zil.syntax.ParserTreeAssertions.assertTokenIdentity;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class ParserContextualReaderTest {
    private final Parser parser = new Parser();

    static Stream<Arguments> segments() {
        return Stream.of(
                Arguments.of("!<A>", TokenType.FORM_OPEN),
                Arguments.of("!<A (B)>", TokenType.FORM_OPEN),
                Arguments.of("!<>", TokenType.FORM_OPEN),
                Arguments.of("!,X", TokenType.COMMA),
                Arguments.of("!.X", TokenType.DOT),
                Arguments.of("!, (A)", TokenType.COMMA),
                Arguments.of("!.\r\nX", TokenType.DOT));
    }

    @ParameterizedTest
    @MethodSource("segments")
    void retainsAdjacentSegmentNotation(String source, TokenType operandStart) {
        var lexical = input("(" + source + " NEXT)");
        var document = parser.parse(lexical).document().orElseThrow();
        var list = (ListNode) document.expressions().getFirst();
        assertEquals(2, list.children().size());
        var segment = (PrefixNode) list.children().getFirst();
        assertEquals(TokenType.EXCLAMATION, segment.prefix().type());
        assertEquals(operandStart, lexical.tokens().get(2).type());
        if (operandStart == TokenType.FORM_OPEN) {
            assertTrue(segment.operand() instanceof FormNode);
        } else {
            assertEquals(operandStart, ((PrefixNode) segment.operand()).prefix().type());
        }
        assertEquals(segment.prefix().span().end(), segment.operand().span().start());
        assertTokenIdentity(lexical, document);
    }

    @ParameterizedTest
    @ValueSource(strings = {"!", "!X", "!42", "!<A !>", "! <A>", "!\n.X", "!\r\n,X",
            "!(A)", "!'X", "!;X", "!%X", "!!\\>", "#", "#TYPE X", "#T <A>", "#123"})
    void rejectsUnmodeledReaderContextsAtMarker(String source) {
        var lexical = input(source);
        var result = parser.parse(lexical);
        assertFalse(result.hasLexicalErrors());
        assertTrue(result.document().isEmpty());
        assertSame(lexical, result.lexResult());
        assertEquals(1, result.syntaxDiagnostics().size());
        var diagnostic = result.syntaxDiagnostics().getFirst();
        assertEquals(UNSUPPORTED_SYNTAX, diagnostic.code());
        // Optional !> is itself unsupported in our node model.
        int offset = source.equals("!<A !>") ? 4 : 0;
        assertEquals(1, diagnostic.span().length());
        assertEquals(offset, diagnostic.span().start().offset());
        assertTrue(diagnostic.relatedSpan().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"%X", "%<A>", "%(A)", "%.X", "%%X", "%%<A>", "%%(A)", "%%.X",
            "% %X", "%\r\n%X", "%'X"})
    void preservesPercentMarkersAndTheirOperandWithoutEvaluation(String source) {
        var lexical = input(source + " NEXT");
        var document = parser.parse(lexical).document().orElseThrow();
        var outer = (PrefixNode) document.expressions().getFirst();
        assertEquals(TokenType.PERCENT, outer.prefix().type());
        if (lexical.tokens().get(1).type() == TokenType.PERCENT) {
            var inner = (PrefixNode) outer.operand();
            assertSame(lexical.tokens().get(1), inner.prefix());
            assertEquals(source.startsWith("%%"), outer.prefix().span().end().equals(inner.prefix().span().start()));
        }
        assertEquals(source.length(), outer.span().end().offset());
        assertEquals("NEXT", ((AtomNode) document.expressions().getLast()).token().lexeme());
        assertTokenIdentity(lexical, document);
    }

    @ParameterizedTest
    @ValueSource(strings = {"!\\;", "!\\!", "!\\>", "!\\,", "!\"A", "X!-OB", "X!-"})
    void honorsLexerPrecedenceRatherThanReinterpretingAtoms(String source) {
        var lexical = input(source);
        var document = parser.parse(lexical).document().orElseThrow();
        assertTrue(document.expressions().getFirst() instanceof AtomNode);
        assertTokenIdentity(lexical, document);
    }

    @Test
    void preservesCharacterAndSegmentDistinctionInOneCompound() {
        var lexical = input("(!\\! !.X !<A> !\\>)");
        var document = parser.parse(lexical).document().orElseThrow();
        var list = (ListNode) document.expressions().getFirst();
        assertEquals(List.of(AtomNode.class, PrefixNode.class, PrefixNode.class, AtomNode.class),
                list.children().stream().map(Object::getClass).toList());
        assertTokenIdentity(lexical, document);
    }

    @Test
    void modelRejectsSegmentWithNonAdjacentOrNonSegmentOperand() {
        var marker = token(TokenType.EXCLAMATION, 0);
        assertThrows(IllegalArgumentException.class, () -> new PrefixNode(marker, atom("X", 1)));
        assertThrows(IllegalArgumentException.class, () -> new PrefixNode(marker,
                new PrefixNode(token(TokenType.DOT, 2), atom("X", 3))));
        var quote = new PrefixNode(token(TokenType.QUOTE, 1), atom("X", 2));
        assertThrows(IllegalArgumentException.class, () -> new PrefixNode(marker, quote));
    }
}
