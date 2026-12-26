package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.lexer.Token;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** End-to-end test oracles; never call production invariant or grammar helpers. */
final class ParserFixtureChecks {
    private ParserFixtureChecks() {
    }

    record Input(SourcePath path, String source) {
        LexResult lex() {
            return new Lexer().lex(path, source);
        }

        Input withSource(String changed) {
            return new Input(path, changed);
        }
    }

    static Input fixture(String relative) {
        var path = new SourcePath("zil/" + relative);
        try (var stream = ParserFixtureChecks.class.getResourceAsStream("/" + path.value())) {
            if (stream == null) {
                throw new IllegalArgumentException("Missing fixture " + path);
            }
            return new Input(path, new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Input synthetic(String name, String source) {
        return new Input(new SourcePath("synthetic/" + name + ".zil"), source);
    }

    static SourceSpan span(Input input, int offset, int length) {
        var positions = CorpusConservationChecks.positions(input.source());
        return new SourceSpan(input.path(), positions[offset], positions[offset + length]);
    }

    static void assertLexicalCoverage(Input input, LexResult lexical) {
        CorpusConservationChecks.assertLexicalCoverage(input.path(), input.source(), lexical);
    }

    static SyntaxDocument assertSuccess(Input input, LexResult lexical, ParseResult result) {
        assertFalse(result.hasErrors(), input.path().toString());
        assertEquals(List.of(), result.diagnostics());
        CorpusConservationChecks.check(input.path(), input.source(), lexical, lexical.tokens(), result);
        return result.document().orElseThrow();
    }

    static SyntaxDocument parseSuccess(Input input) {
        LexResult lexical = input.lex();
        return assertSuccess(input, lexical, new Parser().parse(lexical));
    }

    static void assertFailure(Input input, LexResult lexical, List<Token> original, ParseResult result) {
        assertTrue(result.hasErrors());
        assertTrue(result.document().isEmpty());
        CorpusConservationChecks.check(input.path(), input.source(), lexical, original, result);
    }

    /** Full expected provenance (including ties) in consolidated diagnostic order. */
    record Finding(Enum<?> code, int offset, int length, Integer relatedOffset, int relatedLength) {
        Finding(Enum<?> code, int offset, int length) {
            this(code, offset, length, null, 0);
        }

        void check(Input input, com.acf.zork.parser.source.diagnostic.SourceDiagnostic actual) {
            if (actual instanceof SyntaxDiagnostic syntax) {
                assertEquals(code, syntax.code());
                assertEquals(relatedOffset == null ? Optional.empty()
                        : Optional.of(span(input, relatedOffset, relatedLength)), syntax.relatedSpan());
            } else {
                assertEquals(code, ((Diagnostic) actual).code());
                assertEquals(null, relatedOffset);
            }
            assertEquals(DiagnosticSeverity.ERROR, actual.severity());
            assertEquals(span(input, offset, length), actual.span());
            assertFalse(actual.message().isBlank());
        }
    }

    static void assertFindings(Input input, ParseResult result, List<Finding> expected) {
        assertEquals(expected.size(), result.diagnostics().size(), input.path().toString());
        for (int i = 0; i < expected.size(); i++) {
            expected.get(i).check(input, result.diagnostics().get(i));
        }
    }
}
