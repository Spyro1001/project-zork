package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class CorpusRunnerTest {
    @Test
    void independentlyProcessesAllAndOnlyManifestFiles(@TempDir Path root) throws Exception {
        var source = CorpusSyntheticFixtures.snapshot(root, Map.of(
                "z.zil", "<B>", "a.zil", "<A (B C)>", "middle.zil", "[ )", "empty.zil", ""));
        Files.writeString(root.resolve("not-in-manifest.zil"), "[");
        var result = new CorpusRunner().run(source, CorpusSyntheticFixtures.TOOL);
        assertEquals(CorpusReport.Status.COMPLETE_WITH_ERRORS, result.status());
        assertEquals(List.of("a.zil", "empty.zil", "middle.zil", "z.zil"),
                result.files().stream().map(f -> f.entry().path().value()).toList());
        assertEquals(3, result.acceptedFiles());
        assertEquals(1, result.rejectedFiles());
        assertEquals(8, result.files().getFirst().tokensIncludingEof());
        assertEquals(OptionalInt.of(1), result.files().getFirst().topLevelExpressions());
        assertEquals(1, result.files().get(1).tokensIncludingEof());
        assertEquals(OptionalInt.of(0), result.files().get(1).topLevelExpressions());
        assertEquals(OptionalInt.empty(), result.files().get(2).topLevelExpressions());
        assertEquals(List.of(DiagnosticCode.UNKNOWN_CHARACTER, SyntaxDiagnosticCode.UNEXPECTED_CLOSING_DELIMITER),
                result.files().get(2).diagnostics().stream().map(CorpusDiagnostic::code).toList());
        assertTrue(result.files().getLast().documentAccepted());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\r\n\t\f", "\r", "\n"})
    void emptyOrWhitespaceOnlyHasOneEof(String text, @TempDir Path root) throws Exception {
        var result = CorpusSyntheticFixtures.report(root, Map.of("blank.zil", text));
        var file = result.files().getFirst();
        assertEquals(text.length(), file.decodedUtf16Length());
        assertEquals(1, file.tokensIncludingEof());
        assertEquals(OptionalInt.of(0), file.topLevelExpressions());
        assertEquals(CorpusReport.Status.COMPLETE_WITHOUT_ERRORS, result.status());
    }

    @Test
    void verifiedSnapshotAloneSupportsAllPassesAfterDeletion(@TempDir Path root) throws Exception {
        var source = CorpusSyntheticFixtures.snapshot(root, Map.of("a.zil", "A", "b.zil", "A"));
        Files.delete(root.resolve("a.zil"));
        Files.delete(root.resolve("b.zil"));
        var report = new CorpusRunner().run(source, CorpusSyntheticFixtures.TOOL);
        assertEquals(2, report.acceptedFiles());
        assertEquals(4, report.tokensIncludingEof());
        assertNotEquals(report.files().getFirst().entry().path(), report.files().getLast().entry().path());
        assertEquals(report.files().getFirst().entry().sha256(), report.files().getLast().entry().sha256());
    }

    @Test
    void depthAbortDoesNotContaminateNextFile(@TempDir Path root) throws Exception {
        var report = CorpusSyntheticFixtures.report(root, Map.of("a.zil", "A",
                "b.zil", "'".repeat(129) + "A", "c.zil", "(B C)"));
        assertEquals(2, report.acceptedFiles());
        assertTrue(report.files().get(1).diagnostics().stream()
                .anyMatch(d -> d.code() == SyntaxDiagnosticCode.NESTING_DEPTH_EXCEEDED));
        assertTrue(report.files().getLast().documentAccepted());
    }

    @Test
    void bytesAndUtf16LengthsAreIndependent(@TempDir Path root) throws Exception {
        String text = "\"😀é\"\r\n";
        var report = CorpusSyntheticFixtures.report(root, Map.of("unicode.zil", text));
        assertEquals(10, report.rawBytes());
        assertEquals(7, report.decodedUtf16Length());
        assertEquals(2, report.tokensIncludingEof());
    }
}
