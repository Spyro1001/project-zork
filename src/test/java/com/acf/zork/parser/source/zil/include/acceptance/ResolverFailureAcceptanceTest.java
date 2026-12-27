package com.acf.zork.parser.source.zil.include.acceptance;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.include.IncludeResolutionLimits;
import com.acf.zork.parser.source.zil.include.IncludeResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.include.acceptance.AcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class ResolverFailureAcceptanceTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();

    private static Enum<?> code(SourceDiagnostic finding) {
        if (finding instanceof Diagnostic lexical) return lexical.code();
        if (finding instanceof SyntaxDiagnostic syntax) return syntax.code();
        return assertInstanceOf(IncludeDiagnostic.class, finding).code();
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 42, 119, -1})
    void mixedStageErrorsHaveIndependentExpectedOrderAndSpans(int seed) throws IOException {
        String main = "<INSERT-FILE \"C\"> <INSERT-FILE \"B\"> <INSERT-FILE \"A\"> "
                + "<INSERT-FILE> <INSERT-FILE \"MISSING\"> <INSERT-FILE \"bad.name\"> "
                + "<INSERT-FILE <COMPUTE>> <INSERT-FILE \"GOOD\" F> "
                + "'(%<INSERT-FILE \"GOOD\">) <INSERT-FILE \"GOOD\"> <INSERT-FILE \"A\">";
        Map<String, String> files = Map.of("z.zil", main, "a.zil", "\"", "b.zil", "<",
                "c.zil", "<INSERT-FILE \"C\">", "good.zil", "", "unused.zil", "<");
        var names = new ArrayList<>(files.keySet());
        Collections.sort(names);
        var creation = new ArrayList<>(names);
        Random random = new Random(seed);
        Collections.shuffle(names, random);
        Collections.shuffle(creation, random);
        var source = verify(root, "z.zil", files, names, creation);
        var result = failure(resolver.resolve(source, TOOL));
        assertEquals(new ImportIdentity(source.manifest().source(), TOOL), result.identity());
        assertSame(source.manifest(), result.manifest());
        List<Enum<?>> codes = List.of(DiagnosticCode.UNTERMINATED_STRING, SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER,
                INCLUDE_CYCLE, INVALID_INCLUDE_DIRECTIVE, INCLUDE_TARGET_NOT_FOUND, INVALID_INCLUDE_PATH,
                UNSUPPORTED_INCLUDE_TARGET, UNSUPPORTED_INCLUDE_LOAD_MODE, UNSUPPORTED_INCLUDE_CONTEXT);
        assertEquals(codes, result.diagnostics().stream().map(ResolverFailureAcceptanceTest::code).toList());
        var findings = result.diagnostics();
        assertEquals(span("a.zil", "\"", 0, 1), findings.get(0).span());
        assertEquals(span("b.zil", "<", 1, 1), findings.get(1).span());
        assertEquals(Optional.of(span("b.zil", "<", 0, 1)),
                assertInstanceOf(SyntaxDiagnostic.class, findings.get(1)).relatedSpan());
        assertEquals(spanOf("c.zil", files.get("c.zil"), "<INSERT-FILE \"C\">"), findings.get(2).span());
        assertEquals(spanOf("z.zil", main, "<INSERT-FILE>"), findings.get(3).span());
        assertEquals(spanOf("z.zil", main, "\"MISSING\""), findings.get(4).span());
        assertEquals(path("missing.zil"), assertInstanceOf(IncludeDiagnostic.class, findings.get(4)).missingTarget().orElseThrow());
        assertEquals(spanOf("z.zil", main, "\"bad.name\""), findings.get(5).span());
        assertEquals(spanOf("z.zil", main, "<COMPUTE>"), findings.get(6).span());
        int mode = main.indexOf(" F>") + 1;
        assertEquals(span("z.zil", main, mode, mode + 1), findings.get(7).span());
        int nested = main.indexOf("%<INSERT-FILE") + 1;
        assertEquals(span("z.zil", main, nested, nested + "<INSERT-FILE \"GOOD\">".length()), findings.get(8).span());
        assertEquals(result, resolver.resolve(source, TOOL));
        assertThrows(UnsupportedOperationException.class, () -> result.diagnostics().clear());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6})
    void combinedAdmissionAndCandidateLimitsHaveDeterministicPrecedence(int kind) throws IOException {
        String main = "<INSERT-FILE \"A\"> <INSERT-FILE \"B\">";
        String a = ";<INSERT-FILE \"GHOST\"> <INSERT-FILE \"B\">";
        String b = "\"😀\"";
        long sourceUnits = main.length() + a.length() + b.length();
        var source = verify(root, "entry.zil", Map.of("entry.zil", main, "a.zil", a, "b.zil", b));
        IncludeResolutionLimits limits = switch (kind) {
            case 0 -> new IncludeResolutionLimits(0, 0, 0, 0);
            case 1 -> new IncludeResolutionLimits(1, main.length() - 1, 0, 0);
            case 2 -> new IncludeResolutionLimits(3, sourceUnits, 1, 0);
            case 3 -> new IncludeResolutionLimits(2, sourceUnits - 1, 4, 0);
            case 4 -> new IncludeResolutionLimits(3, sourceUnits - 1, 4, 0);
            case 5 -> new IncludeResolutionLimits(3, sourceUnits, 3, 0);
            default -> new IncludeResolutionLimits(3, sourceUnits, 4, 0);
        };
        var result = resolver.resolve(source, TOOL, limits);
        if (kind == 6) {
            assertEquals(3, success(result).documents().size());
            assertEquals(3, success(result).occurrences().size());
        } else {
            var failure = failure(result);
            assertEquals(1, failure.diagnostics().size());
            var finding = assertInstanceOf(IncludeDiagnostic.class, failure.diagnostics().getFirst());
            assertEquals(INCLUDE_RESOURCE_LIMIT_EXCEEDED, finding.code());
            assertEquals(switch (kind) {
                case 0, 3 -> "Include document budget exhausted";
                case 1, 4 -> "Include decoded source budget exhausted";
                default -> "Include candidate budget exhausted";
            }, finding.message());
            assertEquals(switch (kind) {
                case 0, 1 -> span("entry.zil", main, 0, 0);
                case 2 -> spanOf("entry.zil", main, "<INSERT-FILE \"B\">");
                case 3, 4 -> spanOf("a.zil", a, "\"B\"");
                default -> spanOf("a.zil", a, "<INSERT-FILE \"B\">");
            }, finding.span());
            assertTrue(finding.cycle().isEmpty());
            assertTrue(finding.missingTarget().isEmpty());
        }
        assertEquals(result, resolver.resolve(source, TOOL, limits));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2})
    void combinedWitnessLimitsPreservePriorLocalFindingsAndStopFurtherBranches(int witnesses) throws IOException {
        String main = "<INSERT-FILE \"A\"> <INSERT-FILE \"B\">";
        String a = "<INSERT-FILE \"A\"> <INSERT-FILE \"A\" T> <INSERT-FILE \"MISSING\">";
        String b = "<";
        long units = main.length() + a.length() + b.length();
        var source = verify(root, "entry.zil", Map.of("entry.zil", main, "a.zil", a, "b.zil", b));
        var limits = new IncludeResolutionLimits(3, units, 5, witnesses);
        var result = failure(resolver.resolve(source, TOOL, limits));
        List<Enum<?>> expected = switch (witnesses) {
            case 0 -> List.of(INCLUDE_RESOURCE_LIMIT_EXCEEDED, INCLUDE_TARGET_NOT_FOUND);
            case 1 -> List.of(INCLUDE_CYCLE, INCLUDE_RESOURCE_LIMIT_EXCEEDED, INCLUDE_TARGET_NOT_FOUND);
            default -> List.of(INCLUDE_CYCLE, INCLUDE_CYCLE, INCLUDE_TARGET_NOT_FOUND,
                    SyntaxDiagnosticCode.MISSING_CLOSING_DELIMITER);
        };
        assertEquals(expected, result.diagnostics().stream().map(ResolverFailureAcceptanceTest::code).toList());
        int offset = a.indexOf(witnesses == 0 ? "<INSERT-FILE \"A\">" : "<INSERT-FILE \"A\" T>");
        if (witnesses < 2) {
            var terminal = assertInstanceOf(IncludeDiagnostic.class, result.diagnostics().get(witnesses));
            assertEquals("Include cycle witness budget exhausted", terminal.message());
            assertEquals(span("a.zil", a, offset, offset + (witnesses == 0
                    ? "<INSERT-FILE \"A\">".length() : "<INSERT-FILE \"A\" T>".length())), terminal.span());
        }
        assertEquals(result, resolver.resolve(source, TOOL, limits));
    }

    @Test void missingTargetCannotBeSatisfiedByUnverifiedPhysicalFile() throws IOException {
        var source = verify(root, "entry.zil", Map.of("entry.zil", "<INSERT-FILE \"GHOST\">"));
        java.nio.file.Files.writeString(root.resolve("ghost.zil"), "");
        var result = failure(resolver.resolve(source, TOOL));
        var diagnostic = assertInstanceOf(IncludeDiagnostic.class, result.diagnostics().getFirst());
        assertEquals(INCLUDE_TARGET_NOT_FOUND, diagnostic.code());
        assertEquals(path("ghost.zil"), diagnostic.missingTarget().orElseThrow());
    }
}
