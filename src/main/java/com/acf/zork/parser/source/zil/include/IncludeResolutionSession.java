package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;
import com.acf.zork.parser.source.zil.verification.VerifiedSourceFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.INCLUDE_CYCLE;
import static com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode.INCLUDE_RESOURCE_LIMIT_EXCEEDED;

/** One invocation's iterative DFS and aggregate accounting. Nothing is published until completion. */
final class IncludeResolutionSession {
    private enum Visit { VISITING, VISITED }

    /** Incoming is null only for the root; it is the original discovered occurrence. */
    private record Frame(SourcePath path, Iterator<IncludeOccurrence> outgoing, IncludeOccurrence incoming) {}

    private final VerifiedSource source;
    private final ToolIdentity toolIdentity;
    private final Function<VerifiedSourceFile, ParseResult> parseDocument;
    private final IncludeDocumentAnalyzer analyzer = new IncludeDocumentAnalyzer();
    private final Map<SourcePath, Visit> states = new HashMap<>();
    private final Map<SourcePath, Integer> activeIndices = new HashMap<>();
    private final List<Frame> stack = new ArrayList<>();
    private final List<ResolvedDocument> documents = new ArrayList<>();
    private final List<IncludeOccurrence> occurrences = new ArrayList<>();
    private final List<SourceDiagnostic> findings = new ArrayList<>();
    private int remainingDocuments;
    private long remainingSourceUnits;
    private int remainingCandidates;
    private long remainingWitnessOccurrences;
    private boolean exhausted;

    IncludeResolutionSession(VerifiedSource source, ToolIdentity toolIdentity, IncludeResolutionLimits limits,
                             Function<VerifiedSourceFile, ParseResult> parseDocument) {
        this.source = source;
        this.toolIdentity = toolIdentity;
        this.parseDocument = parseDocument;
        remainingDocuments = limits.maxDocuments();
        remainingSourceUnits = limits.maxDecodedSourceUnits();
        remainingCandidates = limits.maxDirectiveCandidates();
        remainingWitnessOccurrences = limits.maxCycleWitnessOccurrences();
    }

    IncludeResolutionResult run() {
        admit(source.entryPoint(), null);
        while (!exhausted && !stack.isEmpty()) {
            Frame frame = stack.getLast();
            if (!frame.outgoing().hasNext()) {
                stack.removeLast();
                activeIndices.remove(frame.path());
                states.put(frame.path(), Visit.VISITED);
                continue;
            }
            IncludeOccurrence edge = frame.outgoing().next();
            Visit state = states.get(edge.targetPath());
            if (state == Visit.VISITING) {
                recordCycle(edge);
            } else if (state == null) {
                admit(source.file(edge.targetPath()).orElseThrow(), edge);
            }
            // A completed target (including a failed parse) is never parsed again.
        }
        if (findings.stream().anyMatch(finding -> finding.severity() == DiagnosticSeverity.ERROR)) {
            return new IncludeResolutionResult.Failure(source.manifest(), toolIdentity, findings);
        }
        return new IncludeResolutionResult.Success(new ResolvedSource(source, toolIdentity, documents, occurrences));
    }

    private void admit(VerifiedSourceFile file, IncludeOccurrence incoming) {
        // Admission precedence is deterministic; charge both only after both fit.
        if (remainingDocuments == 0) {
            exhaust("Include document budget exhausted", admissionSpan(file, incoming));
            return;
        }
        int sourceUnits = file.text().length();
        if (sourceUnits > remainingSourceUnits) {
            exhaust("Include decoded source budget exhausted", admissionSpan(file, incoming));
            return;
        }
        remainingDocuments--;
        remainingSourceUnits -= sourceUnits;
        ParseResult parse = parseDocument.apply(file);
        findings.addAll(parse.diagnostics());
        if (parse.hasErrors()) {
            states.put(file.path(), Visit.VISITED);
            return;
        }
        ResolvedDocument document = new ResolvedDocument(file, parse);
        DocumentIncludeAnalysis analysis = analyzer.analyze(source, document, remainingCandidates);
        remainingCandidates -= analysis.candidatesExamined();
        findings.addAll(analysis.diagnostics());
        if (analysis.diagnostics().stream().anyMatch(finding -> finding.code() == INCLUDE_RESOURCE_LIMIT_EXCEEDED)) {
            // The analyzer already emitted the unique terminal finding. Do not begin
            // any outgoing traversal from a partially analyzed document.
            exhausted = true;
            return;
        }
        documents.add(document);
        // Append the entire source-local group now, not edges in DFS visit order.
        occurrences.addAll(analysis.occurrences());
        states.put(file.path(), Visit.VISITING);
        activeIndices.put(file.path(), stack.size());
        stack.add(new Frame(file.path(), analysis.occurrences().iterator(), incoming));
    }

    private void recordCycle(IncludeOccurrence closing) {
        int ancestor = activeIndices.get(closing.targetPath());
        int count = stack.size() - ancestor;
        if (count > remainingWitnessOccurrences) {
            exhaust("Include cycle witness budget exhausted", closing.directiveSpan());
            return;
        }
        remainingWitnessOccurrences -= count;
        var chain = new ArrayList<IncludeOccurrence>(count);
        for (int i = ancestor + 1; i < stack.size(); i++) {
            chain.add(stack.get(i).incoming());
        }
        chain.add(closing);
        findings.add(new IncludeDiagnostic(INCLUDE_CYCLE, "Include dependency cycle", closing.directiveSpan(),
                Optional.empty(), Optional.of(new IncludeCycle(chain))));
    }

    private void exhaust(String reason, SourceSpan span) {
        findings.add(new IncludeDiagnostic(INCLUDE_RESOURCE_LIMIT_EXCEEDED, reason, span));
        exhausted = true;
    }

    private static SourceSpan admissionSpan(VerifiedSourceFile file, IncludeOccurrence incoming) {
        if (incoming != null) {
            return incoming.targetSpan();
        }
        var start = new SourcePosition(0, 1, 1);
        return new SourceSpan(file.path(), start, start);
    }
}
