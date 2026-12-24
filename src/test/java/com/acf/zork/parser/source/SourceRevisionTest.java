package com.acf.zork.parser.source;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class SourceRevisionTest {
    private static final GitRevision REVISION = new GitRevision("1".repeat(40));

    @ParameterizedTest
    @ValueSource(strings = {"https://example.test/one", "https://git.example.test/Owner/Repo",
            "https://git.example.test/group/subgroup/repo", "https://git.example.test:8443/group/r.e-p_o",
            "https://git.example.test/~owner/repo", "https://example.test/owner/Repo.Git"})
    void preservesRepositorySpelling(String repository) {
        var source = new SourceRevision(repository, REVISION);
        assertEquals(repository, source.repository());
        assertSame(REVISION, source.revision());
        var copy = new SourceRevision(new String(repository), new GitRevision(REVISION.value()));
        assertEquals(source, copy);
        assertEquals(source.hashCode(), copy.hashCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "example.test/owner/repo", "/owner/repo",
            "http://example.test/owner/repo", "ssh://example.test/owner/repo",
            "HTTPS://example.test/owner/repo", "https://EXAMPLE.test/owner/repo",
            "https:///owner/repo", "https://example.test", "https://example.test/",
            "https://example.test/owner/repo/", "https://example.test/owner/repo.git",
            "https://name@example.test/owner/repo", "https://name:password@example.test/owner/repo",
            "https://example.test/owner/repo?x=1", "https://example.test/owner/repo?",
            "https://example.test/owner/repo#branch", "https://example.test/owner/repo#",
            "https://example.test/owner//repo", "https://example.test/owner/./repo",
            "https://example.test/owner/../repo", "https://example.test/owner/%72epo",
            "https://example.test/owner/%2e%2e", "https://example.test/owner/repo name",
            "https://example.test/owner/repo\\path", "https://example.test./owner/repo",
            "https://example.test:443/owner/repo", "https://example.test:0/owner/repo",
            "https://example.test:65536/owner/repo", "https://example.test:08443/owner/repo",
            "https://example.test:/owner/repo", "https://[::1]/owner/repo",
            " https://example.test/owner/repo", "https://example.test/owner/repo\n"})
    void rejectsNonCanonicalRepository(String repository) {
        assertThrows(IllegalArgumentException.class, () -> new SourceRevision(repository, REVISION));
    }

    @Test
    void rejectsNullRepository() {
        assertThrows(NullPointerException.class, () -> new SourceRevision(null, REVISION));
    }

    @Test
    void rejectsNullRevision() {
        assertThrows(NullPointerException.class, () -> new SourceRevision("https://example.test/repo", null));
    }

    @Test
    void distinguishesRepositoryCaseAndRevision() {
        var source = new SourceRevision("https://example.test/Owner/Repo", REVISION);
        assertNotEquals(source, new SourceRevision("https://example.test/owner/Repo", REVISION));
        assertNotEquals(source, new SourceRevision("https://elsewhere.test/Owner/Repo", REVISION));
        assertNotEquals(source, new SourceRevision(source.repository(), new GitRevision("2".repeat(40))));
    }
}
