package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import java.util.stream.Collectors;

import static com.acf.zork.parser.source.zil.lexer.TokenType.*;

/** Test-only structural value, independent of source coordinates and token identity.
 * Opening/reader/atom type and raw spelling distinguish every supported node. */
record SyntaxShape(TokenType type, String raw, List<SyntaxShape> children) {
    SyntaxShape {
        children = List.copyOf(children);
    }

    static SyntaxShape atom(TokenType type, String raw) {
        return new SyntaxShape(type, raw, List.of());
    }

    static SyntaxShape symbol(String raw) {
        return atom(SYMBOL, raw);
    }

    static SyntaxShape form(SyntaxShape... children) {
        return new SyntaxShape(FORM_OPEN, "<", List.of(children));
    }

    static SyntaxShape list(SyntaxShape... children) {
        return new SyntaxShape(LIST_OPEN, "(", List.of(children));
    }

    static SyntaxShape prefix(TokenType type, String raw, SyntaxShape operand) {
        return new SyntaxShape(type, raw, List.of(operand));
    }

    static SyntaxShape typed(String designator, SyntaxShape operand) {
        return new SyntaxShape(HASH, "#", List.of(symbol(designator), operand));
    }

    static List<SyntaxShape> of(SyntaxDocument document) {
        return document.expressions().stream().map(SyntaxShape::of).toList();
    }

    static SyntaxShape of(SyntaxNode node) {
        return switch (node) {
            case AtomNode a -> atom(a.token().type(), a.token().lexeme());
            case PrefixNode p -> prefix(p.prefix().type(), p.prefix().lexeme(), of(p.operand()));
            case TypedNode t -> typed(t.designator().lexeme(), of(t.operand()));
            case FormNode f -> new SyntaxShape(FORM_OPEN, f.opening().lexeme(),
                    f.children().stream().map(SyntaxShape::of).toList());
            case ListNode l -> new SyntaxShape(LIST_OPEN, l.opening().lexeme(),
                    l.children().stream().map(SyntaxShape::of).toList());
        };
    }

    // Only used to construct synthetic generated input, never to parse it.
    String render() {
        return switch (type) {
            case FORM_OPEN -> "<" + renderChildren() + ">";
            case LIST_OPEN -> "(" + renderChildren() + ")";
            case HASH -> raw + renderChildren();
            case COMMA, DOT, QUOTE, SEMICOLON, EXCLAMATION, PERCENT -> raw + children.getFirst().render();
            default -> raw;
        };
    }

    private String renderChildren() {
        return children.stream().map(SyntaxShape::render).collect(Collectors.joining(" "));
    }

    int tokenCount() {
        int own = type == FORM_OPEN || type == LIST_OPEN ? 2 : 1;
        return own + children.stream().mapToInt(SyntaxShape::tokenCount).sum();
    }
}
