package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.include.ResolvedDocument;
import com.acf.zork.parser.source.zil.syntax.FormNode;

import java.util.function.BiPredicate;

/** Stateless source-preorder walk using the shared Task 6 reader/context policy. */
final class DeclarationDocumentAnalyzer {
    boolean analyze(ResolvedDocument document, BiPredicate<DeclarationCandidate, DeclarationShape> sink) {
        return SourceContextWalker.walk(document, (index, node, context, quotation, continuation, localReaderInert) -> {
            if (!(node instanceof FormNode form)) return true;
            var shape = new DeclarationShape(form);
            var kind = shape.kind();
            return kind.isEmpty() || sink.test(new DeclarationCandidate(kind.orElseThrow(), context,
                    SourceProvenance.of(index, form), form), shape);
        });
    }
}
