package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import com.acf.zork.parser.source.zil.syntax.CorpusConservationChecks;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.syntax.Parser;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Stateless, sequential characterization using only a complete immutable verified snapshot. */
final class CorpusRunner {
    private enum Pass { SHARED_FORWARD, FRESH_FORWARD, SHARED_REVERSE }
    private record Observation(ParseResult parse, CorpusFileReport report) {}

    CorpusReport run(VerifiedSource source, ToolIdentity tool) {
        Objects.requireNonNull(source);
        Objects.requireNonNull(tool);
        var canonical = execute(source, Pass.SHARED_FORWARD);
        compare(canonical, execute(source, Pass.FRESH_FORWARD), Pass.FRESH_FORWARD);
        compare(canonical, execute(source, Pass.SHARED_REVERSE), Pass.SHARED_REVERSE);
        var digest = new Sha256Digest(HistoricalBaseline.sha256(new SourceManifestCodec().write(source.manifest())));
        return new CorpusReport(source.manifest(), tool, digest,
                canonical.values().stream().map(Observation::report).toList());
    }

    private static Map<SourcePath, Observation> execute(VerifiedSource source, Pass pass) {
        var observations = new LinkedHashMap<SourcePath, Observation>();
        var sharedLexer = new Lexer();
        var sharedParser = new Parser();
        var files = pass == Pass.SHARED_REVERSE ? source.files().reversed() : source.files();
        for (var file : files) {
            HistoricalBaseline.require(!Thread.currentThread().isInterrupted(), "Corpus execution interrupted");
            var lexer = pass == Pass.FRESH_FORWARD ? new Lexer() : sharedLexer;
            var parser = pass == Pass.FRESH_FORWARD ? new Parser() : sharedParser;
            try {
                var lexical = lexer.lex(file.path(), file.text());
                var original = new ArrayList<>(lexical.tokens());
                var parsed = parser.parse(lexical);
                CorpusConservationChecks.check(file.path(), file.text(), lexical, original, parsed);
                observations.put(file.path(), new Observation(parsed, CorpusFileReport.from(file, parsed)));
            } catch (RuntimeException | StackOverflowError failure) {
                // Never attach causes: exception messages can render unreviewed source spelling.
                throw new AssertionError("Unexpected " + failure.getClass().getSimpleName()
                        + " in " + pass + " at " + file.path().value());
            } catch (CorpusConservationChecks.Violation failure) {
                throw new AssertionError("Conservation failed in " + pass + " at " + file.path().value()
                        + ": " + failure.getMessage());
            } catch (AssertionError failure) {
                // Unexpected assertions may also contain source spelling.
                throw new AssertionError("Unexpected assertion in " + pass + " at " + file.path().value());
            }
        }
        return observations;
    }

    private static void compare(Map<SourcePath, Observation> expected, Map<SourcePath, Observation> actual,
                                Pass pass) {
        HistoricalBaseline.require(expected.keySet().equals(actual.keySet()), "Pass inventory differs: " + pass);
        for (var entry : expected.entrySet()) {
            var other = actual.get(entry.getKey());
            var value = entry.getValue();
            HistoricalBaseline.require(value.parse().equals(other.parse()),
                    "Complete lexical/parse results differ: " + pass + " / " + entry.getKey().value());
            HistoricalBaseline.require(value.report().equals(other.report()),
                    "Report metadata differs: " + pass + " / " + entry.getKey().value());
        }
    }
}
