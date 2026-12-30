package com.acf.zork.parser.source.zil.completeness;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.RecognitionFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class RecognitionMetamorphicTest {
    @TempDir Path root;
    private static final String BASE = "<OBJECT SENSOR (CALIBRATION 3) (ACTION MISSING)> <MYSTERY>";

    @Test void whitespaceDoesNotAlterClassificationMembership() throws Exception {
        var a = recognize(root.resolve("a"), BASE);
        var b = recognize(root.resolve("b"), "\n  <OBJECT   SENSOR (CALIBRATION  3)\n(ACTION MISSING)>\n <MYSTERY> ");
        assertEquals(signature(a), signature(b));
        assertNotEquals(a.outcomes(), b.outcomes());
    }

    @Test void validSuppressionChangesOnlyAccountableSuppressionEvidenceNotGapMembership() throws Exception {
        var a = recognize(root.resolve("a"), BASE);
        var b = recognize(root.resolve("b"), ";<IGNORED> " + BASE + " ;\"comment\"");
        assertEquals(gaps(a).stream().map(o -> o.id().kind()).toList(),
                gaps(b).stream().map(o -> o.id().kind()).toList());
        assertTrue(b.outcomes().size() > a.outcomes().size());
    }

    @Test void duplicateUnknownOccurrenceAddsExactlyOneIndependentGap() throws Exception {
        var a = recognize(root.resolve("a"), BASE);
        var b = recognize(root.resolve("b"), BASE + " <MYSTERY>");
        assertEquals(gaps(a).size() + 1, gaps(b).size());
        assertEquals(2, classified(b, ACTIVE_TOP_LEVEL_FORM, "form-role").stream()
                .filter(o -> o.disposition() == UNCLASSIFIED).count());
    }

    @Test void addingIndependentSupportedDeclarationDoesNotIncreaseGapCount() throws Exception {
        var a = recognize(root.resolve("a"), BASE);
        var b = recognize(root.resolve("b"), BASE + " <CONSTANT LIMIT 4>");
        assertEquals(gaps(a).size(), gaps(b).size());
    }

    @Test void reorderingIndependentDeclarationsRetainsClassificationMultiset() throws Exception {
        var a = recognize(root.resolve("a"), BASE);
        var b = recognize(root.resolve("b"), "<MYSTERY> <OBJECT SENSOR (CALIBRATION 3) (ACTION MISSING)>");
        assertEquals(signature(a), signature(b));
    }

    @Test void addingApplicableDefaultDeclarationChangesAuthoritativeRoleClassification() throws Exception {
        var a = recognize(root.resolve("a"), "<OBJECT SENSOR (CALIBRATION 3)>");
        var b = recognize(root.resolve("b"), "<PROPDEF CALIBRATION 0> <OBJECT SENSOR (CALIBRATION 3)>");
        assertEquals(RECOGNIZED_UNSUPPORTED, classified(a, DECLARATION_PROPERTY, "role").getFirst().disposition());
        assertEquals(SUPPORTED, classified(b, DECLARATION_PROPERTY, "role").getFirst().disposition());
        assertTrue(gaps(b).isEmpty());
    }

    @Test void repeatedAndConcurrentCallsAreIndependentAndDeterministic() throws Exception {
        var input = success(root, BASE + " ;%%X");
        var recognizer = new UnsupportedConstructRecognizer();
        var expected = recognizer.recognize(input);
        assertEquals(expected, recognizer.recognize(input));
        var jobs = new ArrayList<Callable<RecognitionResult>>();
        for (int i = 0; i < 16; i++) jobs.add(() -> recognizer.recognize(input));
        try (var executor = Executors.newFixedThreadPool(4)) {
            for (var result : executor.invokeAll(jobs)) assertEquals(expected, result.get());
        }
        var ids = expected.outcomes().stream().map(ObligationOutcome::id).toList();
        assertEquals(ids.size(), ids.stream().distinct().count());
    }

    @Test void nestedQuotationReviewDoesNotForceUnsupportedSegmentExpansionInsideLocalQuotedData() throws Exception {
        var result = recognize(root, "<PROPDEF SAMPLE 0> <OBJECT SENSOR (SAMPLE (A '<COMPUTE !,X>))>");
        assertEquals(List.of(OUT_OF_SCOPE, OUT_OF_SCOPE), classified(result, READER_CONSTRUCT, "reader-context")
                .stream().map(ObligationOutcome.Classified::disposition).toList());
        assertEquals(RECOGNIZED_UNSUPPORTED, classified(result, READER_CONSTRUCT, "quotation-context").getFirst().disposition());
    }
}
