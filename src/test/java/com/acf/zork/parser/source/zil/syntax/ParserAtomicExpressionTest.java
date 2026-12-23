package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static org.junit.jupiter.api.Assertions.*;

class ParserAtomicExpressionTest {
    private final Parser parser = new Parser();

    @ParameterizedTest
    @ValueSource(strings = {"FOO", "foo", "MIXED-Case", "==?", "+42", "A.B", "FOO!-OBLIST",
            "FOO\\ BAR", "FOO\\<BAR", "\\#", "-", "42A"})
    void preservesSymbolSpelling(String raw) {
        assertAtomic(raw, TokenType.SYMBOL);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "42", "-42", "00042", "-0", "999999999999999999999999",
            "-00042"})
    void preservesIntegerWithoutNumericConversion(String raw) {
        assertAtomic(raw, TokenType.INTEGER);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"\"", "\"hello\"", "\"<()>,.!#;%'\"", "\"a\\\"b\"",
            "\"a\\\\b\"", "\"A\r\nB\"", "\"😀\"", "\"a;b\""})
    void preservesStringWithoutDecoding(String raw) {
        assertAtomic(raw, TokenType.STRING);
    }

    @ParameterizedTest
    @ValueSource(strings = {"!\\A", "!\\<", "!\\>", "!\\(", "!\\)", "!\\;", "!\\,",
            "!\\.", "!\\!", "!\\\\", "!\\ ", "!\"A", "!\\\r\n"})
    void recognizesCharacterInsteadOfReaderOrDelimiter(String raw) {
        assertAtomic(raw, TokenType.CHARACTER);
    }

    private void assertAtomic(String raw, TokenType type) {
        var lexical = input(raw);
        var result = parser.parse(lexical);
        assertFalse(result.hasErrors());
        var expressions = result.document().orElseThrow().expressions();
        assertEquals(1, expressions.size());
        var atom = (AtomNode) expressions.getFirst();
        assertSame(lexical.tokens().getFirst(), atom.token());
        assertEquals(type, atom.token().type());
        assertEquals(raw, atom.token().lexeme());
        assertEquals(lexical.tokens().getFirst().span(), atom.span());
        assertSame(lexical.tokens().getLast(), result.document().orElseThrow().eof());
    }
}
