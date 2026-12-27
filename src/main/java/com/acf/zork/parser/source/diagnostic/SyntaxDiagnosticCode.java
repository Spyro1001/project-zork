package com.acf.zork.parser.source.diagnostic;

/** Stable structural parser diagnostic identities, independent of lexical codes. */
public enum SyntaxDiagnosticCode {
    UNEXPECTED_CLOSING_DELIMITER(DiagnosticSeverity.ERROR),
    MISMATCHED_CLOSING_DELIMITER(DiagnosticSeverity.ERROR),
    MISSING_CLOSING_DELIMITER(DiagnosticSeverity.ERROR),
    MISSING_PREFIX_OPERAND(DiagnosticSeverity.ERROR),
    UNSUPPORTED_SYNTAX(DiagnosticSeverity.ERROR),
    NESTING_DEPTH_EXCEEDED(DiagnosticSeverity.ERROR),
    MISSING_TYPE_DESIGNATOR(DiagnosticSeverity.ERROR),
    MISSING_TYPED_OPERAND(DiagnosticSeverity.ERROR);

    private final DiagnosticSeverity severity;

    SyntaxDiagnosticCode(DiagnosticSeverity severity) {
        this.severity = severity;
    }

    public DiagnosticSeverity severity() {
        return severity;
    }
}
