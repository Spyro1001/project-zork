package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.ListNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;
import com.acf.zork.parser.source.zil.syntax.TypedNode;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;

/** Stateless one-document analysis. No acquisition, parsing, target traversal or evaluation. */
final class IncludeDocumentAnalyzer {
    private enum Context { TOP_LEVEL, NESTED, INERT, READER_EVALUATION }

    private record Frame(Iterator<SyntaxNode> children, Context context) {}

    DocumentIncludeAnalysis analyze(VerifiedSource source, ResolvedDocument document, int remainingCandidates) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(document, "document");
        if (remainingCandidates < 0) {
            throw new IllegalArgumentException("Negative remaining candidate budget");
        }
        document.requireMatchingSource(source.file(document.path()).orElseThrow(() ->
                new IllegalArgumentException("Document must be a verified inventory member")));

        var occurrences = new ArrayList<IncludeOccurrence>();
        var diagnostics = new ArrayList<IncludeDiagnostic>();
        int examined = 0;
        var expressions = document.document().expressions();
        var stack = new ArrayDeque<Frame>();
        for (int index = 0; index < expressions.size(); index++) {
            stack.push(new Frame(List.of(expressions.get(index)).iterator(), Context.TOP_LEVEL));
            while (!stack.isEmpty()) {
                Frame frame = stack.peek();
                if (!frame.children().hasNext()) {
                    stack.pop();
                    continue;
                }
                SyntaxNode node = frame.children().next();
                Context context = frame.context();
                Context nested = context == Context.TOP_LEVEL ? Context.NESTED : context;
                switch (node) {
                    case FormNode form -> {
                        var shape = new IncludeDirectiveShape(form);
                        if (shape.isCandidate()) {
                            if (examined == remainingCandidates) {
                                diagnostics.add(new IncludeDiagnostic(INCLUDE_RESOURCE_LIMIT_EXCEEDED,
                                        "Include candidate budget exhausted", form.span()));
                                return result(occurrences, diagnostics, examined);
                            }
                            examined++;
                            switch (context) {
                                case INERT -> { /* Count but do not recognize an active dependency. */ }
                                case NESTED, READER_EVALUATION -> diagnostics.add(new IncludeDiagnostic(
                                        UNSUPPORTED_INCLUDE_CONTEXT, "Include candidate in unsupported context", form.span()));
                                case TOP_LEVEL -> {
                                    switch (shape.assess(source, index)) {
                                        case IncludeDirectiveShape.Accepted accepted -> occurrences.add(accepted.occurrence());
                                        case IncludeDirectiveShape.Rejected rejected -> diagnostics.add(rejected.diagnostic());
                                    }
                                }
                            }
                        }
                        // Only a direct, precisely shaped quotation establishes
                        // an inert form context. Its descendants are still visited.
                        Context childContext = context == Context.TOP_LEVEL && shape.isDirectQuote()
                                ? Context.INERT : nested;
                        stack.push(new Frame(form.children().iterator(), childContext));
                    }
                    case ListNode list -> stack.push(new Frame(list.children().iterator(), nested));
                    case TypedNode typed -> stack.push(new Frame(List.of(typed.operand()).iterator(), nested));
                    case PrefixNode prefix -> {
                        Context childContext = switch (prefix.prefix().type()) {
                            case PERCENT -> Context.READER_EVALUATION;
                            case SEMICOLON -> context == Context.READER_EVALUATION ? context : Context.INERT;
                            case QUOTE -> context == Context.TOP_LEVEL ? Context.INERT : nested;
                            default -> nested;
                        };
                        stack.push(new Frame(List.of(prefix.operand()).iterator(), childContext));
                    }
                    case AtomNode ignored -> { /* Text is never scanned for directives. */ }
                }
            }
        }
        return result(occurrences, diagnostics, examined);
    }

    private static DocumentIncludeAnalysis result(List<IncludeOccurrence> occurrences,
                                                  List<IncludeDiagnostic> diagnostics, int examined) {
        return new DocumentIncludeAnalysis(occurrences,
                diagnostics.stream().sorted(IncludeDiagnostics.ORDER).toList(), examined);
    }
}
