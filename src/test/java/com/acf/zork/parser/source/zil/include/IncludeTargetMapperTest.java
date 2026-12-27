package com.acf.zork.parser.source.zil.include;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;

import static com.acf.zork.parser.source.zil.include.IncludeFixtures.path;
import static org.junit.jupiter.api.Assertions.*;

class IncludeTargetMapperTest {
    @ParameterizedTest
    @ValueSource(strings = {"A", "Z", "a", "z", "0", "9", "Alpha", "MiXeD", "A-B", "A_B", "A0_-",
            "A--B", "9_0", "I", "INDEX", "ABCdef0123456789", "A_", "A-"})
    void portableAsciiLogicalNames(String name) {
        String raw = "\"" + name + "\"";
        String expected = name.toLowerCase(Locale.ROOT) + ".zil";
        assertEquals(path(expected), IncludeTargetMapper.map(path("ENTRY.zil"), raw).orElseThrow());
        assertEquals(path("Upper/Inner/" + expected),
                IncludeTargetMapper.map(path("Upper/Inner/Entry.zil"), raw).orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-", "_", "-A", "_A", " A", "A ", "A B", "A\tB", "A\nB", "A\rB",
            "A.zil", "a.ZIL", ".", "..", "../A", "/A", "A/B", "A\\B", "C:A", "A:B", "A~B", "A.B",
            "A+B", "A?B", "A*B", "A%B", "A#B", "A;B", "A(B", "A<B", "A\"B", "A\\n", "A\\\"B",
            "é", "Aé", "İ", "ı", "ß", "雪", "😀", "１", "Ａ", "A\u0000B", "A\u200bB", "A\u00a0B"})
    void rejectsNonProfileNames(String name) {
        assertTrue(IncludeTargetMapper.map(path("entry.zil"), "\"" + name + "\"").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "\"", "A", "\"A", "A\"", "'A'", "\"\"A\"\"", " \"A\"", "\"A\" "})
    void rejectsNonStringRawRepresentations(String raw) {
        assertTrue(IncludeTargetMapper.map(path("entry.zil"), raw).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"tr-TR", "az-AZ", "en-US", "ja-JP"})
    @ResourceLock(Resources.LOCALE)
    void localeIndependent(String languageTag) {
        Locale previous = Locale.getDefault();
        Locale display = Locale.getDefault(Locale.Category.DISPLAY);
        Locale format = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.forLanguageTag(languageTag));
            assertEquals(path("Namespace/index-i.zil"),
                    IncludeTargetMapper.map(path("Namespace/ENTRY.zil"), "\"INDEX-I\"").orElseThrow());
        } finally {
            Locale.setDefault(previous);
            Locale.setDefault(Locale.Category.DISPLAY, display);
            Locale.setDefault(Locale.Category.FORMAT, format);
        }
    }

    @Test void nullInputsAreCallerErrors() {
        assertThrows(NullPointerException.class, () -> IncludeTargetMapper.map(null, "\"A\""));
        assertThrows(NullPointerException.class, () -> IncludeTargetMapper.map(path("entry.zil"), null));
    }
}
