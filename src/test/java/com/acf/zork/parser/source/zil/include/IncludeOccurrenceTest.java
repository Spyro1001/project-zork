package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.Arguments;

import java.util.Optional;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IncludeOccurrenceTest {
    private static final SourceSpan DIRECTIVE = span("a.zil", 0, 30);
    private static final SourceSpan TARGET = span("a.zil", 13, 20);
    private static final SourceSpan MODE = span("a.zil", 21, 22);

    @ParameterizedTest @EnumSource(IncludeLoadMode.class)
    void preservesAllFields(IncludeLoadMode loadMode) {
        var mode = loadMode == IncludeLoadMode.OMITTED ? Optional.<SourceSpan>empty() : Optional.of(MODE);
        var value = new IncludeOccurrence(7, DIRECTIVE, TARGET, path("b.zil"), loadMode, mode);
        assertEquals(7, value.expressionIndex());
        assertSame(DIRECTIVE, value.directiveSpan());
        assertSame(TARGET, value.targetSpan());
        assertEquals(path("a.zil"), value.includingPath());
        assertEquals(path("b.zil"), value.targetPath());
        assertSame(loadMode, value.loadMode());
        assertEquals(mode, value.modeSpan());
    }

    @ParameterizedTest @ValueSource(ints = {-1, Integer.MIN_VALUE, -999})
    void rejectsNegativeIndex(int index) {
        assertThrows(IllegalArgumentException.class, () ->
                new IncludeOccurrence(index, DIRECTIVE, TARGET, path("b.zil"), IncludeLoadMode.OMITTED, Optional.empty()));
    }

    static Stream<Arguments> invalidOperands() {
        return Stream.of(
                Arguments.of(span("b.zil", 13, 20), Optional.empty(), IncludeLoadMode.OMITTED),
                Arguments.of(span("a.zil", 13, 13), Optional.empty(), IncludeLoadMode.OMITTED),
                Arguments.of(span("a.zil", 0, 20), Optional.empty(), IncludeLoadMode.OMITTED),
                Arguments.of(span("a.zil", 13, 30), Optional.empty(), IncludeLoadMode.OMITTED),
                Arguments.of(span("a.zil", 13, 31), Optional.empty(), IncludeLoadMode.OMITTED),
                Arguments.of(TARGET, Optional.of(span("b.zil", 21, 22)), IncludeLoadMode.EXPLICIT_TRUE),
                Arguments.of(TARGET, Optional.of(span("a.zil", 21, 21)), IncludeLoadMode.EXPLICIT_TRUE),
                Arguments.of(TARGET, Optional.of(span("a.zil", 19, 22)), IncludeLoadMode.EXPLICIT_TRUE),
                Arguments.of(TARGET, Optional.of(span("a.zil", 2, 3)), IncludeLoadMode.EXPLICIT_FALSE),
                Arguments.of(TARGET, Optional.of(span("a.zil", 25, 30)), IncludeLoadMode.EXPLICIT_FALSE),
                Arguments.of(TARGET, Optional.of(MODE), IncludeLoadMode.OMITTED),
                Arguments.of(TARGET, Optional.empty(), IncludeLoadMode.EXPLICIT_TRUE),
                Arguments.of(TARGET, Optional.empty(), IncludeLoadMode.EXPLICIT_FALSE),
                Arguments.of(new SourceSpan(path("a.zil"), new SourcePosition(13, 1, 20),
                        new SourcePosition(20, 1, 27)), Optional.empty(), IncludeLoadMode.OMITTED)
        );
    }

    @ParameterizedTest @MethodSource("invalidOperands")
    void rejectsInvalidOperandProvenance(SourceSpan target, Optional<SourceSpan> mode, IncludeLoadMode load) {
        assertThrows(IllegalArgumentException.class, () ->
                new IncludeOccurrence(0, DIRECTIVE, target, path("b.zil"), load, mode));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4})
    void rejectsNullComponents(int component) {
        assertThrows(NullPointerException.class, () -> new IncludeOccurrence(0, component == 0 ? null : DIRECTIVE,
                component == 1 ? null : TARGET, component == 2 ? null : path("b.zil"),
                component == 3 ? null : IncludeLoadMode.OMITTED, component == 4 ? null : Optional.empty()));
    }

    @Test void selfReferenceIsRepresentable() {
        assertEquals(path("a.zil"), edge("a.zil", "a.zil", 0).targetPath());
    }

    @Test void supportsAdjacentOperandsAndMultilineSpans() {
        var directive = new SourceSpan(path("a.zil"), new SourcePosition(0, 1, 1), new SourcePosition(29, 3, 7));
        var target = new SourceSpan(path("a.zil"), new SourcePosition(13, 2, 2), new SourcePosition(19, 2, 8));
        var mode = new SourceSpan(path("a.zil"), new SourcePosition(19, 2, 8), new SourcePosition(21, 2, 10));
        var occurrence = new IncludeOccurrence(0, directive, target, path("b.zil"),
                IncludeLoadMode.EXPLICIT_FALSE, Optional.of(mode));
        assertSame(mode, occurrence.modeSpan().orElseThrow());
    }
}
