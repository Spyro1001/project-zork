package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourceSpan;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/** No invented source location or expression index. */
public sealed interface ArtifactLocation permits ArtifactLocation.SpanLocation,
        ArtifactLocation.DocumentLocation, ArtifactLocation.UnavailableLocation {
    Optional<SourcePath> path();

    record SpanLocation(SourceSpan span, OptionalInt expressionIndex) implements ArtifactLocation {
        public SpanLocation {
            ArtifactValues.span(span); Objects.requireNonNull(expressionIndex);
            ArtifactValues.require(expressionIndex.isEmpty() || expressionIndex.getAsInt() >= 0 && span.length() > 0,
                    "Expression index requires a nonempty occurrence");
        }
        @Override public Optional<SourcePath> path() { return Optional.of(span.sourcePath()); }
    }
    record DocumentLocation(SourcePath document) implements ArtifactLocation {
        public DocumentLocation { ArtifactValues.path(document); }
        @Override public Optional<SourcePath> path() { return Optional.of(document); }
    }
    record UnavailableLocation(UnavailableReason reason) implements ArtifactLocation {
        public UnavailableLocation { Objects.requireNonNull(reason); }
        @Override public Optional<SourcePath> path() { return Optional.empty(); }
    }
    enum UnavailableReason { ROOT_SCOPE, STAGE_PREREQUISITE, IDENTITY_COMPARISON, POLICY_RULE, NO_ORIGINAL_LOCATION }
}
