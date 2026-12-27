package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.*;
import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeDocumentAnalyzerTest {
    @TempDir Path root;
    private final IncludeDocumentAnalyzer analyzer = new IncludeDocumentAnalyzer();

    private DocumentIncludeAnalysis analyze(String text) throws IOException {
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
        return analyzer.analyze(source, document(source, "entry.zil"), 100);
    }

    static Stream<Arguments> validForms() {
        return Stream.of(
                Arguments.of("<INSERT-FILE \"A\">", IncludeLoadMode.OMITTED, 1, -1),
                Arguments.of("<INSERT-FILE \"a\" T>", IncludeLoadMode.EXPLICIT_TRUE, 1, 2),
                Arguments.of("<INSERT-FILE \"A\" <>>", IncludeLoadMode.EXPLICIT_FALSE, 1, 2),
                Arguments.of("<;X INSERT-FILE \"A\">", IncludeLoadMode.OMITTED, 2, -1),
                Arguments.of("<INSERT-FILE ;X \"A\">", IncludeLoadMode.OMITTED, 2, -1),
                Arguments.of("<INSERT-FILE \"A\" ;T>", IncludeLoadMode.OMITTED, 1, -1),
                Arguments.of("<INSERT-FILE \"A\" ;\"B\" T ;Y>", IncludeLoadMode.EXPLICIT_TRUE, 1, 3),
                Arguments.of("<;X INSERT-FILE ;Y \"A\" ;Z T ;W>", IncludeLoadMode.EXPLICIT_TRUE, 3, 5),
                Arguments.of("<INSERT-FILE \"A\" <;NIL>>", IncludeLoadMode.EXPLICIT_FALSE, 1, 2),
                Arguments.of("<INSERT-FILE \"A\" <;X ;Y ;(A B)>>", IncludeLoadMode.EXPLICIT_FALSE, 1, 2),
                Arguments.of("<\r\nINSERT-FILE\n\"A\"\tT\r\n>", IncludeLoadMode.EXPLICIT_TRUE, 1, 2),
                Arguments.of("<INSERT-FILE\"A\"<>>", IncludeLoadMode.EXPLICIT_FALSE, 1, 2));
    }

    @ParameterizedTest @MethodSource("validForms")
    void effectiveChildSelectionPreservesOriginalProvenance(String text, IncludeLoadMode mode,
                                                            int targetIndex, int modeIndex) throws IOException {
        var source = verified(root, "entry.zil", Map.of("entry.zil", "OTHER ;IGNORED\n" + text, "a.zil", ""));
        var doc = document(source, "entry.zil");
        var original = doc.document();
        var form = assertInstanceOf(FormNode.class, original.expressions().get(2));
        var parse = doc.parseResult();
        var originalTokens = parse.lexResult().tokens();
        var result = analyzer.analyze(source, doc, 1);
        assertEquals(1, result.candidatesExamined());
        assertTrue(result.diagnostics().isEmpty());
        assertEquals(List.of(new IncludeOccurrence(2, form.span(), form.children().get(targetIndex).span(),
                path("a.zil"), mode, modeIndex == -1 ? Optional.empty()
                : Optional.of(form.children().get(modeIndex).span()))), result.occurrences());
        assertSame(original, doc.document());
        assertSame(parse, doc.parseResult());
        assertSame(originalTokens, doc.parseResult().lexResult().tokens());
        assertSame(form, doc.document().expressions().get(2));
        // The same grammar must allow the claimed edge at graph publication.
        var target = document(source, "a.zil");
        assertEquals(result.occurrences(), new ResolvedSource(source, TOOL, List.of(doc, target),
                result.occurrences()).occurrences());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "INSERT-FILE", "\"<INSERT-FILE \\\"A\\\">\"", "<insert-file \"A\">",
            "<Insert-File \"A\">", "<INSERT-FILES \"A\">", "<XINSERT-FILE \"A\">", "<INSERT_FILE \"A\">",
            "<\"INSERT-FILE\" \"A\">", "(INSERT-FILE \"A\")", "<;INSERT-FILE \"A\">",
            "<;INSERT-FILE ;\"A\">", "<'INSERT-FILE \"A\">", "<,INSERT-FILE \"A\">",
            "<;X OTHER \"A\">", "<>", "(<OTHER>)", "<OTHER \"INSERT-FILE\">"})
    void nonCandidatesNeverConsumeBudget(String text) throws IOException {
        var result = analyze(text);
        assertEquals(0, result.candidatesExamined());
        assertTrue(result.occurrences().isEmpty());
        assertTrue(result.diagnostics().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {";<INSERT-FILE \"A\">", "'<INSERT-FILE \"A\">", "<QUOTE <INSERT-FILE \"A\">>",
            "<;X QUOTE ;Y <INSERT-FILE \"A\"> ;Z>", "'(<INSERT-FILE \"A\">)",
            ";(<INSERT-FILE \"A\">)", "<OTHER ;<INSERT-FILE \"A\">>",
            "<QUOTE (<OTHER <INSERT-FILE \"A\">>)>", "<OTHER ;(<INSERT-FILE \"A\">)>",
            ";<INSERT-FILE>", "'<INSERT-FILE B>", "<QUOTE <INSERT-FILE \"bad.name\">>"})
    void inertCandidatesAreCountedButNotValidated(String text) throws IOException {
        var result = analyze(text);
        assertEquals(1, result.candidatesExamined());
        assertTrue(result.occurrences().isEmpty());
        assertTrue(result.diagnostics().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"<OTHER <INSERT-FILE \"A\">>", "(<INSERT-FILE \"A\">)",
            "#TYPE <INSERT-FILE \"A\">", ",<INSERT-FILE \"A\">", ".<INSERT-FILE \"A\">",
            "!<INSERT-FILE \"A\">", "%<INSERT-FILE \"A\">", "%%<INSERT-FILE \"A\">",
            "'%<INSERT-FILE \"A\">", "'%%<INSERT-FILE \"A\">", ";%<INSERT-FILE \"A\">",
            ";%%<INSERT-FILE \"A\">", "<QUOTE %<INSERT-FILE \"A\">>",
            "<QUOTE (<OTHER %%<INSERT-FILE \"A\">>)>", "'(<OTHER %<INSERT-FILE \"A\">>)",
            ";(<OTHER %<INSERT-FILE \"A\">>)", "%<OTHER ;<INSERT-FILE \"A\">>",
            "%'<INSERT-FILE \"A\">", "%<QUOTE <INSERT-FILE \"A\">>",
            "<OTHER '<INSERT-FILE \"A\">>", "<OTHER <QUOTE <INSERT-FILE \"A\">>>",
            "<QUOTE <INSERT-FILE \"A\"> EXTRA>", "<quote <INSERT-FILE \"A\">>",
            "<OTHER <INSERT-FILE>>", "%<INSERT-FILE BAD>", "<OTHER ;<NOTE %%<INSERT-FILE \"A\">>>",
            "<QUOTE ;%<INSERT-FILE \"A\"> X>", "<OTHER #T (%<INSERT-FILE \"A\">)>"})
    void potentiallyEvaluatedContextsAreUnsupported(String text) throws IOException {
        var result = analyze(text);
        assertEquals(1, result.candidatesExamined());
        assertTrue(result.occurrences().isEmpty());
        var diagnostic = result.diagnostics().getFirst();
        assertEquals(1, result.diagnostics().size());
        assertEquals(UNSUPPORTED_INCLUDE_CONTEXT, diagnostic.code());
        assertEquals(text.indexOf("<INSERT-FILE"), diagnostic.span().start().offset());
        assertEquals(path("entry.zil"), diagnostic.span().sourcePath());
        assertTrue(diagnostic.missingTarget().isEmpty());
        assertTrue(diagnostic.cycle().isEmpty());
    }

    static Stream<Arguments> malformed() {
        return Stream.of(
                Arguments.of("<INSERT-FILE>", INVALID_INCLUDE_DIRECTIVE, -1),
                Arguments.of("<INSERT-FILE ;\"A\">", INVALID_INCLUDE_DIRECTIVE, -1),
                Arguments.of("<INSERT-FILE \"A\" T X>", INVALID_INCLUDE_DIRECTIVE, -1),
                Arguments.of("<INSERT-FILE B T X>", INVALID_INCLUDE_DIRECTIVE, -1),
                Arguments.of("<INSERT-FILE B>", INVALID_INCLUDE_DIRECTIVE, 1),
                Arguments.of("<INSERT-FILE 42>", INVALID_INCLUDE_DIRECTIVE, 1),
                Arguments.of("<INSERT-FILE !\\A>", INVALID_INCLUDE_DIRECTIVE, 1),
                Arguments.of("<INSERT-FILE B F>", INVALID_INCLUDE_DIRECTIVE, 1),
                Arguments.of("<INSERT-FILE <COMPUTE>>", UNSUPPORTED_INCLUDE_TARGET, 1),
                Arguments.of("<INSERT-FILE (A)>", UNSUPPORTED_INCLUDE_TARGET, 1),
                Arguments.of("<INSERT-FILE '\"A\">", UNSUPPORTED_INCLUDE_TARGET, 1),
                Arguments.of("<INSERT-FILE ,A>", UNSUPPORTED_INCLUDE_TARGET, 1),
                Arguments.of("<INSERT-FILE .A>", UNSUPPORTED_INCLUDE_TARGET, 1),
                Arguments.of("<INSERT-FILE #TYPE \"A\">", UNSUPPORTED_INCLUDE_TARGET, 1),
                Arguments.of("<INSERT-FILE %\"A\" F>", UNSUPPORTED_INCLUDE_TARGET, 1),
                Arguments.of("<INSERT-FILE \"A\" F>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"A\" t>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"A\" 0>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"A\" \"T\">", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"A\" ( )>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"A\" <;X Y>>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"A\" 'T>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"A\" #TYPE T>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"A\" %T>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"bad.name\" F>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"B\" F>", UNSUPPORTED_INCLUDE_LOAD_MODE, 2),
                Arguments.of("<INSERT-FILE \"\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"A.zil\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"../A\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"A/B\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"A\\B\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"A\\\"B\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"A B\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \" A\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"A \">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"_A\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"İ\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"A\nB\">", INVALID_INCLUDE_PATH, 1),
                Arguments.of("<INSERT-FILE \"B\">", INCLUDE_TARGET_NOT_FOUND, 1),
                Arguments.of("<INSERT-FILE \"B\" T>", INCLUDE_TARGET_NOT_FOUND, 1),
                Arguments.of("<INSERT-FILE \"B\" <>>", INCLUDE_TARGET_NOT_FOUND, 1));
    }

    @ParameterizedTest @MethodSource("malformed")
    void diagnosticPrecedenceAndOriginalPrimarySpan(String text, IncludeDiagnosticCode code,
                                                   int childIndex) throws IOException {
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
        var doc = document(source, "entry.zil");
        var form = assertInstanceOf(FormNode.class, doc.document().expressions().getFirst());
        var result = analyzer.analyze(source, doc, 10);
        assertEquals(1, result.candidatesExamined());
        assertTrue(result.occurrences().isEmpty());
        assertEquals(1, result.diagnostics().size());
        var diagnostic = result.diagnostics().getFirst();
        assertEquals(code, diagnostic.code());
        assertEquals(childIndex < 0 ? form.span() : form.children().get(childIndex).span(), diagnostic.span());
        assertEquals(code == INCLUDE_TARGET_NOT_FOUND ? Optional.of(path("b.zil")) : Optional.empty(),
                diagnostic.missingTarget());
        assertTrue(diagnostic.cycle().isEmpty());
    }

    @Test void readerEvaluationInsideSuppressionOnlyModeIsNotHidden() throws IOException {
        var result = analyze("<INSERT-FILE \"A\" <;%%<INSERT-FILE \"A\">>>");
        assertEquals(2, result.candidatesExamined());
        assertEquals(IncludeLoadMode.EXPLICIT_FALSE, result.occurrences().getFirst().loadMode());
        assertEquals(UNSUPPORTED_INCLUDE_CONTEXT, result.diagnostics().getFirst().code());
    }

    @Test void malformedOuterCandidateDoesNotHideNestedCandidate() throws IOException {
        var result = analyze("<INSERT-FILE <INSERT-FILE \"A\"> T EXTRA>");
        assertEquals(2, result.candidatesExamined());
        assertEquals(List.of(INVALID_INCLUDE_DIRECTIVE, UNSUPPORTED_INCLUDE_CONTEXT),
                result.diagnostics().stream().map(IncludeDiagnostic::code).toList());
        assertTrue(result.occurrences().isEmpty());
    }

    @Test void suppressedCandidateBeforeEffectiveHeadRemainsOriginalSyntax() throws IOException {
        String text = "<;<INSERT-FILE \"B\"> INSERT-FILE \"A\">";
        var source = verified(root, "entry.zil", Map.of("entry.zil", text, "a.zil", ""));
        var doc = document(source, "entry.zil");
        var form = assertInstanceOf(FormNode.class, doc.document().expressions().getFirst());
        var original = assertInstanceOf(PrefixNode.class, form.children().getFirst());
        var result = analyzer.analyze(source, doc, 2);
        assertEquals(2, result.candidatesExamined());
        assertEquals(1, result.occurrences().size());
        assertTrue(result.diagnostics().isEmpty());
        assertSame(original, form.children().getFirst());
        assertEquals(form.children().get(2).span(), result.occurrences().getFirst().targetSpan());
    }
}
