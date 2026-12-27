package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;

/** Stable include-analysis identities. All currently prevent authoritative success. */
public enum IncludeDiagnosticCode {
    INVALID_INCLUDE_DIRECTIVE,
    UNSUPPORTED_INCLUDE_TARGET,
    UNSUPPORTED_INCLUDE_LOAD_MODE,
    UNSUPPORTED_INCLUDE_CONTEXT,
    INVALID_INCLUDE_PATH,
    INCLUDE_TARGET_NOT_FOUND,
    INCLUDE_CYCLE,
    INCLUDE_RESOURCE_LIMIT_EXCEEDED;

    public DiagnosticSeverity severity() {
        return DiagnosticSeverity.ERROR;
    }
}
