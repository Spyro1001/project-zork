package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Stateless lexical analysis of decoded ZIL source.
 * The initial scanner recognizes whitespace and structural delimiters;
 * other lexical constructs are handled by recovery until recognition is added.
 */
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
            if (isWhitespace(character)) {
                skipWhitespace();
                return;
            }

            TokenType.delimiterFor(character).ifPresentOrElse(
                    this::scanDelimiter, this::scanUnknown);
        }

        private static boolean isWhitespace(char character) {
            return switch (character) {
                case ' ', '\t', '\n', '\r', '\f' -> true;
                default -> false;
            };
        }

        private void skipWhitespace() {
            while (cursor.hasNext() && isWhitespace(cursor.peek())) {
                cursor.advance();
            }
        }

        private void scanDelimiter(TokenType type) {
            SourcePosition start = cursor.position();
            cursor.advance();
            emitToken(type, start);
        }

        /** Temporary fallback for constructs not yet recognized in task 3c. */
        private void scanUnknown() {
            SourcePosition start = cursor.position();
            int codePoint = source.codePointAt(start.offset());
            // SourceCursor advances by UTF-16 units. Preserve a surrogate pair
            // as one unknown token rather than emitting two diagnostics.
            for (int i = 0; i < Character.charCount(codePoint); i++) {
                cursor.advance();
            }
            Token token = emitToken(TokenType.UNKNOWN, start);
            diagnostics.add(new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER,
                    "Unrecognized character U+%04X".formatted(codePoint), token.span()));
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
