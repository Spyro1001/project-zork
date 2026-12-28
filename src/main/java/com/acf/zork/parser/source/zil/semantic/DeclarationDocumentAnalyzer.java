package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.include.ResolvedDocument;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.ListNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;
import com.acf.zork.parser.source.zil.syntax.TypedNode;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiPredicate;

import static com.acf.zork.parser.source.zil.semantic.DeclarationContext.*;

/** Stateless source-preorder walk. The sink returns false to stop immediately. */
final class DeclarationDocumentAnalyzer {
    private record Frame(Iterator<SyntaxNode> children, DeclarationContext context) {}

    boolean analyze(ResolvedDocument document, BiPredicate<DeclarationCandidate, DeclarationShape> sink) {
        var stack = new ArrayDeque<Frame>();
        var expressions = document.document().expressions();
        for (int index = 0; index < expressions.size(); index++) {
            stack.push(single(expressions.get(index), ACTIVE_TOP_LEVEL));
            while (!stack.isEmpty()) {
                Frame frame = stack.peek();
                if (!frame.children().hasNext()) {
                    stack.pop();
                    continue;
                }
                SyntaxNode node = frame.children().next();
                DeclarationContext context = frame.context();
                DeclarationContext nested = context == ACTIVE_TOP_LEVEL ? UNSUPPORTED_NESTED : context;
                switch (node) {
                    case FormNode form -> {
                        var shape = new DeclarationShape(form);
                        var kind = shape.kind();
                        if (kind.isPresent() && !sink.test(new DeclarationCandidate(kind.orElseThrow(), context,
                                SourceProvenance.of(index, form), form), shape)) return false;
                        var childContext = context == ACTIVE_TOP_LEVEL && shape.isDirectQuote()
                                ? DIRECTLY_QUOTED : nested;
                        stack.push(new Frame(form.children().iterator(), childContext));
                    }
                    case ListNode list -> stack.push(new Frame(list.children().iterator(), nested));
                    case TypedNode typed -> stack.push(single(typed.operand(), nested));
                    case PrefixNode prefix -> {
                        var childContext = switch (prefix.prefix().type()) {
                            case PERCENT -> READER_EVALUATION;
                            case SEMICOLON -> context == READER_EVALUATION ? context : SUPPRESSED;
                            case QUOTE -> context == ACTIVE_TOP_LEVEL ? DIRECTLY_QUOTED : nested;
                            default -> nested;
                        };
                        stack.push(single(prefix.operand(), childContext));
                    }
                    case AtomNode ignored -> { /* No source-text search. */ }
                }
            }
        }
        return true;
    }

    private static Frame single(SyntaxNode node, DeclarationContext context) {
        return new Frame(List.of(node).iterator(), context);
    }
}
