# Deterministic include resolution

**F-012 / S-012 / Task 5a — 2026-12-26**

Status: developer-approved language contract and preliminary architecture.
This is a static source-dependency analysis contract, not a ZIL compiler,
reader evaluator, game-content extraction contract or semantic-equivalence claim.
Task 5b implementation and developer verification are recorded below; Tasks 5c–5e remain pending.

## 1. Historical evidence

The archive at [PDP-10/zil](https://github.com/PDP-10/zil/tree/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593)
was inspected at commit `140c1a6901b166e5e2cd066c30b7d4e6e7cfa593`.
Its [README](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/README.md)
dates the two relevant files to October 29 and November 3, 1980.
The [Obsessively Complete Infocom Catalog, ZIL section](https://eblong.com/infocom/#zil)
describes the early compiler archive; see also the earlier
[historical reader research](HISTORICAL_READER_RESEARCH.md).

| Evidence | Observation |
| --- | --- |
| [zil.mud.176, INSERT-FILE](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zil.mud.176#L233-L237), blob `822b70767052b6cbfc4f33d72a5c3ac5fcba45a6` | Required string, optional mode declared as atom or false, delegated to ZFLOAD. |
| [zil.mud.176, ZFLOAD](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zil.mud.176#L1382-L1393) | Both branches append the ZIL extension; true selects FLOAD, false/default selects GROUP-LOAD. The mode does not disable inclusion. |
| [zilch.mud.188, INSERT-FILE](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L288-L299), blob `0be0b2a13e5dcd33da67cce280fcc6e94531f4b1` | Required string and optional argument; delegates source compilation to ZILCH. Different implementation, not evidence of identical mode semantics. |
| [zilch.mud.188, ZILCH](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L1298-L1320) | Supplies the ZIL file type to the input-channel open operation. |
| [MDL manual, basic introduction](https://mdl-language.readthedocs.io/en/latest/01-basic-introduction/) | Distinguishes uppercase and lowercase atoms. |
| [MDL manual, truth](https://mdl-language.readthedocs.io/en/latest/08-truth/) | Empty FORM evaluates to empty FALSE; T is conventional true atom. |
| [MDL manual, structured objects](https://mdl-language.readthedocs.io/en/latest/07-structured-objects/) | QUOTE returns its operand without evaluation. |
| [MDL manual, macro operations](https://mdl-language.readthedocs.io/en/latest/17-macro-operations/) | Both percent reader notations evaluate the following object during READ; double percent discards its result, not its side effects. |
| [Modern ZILF Reference Guide, INSERT-FILE](https://intfiction.org/uploads/short-url/2u4wDLwDeoTipwcxo31XQdtxdLn.pdf#page=64) | Modern extension, paths, search-path and extra-argument behavior differ; do not substitute them for this static historical-profile contract. |

The previously reviewed source audit ([source analysis](SOURCE_ANALYSIS.md))
records nine explicit insertions, each with an extensionless uppercase
logical name, an explicit true argument and a corresponding lowercase
tracked filename. No additional explicit insertions were found in the
reviewed included documents. This is aggregate evidence from the existing
audit, not a fresh historical source acquisition or execution. The older
compiler source is direct language-tooling evidence, not an assertion that
the exact production toolchain for any release has been recovered.

## 2. Approved static language profile

Synthetic grammar (whitespace permitted between syntactic elements):

```ebnf
include-directive = "<", "INSERT-FILE", string-literal, [ load-mode ], ">" ;
load-mode         = "T" | "<>" ;
```

Recognize a direct top-level `FormNode` headed by an exact uppercase
`SYMBOL` atom `INSERT-FILE`, not by text searching. Accept a single
literal string target and optionally exact `T` or an empty `FormNode`
as the restricted loading-mode representations. Preserve three distinct
syntactic states: `OMITTED`, `EXPLICIT_TRUE`, and `EXPLICIT_FALSE`.
Every supported mode references the same dependency target; no FLOAD,
GROUP-LOAD, macro, reader or general truth-value evaluation occurs.

| Synthetic form | Disposition |
| --- | --- |
| `<INSERT-FILE "ALPHA">` | Supported, omitted mode |
| `<INSERT-FILE "ALPHA" T>` | Supported, explicit true |
| `<INSERT-FILE "ALPHA" <>>` | Supported, explicit false |
| `<INSERT-FILE>` | Invalid argument count |
| `<INSERT-FILE ALPHA>` | Invalid target type |
| `<INSERT-FILE "ALPHA" T T>` | Invalid argument count |
| `<INSERT-FILE ,MODULE-NAME>` | Unsupported computed target |
| `<INSERT-FILE "ALPHA" ,MODE>` | Unsupported computed mode |

The raw string token retains its spelling, quotes and source coordinates.
The supported logical-name content matches `[A-Za-z0-9][A-Za-z0-9_-]*`;
do not trim, unescape or normalize arbitrary Unicode. Reject empty names,
whitespace, separators, path traversal, explicit extensions, absolute paths,
escaped string content and other unsupported representations.

Map the supported logical name by ASCII validation, locale-independent
lowercasing (Java `Locale.ROOT`), and appending `.zil`. Resolve the resulting
filename in the declared entry point's parent directory; an entry point in
the repository root has an empty parent namespace. Construct a portable
`SourcePath`, then make one exact-case lookup against `VerifiedSource.file`.
For example, an entry point `source/main.zil` and logical name `ALPHA`
map to `source/alpha.zil`. Lowercase and mixed-case logical names map by the
same convention. This is an explicitly approved importer convention,
not proof of historical path search behavior.

Never search additional directories, change physical path casing, look
outside the verified inventory, acquire a missing file, or fall back to
another spelling. A single candidate is produced; ambiguity detection is
deferred until a future contract actually admits multiple candidates.

## 3. Context and diagnostics

Only direct top-level supported forms establish active dependency edges.
Ignore include-looking text in string atoms and do not follow ordinarily
suppressed or quoted forms as active includes. Explicit candidates in a
potentially evaluated nested context require an unsupported-context finding.
In particular, reader-evaluated candidates under percent or double percent
require review, even when nested within quotation. Do not claim that
quotation proves reader evaluation cannot occur. Computed or indirectly
generated dependencies are outside the supported static profile; success
does not certify general compiler dependency closure.

Preserve the directive, target and optional mode provenance. Task 5b will
define immutable diagnostic/result contracts and Task 5c will define the
precise AST recognition, child selection, diagnostic precedence and context
walk against this profile. Existing lexical and syntax findings must retain
their original identities.

Proposed include diagnostic identities for Task 5b review:
`INVALID_INCLUDE_DIRECTIVE`, `UNSUPPORTED_INCLUDE_TARGET`,
`UNSUPPORTED_INCLUDE_LOAD_MODE`, `UNSUPPORTED_INCLUDE_CONTEXT`,
`INVALID_INCLUDE_PATH`, `INCLUDE_TARGET_NOT_FOUND`, `INCLUDE_CYCLE`,
`INCLUDE_RESOURCE_LIMIT_EXCEEDED`. `INCLUDE_TARGET_AMBIGUOUS` is deferred.

## 4. Approved Task 5 architectural decisions

- Accept the immutable verified snapshot and tool identity; no filesystem,
  network, Git or source acquisition in the resolver. Reuse the existing
  source manifest, entry point, source paths, source spans, lexer, parser and
  syntax documents. No runtime or simulation dependency.
- Keep manifest inventory order, first-discovery traversal order, and
  source-local directive order distinct. Use an iterative, sequential DFS
  with invocation-local UNVISITED/VISITING/VISITED states. A reference to
  an active ancestor is a cycle; an already completed target is not.
- Retain a directed dependency graph, original document boundaries, source
  expressions, original tokens and spans. Parse each reachable document at
  most once per invocation; retain every resolved occurrence separately.
  Preserve the original location of each directive within its document.
- Distinguish verified but unreferenced inventory members from reachable
  documents; unreferenced members are not automatically errors.
- Preserve source and importer identity without introducing competing
  revision identities. Include diagnostics can need cross-document ordered
  cycle witnesses. Publish deterministic diagnostics by canonical path,
  start and end offset, explicit stage precedence, then stable emission
  order for remaining ties.
- Return an immutable, complete supported graph only on success. Failure
  may contain original diagnostics and provenance but not an authoritative
  partial corpus. Continue independent branches when safe.
- Retain Task 2 verification limits and Task 4 parser limits. Establish
  resolution-specific aggregate decoded-source and occurrence budgets before
  implementation acceptance; admit source before lexing/parsing it. Select
  numerical defaults through stress tests rather than claiming these are
  historical compiler limits. Prefer explicit stack traversal and simple
  immutable limits over parallel traversal or runtime feature flags.
- Use synthetic fixtures, independent graph oracles, stress, metamorphic,
  conservation, isolation and concurrent facade-reuse checks. No historical
  source or game-content fixtures need be added to the production project.

## 5. Task 5 acceptance criteria (developer approved)

| ID | Criterion |
| --- | --- |
| AC-5-01 | Resolution begins at the manifest's declared entry point. |
| AC-5-02 | Acquisition occurs exclusively through the verified snapshot. |
| AC-5-03 | No filesystem or network access occurs during resolution. |
| AC-5-04 | Supported directives follow an explicitly documented recognition contract. |
| AC-5-05 | Target mappings are portable and deterministic. |
| AC-5-06 | Missing targets produce source-located diagnostics. |
| AC-5-07 | Invalid directive arguments produce diagnostics. |
| AC-5-08 | Unsupported computed or contextual includes do not silently certify completeness. |
| AC-5-09 | Self-reference cycles are detected. |
| AC-5-10 | Indirect cycles are detected with ordered provenance. |
| AC-5-11 | Shared dependencies are not incorrectly classified as cycles. |
| AC-5-12 | Each reachable document is parsed at most once per invocation. |
| AC-5-13 | Repeated include occurrences are preserved. |
| AC-5-14 | Original document expressions, tokens and spans remain unchanged. |
| AC-5-15 | Traversal order is independent of manifest input ordering. |
| AC-5-16 | Unreferenced inventory members are distinguishable from reachable documents. |
| AC-5-17 | Published results and collections are immutable. |
| AC-5-18 | Diagnostics are deterministically ordered. |
| AC-5-19 | Existing lexical and syntax diagnostics retain their identities and provenance. |
| AC-5-20 | Resource exhaustion terminates safely with an explicit finding. |
| AC-5-21 | Failure cannot publish an authoritative partial result. |
| AC-5-22 | Independent and concurrent invocations do not share mutable state. |
| AC-5-23 | Synthetic integration and metamorphic tests pass. |
| AC-5-24 | Existing Java 25 Maven regression remains successful. |
| AC-5-25 | No runtime simulation, semantic evaluation or game-content extraction is introduced. |

## 6. Task 5a acceptance criteria and disposition

| ID | Evidence / approved contract |
| --- | --- |
| AC-5a-01 | Required and optional operands supported by archived compiler evidence (§1). |
| AC-5a-02 | Preserve loading-mode syntax without executing loading operations (§2). |
| AC-5a-03 | Explicitly documented logical-name mapping (§2). |
| AC-5a-04 | Locale-independent normalization (§2). |
| AC-5a-05 | Physical lookup exact-case and manifest-bound (§2). |
| AC-5a-06 | Unambiguous fixed namespace (§2). |
| AC-5a-07 | Distinguish literal, quoted, suppressed and reader-evaluated contexts (§3). |
| AC-5a-08 | Explicit dispositions for unsupported filename and operand representations (§2–3). |
| AC-5a-09 | Separate historical observations from importer policy (§1–2). |
| AC-5a-10 | No language evaluation or source acquisition required (§2–4). |

All ten Task 5a design acceptance criteria have been reviewed and approved
by the developer. They establish the language contract, not executable
conformance. Task 5a is accepted; the parent Task 5 remains open. No source
code, dependency, Maven configuration, test or historical-source changes;
no build or historical execution is claimed for this documentation update.

## 7. Next increments

- **5b:** Immutable dependency model, result contracts, provenance and diagnostics (implemented and developer verified; accepted).
- **5c:** Literal directive recognition, verified name mapping and inventory lookup (implemented and developer verified; accepted).
- **5d:** Deterministic traversal, caching, cycle detection and resource protection (implemented and developer verified; accepted).
- **5e:** Synthetic integration, conservation, determinism, isolation and final acceptance (implemented and developer verified; accepted; parent Task 5 closed).

Regression additions include all three loading modes; absent/excess operands;
computed targets/modes; ASCII case and Turkish-locale independence; entry
point in a directory; exact physical path lookup; suppression, quotation,
single/double-percent contexts, and nested reader evaluation; explicit
extensions and malformed names; repeated references; chains, diamonds,
cycles and unreferenced documents. Task 5b model test counts are recorded in §8 and Task 5c recognition counts in §9; traversal counts remain unassigned.

## 8. Task 5b — Immutable dependency model (implemented and developer verified)

The developer approved the model design and all 24 implementation acceptance
criteria before implementation. All production additions are in the existing
`parser.source.zil.include` tooling package. There is no executable include
resolver yet; this increment does not recognize a corpus's directives, map
logical names, acquire targets, execute ZIL, or perform dependency discovery.
The graph constructors have package-private production construction boundaries;
public values expose read-only contracts.

| Type | Contract |
| --- | --- |
| `IncludeLoadMode` | Distinct omitted, explicit true and explicit false syntactic states. |
| `IncludeOccurrence` | One metadata-only edge occurrence; original zero-based top-level expression index, directive/target/mode spans, exact target path and loading mode. Including path is derived from the directive span. Validate nonempty strictly interior operand spans, same source, coordinate compatibility, order and exact mode/span presence. Self-reference is representable as evidence. |
| `IncludeCycle` | Immutable ordered nonempty simple closed chain of occurrences; adjacent paths match, intermediate vertices are unique; final occurrence closes the cycle. One-edge self-cycle is valid. |
| `IncludeDiagnosticCode`, `IncludeDiagnostic` | Eight approved ERROR codes, nonblank messages, precise primary location and code-specific missing-target/cycle payload. Cycle primary span equals closing directive. |
| `ResolvedDocument` | Immutable verified file entry and original successful ParseResult, SyntaxDocument and token identities. Check exact path and decoded extent, original EOF identity and raw token slices against verified text; no copied decoded string. Local construction checks consistency, not a proof of semantic correctness or provenance of unrelated unrepresented whitespace. |
| `ResolvedSource` | Immutable entry-rooted acyclic multigraph, verified inventory membership, source manifest/derived ImportIdentity, ordered document/edge collections, exact path lookup and canonical unreferenced inventory members. |
| `IncludeResolutionResult` | Sealed Success and Failure. Success contains a resolved graph (and existing parse findings); failure contains source manifest/tool identity and original findings with at least one error, not a partial graph. |
| `IncludeDiagnostics` | Package-private stable three-stage ordering and immutable finding publication; recognized immutable lexical, syntax and include finding types only; primary paths and participant paths in manifest, missing target absent from manifest. |

### Publication invariants and ordering

The caller supplies documents in first-discovery DFS order (entry point first)
and occurrences grouped by including-document discovery rank and strictly
increasing original expression index. Include occurrences are distinct
even when their endpoints coincide. Original top-level form/head and direct
operand provenance are checked against the unchanged AST; explicit mode
representations must agree. Recognition of the complete supported argument
structure, suppressed/quoted/reader-evaluated contexts, name mapping and
the absence of missed directives are responsibilities of Tasks 5c–5d.
No model instance by itself establishes that all actual directives have
been recognized or that the compiler's evaluation closure is complete.

Use an independent iterative Kahn topology guard over the supplied graph,
beginning at the sole declared entry point and counting every parallel
occurrence separately. Reject incoming edges to the root and any cycle or
unreachable vertex. An additional iterative check verifies the supplied DFS
preorder against the already-resolved, source-ordered adjacency lists.
Neither guard recognizes directives, loads documents, resolves targets or
changes publication order. Both run in O(V + E) time, with bounded iterative
state; the extra ordering check does not replace Task 5d resolution.

Documents and occurrence lists are immutable snapshots; path and adjacency
indexes are private and used only for exact lookup. A known leaf has an
empty outgoing list; an absent/unreferenced vertex is not a leaf and
`outgoing` rejects it. `document` returns an optional. Unreferenced files
retain canonical manifest order. Graph equality uses ordered structural
values, not backing map iteration or token instance identity. Within one
invocation original objects are retained; independent parses can have equal
values. Source-containing model string representations use summaries.

Diagnostic publication uses a stable comparator over exact canonical source
path, primary start offset, primary end offset, lexical-before-syntax-before-
include stage, and original emission order for remaining ties. Failure
preserves payload metadata and original findings without retaining
VerifiedSource, decoded text or a partial graph. All currently supported
analysis codes report errors; the failure contract still requires at least
one ERROR rather than assuming nonempty is sufficient.

### Task 5b implementation acceptance criteria

| ID | Criterion (developer-approved) |
| --- | --- |
| AC-5b-01 | Models reside entirely within the dedicated include tooling package. |
| AC-5b-02 | Loading-mode representations are distinct and immutable. |
| AC-5b-03 | Occurrence indices and spans satisfy provenance invariants. |
| AC-5b-04 | Optional mode spans agree with loading modes. |
| AC-5b-05 | Original raw syntax positions remain unchanged. |
| AC-5b-06 | Cycle witnesses form valid closed dependency chains. |
| AC-5b-07 | Self-cycle witnesses are representable. |
| AC-5b-08 | Include diagnostic payloads agree with their codes. |
| AC-5b-09 | Diagnostic severity derives from diagnostic identity. |
| AC-5b-10 | Resolved documents require successful structural parsing. |
| AC-5b-11 | Verified file identity and syntax document identity agree. |
| AC-5b-12 | Original syntax documents and tokens are preserved. |
| AC-5b-13 | Resolved documents uniquely belong to the verified inventory. |
| AC-5b-14 | Declared entry point is present and first. |
| AC-5b-15 | Every dependency endpoint identifies a resolved document. |
| AC-5b-16 | Repeated dependencies retain distinct occurrences. |
| AC-5b-17 | Invalid occurrence positions and duplicate occurrence identities are rejected. |
| AC-5b-18 | Successful result graphs are reachable and acyclic. |
| AC-5b-19 | Published collections are immutable and follow defined ordering contracts. |
| AC-5b-20 | Unreferenced files are deterministically identified. |
| AC-5b-21 | Success and failure are mutually exclusive; failure exposes no authoritative partial graph. |
| AC-5b-22 | Diagnostics retain their original identities and deterministic ordering. |
| AC-5b-23 | Independently constructed equivalent models have structural value equality. |
| AC-5b-24 | Synthetic model tests and the existing Java 25 Maven suite pass. |

### Synthetic test coverage and local verification

Ten new JUnit test classes plus the synthetic `IncludeFixtures` helper
exercise genuine verifier, lexer and parser outputs, independently composed
graph witnesses, and positive/negative model boundaries. No historical
source is loaded by these new tests.

| Test class | Invocations |
| --- | ---: |
| IncludeLoadModeTest | 4 |
| IncludeOccurrenceTest | 27 |
| IncludeCycleTest | 11 |
| IncludeDiagnosticTest | 26 |
| ResolvedDocumentTest | 14 |
| ResolvedSourceTest | 44 |
| IncludeResolutionResultTest | 14 |
| IncludeDiagnosticOrderingTest | 6 |
| IncludeModelImmutabilityTest | 2 |
| IncludeModelEqualityTest | 4 |
| **Total** | **152** |

Coverage includes exact-case source lookup, null/invalid construction,
multiline/adjacent spans, successful and failed parsing, same-path same-length
but altered token spelling, copied EOF, real source positions, parallel
edges, diamonds, disconnected and cyclic graphs, deep 512-document chains,
incorrect edge grouping/DFS order, nested versus direct operand provenance,
cross-stage/path diagnostic ties, fixed seeds including 42L, defensive
snapshots and structural equality across independent verified snapshots.

At the approved baseline `15589e7f`, the assistant recreated the build
inputs from exact Git blob-matched files. Eclipse Temurin Java 25.0.1
compiled all source-tooling production/test classes using the previously
available actual Jackson libraries. A temporary JUnit-compatible
reflection/assertion runner (not the JUnit engine or Maven) executed all
152 new invocations and all 3,694 ordinary source-tooling invocations
(3,542 prior + 152): zero failures and zero skips on Linux. The runner
and its stubs are not committed. This is local compatibility-runner evidence,
not actual Maven/JUnit conformance, application packaging verification,
historical profile execution, or full compiler-equivalence evidence.

Maven 3.9.12 with Java 25 attempted the unmodified project's `clean verify`,
but model resolution failed before build execution: the Spring Boot
4.2.0 parent POM was not cached and Maven Central DNS/network resolution
was unavailable. No POM or dependency changes/workarounds were made.
AC-5b-01 through AC-5b-23 have local implementation and synthetic evidence;
the assistant's actual Maven/JUnit verification was initially pending.

### Developer acceptance — 2026-12-26

The developer confirmed the ordinary Java 25 Maven build at implementation
commit `73917f4d`: **3,694 tests run, 3,674 passed, 20 previously established
filesystem-capability skips, zero failures and zero errors; BUILD SUCCESS**.
This is developer-reported actual Maven/JUnit evidence, separate from the
assistant's Linux compatibility-runner evidence above. AC-5b-24 is satisfied;
all 24 Task 5b criteria are accepted and Task 5b is closed. Task 5c directive
recognition and exact verified-inventory lookup are next. No new executable
code, test, build, compiler execution or historical profile execution is
claimed for this documentation closeout.


## 9. Task 5c — Directive recognition and lookup (implemented and developer verified)

The developer approved the model design and all 26 implementation acceptance
criteria. This increment adds a package-private, stateless single-document
analyzer, not the public corpus resolver. It consumes a `VerifiedSource`, an
accepted `ResolvedDocument` whose verified entry and raw token slices match
that snapshot, and a nonnegative remaining candidate budget. No AST mutation,
lexing, parsing, source acquisition, target parsing, traversal, semantic
evaluation or runtime dependency is introduced by the analyzer.

| Internal type | Responsibility |
| --- | --- |
| `IncludeDocumentAnalyzer` | Iterative source-preorder AST walk using invocation-local iterator frames, context classification and candidate accounting; retain original top-level expression indices and spans. |
| `IncludeDirectiveShape` | Shared effective-child recognition, argument validation and exact lookup; accepted occurrence or one source-located diagnostic per active candidate. |
| `IncludeTargetMapper` | Pure portable logical-name mapping under the declared entry point's directory. |
| `DocumentIncludeAnalysis` | Immutable occurrence and diagnostic lists plus candidates examined; internal evidence, not a published dependency graph. |

### Recognition and context

A candidate is a `FormNode` whose first effective child is the exact SYMBOL
`INSERT-FILE`. Ignore immediate semicolon-prefix children in selecting the
head and arguments, and in determining whether an explicit false-mode form
is effectively empty. Never remove them from the original structure. Four
effective children suffice to detect excess arity; the helper does not copy
a wide original child list. Ordinary atoms, strings, lists with an
include-looking head, and different head token types or spellings do not
become candidates. Recognition is case-sensitive; logical-name normalization
is a separate policy.

Visit every compound child and every prefix/typed operand in source preorder,
including descendants of malformed candidates and ordinarily inert expressions.
Only direct top-level candidates can establish edges. Ordinary semicolon
suppression and direct top-level quote prefix or exact two-effective-child
`<QUOTE ...>` establish inert contexts, but never prune their descendants.
A quote nested within otherwise potentially evaluated syntax is conservatively
unsupported for include recognition rather than presumed inert.
Single/double percent reader evaluation overrides ordinary suppression and
quotation and is propagated down that subtree. An explicit candidate in a
potentially evaluated nested or reader-evaluated context produces
`UNSUPPORTED_INCLUDE_CONTEXT` at the entire candidate's span, regardless of
argument validity. Inert candidates produce no occurrence or argument
finding but consume candidate budget.

### Deterministic validation and lookup

For an active direct candidate, apply these checks in order; the first
failure produces the only finding for that candidate:

| Precedence | Condition | Diagnostic | Primary span |
| --- | --- | --- | --- |
| 1 | Effective arity other than head + target + optional mode | `INVALID_INCLUDE_DIRECTIVE` | Directive |
| 2a | Non-string atomic target | `INVALID_INCLUDE_DIRECTIVE` | Target |
| 2b | Compound, prefixed or typed target | `UNSUPPORTED_INCLUDE_TARGET` | Target |
| 3 | Mode other than exact SYMBOL T or effectively empty form | `UNSUPPORTED_INCLUDE_LOAD_MODE` | Mode |
| 4 | Invalid raw logical name | `INVALID_INCLUDE_PATH` | Target |
| 5 | Mapped path absent in verified snapshot | `INCLUDE_TARGET_NOT_FOUND` | Target |

Absent mode, explicit true and explicit false all establish an occurrence if
valid; preserve their distinct representation and original operand spans.
A raw string token must have surrounding double quotes and a nonempty ASCII
logical name matching `[A-Za-z0-9][A-Za-z0-9_-]*`, without escapes,
trimming or extension. Lowercase with `Locale.ROOT`, append `.zil`, and
prepend the exact parent namespace of the manifest's declared entry path
using portable string operations. The including document's own directory is
not a search location. Resolve only the resulting exact `SourcePath`
against `VerifiedSource.file`; a miss retains that path as diagnostic
payload. No filesystem, network, extension/case fallback, or target parsing.
Even a structurally malformed target is simply an inventory member at this
stage; Task 5d decides whether it can be parsed.

The `ResolvedSource` publication guard now reuses the same effective-child
grammar, validation and mapping to verify each claimed occurrence against its
original top-level form. This strengthens the Task 5b guard to reject wrong
mapped endpoints and incomplete argument structure, and permits comments in
valid forms without changing source provenance. It does not scan for missing
occurrences or replace Task 5d traversal. The independent topology and
discovery-order guards remain unchanged.

### Resource and result contracts

Count each explicit candidate once, including ignored, malformed, missing,
unsupported and repeated candidates. Immediately before processing a
candidate beyond the caller's remaining allowance, stop the document walk
and emit one `INCLUDE_RESOURCE_LIMIT_EXCEEDED` at that candidate's entire
span. The count remains at the allowance; prior internal findings remain
available. Exact exhaustion at the final candidate is not itself an error.
An empty/noncandidate-only document with zero allowance succeeds locally.
This supplies the accounting boundary for Task 5d; aggregate limits and
numerical defaults are not selected in 5c.

The iterative walk has O(depth) cursor frames rather than a recursive or
whole-width pending-node stack; the source is already bounded by verification
and parser contracts. Internal results retain occurrences in original
expression order and diagnostics by the shared path/start/end/stage
comparator, with stable emission order on ties (not necessarily candidate
visit order). Each call owns its collections and cursor state; the public
result model and lexer/parser are unchanged.

### Task 5c implementation acceptance criteria

| ID | Criterion (developer-approved) |
| --- | --- |
| AC-5c-01 | Only accepted structural documents matching the verified snapshot are analyzed. |
| AC-5c-02 | Recognition uses AST nodes, not source-text search. |
| AC-5c-03 | Candidate head type and spelling are exact. |
| AC-5c-04 | Distinguish direct top-level and potentially evaluated nested candidates. |
| AC-5c-05 | Suppression-aware effective operands and arity. |
| AC-5c-06 | Original syntax, comments, document and tokens are retained unchanged. |
| AC-5c-07 | Ordinary direct quotation and suppression are inert. |
| AC-5c-08 | Reader-evaluated candidates produce unsupported-context findings. |
| AC-5c-09 | Reader evaluation cannot be hidden by ordinary quotation or suppression. |
| AC-5c-10 | Missing or excess operands receive deterministic arity diagnostics. |
| AC-5c-11 | Distinguish wrong atomic target type from unsupported computed target. |
| AC-5c-12 | Preserve all three loading modes. |
| AC-5c-13 | Unsupported loading mode is diagnosed at its original span. |
| AC-5c-14 | Only valid raw ASCII logical names map. |
| AC-5c-15 | Name normalization is locale independent. |
| AC-5c-16 | Mapping is relative to the declared entry namespace. |
| AC-5c-17 | Lookup is exact and exclusively within VerifiedSource. |
| AC-5c-18 | Missing targets retain the expected path and original target span. |
| AC-5c-19 | Occurrences preserve original expression indices and directive/operand spans. |
| AC-5c-20 | Repeated references remain separate occurrences. |
| AC-5c-21 | Internal results are immutable and deterministically ordered. |
| AC-5c-22 | Candidate budget exhaustion safely stops analysis with an explicit finding. |
| AC-5c-23 | Model publication shares recognition and mapping invariants. |
| AC-5c-24 | Stateless concurrent reuse and invocation isolation. |
| AC-5c-25 | New synthetic tests and the existing actual Java 25 Maven regression pass. |
| AC-5c-26 | No filesystem acquisition, target traversal, evaluation or runtime dependency. |

### Synthetic tests and local implementation evidence

| Test class | Invocations |
| --- | ---: |
| IncludeTargetMapperTest | 78 |
| IncludeDocumentAnalyzerTest | 114 |
| IncludeAnalysisBoundaryTest | 42 |
| **Total** | **234** |

Fixtures use only synthetic source text and exercise the real verifier,
lexer and parser; independent mapping and occurrence assertions, negative
and precedence cases, all loading modes and effective comment placements,
nested reader evaluation, no case/directory fallback, Turkish and other
locales, post-acquisition physical-file deletion/addition, missing paths,
deep ASTs up to the parser's 128-form boundary, wide suppression-heavy forms,
budget zero/exact/one-over/interrupted cases, stable diagnostic order,
seeded metamorphic transformations (including seed 42), concurrent facade
reuse, defensive snapshots, and rejection of falsely claimed graph edges.
No tests introduce new platform-dependent skips.

The assistant verified all 227 cached production tooling/test/POM build
inputs against the exact Git blobs at approved baseline `7937b209`.
Eclipse Temurin Java 25.0.1 compiled the changed source tooling and all
test classes with the existing actual Jackson libraries. The temporary
JUnit-compatible reflection/assertion runner (not the JUnit engine or Maven)
passed **234/234 new, 3,928/3,928 total ordinary source-tooling invocations**,
zero failures/skips on Linux. No runner or stubs are committed.
The unchanged POM's Maven 3.9.12 Java 25 `clean verify` attempt failed during
parent-POM resolution before execution: Spring Boot 4.2.0 was uncached and
Maven Central DNS/network resolution was unavailable. No POM, dependency,
lexer, parser, runtime or historical-source changes were made. AC-5c-01
through AC-5c-24 and AC-5c-26 have local implementation/synthetic evidence;
AC-5c-25 and formal Task 5c acceptance await the developer's ordinary
Java 25 Maven/JUnit build. Expected total 3,928 (3,908 passing and the
20 previously established filesystem-capability skips on the developer's
Windows environment, if no environment conditions have changed).
No application packaging, historical profile or compiler-equivalence
verification is claimed by this increment.

### Developer acceptance — 2026-12-26

The developer reported actual ordinary Maven/JUnit verification at implementation
commit `9af5bd1e`: **3,928 tests run, 3,908 passed, 20 previously established
filesystem-capability skips, zero failures/errors; BUILD SUCCESS**. The Maven
log also confirms ordinary JAR packaging and Spring Boot 4.2.0 repackaging.
This developer-reported evidence is distinct from the assistant's local
Linux compatibility-runner result. AC-5c-25 is satisfied; all 26 Task 5c
criteria are accepted and Task 5c is closed. Task 5d traversal, caching,
cycle detection and resource protection design review is next. No new
executable changes, tests, historical profile execution or compiler-equivalence
verification are claimed in this documentation closeout.


## 10. Task 5d — Deterministic traversal and resource protection (implemented and developer verified)

The developer approved the design and all 31 implementation acceptance
criteria, and independently reported the unchanged 3,928-invocation
ordinary build with Spring Boot upgraded to 4.2.1 (zero failures/errors,
20 established skips). The implementation baseline is the developer's
merged feature-branch head `c74ac441`, including the exact 4.2.1 POM.
No POM, dependency, build configuration, lexer/parser, runtime, or
historical-source changes are introduced in this increment.

### Resolver and traversal contract

| Type | Responsibility |
| --- | --- |
| `IncludeResolver` | Public stateless two- and three-argument resolution facade; default or caller-supplied limits. |
| `IncludeResolutionSession` | Package-private single-invocation state, iterative sequential DFS, analysis, diagnostics and aggregate accounting. |
| `IncludeResolutionLimits` | Public immutable record of four nonnegative operation budgets. |

Start from `VerifiedSource.entryPoint()`. A missing visit-map entry
means UNVISITED; VISITING identifies the active DFS stack and VISITED
means completed (including a failed structural parse). Each unique
admitted file is lexed and parsed once by the genuine lexer and parser.
Retain the original successful parse result; when parsing fails, publish
its original findings, mark it VISITED and do not inspect its directives.
Unreferenced inventory members are not parsed. The internal package-private
test seam delegates to the real parser and permits spies to observe exact
parse invocations and original diagnostic identity, without creating a
public parser-provider abstraction.

Analyze each admitted structurally accepted document entirely in the
Task 5c source-preorder candidate walk before pursuing its outgoing edges.
This deliberately is static dependency discovery, not interleaved compiler
execution. Append its entire occurrence group in original expression order
at first discovery, then traverse its occurrences sequentially using one
iterator frame per active document. Retain all repeated occurrences,
including parallel references, even when a target is already completed.
Manifest order, document DFS preorder, grouped source-local occurrence order
and canonical diagnostic order remain distinct. The independent Task 5b/5c
publication guards still validate all claimed successful graph invariants.

For an edge to a VISITING target, extract only the active-stack suffix
beginning at that ancestor and append the closing edge. The resulting
`IncludeCycle` contains the original occurrence instances, not reconstructed
spans or a root-to-cycle prefix. A self-reference costs one witness
occurrence. Parallel back edges each yield a separate witness; completed
shared targets do not yield cycles. The active-index map supports constant
time ancestor lookup; materializing each cycle costs its witness length.

For lexical, structural, include-argument, missing-target, unsupported
context and cycle errors, preserve findings and continue independently
discoverable valid branches. A failed document is never retried. Any
error prevents an authoritative graph; the existing Failure contract
publishes identity, manifest and canonical immutable diagnostics only.
No partial graph is returned. Success is constructed only after all
reachable supported edges have been processed with no errors.

### Deterministic resource boundaries

The immutable defaults are:

| Budget | Default |
| --- | ---: |
| Unique document admissions | 1,024 |
| Aggregate decoded source UTF-16 units | 1,048,576 |
| Include candidates examined | 32,768 |
| Aggregate cycle-witness occurrences retained | 32,768 |

These are importer operation limits validated by the synthetic boundary
and stress tests below, not historical compiler limits, heap-size
guarantees or compiler-closure assertions. Caller-supplied nonnegative
values (including zero and maximum representable int/long) are supported.
Existing manifest, source-verification and parser-depth limits remain in
effect; the resolver cannot retroactively bound acquisition of the
already-verified snapshot.

Check document allowance first and then decoded-source allowance against
`String.length()` before any lexing/parsing. Admit/charge both only if
both fit; an admitted failed parse consumes its document and decoded
units too. Repeated completed or visiting targets incur no second
document/source charge. On admission exhaustion, the primary span is the
original incoming target operand, or the zero-length point at the
entry document's start for root rejection. The document analyzer receives
the remaining aggregate candidate allowance, and charges every candidate,
including inert, invalid, missing, unsupported or repeated candidates.
On analyzer exhaustion, keep earlier findings and terminate immediately,
without traversing outgoing edges of the partially analyzed document.
The original analyzer-produced terminal finding is not duplicated.

A witness is charged by its full occurrence count, before allocating or
copying the witness. This independently bounds diagnostic amplification
from many long cycle witnesses. Exhaustion is located at the back-edge
directive. All allowances use remaining-budget comparisons/subtractions,
not unchecked cumulative additions; exact exhaustion without a further
operation is valid. A resource-limit error ends the invocation immediately
with one terminal resource diagnostic, retaining earlier findings.
Caller misuse raises ordinary exceptions, not synthetic include errors.
No wall-clock limits, feature flags, parallel traversal, filesystem or
network access are introduced.

The graph traversal does O(V + E) ordinary DFS work with O(V) visit
and active-frame state, plus the separately bounded work/materialization
for cycle witnesses, the existing lexical/structural/document analysis,
publication validation and diagnostic sorting. Each session is isolated.

### Task 5d implementation acceptance criteria

| ID | Criterion (developer-approved) |
| --- | --- |
| AC-5d-01 | Public resolver accepts verified source and tool identity. |
| AC-5d-02 | Explicit immutable limits are supported. |
| AC-5d-03 | Resolution begins at the manifest's declared entry point. |
| AC-5d-04 | Traversal uses iterative DFS. |
| AC-5d-05 | Visitation state is invocation-local. |
| AC-5d-06 | Documents retain first-discovery order. |
| AC-5d-07 | Each reachable document is lexed and parsed at most once. |
| AC-5d-08 | Failed parses are not retried. |
| AC-5d-09 | Original lexical and structural diagnostics retain their identities. |
| AC-5d-10 | Failed structural documents do not undergo include analysis. |
| AC-5d-11 | Every valid dependency occurrence is preserved. |
| AC-5d-12 | Occurrences are grouped in canonical publication order. |
| AC-5d-13 | Shared dependencies do not produce false cycle findings. |
| AC-5d-14 | Self-reference cycles are detected. |
| AC-5d-15 | Indirect cycles are detected. |
| AC-5d-16 | Cycle witnesses preserve original ordered occurrence provenance. |
| AC-5d-17 | Independent branches continue after recoverable errors. |
| AC-5d-18 | Unreferenced documents are not parsed. |
| AC-5d-19 | Document admission limits are enforced before parsing. |
| AC-5d-20 | Aggregate decoded-source limits are enforced before parsing. |
| AC-5d-21 | Candidate limits are enforced across documents. |
| AC-5d-22 | Cycle-witness storage is bounded. |
| AC-5d-23 | Exact resource-limit consumption is permitted. |
| AC-5d-24 | Resource exhaustion terminates deterministically with source-located diagnostics. |
| AC-5d-25 | Published diagnostics follow the existing deterministic ordering contract. |
| AC-5d-26 | Failure cannot expose an authoritative partial graph. |
| AC-5d-27 | Successful graphs satisfy all existing model publication invariants. |
| AC-5d-28 | Concurrent resolver invocations remain independent. |
| AC-5d-29 | Resource defaults are supported by synthetic stress testing. |
| AC-5d-30 | All synthetic tests and existing Java 25 Maven regression tests pass. |
| AC-5d-31 | No filesystem acquisition, network access, semantic evaluation or runtime dependencies are introduced. |

### Synthetic coverage and verification

| Test class | Invocations |
| --- | ---: |
| IncludeResolverTraversalTest | 42 |
| IncludeResolverCycleTest | 18 |
| IncludeResolutionLimitsTest | 51 |
| IncludeResolverDeterminismTest | 16 |
| IncludeResolverDefaultStressTest | 10 |
| **Total** | **137** |

Test fixtures are synthetic and use the real source verifier, lexer and
parser. Cover entry-only, chains, wide branching, diamond and parallel
edges, independent failures, original parse/diagnostic identity, exact
admission precedence, UTF-16 versus byte accounting, admitted failed-parse
charges, ignored/invalid/missing/unsupported candidate charges, zero/exact/
over-budget boundaries, repeated and ancestor-only cycle witnesses,
canonical diagnostics, snapshot isolation after physical deletion,
seeded independent small acyclic graph oracle (including seed 42), repeated
inventory permutations and concurrent success/failure/limit invocations.
Default stress checks include 1,023/1,024/1,025-document chains,
32,768/32,769 repeated edges, exact/over 1,048,576 decoded UTF-16 units,
1,048,576 dense single-character source tokens plus EOF, and
32,768 witness occurrences across repeated back edges of a 512-vertex
cycle, including the next over-budget witness. The approved initial
numerical defaults are retained based on those tests, not a general
heap-bound proof. No new environment-dependent skips.

At baseline `c74ac441`, all 234 cached build inputs (source-tooling
production files, all tests/resources and POM) were checked against
exact repository blob SHAs; the sole differing cached file was the
POM, refreshed to the developer's exact Spring Boot 4.2.1 blob
`cd8b9fc210894a03e6e5dced4bbf2e0a52510bf1`. Eclipse Temurin Java
25.0.1 compiled all source-tooling production/test classes with the
existing actual Jackson libraries. A temporary JUnit-compatible
reflection/assertion runner (not Maven or the JUnit engine), using
`-Xmx768m`, passed **137/137 new and 4,065/4,065 total ordinary
source-tooling invocations**, no failures/skips on Linux. All new default
stress cases completed within that heap setting. The runner/stubs are
not committed. No actual JUnit-engine, application packaging or
historical profile results are claimed for this local run.

Maven 3.9.12 with Java 25 attempted `clean verify` on the exact updated
POM; model resolution failed before build execution because the Spring
Boot 4.2.1 parent POM was not cached and Maven Central DNS/network
resolution was unavailable. No build/dependency changes or workarounds
were made. AC-5d-01 through AC-5d-29 and AC-5d-31 have local
implementation and synthetic evidence; AC-5d-30 and formal Task 5d
acceptance await the developer's ordinary actual Maven/JUnit build.
Expected ordinary total 4,065, including 4,045 pass and 20 established
filesystem-capability skips on the developer's Windows environment
assuming unchanged conditions. Task 5e integration and final acceptance
remain pending.

### Developer acceptance — 2026-12-26

The developer reported actual ordinary Maven/JUnit verification at
implementation commit `7f6ba5f4` using the updated Spring Boot 4.2.1 POM:
**4,065 tests run, 4,045 passed, 20 previously established filesystem-
capability skips, zero failures/errors; BUILD SUCCESS**. The developer
reported approximately 29 seconds for the test phase of this local build;
this is an observed developer-environment timing, not a performance SLA,
a pipeline benchmark, or a measurement of the opt-in historical profile.
The actual Maven evidence is separate from the assistant's local Linux
compatibility-runner verification. AC-5d-30 is satisfied; all 31 Task 5d
criteria are accepted and Task 5d is closed. Task 5e synthetic resolver
integration and final acceptance design review is next. No executable
changes, new test execution, historical profile or compiler-equivalence
verification are claimed in this documentation closeout.


## 11. Task 5e — Synthetic integration and final acceptance (implemented and developer verified)

The developer approved the design and all 22 acceptance criteria.
This increment is deliberately test/documentation only: no production
defect was identified by the new acceptance suite, so no production class,
POM, dependency, build configuration, lexer/parser, runtime or historical
source was changed. All new fixtures contain independently generated
synthetic source text. This is a static dependency resolver subsystem
acceptance, not a historical profile run, application-level integration
test, general compiler dependency-closure, evaluation or equivalence claim.

### Independent subsystem acceptance

Five acceptance test classes and one synthetic fixture helper reside in the
separate `parser.source.zil.include.acceptance` test package. The tests use
only public production APIs: create original-byte digests and a manifest,
write the synthetic inventory, verify it with SourceVerifier, and invoke
the genuine public IncludeResolver. No mocking, package-private parser
seam, production analyzer helper, new framework or new Maven profile is
used in this increment.

- Graph specifications precede synthetic text rendering. Expected
  occurrence metadata includes independently calculated top-level
  expression indices, loading modes, target paths and directive/operand
  spans. Boolean transitive closure (Warshall, without initializing
  the diagonal) independently determines reachable vertices and the
  presence of nonempty reachable closed walks. A small recursive
  reference traversal determines expected discovery order for acyclic
  graphs. Compare successful document/edge collections exactly, including
  parallel occurrences and unreferenced inventory. For a cyclic reachable
  subgraph require failure and independently check each emitted witness
  against the original occurrence specification and closed-chain rules;
  no claim is made that DFS enumerates all mathematical cycles.
  Cover all 16 directed two-vertex graphs including self-loops, with both
  root choices (32 graph resolutions), seeded general and acyclic
  multigraphs, reachable acyclic graphs with unreachable cycles, and
  independently specified multiple-back-edge witness paths.
- Conservation compares each published document's entry and unchanged
  decoded source to original bytes/digests, and compares the retained
  full lexical and structural value results to direct independent
  invocations of the existing lexer/parser on exactly the same original
  source. A test-only recursive AST token flattening (including typed,
  prefixed, suppressed and compound nodes and EOF) checks original token
  instance identity, order, raw substring, independently calculated
  UTF-16 offsets and line/column coordinates. LF, CRLF, CR, supplementary
  characters, whitespace, comments, loading-mode representations and
  directive spans are covered.
- Exact structural equality is asserted across independent verified
  snapshots with separately permuted manifest-input/file-creation
  orders. Metamorphic transformations of whitespace, ordinarily inert
  suppression/quotation, effective comments and target-name ASCII case
  must preserve dependency topology, not unchanged coordinates/digests
  or exact structural equality. Adding a verified unreferenced document
  (including malformed/missing/cyclic content) preserves existing
  documents/occurrences; adding a duplicate active include adds
  an occurrence rather than a document; adding an edge back into the
  reachable graph changes success to cycle failure. Seeded repetitions
  include seed 42.
- Negative fixtures specify original expected lexical, structural and
  include diagnostic codes, spans, secondary opening-delimiter
  locations, cycle and missing-target payloads in canonical publication
  order, independently of the resolver's sort helper. Combine
  document, UTF-16, candidate and witness limits at exact/over/zero
  boundaries. Check admission precedence, terminal resource location and
  retention of earlier local findings; later branches are not traversed
  after exhaustion. Failure returns only its public metadata/findings
  result contract. Verify immutable public collections.
- Snapshot-isolation fixtures delete, replace or add physical files
  after acquisition; a new unverified file cannot satisfy a missing
  target. Concurrent public facade invocations over different verified
  snapshots, including failure and limit cases, retain deterministic
  independent results after physical deletion.
- A read-only import/source-reference audit of the production include
  package found imports only from the dedicated source-tooling namespace
  and java.util, with no direct filesystem/network, runtime, Spring,
  process or environment-access references in that package. Production
  sources and the exact Spring Boot 4.2.1 POM are unchanged. The
  snapshot isolation tests exercise the genuine acquisition boundary,
  not a claim of general security sandboxing.

### Task 5e implementation acceptance criteria

| ID | Criterion (developer-approved) |
| --- | --- |
| AC-5e-01 | Exercise the complete verified-source-to-resolution pipeline. |
| AC-5e-02 | Independent oracle establishes expected reachable vertices. |
| AC-5e-03 | Independent oracle establishes expected dependency occurrences. |
| AC-5e-04 | Independent cycle classification agrees with resolver outcomes. |
| AC-5e-05 | Generated cyclic and acyclic graphs are covered. |
| AC-5e-06 | Unreachable cycles do not incorrectly invalidate reachable acyclic graphs. |
| AC-5e-07 | Every published document matches its verified source identity. |
| AC-5e-08 | Original token and expression sequences are conserved. |
| AC-5e-09 | Original directive and operand provenance is conserved. |
| AC-5e-10 | Every supported active dependency occurrence is accounted for. |
| AC-5e-11 | Repeated references are neither lost nor improperly deduplicated. |
| AC-5e-12 | Unreferenced inventory members remain correctly identified. |
| AC-5e-13 | Independent resolutions of identical input produce equivalent results. |
| AC-5e-14 | Manifest and filesystem ordering do not affect resolution. |
| AC-5e-15 | Metamorphic source transformations preserve the appropriate invariants. |
| AC-5e-16 | Cycle witnesses are independently validated against the generated graph. |
| AC-5e-17 | Negative cases preserve deterministic diagnostic identities and ordering. |
| AC-5e-18 | Failures never publish authoritative partial graphs. |
| AC-5e-19 | Combined resource boundaries terminate safely and deterministically. |
| AC-5e-20 | Resolver remains isolated from acquisition, runtime and semantic evaluation. |
| AC-5e-21 | Actual Java 25 Maven regression succeeds. |
| AC-5e-22 | All 25 parent Task 5 acceptance criteria have documented verification evidence. |

### Synthetic acceptance tests and verification

| Test class | Invocations |
| --- | ---: |
| ResolverGraphAcceptanceTest | 57 |
| ResolverConservationAcceptanceTest | 4 |
| ResolverMetamorphicAcceptanceTest | 29 |
| ResolverFailureAcceptanceTest | 16 |
| ResolverIsolationAcceptanceTest | 1 |
| **Total** | **107** |

The 16 exhaustive two-vertex parametrized invocations each check both
entry choices; the seeded permutation and concurrent invocations also
perform multiple independent resolutions. JUnit invocation totals are
distinct from the number of graphs or calls exercised. No new
environment-dependent skips; the existing Task 5d default resource stress
suite is retained and run with the ordinary regression. New fixture code
and tests only; no excessive duplication of previous component tests.

At baseline `2a724b06`, all 242 cached source-tooling production,
ordinary/test-resource and POM inputs matched their repository Git blob
SHAs, including the unchanged developer Spring Boot 4.2.1 POM
`cd8b9fc210894a03e6e5dced4bbf2e0a52510bf1`. Eclipse Temurin Java 25.0.1
compiled all production source-tooling and test classes with the existing
actual Jackson libraries. A temporary JUnit-compatible reflection/
assertion runner (not the actual JUnit engine or Maven) with
`-Xmx768m` passed **107/107 new and 4,172/4,172 ordinary source-tooling
invocations**, zero failures/skips on Linux. No runner/stubs are committed.
This is local compatibility-runner evidence, not an application-packaging,
actual Maven/JUnit or historical-profile result.

Maven 3.9.12/Java 25 `clean verify` was attempted with the unchanged
POM but failed before build execution: Spring Boot 4.2.1 parent POM
uncached and Maven Central DNS/network resolution unavailable. No
dependency changes or workarounds. AC-5e-01 through AC-5e-20 have
implementation/acceptance evidence; AC-5e-22 has the traceability review
below, with the actual final Maven confirmation still pending under
AC-5e-21. Expected developer ordinary total 4,172: 4,152 pass, 20
established filesystem-capability skips if unchanged, zero failures/errors.
No timing SLA is asserted.

### Parent Task 5 acceptance traceability

All 25 parent criteria in §5 are reconciled below against accepted
increment evidence, Task 5e local synthetic evidence, and the final
developer Maven verification recorded in §12 (AC-5-24 / AC-5e-21).
Earlier actual developer Maven confirmations are independently documented
in §§8–10.
The traceability record is not itself proof of full compiler behavior.

| Parent AC | Primary evidence (earlier accepted increments plus Task 5e) |
| --- | --- |
| AC-5-01 | §10 AC-5d-03, ResolverGraphAcceptanceTest (both entry choices, reachable-set and entry assertions). |
| AC-5-02 | §9 AC-5c-17, §10 public verified-snapshot resolver, ResolverFailureAcceptanceTest unverified additional file. |
| AC-5-03 | §9 AC-5c-26, §10 AC-5d-31, §11 import/source audit, snapshot deletion/replacement and concurrent isolation tests. |
| AC-5-04 | §§2–3, 6 (approved static profile), §9 AC-5c-02–13, generated directive grammar/provenance fixtures. |
| AC-5-05 | §9 AC-5c-14–18 and IncludeTargetMapperTest locale/namespace/exact-case tests, metamorphic logical-name case. |
| AC-5-06 | §9 AC-5c-18, ResolverFailureAcceptanceTest exact missing-target span/payload and unverified-file test. |
| AC-5-07 | §9 AC-5c-10–14, mixed-stage diagnostic expected arity/type/target/mode spans. |
| AC-5-08 | §9 AC-5c-04, 07–09, 11; mixed-stage computed/reader-evaluated context errors and fail-closed result. |
| AC-5-09 | §10 AC-5d-14, exhaustive loop cases and synthetic default/self-cycle boundaries. |
| AC-5-10 | §8 AC-5b-06, §10 AC-5d-15–16, independent Warshall/witness and multiple-back-edge tests. |
| AC-5-11 | §10 AC-5d-13, seeded acyclic multigraph success and diamond/parallel-reference tests. |
| AC-5-12 | §10 AC-5d-07–08, genuine parsing spy verifies exactly-once attempts and failed-target non-retry. |
| AC-5-13 | §9 AC-5c-20, §10 AC-5d-11, independent expected occurrence lists and duplicate-edge transformations. |
| AC-5-14 | §8 AC-5b-05, 12; §9 AC-5c-06, 19; ResolverConservationAcceptanceTest direct baseline and complete token-identity/span checks. |
| AC-5-15 | §10 AC-5d-06, 12; independent DFS preorder and separately permuted manifest/physical creation. |
| AC-5-16 | §8 AC-5b-20; §10 AC-5d-18; oracle inventory complement and unreferenced metamorphics, including unreachable cycles. |
| AC-5-17 | §8 AC-5b-19, 21; §9 AC-5c-21; public result/graph/document immutability tests. |
| AC-5-18 | §8 AC-5b-22, §10 AC-5d-25; independent mixed-stage diagnostic order and repeated permutation equality. |
| AC-5-19 | §10 AC-5d-09 original diagnostic identity via real parser spy, §11 exact lexical/structural spans and related span. |
| AC-5-20 | §9 AC-5c-22, §10 AC-5d-19–24, 29; combined boundaries and default stress regression. |
| AC-5-21 | §8 AC-5b-21, §10 AC-5d-26; public failure outcomes for independent cycle/negative/limit tests. |
| AC-5-22 | §9 AC-5c-24, §10 AC-5d-05, 28; public concurrent multi-snapshot resolver invocation tests. |
| AC-5-23 | §11 107 public-pipeline acceptance invocations and independently generated graph oracle/metamorphics passed via local compatibility runner; final developer ordinary build verified in §12. |
| AC-5-24 | Actual developer Maven builds in §§8–10 and final 4,172-invocation Java 25 Maven/JUnit verification in §12; BUILD SUCCESS. |
| AC-5-25 | §§4, 9–10 explicit static non-evaluating resolver boundaries; §11 unchanged production code, import/source audit and synthetic-only verification. |

No authoritative partial result, historical source execution,
compiler-equivalence certification or runtime integration is part of
this acceptance. The developer's final ordinary build and the Task 5e
and parent Task 5 acceptance dispositions are recorded in §12.

## 12. Task 5e and parent Task 5 — Final acceptance (2026-12-26)

The developer reported actual ordinary Maven/JUnit verification at Task 5e
implementation commit `8dddbdca` with the unchanged Spring Boot 4.2.1
POM: **4,172 tests run, 4,152 passed, 20 established filesystem-capability
skips, zero failures/errors; BUILD SUCCESS**. This is distinct from the
assistant's local Java 25 compilation and compatibility-runner evidence
in §11. The earlier verified ordinary regressions in §§8–10 remain valid.
No new platform-dependent skips were reported.

AC-5e-21 is satisfied. The parent traceability review in §11 satisfies
AC-5e-22; actual final Maven verification satisfies AC-5-24, completing
the 25 parent criteria. All **22 Task 5e criteria** and all **25 parent
Task 5 criteria** are accepted. Task 5a–5e and parent Task 5 are closed.
The accepted result is a deterministic, source-preserving, bounded static
resolver for the explicitly supported dependency profile over verified
source snapshots. Unsupported constructs, missing targets, structural
errors, cycles and resource exhaustion prevent authoritative success.
The accepted scope does not establish general compiler dependency closure,
semantic evaluation, historical-profile execution or game-content
extraction. No production code, tests, POM, historical source acquisition,
or new build execution is claimed in this documentation closeout.
F-012 and S-012 remain open for subsequent design review.
