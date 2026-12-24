package com.acf.zork.parser.source;

import java.net.URI;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/** Claimed provenance; the source loader must verify it before authoritative export. */
public record SourceRevision(String repository, GitRevision revision) {
    private static final Pattern PATH_COMPONENT = Pattern.compile("[A-Za-z0-9._~-]+");

    public SourceRevision {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(revision, "revision");
        URI uri = URI.create(repository);
        String host = uri.getHost();
        String path = uri.getRawPath();
        int port = uri.getPort();
        if (!"https".equals(uri.getScheme()) || host == null || host.endsWith(".")
                || host.startsWith("[") || !host.equals(host.toLowerCase(Locale.ROOT))
                || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                || uri.getRawFragment() != null || path == null || !path.startsWith("/")
                || path.endsWith(".git") || port == 443 || port == 0 || port > 65535
                || !uri.getRawAuthority().equals(host + (port == -1 ? "" : ":" + port))) {
            throw new IllegalArgumentException("Expected a canonical HTTPS repository URL");
        }
        for (String part : path.substring(1).split("/", -1)) {
            if (!PATH_COMPONENT.matcher(part).matches() || part.equals(".") || part.equals("..")) {
                throw new IllegalArgumentException("Invalid repository path component");
            }
        }
    }
}
