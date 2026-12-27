# Deterministic include resolution

**F-012 / S-012 / Task 5a — 2026-12-26**

Status: developer-approved language contract and preliminary architecture.
This is a static source-dependency analysis contract, not a ZIL compiler,
reader evaluator, game-content extraction contract or semantic-equivalence claim.
Task 5b–5e implementation and verification remain pending.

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

- **5b:** Immutable dependency model, result contracts, provenance and diagnostics.
- **5c:** Literal directive recognition, verified name mapping and inventory lookup.
- **5d:** Deterministic traversal, caching, cycle detection and resource protection.
- **5e:** Synthetic integration, conservation, determinism, isolation and final acceptance.

Regression additions include all three loading modes; absent/excess operands;
computed targets/modes; ASCII case and Turkish-locale independence; entry
point in a directory; exact physical path lookup; suppression, quotation,
single/double-percent contexts, and nested reader evaluation; explicit
extensions and malformed names; repeated references; chains, diamonds,
cycles and unreferenced documents. No test counts have yet been assigned.
