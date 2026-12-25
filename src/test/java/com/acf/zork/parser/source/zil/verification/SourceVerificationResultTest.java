package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceVerificationResultTest {
    @ParameterizedTest
    @EnumSource(SourceVerificationCode.class)
    void correctScopeAndWrongScope(SourceVerificationCode code) {
        Optional<com.acf.zork.parser.source.location.SourcePath> valid =
                code.rootScoped() ? Optional.empty() : Optional.of(path(ENTRY));
        var finding = new SourceVerificationFailure(code, valid, "detail");
        assertEquals(code, finding.code());
        assertEquals(valid, finding.path());
        assertEquals("detail", finding.detail());
        assertThrows(IllegalArgumentException.class, () ->
                new SourceVerificationFailure(code, code.rootScoped() ? Optional.of(path(ENTRY)) : Optional.empty(), "detail"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\n", "\r\n", "\u2003"})
    void blankDetailsRejected(String detail) {
        assertThrows(IllegalArgumentException.class, () -> SourceVerificationFailure.root(SOURCE_ROOT_NOT_FOUND, detail));
        assertThrows(IllegalArgumentException.class, () -> SourceVerificationFailure.file(SOURCE_FILE_NOT_FOUND, path(ENTRY), detail));
    }

    @Test
    void nullComponentsRejected() {
        assertThrows(NullPointerException.class, () -> new SourceVerificationFailure(null, Optional.empty(), "detail"));
        assertThrows(NullPointerException.class, () -> new SourceVerificationFailure(SOURCE_ROOT_NOT_FOUND, null, "detail"));
        assertThrows(NullPointerException.class, () -> new SourceVerificationFailure(SOURCE_ROOT_NOT_FOUND, Optional.empty(), null));
        assertThrows(NullPointerException.class, () -> new SourceVerificationResult.Success(null));
        assertThrows(NullPointerException.class, () -> new SourceVerificationResult.Failure(null));
        assertThrows(NullPointerException.class, () -> new SourceVerificationResult.Failure(java.util.Arrays.asList((SourceVerificationFailure) null)));
    }

    @Test
    void emptyAndDuplicateFailuresRejected() {
        var one = SourceVerificationFailure.file(SOURCE_FILE_NOT_FOUND, path(ENTRY), "missing");
        var two = SourceVerificationFailure.file(SOURCE_DIGEST_MISMATCH, path(ENTRY), "digest");
        assertThrows(IllegalArgumentException.class, () -> new SourceVerificationResult.Failure(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new SourceVerificationResult.Failure(List.of(one, one)));
        assertThrows(IllegalArgumentException.class, () -> new SourceVerificationResult.Failure(List.of(one, two)));
    }

    @Test
    void globalFailureMustStandAlone() {
        var root = SourceVerificationFailure.root(SOURCE_ROOT_NOT_FOUND, "missing");
        var file = SourceVerificationFailure.file(SOURCE_FILE_NOT_FOUND, path(ENTRY), "missing");
        assertEquals(List.of(root), new SourceVerificationResult.Failure(List.of(root)).failures());
        assertThrows(IllegalArgumentException.class, () -> new SourceVerificationResult.Failure(List.of(root, file)));
        assertThrows(IllegalArgumentException.class, () -> new SourceVerificationResult.Failure(List.of(root, root)));
    }

    @Test
    void defensiveCanonicalFailureSnapshot() {
        var z = SourceVerificationFailure.file(SOURCE_FILE_NOT_FOUND, path("z"), "missing");
        var a = SourceVerificationFailure.file(SOURCE_DIGEST_MISMATCH, path("A"), "digest");
        var input = new ArrayList<>(List.of(z, a));
        var result = new SourceVerificationResult.Failure(input);
        input.clear();
        assertEquals(List.of(a, z), result.failures());
        assertThrows(UnsupportedOperationException.class, () -> result.failures().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.failures().set(0, z));
        assertEquals(new SourceVerificationResult.Failure(List.of(a, z)), result);
        assertEquals(new SourceVerificationResult.Failure(List.of(a, z)).hashCode(), result.hashCode());
    }
}
