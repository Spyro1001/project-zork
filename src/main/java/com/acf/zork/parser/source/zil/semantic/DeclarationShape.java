package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.ListNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.INVALID_DECLARATION;

/** Exact effective-child grammar. No body or property classification. */
final class DeclarationShape {
    private final FormNode form;

    DeclarationShape(FormNode form) {
        this.form = form;
    }

    Optional<DeclarationKind> kind() {
        var children = effective();
        if (!children.hasNext() || !(children.next() instanceof AtomNode atom)
                || atom.token().type() != TokenType.SYMBOL) return Optional.empty();
        return Optional.ofNullable(switch (atom.token().lexeme()) {
            case "ROOM" -> DeclarationKind.ROOM;
            case "OBJECT" -> DeclarationKind.OBJECT;
            case "ROUTINE" -> DeclarationKind.ROUTINE;
            case "GLOBAL" -> DeclarationKind.GLOBAL;
            case "CONSTANT" -> DeclarationKind.CONSTANT;
            case "DIRECTIONS" -> DeclarationKind.DIRECTIONS;
            case "PROPDEF" -> DeclarationKind.PROPDEF;
            default -> null;
        });
    }

    boolean isDirectQuote() {
        return quotationShape() == SourceContextWalker.Quotation.DIRECT;
    }

    SourceContextWalker.Quotation quotationShape() {
        var children = effective();
        if (!children.hasNext() || !(children.next() instanceof AtomNode atom)
                || atom.token().type() != TokenType.SYMBOL || !atom.token().lexeme().equals("QUOTE")) {
            return SourceContextWalker.Quotation.NONE;
        }
        return children.hasNext() && consumeLast(children)
                ? SourceContextWalker.Quotation.DIRECT : SourceContextWalker.Quotation.UNSUPPORTED_SHAPE;
    }

    private static boolean consumeLast(Iterator<SyntaxNode> children) {
        children.next();
        return !children.hasNext();
    }

    private Iterator<SyntaxNode> effective() {
        return form.children().stream().filter(node -> !suppressed(node)).iterator();
    }

    private static boolean suppressed(SyntaxNode node) {
        return node instanceof PrefixNode prefix && prefix.prefix().type() == TokenType.SEMICOLON;
    }

    static SymbolEligibility eligibility(AtomNode atom) {
        String spelling = atom.token().lexeme();
        return spelling.indexOf('\\') >= 0 || spelling.contains("!-")
                ? SymbolEligibility.REVIEW_REQUIRED : SymbolEligibility.ORDINARY;
    }

    sealed interface Assessment permits Header, Rejected {}
    record Header(List<AtomNode> symbols, Optional<SemanticDiagnostic> structuralFinding) implements Assessment {
        Header {
            symbols = List.copyOf(symbols);
        }
    }
    record Rejected(SemanticDiagnostic diagnostic) implements Assessment {}

    /** Arity and all required symbol token types precede identifier eligibility.
     * The parameter-list finding is deferred until eligibility is reported. */
    Assessment assess(DeclarationKind kind) {
        var children = effective();
        children.next(); // recognized head
        if (!children.hasNext()) return reject("Declaration requires an identifier", form);
        SyntaxNode first = children.next();
        if (kind == DeclarationKind.DIRECTIONS) {
            var symbols = new ArrayList<AtomNode>();
            SyntaxNode member = first;
            while (true) {
                if (!(member instanceof AtomNode atom) || atom.token().type() != TokenType.SYMBOL) {
                    return reject("Direction member must be a symbol", member);
                }
                symbols.add(atom);
                if (!children.hasNext()) break;
                member = children.next();
            }
            return new Header(symbols, Optional.empty());
        }

        SyntaxNode third = null;
        switch (kind) {
            case ROUTINE, GLOBAL, CONSTANT, PROPDEF -> {
                if (!children.hasNext()) return reject("Declaration requires another effective operand", form);
                third = children.next();
                if (kind != DeclarationKind.ROUTINE && children.hasNext()) {
                    return reject("Declaration has excessive effective operands", form);
                }
            }
            case ROOM, OBJECT -> { /* body deferred to Task 6d */ }
            case DIRECTIONS -> throw new IllegalStateException("Direction members already handled");
        }
        if (!(first instanceof AtomNode atom) || atom.token().type() != TokenType.SYMBOL) {
            return reject("Declaration identifier must be a symbol", first);
        }
        Optional<SemanticDiagnostic> structuralFinding = kind == DeclarationKind.ROUTINE && !(third instanceof ListNode)
                ? Optional.of(finding("Routine parameter list must be a list", third)) : Optional.empty();
        return new Header(List.of(atom), structuralFinding);
    }

    private static Rejected reject(String message, SyntaxNode node) {
        return new Rejected(finding(message, node));
    }

    private static SemanticDiagnostic finding(String message, SyntaxNode node) {
        return new SemanticDiagnostic(INVALID_DECLARATION, message, node.span());
    }
}
