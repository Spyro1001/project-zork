package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;

import static com.acf.zork.parser.source.diagnostic.DiagnosticSeverity.ERROR;
import static com.acf.zork.parser.source.diagnostic.DiagnosticSeverity.WARNING;

/** Stable semantic finding identities. Errors prevent authoritative publication;
 * warnings describe limitations/conflicts of a completed restricted analysis. */
public enum SemanticDiagnosticCode {
    INVALID_DECLARATION(ERROR),
    UNSUPPORTED_DECLARATION_CONTEXT(WARNING),
    UNSUPPORTED_IDENTIFIER(WARNING),
    INVALID_PROPERTY_DECLARATION(ERROR),
    UNSUPPORTED_PROPERTY_FORM(WARNING),
    DUPLICATE_DECLARATION(WARNING),
    UNRESOLVED_REFERENCE(WARNING),
    AMBIGUOUS_REFERENCE(WARNING),
    UNSUPPORTED_REFERENCE(WARNING),
    SEMANTIC_RESOURCE_LIMIT_EXCEEDED(ERROR);

    private final DiagnosticSeverity severity;

    SemanticDiagnosticCode(DiagnosticSeverity severity) {
        this.severity = severity;
    }

    public DiagnosticSeverity severity() { return severity; }
}
