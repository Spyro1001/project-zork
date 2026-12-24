package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.GitRevision;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ToolIdentityTest {
    private static final GitRevision REVISION = new GitRevision("b".repeat(40));

    @Test
    void initialContractConstants() {
        assertEquals("project-zork-zil-importer", ToolIdentity.TOOL_NAME);
        assertEquals("1.0.0", ToolIdentity.INITIAL_VERSION);
        var tool = new ToolIdentity(ToolIdentity.TOOL_NAME, ToolIdentity.INITIAL_VERSION, REVISION);
        assertEquals(ToolIdentity.TOOL_NAME, tool.name());
        assertEquals(ToolIdentity.INITIAL_VERSION, tool.version());
        assertSame(REVISION, tool.implementationRevision());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "PROJECT-ZORK-ZIL-IMPORTER", "project-zork", "zil-importer",
            "project-zork-zil-importer ", " project-zork-zil-importer", "project-zork-zil-importer\n"})
    void rejectsOtherNames(String name) {
        assertThrows(IllegalArgumentException.class, () -> new ToolIdentity(name, "1.0.0", REVISION));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.0.0", "0.1.0", "1.0.0", "1.0.1", "1.10.0", "12.34.56",
            "2147483648.0.0", "1.0.99999999999999999999999"})
    void acceptsStableSemverCoreWithoutIntegerOverflow(String version) {
        var tool = new ToolIdentity(ToolIdentity.TOOL_NAME, version, REVISION);
        assertEquals(version, tool.version());
        var copy = new ToolIdentity(new String(ToolIdentity.TOOL_NAME), new String(version),
                new GitRevision(REVISION.value()));
        assertEquals(tool, copy);
        assertEquals(tool.hashCode(), copy.hashCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "1", "1.0", "1.0.0.0", "v1.0.0", "01.0.0", "1.01.0",
            "1.0.01", "-1.0.0", "1.-1.0", "1.0.-1", "+1.0.0", "1.0.0-SNAPSHOT",
            "1.0.0-rc.1", "1.0.0+build.123", "1.0.0-rc.1+build", "1..0", "1x0x0",
            "1.0.0 ", " 1.0.0", "1.0.0\n", "１.０.０", "1.0.\u0000", "UNKNOWN"})
    void rejectsVersionsOutsideStableSubset(String version) {
        assertThrows(IllegalArgumentException.class,
                () -> new ToolIdentity(ToolIdentity.TOOL_NAME, version, REVISION));
    }

    @Test
    void requiresName() {
        assertThrows(NullPointerException.class, () -> new ToolIdentity(null, "1.0.0", REVISION));
    }

    @Test
    void requiresVersion() {
        assertThrows(NullPointerException.class, () -> new ToolIdentity(ToolIdentity.TOOL_NAME, null, REVISION));
    }

    @Test
    void requiresImplementationRevision() {
        assertThrows(NullPointerException.class, () -> new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0", null));
    }

    @Test
    void supportsFullSha256ImplementationRevision() {
        var sha256 = new GitRevision("c".repeat(64));
        var tool = new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0", sha256);
        assertSame(sha256, tool.implementationRevision());
    }

    @Test
    void distinguishesToolVersionAndImplementationRevision() {
        var first = new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0", REVISION);
        assertNotEquals(first, new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.1", REVISION));
        assertNotEquals(first, new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0",
                new GitRevision("c".repeat(40))));
    }
}
