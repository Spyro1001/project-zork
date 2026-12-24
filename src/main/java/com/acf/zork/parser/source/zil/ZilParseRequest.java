package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.regex.Pattern;

/** Canonical claimed source identity. Contains no local checkout or runtime metadata. */
public record ZilParseRequest(SourceRevision sourceRevision, int release, String serial,
                              SourcePath entryPath, Charset encoding, ZilBuildOptions buildOptions) {
    private static final Pattern SERIAL = Pattern.compile("[0-9]{6}");

    public ZilParseRequest {
        Objects.requireNonNull(sourceRevision, "sourceRevision");
        Objects.requireNonNull(serial, "serial");
        Objects.requireNonNull(entryPath, "entryPath");
        Objects.requireNonNull(encoding, "encoding");
        Objects.requireNonNull(buildOptions, "buildOptions");
        if (release <= 0) {
            throw new IllegalArgumentException("Release must be positive");
        }
        if (!SERIAL.matcher(serial).matches()) {
            throw new IllegalArgumentException("Serial must contain exactly six ASCII digits");
        }
        // Keep the actual standard constant, not an arbitrary provider's same-name Charset.
        if (encoding != StandardCharsets.US_ASCII && encoding != StandardCharsets.ISO_8859_1
                && encoding != StandardCharsets.UTF_8 && encoding != StandardCharsets.UTF_16
                && encoding != StandardCharsets.UTF_16BE && encoding != StandardCharsets.UTF_16LE) {
            throw new IllegalArgumentException("Expected a StandardCharsets constant");
        }
    }
}
