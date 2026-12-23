package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.span;
import static org.junit.jupiter.api.Assertions.*;

class ParseSessionTest {
    @Test
    void emptyCleanSessionCanFinishWithOriginalDocument() {
        var input = input("");
        var session = new ParseSession(input);
        var document = emptyDocument(input);
        var result = session.finish(Optional.of(document));
        assertFalse(session.hasErrors());
        assertSame(input, result.lexResult());
        assertSame(document, result.document().orElseThrow());
    }

    @Test
    void cannotFinishBeforeReachingEof() {
        var input = input("X");
        var session = new ParseSession(input);
        assertThrows(IllegalStateException.class, () -> session.finish(Optional.of(emptyDocument(input))));
        assertEquals(0, session.cursor().position());
        var atom = new AtomNode(session.cursor().advance());
        var document = new SyntaxDocument(List.of(atom), session.cursor().peek());
        assertSame(document, session.finish(Optional.of(document)).document().orElseThrow());
    }

    @Test
    void lexicalErrorDoesNotPreventNavigationButDiscardsCandidate() {
        var input = input("[");
        var session = new ParseSession(input);
        assertTrue(session.hasErrors());
        assertTrue(session.cursor().check(TokenType.UNKNOWN));
        session.cursor().advance();
        var result = session.finish(Optional.of(emptyDocument(input)));
        assertTrue(result.hasLexicalErrors());
        assertFalse(result.hasSyntaxErrors());
        assertTrue(result.document().isEmpty());
    }

    @Test
    void syntaxErrorDiscardsCandidateAndPreservesFinding() {
        var input = input(">");
        var session = new ParseSession(input);
        var diagnostic = syntax("stray closer", 0, 1);
        assertFalse(session.hasErrors());
        session.report(diagnostic);
        session.cursor().advance();
        var result = session.finish(Optional.of(emptyDocument(input)));
        assertTrue(session.hasErrors());
        assertTrue(result.hasSyntaxErrors());
        assertTrue(result.document().isEmpty());
        assertSame(diagnostic, result.syntaxDiagnostics().getFirst());
    }

    @Test
    void errorSessionCanFinishWithoutCandidate() {
        var session = new ParseSession(input(""));
        session.report(syntax("finding", 0, 0));
        assertTrue(session.finish(Optional.empty()).hasErrors());
    }

    @Test
    void cleanSessionCannotFinishWithoutCandidate() {
        var session = new ParseSession(input(""));
        assertThrows(IllegalArgumentException.class, () -> session.finish(Optional.empty()));
    }

    @Test
    void independentSessionsOverIdenticalInputDoNotShareCursorOrFindings() {
        var input = input("A");
        var first = new ParseSession(input);
        var second = new ParseSession(input);
        first.cursor().advance();
        first.report(syntax("first only", 0, 1));
        assertTrue(first.hasErrors());
        assertFalse(second.hasErrors());
        assertEquals(0, second.cursor().position());
        assertSame(input.tokens().getFirst(), second.cursor().peek());
        assertEquals(1, first.finish(Optional.empty()).syntaxDiagnostics().size());
        var atom = new AtomNode(second.cursor().advance());
        assertFalse(second.finish(Optional.of(new SyntaxDocument(List.of(atom), second.cursor().peek()))).hasErrors());
    }

    @Test
    void publishedResultRemainsUnchangedAsSessionAccumulatesFindings() {
        var session = new ParseSession(input(""));
        var first = syntax("first", 0, 0);
        var second = syntax("second", 0, 0);
        session.report(first);
        var snapshot = session.finish(Optional.empty());
        session.report(second);
        assertEquals(List.of(first), snapshot.syntaxDiagnostics());
        assertEquals(List.of(first, second), session.finish(Optional.empty()).syntaxDiagnostics());
    }

    @Test
    void rejectsOutOfBoundsPrimaryAndRelatedLocationsWithoutMutatingSession() {
        var session = new ParseSession(input(""));
        assertThrows(IllegalArgumentException.class, () -> session.report(syntax("invalid", 0, 1)));
        var related = new SyntaxDiagnostic(SyntaxDiagnosticCode.MISSING_PREFIX_OPERAND, "invalid",
                span(0, 0), Optional.of(span(1, 2)));
        assertThrows(IllegalArgumentException.class, () -> session.report(related));
        assertFalse(session.hasErrors());
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> new ParseSession(null));
        var session = new ParseSession(input(""));
        assertThrows(NullPointerException.class, () -> session.report(null));
        assertThrows(NullPointerException.class, () -> session.finish(null));
        assertFalse(session.hasErrors());
    }
}
