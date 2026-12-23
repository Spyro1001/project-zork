package com.acf.zork.parser.source.diagnostic;

import com.acf.zork.parser.source.location.SourceSpan;

/** Common read-only view of findings from source analysis stages. */
public interface SourceDiagnostic {
    SourceSpan span();

    DiagnosticSeverity severity();

    String message();
}
