package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Immutable, entry-rooted acyclic dependency multigraph.
 * The producer supplies document discovery order and occurrences grouped by
 * including-document discovery order, then increasing original expression index.
 * Topology validation does not perform directive recognition or resolve targets. */
public final class ResolvedSource {
    private final SourceManifest manifest;
    private final ImportIdentity identity;
    private final List<ResolvedDocument> documents;
    private final List<IncludeOccurrence> occurrences;
    private final Map<SourcePath, ResolvedDocument> byPath;
    private final Map<SourcePath, List<IncludeOccurrence>> outgoing;
    private final List<SourceFileEntry> unreferencedFiles;
    private final List<SourceDiagnostic> diagnostics;

    ResolvedSource(VerifiedSource source, ToolIdentity toolIdentity,
                   List<ResolvedDocument> documents, List<IncludeOccurrence> occurrences) {
        Objects.requireNonNull(source, "source");
        this.manifest = source.manifest();
        this.identity = new ImportIdentity(manifest.source(), toolIdentity);
        this.documents = List.copyOf(Objects.requireNonNull(documents, "documents"));
        this.occurrences = List.copyOf(Objects.requireNonNull(occurrences, "occurrences"));
        if (this.documents.isEmpty()
                || !this.documents.getFirst().path().equals(manifest.source().entryPath())) {
            throw new IllegalArgumentException("Entry point must be the first resolved document");
        }

        Map<SourcePath, ResolvedDocument> documentIndex = new HashMap<>();
        Map<SourcePath, Integer> ranks = new HashMap<>();
        Map<SourcePath, List<IncludeOccurrence>> adjacency = new HashMap<>();
        List<SourceDiagnostic> findings = new ArrayList<>();
        for (ResolvedDocument document : this.documents) {
            var verifiedFile = source.file(document.path()).orElseThrow(() ->
                    new IllegalArgumentException("Resolved document must be a verified inventory member"));
            document.requireMatchingSource(verifiedFile);
            if (documentIndex.putIfAbsent(document.path(), document) != null) {
                throw new IllegalArgumentException("Duplicate resolved document");
            }
            ranks.put(document.path(), ranks.size());
            adjacency.put(document.path(), new ArrayList<>());
            findings.addAll(document.parseResult().diagnostics());
        }
        int lastRank = -1;
        int lastIndex = -1;
        for (IncludeOccurrence occurrence : this.occurrences) {
            ResolvedDocument including = documentIndex.get(occurrence.includingPath());
            if (including == null || !documentIndex.containsKey(occurrence.targetPath())) {
                throw new IllegalArgumentException("Include endpoints must be resolved documents");
            }
            int rank = ranks.get(occurrence.includingPath());
            if (rank < lastRank || (rank == lastRank && occurrence.expressionIndex() <= lastIndex)) {
                throw new IllegalArgumentException("Occurrences must be unique and in document/expression order");
            }
            requireOriginalOccurrence(including, occurrence);
            adjacency.get(occurrence.includingPath()).add(occurrence);
            lastRank = rank;
            lastIndex = occurrence.expressionIndex();
        }
        requireRootedDag(manifest.source().entryPath(), adjacency);
        requireDiscoveryOrder(this.documents, adjacency);
        byPath = Map.copyOf(documentIndex);
        adjacency.replaceAll((path, edges) -> List.copyOf(edges));
        outgoing = Map.copyOf(adjacency);
        unreferencedFiles = manifest.files().stream()
                .filter(entry -> !byPath.containsKey(entry.path())).toList();
        diagnostics = IncludeDiagnostics.ordered(manifest, findings);
    }

    private static void requireOriginalOccurrence(ResolvedDocument document, IncludeOccurrence occurrence) {
        var expressions = document.document().expressions();
        int index = occurrence.expressionIndex();
        if (index >= expressions.size() || !(expressions.get(index) instanceof FormNode form)
                || !form.span().equals(occurrence.directiveSpan())
                || form.children().isEmpty() || !(form.children().getFirst() instanceof AtomNode head)
                || head.token().type() != TokenType.SYMBOL || !head.token().lexeme().equals("INSERT-FILE")) {
            throw new IllegalArgumentException("Occurrence must identify its original top-level directive");
        }
        // Confirm the provenance is a direct original operand, not merely a
        // contained coordinate. Exact argument recognition belongs to Task 5c.
        SyntaxNode target = childAt(form, occurrence.targetSpan());
        if (!(target instanceof AtomNode atom) || atom.token().type() != TokenType.STRING) {
            throw new IllegalArgumentException("Target span must identify an original string operand");
        }
        if (occurrence.modeSpan().isPresent()) {
            SyntaxNode mode = childAt(form, occurrence.modeSpan().get());
            boolean matches = switch (occurrence.loadMode()) {
                case OMITTED -> false;
                case EXPLICIT_TRUE -> mode instanceof AtomNode a
                        && a.token().type() == TokenType.SYMBOL && a.token().lexeme().equals("T");
                case EXPLICIT_FALSE -> mode instanceof FormNode f && f.children().isEmpty();
            };
            if (!matches) {
                throw new IllegalArgumentException("Mode span must identify the original mode representation");
            }
        }
    }

