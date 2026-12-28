package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.*;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/** Classifies an original direct operand; never builds a second tree or evaluates it. */
final class ExpressionClassifier {
    static boolean suppressed(SyntaxNode node) {
        return node instanceof PrefixNode prefix && prefix.prefix().type() == TokenType.SEMICOLON;
    }

    private record Frame(Iterator<SyntaxNode> children, boolean inert) {}

    /** Percent is reviewable even beneath suppression or quotation. Other segment
     * markers are reviewable outside directly inert syntax. Only one O(depth)
     * iterator stack is needed, including for very wide compound expressions. */
    private static Optional<PrefixNode> readerOperation(SyntaxNode root, boolean initiallyInert, boolean percentOnly) {
        var stack = new ArrayDeque<Frame>();
        stack.push(new Frame(List.of(root).iterator(), initiallyInert));
        PrefixNode firstSegment = null;
        while (!stack.isEmpty()) {
            var frame = stack.peek();
            if (!frame.children().hasNext()) {
                stack.pop();
                continue;
            }
            var node = frame.children().next();
            switch (node) {
                case PrefixNode prefix -> {
                    var type = prefix.prefix().type();
                    if (type == TokenType.PERCENT) return Optional.of(prefix);
                    if (!percentOnly && !frame.inert() && type == TokenType.EXCLAMATION && firstSegment == null) {
                        firstSegment = prefix;
                    }
                    boolean inert = frame.inert() || type == TokenType.SEMICOLON || type == TokenType.QUOTE;
                    stack.push(new Frame(List.of(prefix.operand()).iterator(), inert));
                }
                case FormNode form -> stack.push(new Frame(form.children().iterator(),
                        frame.inert() || new DeclarationShape(form).isDirectQuote()));
                case ListNode list -> stack.push(new Frame(list.children().iterator(), frame.inert()));
                case TypedNode typed -> stack.push(new Frame(List.of(typed.operand()).iterator(), frame.inert()));
                case AtomNode ignored -> { }
            }
        }
        return Optional.ofNullable(firstSegment);
    }

    static Optional<PrefixNode> suppressedReaderEvaluation(SyntaxNode node) {
        return readerOperation(node, true, true);
    }

    SemanticExpression classify(int expressionIndex, SyntaxNode node) {
        var provenance = SourceProvenance.of(expressionIndex, node);
        var reader = readerOperation(node, false, false);
        if (reader.isPresent()) {
            return new ReviewRequiredExpression(provenance, node,
                    reader.orElseThrow().prefix().type() == TokenType.PERCENT
                            ? "Reader evaluation requires review" : "Segment expansion requires review");
        }
        return switch (node) {
            case AtomNode atom -> switch (atom.token().type()) {
                case STRING, INTEGER, CHARACTER -> new LiteralExpression(provenance, atom);
                case SYMBOL -> new SymbolicExpression(provenance, atom);
                default -> new ReviewRequiredExpression(provenance, atom, "Unsupported atom");
            };
            case FormNode form -> {
                var shape = new DeclarationShape(form);
                if (shape.isDirectQuote()) yield new QuotedExpression(provenance, form);
                var head = form.children().stream().filter(child -> !suppressed(child)).findFirst();
                if (head.filter(child -> child instanceof AtomNode atom && atom.token().type() == TokenType.SYMBOL
                        && atom.token().lexeme().equals("QUOTE")).isPresent()) {
                    yield new ReviewRequiredExpression(provenance, form, "Unsupported quotation shape");
                }
                yield new ComputedExpression(provenance, form);
            }
            case ListNode list -> new StructuredExpression(provenance, list);
            case TypedNode typed -> new TypeDesignatedExpression(provenance, typed);
            case PrefixNode prefix -> switch (prefix.prefix().type()) {
                case COMMA, DOT -> new SymbolicExpression(provenance, prefix);
                case QUOTE -> new QuotedExpression(provenance, prefix);
                default -> new ReviewRequiredExpression(provenance, prefix, "Unsupported reader representation");
            };
        };
    }
}
