package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;
import com.acf.zork.parser.source.zil.verification.VerifiedSourceFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeResolverTraversalTest {
    @TempDir Path root;
    private final IncludeResolver resolver = new IncludeResolver();

    static ResolvedSource success(IncludeResolutionResult result) {
        return assertInstanceOf(IncludeResolutionResult.Success.class, result).source();
    }

    static IncludeResolutionResult.Failure failure(IncludeResolutionResult result) {
        return assertInstanceOf(IncludeResolutionResult.Failure.class, result);
    }

    static List<SourcePath> paths(ResolvedSource graph) {
        return graph.documents().stream().map(ResolvedDocument::path).toList();
    }

    static List<IncludeDiagnostic> includeFindings(IncludeResolutionResult result) {
        return result.diagnostics().stream().filter(IncludeDiagnostic.class::isInstance)
                .map(IncludeDiagnostic.class::cast).toList();
    }

    /** A spy that delegates to the real lexer/parser and retains the original result. */
    static final class ParseSpy implements Function<VerifiedSourceFile, ParseResult> {
        final Map<SourcePath, ParseResult> parsed = new LinkedHashMap<>();

        @Override public ParseResult apply(VerifiedSourceFile file) {
            assertFalse(parsed.containsKey(file.path()), "Repeated parse attempt");
            ParseResult result = parse(file);
            parsed.put(file.path(), result);
            return result;
        }

        List<SourcePath> order() { return List.copyOf(parsed.keySet()); }
    }

    @ParameterizedTest @ValueSource(strings = {"", "ATOM", "<OTHER>", ";<INSERT-FILE \"B\">",
            "'<INSERT-FILE \"B\">", "<QUOTE <INSERT-FILE \"B\">>", "\"<INSERT-FILE B>\""})
    void entryOnlyAndUnreferencedMalformedFile(String text) throws IOException {
        var source = verified(root, "Z.zil", Map.of("Z.zil", text, "b.zil", "<"));
        var spy = new ParseSpy();
        var graph = success(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertSame(source.manifest(), graph.manifest());
        assertEquals(new ImportIdentity(source.manifest().source(), TOOL), graph.identity());
        assertEquals(List.of(path("Z.zil")), paths(graph));
        assertEquals(paths(graph), spy.order());
        assertSame(spy.parsed.get(path("Z.zil")), graph.entryPoint().parseResult());
        assertEquals(List.of(path("b.zil")), graph.unreferencedFiles().stream().map(e -> e.path()).toList());
        assertTrue(graph.occurrences().isEmpty());
        assertTrue(graph.diagnostics().isEmpty());
        assertEquals(graph, success(resolver.resolve(source, TOOL)));
    }

    @Test void diamondDiscoveryOrderGroupedOccurrencesAndOriginalObjects() throws IOException {
        var source = verified(root, "a.zil", Map.of(
                "a.zil", "<INSERT-FILE \"B\">\n<OTHER>\n<INSERT-FILE \"C\" T>",
                "b.zil", "<INSERT-FILE \"D\" <>>", "c.zil", "<INSERT-FILE \"D\">",
                "d.zil", "<OTHER>", "unused.zil", "<"));
        var spy = new ParseSpy();
        var graph = success(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(List.of(path("a.zil"), path("b.zil"), path("d.zil"), path("c.zil")), paths(graph));
        assertEquals(paths(graph), spy.order());
        assertEquals(List.of(path("a.zil"), path("a.zil"), path("b.zil"), path("c.zil")),
                graph.occurrences().stream().map(IncludeOccurrence::includingPath).toList());
        assertEquals(List.of(path("b.zil"), path("c.zil"), path("d.zil"), path("d.zil")),
                graph.occurrences().stream().map(IncludeOccurrence::targetPath).toList());
        assertEquals(List.of(0, 2, 0, 0), graph.occurrences().stream().map(IncludeOccurrence::expressionIndex).toList());
        assertEquals(List.of(IncludeLoadMode.OMITTED, IncludeLoadMode.EXPLICIT_TRUE,
                IncludeLoadMode.EXPLICIT_FALSE, IncludeLoadMode.OMITTED),
                graph.occurrences().stream().map(IncludeOccurrence::loadMode).toList());
        for (var document : graph.documents()) {
            assertSame(spy.parsed.get(document.path()), document.parseResult());
            assertSame(document.parseResult().document().orElseThrow(), document.document());
        }
        for (var edge : graph.occurrences()) {
            var document = graph.document(edge.includingPath()).orElseThrow();
            assertEquals(document.document().expressions().get(edge.expressionIndex()).span(), edge.directiveSpan());
            assertSame(edge, graph.outgoing(edge.includingPath()).stream()
                    .filter(e -> e.expressionIndex() == edge.expressionIndex()).findFirst().orElseThrow());
        }
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 8, 64, 256, 512})
    void linearChains(int count) throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        List<SourcePath> expected = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String name = "n" + i + ".zil";
            expected.add(path(name));
            files.put(name, i == count - 1 ? "" : "<INSERT-FILE \"N" + (i + 1) + "\">");
        }
        var source = verified(root, "n0.zil", files);
        var spy = new ParseSpy();
        var graph = success(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(expected, paths(graph));
        assertEquals(expected, spy.order());
        assertEquals(count - 1, graph.occurrences().size());
        assertTrue(graph.unreferencedFiles().isEmpty());
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 16, 128, 256})
    void wideBranchingUsesSourceOrderNotInventoryOrder(int count) throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        StringBuilder text = new StringBuilder();
        var expected = new ArrayList<SourcePath>();
        expected.add(path("z.zil"));
        for (int i = count - 1; i >= 0; i--) {
            files.put("n" + i + ".zil", "");
            expected.add(path("n" + i + ".zil"));
            text.append("<INSERT-FILE \"N").append(i).append("\">\n");
        }
        files.put("z.zil", text.toString());
        var source = verified(root, "z.zil", files);
        var spy = new ParseSpy();
        var graph = success(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(expected, paths(graph));
        assertEquals(expected, spy.order());
        assertEquals(count, graph.occurrences().size());
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 8, 32, 200, 1024})
    void parallelReferencesRetainEveryOccurrence(int count) throws IOException {
        var source = verified(root, "a.zil", Map.of("a.zil", "<INSERT-FILE \"B\">\n".repeat(count), "b.zil", ""));
        var spy = new ParseSpy();
        var graph = success(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(List.of(path("a.zil"), path("b.zil")), spy.order());
        assertEquals(count, graph.occurrences().size());
        for (int i = 0; i < count; i++) {
            assertEquals(i, graph.occurrences().get(i).expressionIndex());
            assertEquals(path("b.zil"), graph.occurrences().get(i).targetPath());
        }
    }

    @ParameterizedTest @ValueSource(strings = {"\"", "<", ">", "!", "#", "%", "<A (B>"})
    void failedTargetParsedOnceAndIndependentBranchContinues(String malformed) throws IOException {
        var source = verified(root, "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"BAD\"> <INSERT-FILE \"GOOD\"> <INSERT-FILE \"BAD\">",
                "bad.zil", malformed, "good.zil", "<INSERT-FILE \"BAD\">",
                "unused.zil", "<"));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(List.of(path("entry.zil"), path("bad.zil"), path("good.zil")), spy.order());
        var original = spy.parsed.get(path("bad.zil")).diagnostics();
        assertFalse(original.isEmpty());
        assertEquals(original, result.diagnostics());
        for (int i = 0; i < original.size(); i++) assertSame(original.get(i), result.diagnostics().get(i));
        assertSame(source.manifest(), result.manifest());
        assertEquals(new ImportIdentity(source.manifest().source(), TOOL), result.identity());
    }

    @Test void failedRootSkipsAllTargetsEvenWhenDirectiveAppearsBeforeError() throws IOException {
        var source = verified(root, "entry.zil", Map.of("entry.zil", "<INSERT-FILE \"A\"> <", "a.zil", ""));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(List.of(path("entry.zil")), spy.order());
        assertTrue(result.diagnostics().stream().anyMatch(SyntaxDiagnostic.class::isInstance));
        assertTrue(includeFindings(result).isEmpty());
    }

    @Test void independentFailuresRetainCanonicalOrderAndOriginalDiagnosticIdentities() throws IOException {
        var source = verified(root, "z.zil", Map.of("z.zil",
                "<INSERT-FILE \"MISSING\"> <INSERT-FILE \"C\"> <INSERT-FILE \"B\"> <INSERT-FILE \"A\"> <INSERT-FILE>",
                "c.zil", "%<INSERT-FILE \"A\">", "b.zil", "<", "a.zil", "\""));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(List.of(path("z.zil"), path("c.zil"), path("b.zil"), path("a.zil")), spy.order());
        assertEquals(List.of(path("a.zil"), path("b.zil"), path("c.zil"), path("z.zil"), path("z.zil")),
                result.diagnostics().stream().map(d -> d.span().sourcePath()).toList());
        assertInstanceOf(Diagnostic.class, result.diagnostics().get(0));
        assertInstanceOf(SyntaxDiagnostic.class, result.diagnostics().get(1));
        assertSame(spy.parsed.get(path("a.zil")).diagnostics().getFirst(), result.diagnostics().get(0));
        assertSame(spy.parsed.get(path("b.zil")).diagnostics().getFirst(), result.diagnostics().get(1));
        assertEquals(List.of(UNSUPPORTED_INCLUDE_CONTEXT, INCLUDE_TARGET_NOT_FOUND, INVALID_INCLUDE_DIRECTIVE),
                includeFindings(result).stream().map(IncludeDiagnostic::code).toList());
        assertEquals(path("missing.zil"), includeFindings(result).get(1).missingTarget().orElseThrow());
    }

    @Test void validDirectiveWithIndependentContextErrorStillDiscoversTarget() throws IOException {
        var source = verified(root, "entry.zil", Map.of(
                "entry.zil", "<INSERT-FILE \"A\" <;%%<INSERT-FILE \"B\">>>",
                "a.zil", "<", "b.zil", "<"));
        var spy = new ParseSpy();
        var result = failure(resolver.resolve(source, TOOL, IncludeResolutionLimits.DEFAULT, spy));
        assertEquals(List.of(path("entry.zil"), path("a.zil")), spy.order());
        assertEquals(2, result.diagnostics().size());
        assertEquals(UNSUPPORTED_INCLUDE_CONTEXT, includeFindings(result).getFirst().code());
    }

    @Test void deletedPhysicalFilesAreNotRead() throws IOException {
        var source = verified(root, "entry.zil", Map.of("entry.zil", "<INSERT-FILE \"A\">", "a.zil", ""));
        var expected = resolver.resolve(source, TOOL);
        Files.delete(root.resolve("entry.zil"));
        Files.delete(root.resolve("a.zil"));
        assertEquals(expected, resolver.resolve(source, TOOL));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3})
    void rejectsNullCallerArguments(int kind) throws IOException {
        var source = verified(root, "entry.zil", Map.of("entry.zil", ""));
        assertThrows(NullPointerException.class, () -> resolver.resolve(kind == 0 ? null : source,
                kind == 1 ? null : TOOL, kind == 2 ? null : IncludeResolutionLimits.DEFAULT,
                kind == 3 ? null : IncludeFixtures::parse));
    }
}
