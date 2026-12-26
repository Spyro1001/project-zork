package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.verification.VerifiedSourceFile;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/** Immutable metadata for one fully checked lexical/structural invocation. */
record CorpusFileReport(SourceFileEntry entry, int decodedUtf16Length, int tokensIncludingEof,
                        OptionalInt topLevelExpressions, List<CorpusDiagnostic> diagnostics) {
    CorpusFileReport {
        Objects.requireNonNull(entry);
        Objects.requireNonNull(topLevelExpressions);
        diagnostics = List.copyOf(diagnostics);
        if (decodedUtf16Length < 0 || tokensIncludingEof < 1
                || tokensIncludingEof - 1 > decodedUtf16Length
                || topLevelExpressions.orElse(0) < 0
                || topLevelExpressions.orElse(0) >= tokensIncludingEof) {
            throw new IllegalArgumentException("Invalid file counts");
        }
        boolean errors = diagnostics.stream().anyMatch(d -> d.severity() == DiagnosticSeverity.ERROR);
        if (errors == topLevelExpressions.isPresent()) {
            throw new IllegalArgumentException("Document acceptance disagrees with errors");
        }
        CorpusDiagnostic previous = null;
        for (var diagnostic : diagnostics) {
            requireWithin(entry, decodedUtf16Length, diagnostic.span());
            diagnostic.relatedSpan().ifPresent(s -> requireWithin(entry, decodedUtf16Length, s));
            if (previous != null && compare(previous, diagnostic) > 0) {
                throw new IllegalArgumentException("Diagnostic order differs");
            }
            previous = diagnostic;
        }
    }

    private static void requireWithin(SourceFileEntry entry, int length, SourceSpan span) {
        if (!entry.path().equals(span.sourcePath()) || span.end().offset() > length) {
            throw new IllegalArgumentException("Diagnostic outside file extent");
        }
    }

    private static int compare(CorpusDiagnostic left, CorpusDiagnostic right) {
        int order = Integer.compare(left.span().start().offset(), right.span().start().offset());
        if (order == 0) order = Integer.compare(left.span().end().offset(), right.span().end().offset());
        if (order == 0) order = left.stage().compareTo(right.stage());
        return order;
    }

    static CorpusFileReport from(VerifiedSourceFile file, ParseResult result) {
        return new CorpusFileReport(file.entry(), file.text().length(), result.lexResult().tokens().size(),
                result.document().isPresent()
                        ? OptionalInt.of(result.document().orElseThrow().expressions().size())
                        : OptionalInt.empty(),
                result.diagnostics().stream().map(CorpusDiagnostic::from).toList());
    }

    boolean documentAccepted() { return topLevelExpressions.isPresent(); }
}