    private static SyntaxNode childAt(FormNode form, SourceSpan span) {
        for (SyntaxNode child : form.children()) {
            if (child.span().equals(span)) {
                return child;
            }
        }
        throw new IllegalArgumentException("Operand span must match a direct child of the directive");
    }

    /** Independent Kahn topology guard. Counts parallel occurrences separately.
     * Starting only at the entry point rejects disconnected DAGs as well as cycles.
     * This never rearranges the producer's document order. */
    private static void requireRootedDag(SourcePath root, Map<SourcePath, List<IncludeOccurrence>> adjacency) {
        Map<SourcePath, Integer> indegree = new HashMap<>();
        adjacency.keySet().forEach(path -> indegree.put(path, 0));
        for (List<IncludeOccurrence> edges : adjacency.values()) {
            for (IncludeOccurrence edge : edges) {
                indegree.compute(edge.targetPath(), (path, count) -> Math.incrementExact(count));
            }
        }
        if (indegree.get(root) != 0) {
            throw new IllegalArgumentException("Entry point has incoming dependencies");
        }
        var pending = new ArrayDeque<SourcePath>();
        pending.add(root);
        int processed = 0;
        while (!pending.isEmpty()) {
            SourcePath current = pending.removeFirst();
            processed++;
            for (IncludeOccurrence edge : adjacency.get(current)) {
                int count = indegree.compute(edge.targetPath(), (path, degree) -> degree - 1);
                if (count == 0) {
                    pending.addLast(edge.targetPath());
                }
            }
        }
        if (processed != adjacency.size()) {
            throw new IllegalArgumentException("Graph contains unreachable documents or cyclic dependencies");
        }
    }

    /** Check the claimed DFS preorder over already-resolved edges only. This
     * never recognizes directives, looks up targets or analyzes source text. */
    private static void requireDiscoveryOrder(List<ResolvedDocument> documents,
                                              Map<SourcePath, List<IncludeOccurrence>> adjacency) {
        SourcePath root = documents.getFirst().path();
        var visited = new HashSet<SourcePath>();
        var pending = new ArrayDeque<Iterator<IncludeOccurrence>>();
        visited.add(root);
        pending.push(adjacency.get(root).iterator());
        int next = 1;
        while (!pending.isEmpty()) {
            var current = pending.peek();
            if (!current.hasNext()) {
                pending.pop();
                continue;
            }
            SourcePath target = current.next().targetPath();
            if (visited.add(target)) {
                if (next >= documents.size() || !documents.get(next).path().equals(target)) {
                    throw new IllegalArgumentException("Resolved documents must be in first-discovery DFS order");
                }
                next++;
                pending.push(adjacency.get(target).iterator());
            }
        }
        if (next != documents.size()) {
            throw new IllegalArgumentException("Resolved document order does not cover the dependency graph");
        }
    }

    public SourceManifest manifest() {
        return manifest;
    }

    public ImportIdentity identity() {
        return identity;
    }

    public ResolvedDocument entryPoint() {
        return documents.getFirst();
    }

    public List<ResolvedDocument> documents() {
        return documents;
    }

    public Optional<ResolvedDocument> document(SourcePath path) {
        return Optional.ofNullable(byPath.get(Objects.requireNonNull(path, "path")));
    }

    public List<IncludeOccurrence> occurrences() {
        return occurrences;
    }

    /** Known leaves return an empty list; an absent/unreferenced vertex is not a leaf. */
    public List<IncludeOccurrence> outgoing(SourcePath path) {
        var edges = outgoing.get(Objects.requireNonNull(path, "path"));
        if (edges == null) {
            throw new IllegalArgumentException("Path is not a resolved document");
        }
        return edges;
    }

    public List<SourceFileEntry> unreferencedFiles() {
        return unreferencedFiles;
    }

    public List<SourceDiagnostic> diagnostics() {
        return diagnostics;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ResolvedSource source
                && manifest.equals(source.manifest) && identity.equals(source.identity)
                && documents.equals(source.documents) && occurrences.equals(source.occurrences);
    }

    @Override
    public int hashCode() {
        return Objects.hash(manifest, identity, documents, occurrences);
    }

    @Override
    public String toString() {
        return "ResolvedSource[documents=" + documents.size() + ", occurrences=" + occurrences.size()
                + ", unreferenced=" + unreferencedFiles.size() + "]";
    }
}
