package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;

import java.util.List;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;

/** Shared, non-evaluating grammar for claimed and discovered direct directives.
 * Four effective children suffice to distinguish all supported arities from
 * excessive arity, regardless of the number of suppressed original children. */
public final class IncludeDirectiveShape {
    private final FormNode form;
    private final List<SyntaxNode> effective;

    IncludeDirectiveShape(FormNode form) {
        this.form = form;
        effective = form.children().stream().filter(node -> !suppressed(node)).limit(4).toList();
    }

    /** Uses the original effective-child rule; does not resolve a dependency. */
    public static boolean isCandidate(FormNode form) {
        return new IncludeDirectiveShape(form).isCandidate();
    }

    boolean isCandidate() {
        return hasHead("INSERT-FILE");
    }

    boolean isDirectQuote() {
        return effective.size() == 2 && hasHead("QUOTE");
    }

    private boolean hasHead(String spelling) {
        return !effective.isEmpty() && isSymbol(effective.getFirst(), spelling);
    }

    private static boolean suppressed(SyntaxNode node) {
        return node instanceof PrefixNode prefix && prefix.prefix().type() == TokenType.SEMICOLON;
    }

    private static boolean isSymbol(SyntaxNode node, String spelling) {
        return node instanceof AtomNode atom && atom.token().type() == TokenType.SYMBOL
                && atom.token().lexeme().equals(spelling);
    }

    sealed interface Finding permits Accepted, Rejected {}
    record Accepted(IncludeOccurrence occurrence) implements Finding {}
    record Rejected(IncludeDiagnostic diagnostic) implements Finding {}

    Finding assess(VerifiedSource source, int index) {
        if (!isCandidate()) {
            throw new IllegalArgumentException("Expected an include candidate");
        }
        if (effective.size() < 2 || effective.size() > 3) {
            return reject(INVALID_INCLUDE_DIRECTIVE, "Include requires one target and at most one loading mode", form);
        }
        SyntaxNode target = effective.get(1);
        if (!(target instanceof AtomNode atom)) {
            return reject(UNSUPPORTED_INCLUDE_TARGET, "Computed include targets are unsupported", target);
        }
        if (atom.token().type() != TokenType.STRING) {
            return reject(INVALID_INCLUDE_DIRECTIVE, "Include target must be a string", target);
        }
        IncludeLoadMode mode = IncludeLoadMode.OMITTED;
        Optional<SyntaxNode> modeNode = Optional.empty();
        if (effective.size() == 3) {
            SyntaxNode explicit = effective.get(2);
            modeNode = Optional.of(explicit);
            if (isSymbol(explicit, "T")) {
                mode = IncludeLoadMode.EXPLICIT_TRUE;
            } else if (explicit instanceof FormNode empty
                    && empty.children().stream().allMatch(IncludeDirectiveShape::suppressed)) {
                mode = IncludeLoadMode.EXPLICIT_FALSE;
            } else {
                return reject(UNSUPPORTED_INCLUDE_LOAD_MODE, "Unsupported include loading mode", explicit);
            }
        }
        var mapped = IncludeTargetMapper.map(source.manifest().source().entryPath(), atom.token().lexeme());
        if (mapped.isEmpty()) {
            return reject(INVALID_INCLUDE_PATH, "Invalid include logical name", target);
        }
        var path = mapped.orElseThrow();
        if (source.file(path).isEmpty()) {
            return new Rejected(new IncludeDiagnostic(INCLUDE_TARGET_NOT_FOUND, "Include target is absent from verified inventory",
                    target.span(), Optional.of(path), Optional.empty()));
        }
        return new Accepted(new IncludeOccurrence(index, form.span(), target.span(), path, mode,
                modeNode.map(SyntaxNode::span)));
    }

    private static Rejected reject(IncludeDiagnosticCode code, String message, SyntaxNode node) {
        return new Rejected(new IncludeDiagnostic(code, message, node.span()));
    }
}
