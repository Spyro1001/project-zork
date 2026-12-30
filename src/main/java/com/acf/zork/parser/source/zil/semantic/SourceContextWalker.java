package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.include.ResolvedDocument;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.*;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import static com.acf.zork.parser.source.zil.semantic.DeclarationContext.*;

/** Shared, non-evaluating Task 6 context traversal of an accepted syntax document.
 * Reader precedence is unchanged. Every original node is visited, including
 * descendants of inert forms. The visitor may stop without visiting later nodes.
 * The local-reader-inert flag is only the separate Task 6 expression-level
 * quotation/suppression rule for segment inspection, not declaration eligibility.
 * Consumers must restrict its use to an established property expression scope. */
public final class SourceContextWalker {
    private SourceContextWalker() {}

    public enum Quotation { NONE, DIRECT, UNSUPPORTED_SHAPE }

    @FunctionalInterface
    public interface Visitor {
        boolean visit(int expressionIndex, SyntaxNode node, DeclarationContext context,
                      Quotation quotation, boolean doublePercentContinuation, boolean localReaderInert);
    }

    private record Frame(Iterator<SyntaxNode> children, DeclarationContext context,
                         boolean doublePercentContinuation, boolean localReaderInert) {}

    public static boolean walk(ResolvedDocument document, Visitor visitor) {
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(visitor, "visitor");
        var stack = new ArrayDeque<Frame>();
        var expressions = document.document().expressions();
        for (int index = 0; index < expressions.size(); index++) {
            stack.push(single(expressions.get(index), ACTIVE_TOP_LEVEL, false, false));
            while (!stack.isEmpty()) {
                Frame frame = stack.peek();
                if (!frame.children().hasNext()) {
                    stack.pop();
                    continue;
                }
                SyntaxNode node = frame.children().next();
                DeclarationContext context = frame.context();
                DeclarationContext nested = context == ACTIVE_TOP_LEVEL ? UNSUPPORTED_NESTED : context;
                Quotation quotation = node instanceof FormNode form
                        ? new DeclarationShape(form).quotationShape() : Quotation.NONE;
                if (!visitor.visit(index, node, context, quotation, frame.doublePercentContinuation(), frame.localReaderInert())) return false;
                switch (node) {
                    case FormNode form -> {
                        var childContext = context == ACTIVE_TOP_LEVEL && quotation == Quotation.DIRECT
                                ? DIRECTLY_QUOTED : nested;
                        stack.push(new Frame(form.children().iterator(), childContext, false,
                                frame.localReaderInert() || quotation == Quotation.DIRECT));
                    }
                    case ListNode list -> stack.push(new Frame(list.children().iterator(), nested, false, frame.localReaderInert()));
                    case TypedNode typed -> stack.push(single(typed.operand(), nested, false, frame.localReaderInert()));
                    case PrefixNode prefix -> {
                        var childContext = switch (prefix.prefix().type()) {
                            case PERCENT -> READER_EVALUATION;
                            case SEMICOLON -> context == READER_EVALUATION ? context : SUPPRESSED;
                            case QUOTE -> context == ACTIVE_TOP_LEVEL ? DIRECTLY_QUOTED : nested;
                            default -> nested;
                        };
                        boolean continuation = !frame.doublePercentContinuation()
                                && prefix.prefix().type() == TokenType.PERCENT
                                && prefix.operand() instanceof PrefixNode inner
                                && inner.prefix().type() == TokenType.PERCENT
                                && prefix.prefix().span().end().equals(inner.prefix().span().start());
                        stack.push(single(prefix.operand(), childContext, continuation, frame.localReaderInert()
                                || prefix.prefix().type() == TokenType.SEMICOLON || prefix.prefix().type() == TokenType.QUOTE));
                    }
                    case AtomNode ignored -> { }
                }
            }
        }
        return true;
    }

    private static Frame single(SyntaxNode node, DeclarationContext context, boolean continuation, boolean localReaderInert) {
        return new Frame(List.of(node).iterator(), context, continuation, localReaderInert);
    }
}
