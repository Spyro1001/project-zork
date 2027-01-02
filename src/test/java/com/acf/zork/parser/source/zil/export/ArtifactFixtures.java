package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.*;
import com.acf.zork.parser.source.location.*;
import com.acf.zork.parser.source.zil.*;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.manifest.*;
import com.acf.zork.parser.source.zil.review.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class ArtifactFixtures {
    static final SourcePath ROOT = new SourcePath("fixture/root.src");
    static final SourcePath CHILD = new SourcePath("fixture/child.src");
    static final SourcePath UNUSED = new SourcePath("fixture/unused.src");
    static final Sha256Digest DIGEST = new Sha256Digest("a".repeat(64));
    static final ToolIdentity TOOL = new ToolIdentity(ToolIdentity.TOOL_NAME, ToolIdentity.INITIAL_VERSION, new GitRevision("2".repeat(40)));
    static final ArtifactSourceIdentity SOURCE = new ArtifactSourceIdentity(new SourceRevision("https://example.test/synthetic",
            new GitRevision("1".repeat(40))), 1, "000001", ROOT, StandardCharsets.UTF_8,
            ArtifactSourceIdentity.fingerprint(new ZilBuildOptions(Map.of())));
    static final List<SourceFileEntry> FILES = List.of(file(ROOT), file(CHILD), file(UNUSED));
    static final UpstreamCoverage COVERAGE = new UpstreamCoverage(AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE);
    static final ProcessingAccounting ACCOUNTING = new ProcessingAccounting(0,0,0,Optional.empty());
    static SourceFileEntry file(SourcePath path) { return new SourceFileEntry(path,100,DIGEST); }
    static ArtifactScope scope() { return new ArtifactScope(1,SOURCE,FILES,List.of(ROOT,CHILD),Optional.of(List.of(UNUSED)),List.of()); }
    static ArtifactOrigin origin() { return origin(scope()); }
    static ArtifactOrigin origin(ArtifactScope scope) {
        return ArtifactOrigin.of(Optional.of(SOURCE),Optional.of(TOOL),Optional.of(CoverageProfileIdentity.INITIAL),
                Optional.of(DIGEST),Optional.of(DIGEST),Optional.of(scope));
    }
    static ArtifactOrigin unknown() {
        return ArtifactOrigin.of(Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty());
    }
    static ArtifactHeader header(ArtifactKind kind) { return new ArtifactHeader(kind,1,List.of(origin())); }
    static ArtifactLocation.SpanLocation at(SourcePath path,int index,int start,int end) {
        return new ArtifactLocation.SpanLocation(new SourceSpan(path,new SourcePosition(start,1,start+1),
                new SourcePosition(end,1,end+1)),OptionalInt.of(index));
    }
    static ArtifactLocation.UnavailableLocation unavailable(ArtifactLocation.UnavailableReason reason) {
        return new ArtifactLocation.UnavailableLocation(reason);
    }
    static <T> List<T> reversed(List<T> values) {
        var copy = new ArrayList<>(values); Collections.reverse(copy); return copy;
    }
    private ArtifactFixtures() {}
}
