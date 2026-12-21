package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Stateless lexical analysis of decoded ZIL source; no reader evaluation. */
public final class Lexer {
    public LexResult lex(SourcePath sourcePath, String source) {
        return new ScanSession(sourcePath, source).scan();
    }

    private static final class ScanSession {
        private final SourcePath sourcePath;
        private final String source;
        private final SourceCursor cursor;
        private final List<Token> tokens = new ArrayList<>();
        private final List<Diagnostic> diagnostics = new ArrayList<>();

        private ScanSession(SourcePath sourcePath, String source) {
            this.sourcePath = Objects.requireNonNull(sourcePath, "sourcePath");
            this.source = Objects.requireNonNull(source, "source");
            this.cursor = new SourceCursor(source);
        }

        private LexResult scan() {
            while (cursor.hasNext()) {
                int previousOffset = cursor.position().offset();
                scanNextToken();
                if (cursor.position().offset() <= previousOffset) {
                    throw new IllegalStateException("Lexer failed to advance the source cursor");
                }
            }
            emitEndOfFile();
            return new LexResult(tokens, diagnostics);
        }

        private void scanNextToken() {
            char character = cursor.peek();
            if (LexicalRules.isWhitespace(character)) {
                skipWhitespace();
                return;
            }
            var delimiter = TokenType.delimiterFor(character);
            if (delimiter.isPresent()) {
                scanFixed(delimiter.get());
                return;
            }
            if (character == '"') {
                scanString();
                return;
            }
            if (startsWith("!\\") || startsWith("!\"")) {
                scanCharacter();
                return;
            }
            var prefix = TokenType.readerPrefixFor(character);
            if (prefix.isPresent() && !startsWith("!-")) {
                scanFixed(prefix.get());
                return;
            }
            if (LexicalRules.isAtomCharacter(character) || startsWith("!-")) {
                scanAtom();
                return;
            }
            scanUnknown();
        }

        private boolean startsWith(String spelling) {
            return source.startsWith(spelling, cursor.position().offset());
        }

        private void skipWhitespace() {
            while (cursor.hasNext() && LexicalRules.isWhitespace(cursor.peek())) {
                cursor.advance();
            }
        }

        private void scanFixed(TokenType type) {
            SourcePosition start = cursor.position();
            cursor.advance();
            emitToken(type, start);
        }

        private void scanAtom() {
            SourcePosition start = cursor.position();
            boolean danglingEscape = false;
            while (cursor.hasNext()) {
                if (cursor.peek() == '\\') {
                    if (!consumeEscape()) {
                        danglingEscape = true;
                        break;
                    }
                } else if (startsWith("!-")) {
                    // Preserve MDL oblist qualifiers inside the raw atom,
                    // including the default oblist suffix with no name.
                    cursor.advance();
                    cursor.advance();
                } else if (LexicalRules.isAtomCharacter(cursor.peek())) {
                    cursor.advance();
                } else {
                    break;
                }
            }
            String raw = source.substring(start.offset(), cursor.position().offset());
            TokenType type = LexicalRules.isInteger(raw) ? TokenType.INTEGER : TokenType.SYMBOL;
            Token token = emitToken(type, start);
            if (danglingEscape) {
                report(DiagnosticCode.DANGLING_ESCAPE, "Expected character after escape", token);
            }
        }

        private void scanString() {
            SourcePosition start = cursor.position();
            cursor.advance(); // opening quote
            while (cursor.hasNext()) {
                if (cursor.peek() == '"') {
                    cursor.advance();
                    emitToken(TokenType.STRING, start);
                    return;
                }
                if (cursor.peek() == '\\') {
                    if (!consumeEscape()) {
                        break;
                    }
                } else {
                    advanceCodePoint();
                }
            }
            Token token = emitToken(TokenType.STRING, start);
            report(DiagnosticCode.UNTERMINATED_STRING, "Expected closing quotation mark", token);
        }

        /** Consume the escape and its following source character without decoding it. */
        private boolean consumeEscape() {
            cursor.advance(); // backslash
            if (!cursor.hasNext()) {
                return false;
            }
            advanceCodePoint();
            return true;
        }

        private void scanCharacter() {
            SourcePosition start = cursor.position();
            cursor.advance(); // !
            cursor.advance(); // backslash or historical double-quote alias
            if (!cursor.hasNext()) {
                Token token = emitToken(TokenType.CHARACTER, start);
                report(DiagnosticCode.INCOMPLETE_CHARACTER_LITERAL,
                        "Expected character after literal prefix", token);
                return;
            }
            int codePoint = source.codePointAt(cursor.position().offset());
            advanceCodePoint();
            Token token = emitToken(TokenType.CHARACTER, start);
            if (codePoint > 0x7F) {
                report(DiagnosticCode.INVALID_CHARACTER_LITERAL,
                        "Expected ASCII character in literal", token);
            }
        }

        /** Retain CRLF as a logical newline and consume supplementary code points together. */
        private void advanceCodePoint() {
            int codePoint = source.codePointAt(cursor.position().offset());
            for (int i = 0; i < Character.charCount(codePoint); i++) {
                cursor.advance();
            }
        }

        private void scanUnknown() {
            SourcePosition start = cursor.position();
            int codePoint = source.codePointAt(start.offset());
            advanceCodePoint();
            Token token = emitToken(TokenType.UNKNOWN, start);
            report(DiagnosticCode.UNKNOWN_CHARACTER,
                    "Unrecognized character U+%04X".formatted(codePoint), token);
        }

        private void report(DiagnosticCode code, String message, Token token) {
            diagnostics.add(new Diagnostic(code, message, token.span()));
        }

        private Token emitToken(TokenType type, SourcePosition start) {
            SourcePosition end = cursor.position();
            SourceSpan span = new SourceSpan(sourcePath, start, end);
            String lexeme = source.substring(start.offset(), end.offset());
            Token token = new Token(type, lexeme, span);
            tokens.add(token);
            return token;
        }

        private void emitEndOfFile() {
            emitToken(TokenType.EOF, cursor.position());
        }
    }
}
