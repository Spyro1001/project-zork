package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;

import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;

final class ParserTestInputs {
    private ParserTestInputs() {
    }

    static LexResult input(String source) {
        return new Lexer().lex(PATH, source);
    }

    static LexResult stream(Token... tokens) {
        return new LexResult(List.of(tokens), List.of());
    }

    static SyntaxDocument emptyDocument(LexResult input) {
        return new SyntaxDocument(List.of(), input.tokens().getLast());
    }

    static SyntaxDiagnostic syntax(String message, int start, int end) {
        return new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX, message, span(start, end));
    }

    static Diagnostic lexical(String message, int start, int end) {
        return new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, message, span(start, end));
    }

    static LexResult single(TokenType type) {
        var t = token(type, 0);
        return type == TokenType.EOF ? stream(t) : stream(t, token(TokenType.EOF, t.lexeme().length()));
    }
}
