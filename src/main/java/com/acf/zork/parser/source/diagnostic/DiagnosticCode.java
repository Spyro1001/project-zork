package com.acf.zork.parser.source.diagnostic;

/** Stable source analysis identities with their associated severities. */
public enum DiagnosticCode {
    UNKNOWN_CHARACTER(DiagnosticSeverity.ERROR),
    UNTERMINATED_STRING(DiagnosticSeverity.ERROR);

    private final DiagnosticSeverity severity;

    DiagnosticCode(DiagnosticSeverity severity) {
        this.severity = severity;
    }

    public DiagnosticSeverity severity() {
        return severity;
    }
}
