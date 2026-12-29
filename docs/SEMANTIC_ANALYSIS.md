# Static semantic analysis

**F-012 / S-012 / Task 6a — 2026-12-27**

Status: developer-approved parent architecture and restricted static
declaration language contract. Task 6a is accepted as a documentation-only
increment; Tasks 6b and 6c are implemented, developer-verified and closed.
Tasks 6d and 6e are implemented, developer-verified and closed. Task 6f's
public restricted semantic analyzer and metadata-only characterization
harness are implemented and developer-verified. Task 6f.1's ACTION operand
amendment, ordinary Maven regression and historical recharacterization are
verified. Reference diagnostic reconciliation (§17) and reviewed release 119
historical baseline acceptance (§18) are complete. Developer-approved
parent scope reconciliation and the evidence audit are recorded in §19:
Task 6f is accepted for the restricted release 119 scope; parent Task 6
is developer-verified and closed (§19.5). Two mandatory deferred
historical-inventory gates remain open. No compiler equivalence or
game-content reconstruction is claimed.

## 1. Historical evidence and scope

The early ZIL compiler and ZILCH archives previously reviewed for
[historical reader research](HISTORICAL_READER_RESEARCH.md) and
[include resolution](INCLUDE_RESOLUTION.md) were consulted again at archive
revision `140c1a6901b166e5e2cd066c30b7d4e6e7cfa593`.

| Evidence | Static language observation |
| --- | --- |
| [ZIL, OBJECT and ROOM](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zil.mud.176#L272-L364), blob `822b70767052b6cbfc4f33d72a5c3ac5fcba45a6` | The object declaration accepts a name and a tuple of lists; ROOM is assigned the same implementation. |
| [ZILCH, OBJECT and ROOM](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L331-L434), blob `0be0b2a13e5dcd33da67cce280fcc6e94531f4b1` | Confirms the declaration shape and alias in this separate compiler. The source declaration kinds remain distinct even when the compiler shares implementation. |
| [ZILCH, CONSTANT and GLOBAL](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L263-L277) | Each has an atom name and a value; their compiler bookkeeping differs. |
| [ZILCH, ROUTINE](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L1626-L1679) | The argument sequence begins with an atom and a list, followed by additional expressions. Parameter and body evaluation are outside this contract. |
| [ZILCH, PROPDEF](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L157-L162) | Property name and default value; the historical declaration constrains types. This profile identifies the structure without interpreting that value. |
| [ZILCH, DIRECTIONS](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L185-L197) | Tuple of direction-name atoms. |
| [ZILCH, ZPROP](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L450-L532) | The compiler distinguishes operand shapes, symbolic references and property roles; a property list is not itself proof of a particular runtime interpretation. |
| [ZILCH, oblists](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L123-L143) | The compiler uses multiple oblists and categories, rather than one undifferentiated symbol map. |
| [MDL manual, basic introduction](https://mdl-language.readthedocs.io/en/latest/01-basic-introduction/), [values of atoms](https://mdl-language.readthedocs.io/en/latest/04-values-of-atoms/), [structured objects](https://mdl-language.readthedocs.io/en/latest/07-structured-objects/), [macro operations](https://mdl-language.readthedocs.io/en/latest/17-macro-operations/) | Parent-language evidence for case distinction, value references, quotation and reader evaluation; the approved Task 4 and 5 context contracts apply. |

The early compiler observations are language-tooling evidence, not proof
that the archive reproduces the exact release-era production toolchain.
The following is a deliberately restricted, non-evaluating profile.
Historical characterization is limited to metadata (aggregate counts,
categories, locations and diagnostic dispositions); verification uses
independently authored synthetic fixtures. No historical game narrative,
level data or game-specific asset reconstruction is part of this contract.
The generic tooling can analyze independently authored source.

## 2. Approved parent Task 6 architecture

- Consume the existing accepted `ResolvedSource` directly; no reacquisition,
  additional filesystem/Git/network access, lexing or parsing. Retain the
  manifest and separate source/importer identities, original documents,
  tokens, spans and prior findings. Failed include resolution does not
  establish an accepted input.
- Use two passes: collect declaration occurrences and build a deterministic
  immutable symbol index, then analyze references against the completed
  index. Forward references are not prematurely rejected. Do not construct
  mutable object relationships or choose arbitrary duplicate declarations.
- Preserve occurrence identity independent of symbol spelling (original
  path, expression position and span). Distinguish manifest inventory order,
  first-discovery DFS document order and original local expression order.
  Use discovery and source-local order for analysis; this is not compiler
  evaluation order. Distinguish unreferenced inventory from reachable
  documents and do not expand repeated includes into an evaluation stream.
- Use the existing `parser.source.zil.semantic` tooling package. Keep static
  analysis separate from engine, runtime, canonical JSON, format-independent
  provider and any game-specific reconstruction. No new production
  dependencies or feature flags.
- A public stateless analyzer with invocation-local state is the intended
  facade. Immutable result/model contracts and diagnostic code/severity
  details are reviewed in Task 6b. No authoritative partial analysis on
  failure; unknown or unsupported relevant expressions require review.
- Preserve explicit symbolic/computed conditions without interpreting
  variables, macros, routines, reader operations or runtime availability.
- Continue deterministic diagnostic ordering: exact source path, start
  offset, end offset, explicit stage precedence (lexical, syntax, include,
  then semantic), and stable emission order for remaining ties. Preserve
  prior finding identities and provenance.
- Retain bounded traversal, resource/diagnostic budgets and isolation;
  numerical boundaries will be established by later design and stress
  tests. Prefer simple sequential processing over speculative parallelism.
  Keep the Task 5 context walker package-private for now; any common
  abstraction requires demonstrated duplication after both consumers'
  contracts are understood.

## 3. Approved restricted declaration grammar

Recognize direct top-level forms by AST shape: an effective leading
`AtomNode` with `TokenType.SYMBOL` and an exact supported keyword spelling.
Do not search source text for strings that look like declarations. Effective
children exclude ordinary immediate semicolon-suppressed expressions from
arity and operand interpretation, without removing them from the original
tree; descendants remain subject to the context review in §5.

```ebnf
declaration =
    room-declaration
  | object-declaration
  | routine-declaration
  | global-declaration
  | constant-declaration
  | directions-declaration
  | property-default-declaration ;

room-declaration =
    "<" "ROOM" symbol { property } ">" ;
object-declaration =
    "<" "OBJECT" symbol { property } ">" ;
routine-declaration =
    "<" "ROUTINE" symbol parameter-list { expression } ">" ;
global-declaration =
    "<" "GLOBAL" symbol expression ">" ;
constant-declaration =
    "<" "CONSTANT" symbol expression ">" ;
directions-declaration =
    "<" "DIRECTIONS" symbol { symbol } ">" ;
property-default-declaration =
    "<" "PROPDEF" symbol expression ">" ;
property =
    "(" symbol { expression } ")" ;
```

Here `parameter-list` is structurally a `ListNode`, not a claim of
parameter-semantic validity. `expression` means an existing `SyntaxNode`,
not a supported evaluated value. A property is a list with an effective
symbol head; role-specific operand requirements need a separate contract.
Recognizing a declaration header does not certify its body or initializer.
The seven categories describe source declarations, not runtime classes or
a required Java inheritance hierarchy.

## 4. Symbols, lookup domains and occurrence identity

Require a symbol atom and retain exact lexical spelling and location.
Do not trim, case-fold or normalize names or perform locale-dependent
mapping. Escaped symbols and MDL oblist-qualified symbols are retained but
require review before ordinary identifier resolution, rather than being
silently unescaped or interpreted as unqualified aliases.

| Static lookup domain | Source declaration category |
| --- | --- |
| Entity | ROOM, OBJECT |
| Routine | ROUTINE |
| Variable | GLOBAL |
| Constant | CONSTANT |
| Direction | Individual members of DIRECTIONS |
| Property default | PROPDEF |

These are approved analyzer lookup domains, not a reproduction of the
historical compiler's complete namespace or redefinition semantics.
Preserve every declaration occurrence, including duplicates in a domain;
each direction member likewise retains its own provenance. Never
overwrite earlier declarations or apply first-/last-write-wins. An
eligible reference with more than one matching declaration is ambiguous.
Do not assume symbols in different domains conflict, or that declaration
identity is equivalent to printed names. Historical redefinition,
indirect symbol creation and general namespace interpretation are deferred.

## 5. Context-sensitive recognition

Adopt the conservative Task 5 context contract; consult
[Task 5c context rules](INCLUDE_RESOLUTION.md#9-task-5c--directive-recognition-and-lookup-implemented-and-developer-verified).
Only direct top-level eligible candidates establish declarations.
Traverse compound children and prefix/typed operands in source order
without treating inert descendants as active. Ordinary suppression and
direct top-level quotation (quote prefix or a precisely shaped two-
effective-child QUOTE form) are inert. Potentially evaluated nested
contexts are unsupported, including nested quotation where inertness
cannot be established. Percent and double-percent reader evaluation
requires review and overrides ordinary inertness within that subtree.
Do not prune suppressed, quoted or malformed candidate subtrees.

| Synthetic input / context | Disposition |
| --- | --- |
| `<ROOM OBSERVATORY>` | Eligible recognized declaration |
| `<OBJECT TELESCOPE>` | Eligible recognized declaration |
| `;<ROOM OBSERVATORY>` | Suppressed |
| `'<ROOM OBSERVATORY>` | Directly quoted |
| `<QUOTE <ROOM OBSERVATORY>>` | Directly quoted |
| `<COND (T <ROOM OBSERVATORY>)>` | Unsupported nested declaration context |
| `%<ROOM OBSERVATORY>` | Unsupported reader evaluation |
| `"<ROOM OBSERVATORY>"` | String; not a declaration |
| `(ROOM OBSERVATORY)` | List; not a declaration |
| Unknown form head | Unclassified; no false completeness claim |

Keep malformed recognized candidates, unsupported constructs and inert
contexts distinguishable, including the exact locations. Candidate
conservation and budget accounting will be reviewed with implementation
contracts. Unclassified expressions do not automatically imply safety.

## 6. Properties and expression roles

Separate property structure (a list with a symbol head and ordered
operands) from interpretation of that property's role. Unknown property
names may have valid structure but unresolved interpretation. Preserve
all occurrences and original operand order, including repeated properties;
do not impose a universal cardinality rule. Role-specific arity and
reference rules are established by the supported property contract in
later increments, not guessed from token spelling.

Synthetic, independently authored example:

```text
<OBJECT WEATHER-SENSOR
    (DESC "A brass weather sensor")
    (SIZE 4)
    (CALIBRATION ,SENSOR-OFFSET)
    (ACTION CHECK-WEATHER)>
```

The first operand is a string literal, the second an integer literal,
the third a symbolic global-value expression, and the last a symbol
which may be classified as a routine reference under an approved
property-role contract. Do not infer a reference domain from an
arbitrary property head or string. A literal is not automatically a
runtime value; a symbolic condition is not a resolved condition.

| AST expression | Static category |
| --- | --- |
| STRING atom | String literal |
| INTEGER atom | Integer literal |
| CHARACTER atom | Character literal |
| SYMBOL atom | Symbolic identifier |
| COMMA prefix | Global-value expression |
| DOT prefix | Local-value expression |
| QUOTE prefix / supported direct quotation | Quoted data |
| Form | Potentially computed expression |
| List | Structured expression |
| TypedNode | Explicit type-designated expression |
| PERCENT prefix (including double percent) | Reader evaluation requiring review |

Preserve spelling, original tokens and spans. No arbitrary string-escape
decoding, fixed machine-width numeric conversion, interpretation of type
designators or routine execution. Other unsupported reader contexts remain
traceable. Narrative-expression characterization of historical source is
metadata-only; synthetic and independently authored source is the fixture
basis for literal-shape tests.

## 7. Reference analysis, diagnostics and resource design

After collection, analyze an occurrence in its applicable approved lookup
domain. The initial dispositions are:

| Disposition | Meaning |
| --- | --- |
| Resolved | Exactly one eligible declaration in the supported profile |
| Unresolved | No eligible declaration in that profile |
| Ambiguous | Multiple eligible declarations |
| Requires review | Computed, qualified or otherwise unsupported representation |

Unresolved is not a proof that the original language lacks the symbol;
unsupported declarations, intrinsics, macros and indirect creation may
be relevant. Keep reference kinds and provenance separate from resolution
status. Never execute a routine or resolve a predicate's runtime truth.

For recognized declaration candidates, validation precedence is resource
allowance, context, declaration arity, identifier token type, supported
identifier representation, required structural components, property shape
and operand requirements, then duplicate and reference analysis after
collection. A fatal shape defect must not cause speculative cascading
findings from unrecognizable operands. Continue independent siblings
when safe.

Candidate diagnostic identities for review in Task 6b (not final Java
types or severity commitments):

- `INVALID_DECLARATION`
- `UNSUPPORTED_DECLARATION_CONTEXT`
- `UNSUPPORTED_IDENTIFIER`
- `INVALID_PROPERTY_DECLARATION`
- `UNSUPPORTED_PROPERTY_FORM`
- `DUPLICATE_DECLARATION`
- `UNRESOLVED_REFERENCE`
- `AMBIGUOUS_REFERENCE`
- `UNSUPPORTED_REFERENCE`
- `SEMANTIC_RESOURCE_LIMIT_EXCEEDED`

Target expected complexity is O(n + d + r + k log k) for n syntax nodes,
d declaration occurrences, r reference occurrences and k findings,
assuming expected constant-time hash lookup. Diagnostic sorting contributes
the logarithmic term. Avoid repeatedly copying large ambiguous candidate
lists for each reference. Bound resource allowances and test adversarial
duplicate-heavy, deeply nested and wide inputs; no performance guarantee
or numerical ceiling is established by this design alone.

## 8. Parent Task 6 acceptance criteria (developer approved)

| ID | Criterion |
| --- | --- |
| AC-6-01 | Analysis consumes an accepted ResolvedSource. |
| AC-6-02 | Source and importer identities are preserved. |
| AC-6-03 | No filesystem, network or Git access occurs. |
| AC-6-04 | Existing syntax documents are not modified or reparsed. |
| AC-6-05 | Declaration recognition follows a documented language contract. |
| AC-6-06 | Every recognized declaration occurrence has source provenance. |
| AC-6-07 | Duplicate declaration occurrences are retained. |
| AC-6-08 | Suppressed declarations are not treated as active. |
| AC-6-09 | Quoted and potentially reader-evaluated contexts are distinguished. |
| AC-6-10 | Source-local property order is preserved. |
| AC-6-11 | Unknown and unsupported constructs remain traceable. |
| AC-6-12 | Malformed supported constructs produce location-bearing diagnostics. |
| AC-6-13 | Forward references are analyzed after declaration collection. |
| AC-6-14 | Cross-document references are supported within the approved profile. |
| AC-6-15 | Ambiguous references cannot silently resolve. |
| AC-6-16 | Missing references receive explicit dispositions. |
| AC-6-17 | Symbolic conditions are not evaluated. |
| AC-6-18 | Routine references do not trigger routine execution. |
| AC-6-19 | DFS discovery order is not misrepresented as evaluation order. |
| AC-6-20 | Published models and collections are immutable. |
| AC-6-21 | Diagnostic ordering is deterministic. |
| AC-6-22 | Prior-stage diagnostic identities are preserved. |
| AC-6-23 | Resource exhaustion terminates safely. |
| AC-6-24 | Incomplete analysis cannot be presented as authoritative. |
| AC-6-25 | Independent and concurrent invocations are isolated. |
| AC-6-26 | Synthetic integration, conservation and metamorphic tests pass. |
| AC-6-27 | Existing Java 25 Maven regression remains successful. |
| AC-6-28 | No simulation-engine dependency is introduced. |

These parent criteria are approved, not yet implementation-verified.

## 9. Task 6a acceptance criteria and disposition

| ID | Criterion / approved contract evidence |
| --- | --- |
| AC-6a-01 | Declaration categories are grounded in documented language evidence (§1). |
| AC-6a-02 | Historical evidence and importer-specific restrictions are distinguished (§1, §3–4). |
| AC-6a-03 | Supported declaration grammar is explicitly defined (§3). |
| AC-6a-04 | Declaration recognition consumes AST nodes rather than searching text (§3). |
| AC-6a-05 | Required operands and structural boundaries are documented (§3). |
| AC-6a-06 | Exact symbol matching and identifier preservation are defined (§4). |
| AC-6a-07 | Unsupported escape and namespace representations remain traceable (§4). |
| AC-6a-08 | Category-aware symbol lookup domains are established (§4). |
| AC-6a-09 | Duplicate declarations cannot silently overwrite one another (§4). |
| AC-6a-10 | Declaration context and suppression handling are explicit (§5). |
| AC-6a-11 | Reader evaluation takes precedence over ordinary inert contexts (§5). |
| AC-6a-12 | Property structure is distinguished from property interpretation (§6). |
| AC-6a-13 | Property occurrence ordering and repetition are preserved (§6). |
| AC-6a-14 | Literal, symbolic and potentially computed expression categories are distinguished (§6). |
| AC-6a-15 | Routine bodies and computed expressions are not executed (§2, §3, §6–7). |
| AC-6a-16 | Reference-resolution dispositions are defined (§7). |
| AC-6a-17 | Diagnostic precedence and recovery boundaries are defined (§7). |
| AC-6a-18 | Unrecognized constructs do not falsely certify semantic completeness (§2, §5–7). |
| AC-6a-19 | Analysis scope and content-provenance boundaries are documented (§1–2, §6). |
| AC-6a-20 | No new production dependencies or runtime coupling are required (§2). |

All 20 Task 6a design criteria and the 28 parent architecture criteria
were reviewed and approved by the developer. Task 6a is accepted;
parent Task 6 remains open. This acceptance establishes the design
contract, not executable conformance. No code, test, dependency, POM,
historical source/content acquisition or new build execution is claimed.

## 10. Next increments and test strategy

- **6b:** Immutable semantic model, provenance, result contracts and
  diagnostics.
- **6c:** Declaration recognition, context handling and deterministic
  symbol indexing.
- **6d:** Property and expression classification in the approved static
  profile, preserving unknown/unsupported dispositions.
- **6e:** Symbolic reference analysis against collected declarations;
  forward, cross-document, missing and ambiguous references, resource
  limits and stress tests.
- **6f:** Synthetic integration, independent reconciliation and final
  acceptance; historical characterization, if performed, is metadata-only.

Cover model invariants, positive and malformed declaration/operand
shapes, contextual suppression/quotation/reader evaluation, duplicates,
namespace/case boundaries, forward and cross-document references,
candidate conservation, independent oracles, deterministic repeated
runs, resource exhaustion and isolation/concurrent facade reuse.
Metamorphic tests include whitespace/comment changes and declaration
reordering in synthetic fixtures where order has no semantic significance
(the resolution disposition should be stable while provenance changes).
Do not use generated results as their own sole oracle. Precise test
counts and implementation acceptance criteria will be assigned during
each increment review.

No general interpretation or macro expansion, runtime movement/behavior,
historical game-content reconstruction, canonical JSON, format-independent
world model or source-provider integration is introduced by this task.


## 11. Task 6b — Immutable semantic model (implemented and developer verified)

The developer approved the sixteen model design recommendations and all
36 Task 6b acceptance criteria. Implementation is based on the approved
Task 6a contract at project revision
`30508e2ce60c71d1bec5263a6e47495f76f88d93`.

### Concrete representations

All types are in the existing `parser.source.zil.semantic` package, using
the existing sealed syntax hierarchy, source spans, immutable resolved
source, and diagnostic interfaces. The small record/enum types do not
introduce services, dependencies, mutable caches, new feature flags or
runtime coupling.

- `DeclarationCandidate` preserves the original form, context, category and
  source-local provenance. The primary `Declaration` list contains only
  accepted active headers; the separate unaccepted-candidate list retains
  explicitly supplied other occurrences. A recognized header is not a
  certification of its body. Actual recognition, effective-child handling,
  contextual precedence, and malformed-candidate diagnostics belong to 6c.
- `SourceProvenance` is the original top-level expression index and
  original `SourceSpan` (including exact path). `DeclarationId` uses that
  provenance, not a symbol name or generated ID. Source revision, importer
  identity, inventory, original AST and include graph are retained through
  the accepted `ResolvedSource` on the aggregate. Unlike an expanded
  include stream, repeated include edges do not duplicate declarations.
- `DeclaredSymbol` retains the exact original symbol atom and its owning
  declaration, domain, and ordinary/review-required eligibility. The named
  categories supply exactly one symbol occurrence; DIRECTIONS supplies one
  or more individual occurrences. Even a repeated direction name within
  the same declaration retains a separate member span. No synthetic names
  are assigned. Eligibility (including escape and oblist qualification)
  is supplied by the later recognizer rather than interpreted by the model.
- `SymbolIndex` is an immutable insertion-ordered map of exact
  `SymbolKey` to immutable, nonempty `SymbolCandidates`. Groups preserve
  every eligible occurrence in encounter order. Missing lookup returns an
  immutable empty list. Index equality includes observable key order;
  neither duplicate declarations nor duplicate direction names overwrite
  prior occurrences. ROOM and OBJECT share ENTITY. The other five domains
  correspond exactly to §4.
- `PropertyOccurrence` retains an original list, symbol head and ordered
  expression annotations. Constructor checks constrain supplied annotations
  to direct children in source order; they do not recognize property roles,
  require guessed operand cardinalities, or infer omitted annotations.
  The source tree retains routine bodies, initializers, and unclassified
  or suppressed expressions without duplicating the AST.
- The sealed `SemanticExpression` hierarchy includes literal, symbolic,
  computed, quoted, structured, type-designated, and review-required
  variants. The eleven `ExpressionKind` values include the three literal
  and three symbolic/value subcategories. This is a deliberate refinement
  of the preliminary three-variant sketch so that all approved §6 shapes
  remain distinguishable. The original AST is retained; no escape decoding,
  integer conversion, execution or evaluation occurs. Exact quotation
  form shape and reader-evaluation precedence are still 6d responsibilities.
- `SymbolReference` retains a domain, original expression, and optional
  exact name; complex or unsupported references need not invent a symbol.
  `ReferenceAnalysis` associates a reference with one of four sealed
  resolution outcomes, independent of reference occurrence identity.
  Ordinary outcomes require an exact named symbolic expression; resolved
  targets and ambiguous groups agree with that key. Candidate groups are
  shared with the index, avoiding repeated copying of large groups.
- `SemanticModel` retains the accepted source, declarations, unaccepted
  candidates, index, analyzed references and ordered semantic findings.
  It checks unique identities, DFS document/source encounter ordering,
  reachable source and top-level index/span consistency, exact direct-node
  association, complete index membership/order, and outcomes consistent
  with indexed candidates. Nested occurrences retain their source node
  and enclosing-expression span; complete nested discovery/conservation
  remains the analyzer's responsibility. These checks validate supplied
  model integrity, not ZIL recognition or analysis.
- `SemanticAnalysisResult.Success` publishes a completed model.
  `Failure` retains source evidence and diagnostics only and requires an
  error; no partial model is exposed. A completed model rejects fatal
  semantic diagnostics. The semantic-only collection and the combined
  diagnostics preserve original instances and order by exact path, start,
  end, lexical/syntax/include/semantic precedence and stable emission ties.

**Severity choice for the restricted profile:** INVALID_DECLARATION,
INVALID_PROPERTY_DECLARATION and SEMANTIC_RESOURCE_LIMIT_EXCEEDED are
errors. Unsupported context/identifier/property/reference, duplicate
declaration, unresolved reference and ambiguous reference are warnings.
These warnings describe a completed *restricted static analysis*, not
compiler correctness or runtime completeness. In particular, ambiguity
must be retained rather than silently resolved. Diagnostic emission and
its precedence remain deferred to 6c–6e; the severity mapping may be
revisited during those reviews if new requirements demonstrate a need.

### Task 6b acceptance evidence

| ID | Approved criterion / implementation evidence |
| --- | --- |
| AC-6b-01 | All new production types in the pre-existing semantic tooling package. |
| AC-6b-02 | Seven declaration categories, tested independently against the contract. |
| AC-6b-03 | Records, immutable structural constituents and immutable collections. |
| AC-6b-04 | Sealed expression, resolution and result hierarchies. |
| AC-6b-05 | Required constructor arguments and elements reject null. |
| AC-6b-06 | Value equality and hash-code consistency across independently allocated nodes and snapshots. |
| AC-6b-07 | Declaration identity independent of symbol name. |
| AC-6b-08 | Source path, expression index and span provide deterministic identity. |
| AC-6b-09 | Same-name declaration and direction-member occurrences remain distinct. |
| AC-6b-10 | Exact original lexical spelling retained. |
| AC-6b-11 | Case-sensitive equality and lookup. |
| AC-6b-12 | No trimming, normalization, case folding or decoding. |
| AC-6b-13 | Explicit domain mapping, shared ENTITY, separate remaining domains. |
| AC-6b-14 | DIRECTIONS can introduce multiple individually located members, without synthetic names. |
| AC-6b-15 | Separate contextual candidates; only active headers accepted. |
| AC-6b-16 | Ordered property occurrence collection. |
| AC-6b-17 | Repeated property occurrences retained. |
| AC-6b-18 | Empty property collections and zero-operand property lists supported. |
| AC-6b-19 | Literal, symbolic, computed and additional approved expression kinds. |
| AC-6b-20 | Every annotation retains its original node and exact span. |
| AC-6b-21 | Computed forms remain unevaluated. |
| AC-6b-22 | Multiple eligible occurrences under a lookup key. |
| AC-6b-23 | Immutable ordered index keys and candidate lists, aggregate encounter-order validation. |
| AC-6b-24 | Immutable empty missing lookup. |
| AC-6b-25 | All four sealed resolution outcomes. |
| AC-6b-26 | Single eligible resolved target and exact aggregate index consistency. |
| AC-6b-27 | At least two distinct eligible ambiguous candidates, preserving the complete group. |
| AC-6b-28 | Unresolved and review-required outcomes distinct. |
| AC-6b-29 | Reference occurrence constructible without any resolution. |
| AC-6b-30 | Provenance retained and location-bearing semantic diagnostics ordered with prior-stage findings. |
| AC-6b-31 | Defensive collection copies, immutable views and nested groups verified. |
| AC-6b-32 | Aggregate identity, index conservation, provenance and referential integrity checks. |
| AC-6b-33 | Empty model over an accepted resolved source. |
| AC-6b-34 | No reacquisition, parsing, evaluation, engine or framework dependency; deletion-after-acquisition test. |
| AC-6b-35 | Positive, negative and mixed model tests, including duplicate-heavy group sharing. |
| AC-6b-36 | **Developer verified:** ordinary Maven clean verify at `ca3b1f82`: 4,515 tests run, 0 failures, 0 errors, 20 established capability-based skips; BUILD SUCCESS. |

### Verification and checkpoint

Seven new test classes plus a synthetic fixture helper add **343**
invocations: declaration 55, expression 101, index/reference 44, property
12, diagnostic 18, aggregate model 21, and values/domain/provenance 92.
By test-method assertions, 154 invocations are positive-only, 172
negative-only, and 17 mixed (189 exercise an expected rejection).
The fixtures contain independently authored source only.

Assistant validation: the previous Task 5e source/test/resource baseline
of 247 files and the manifest schema were SHA-verified against the
approved Task 6a branch tree. Java 25.0.1 compiled the source tooling
and tests directly, using the previously available Jackson API jars.
A temporary standalone compatibility runner (JUnit-compatible
annotations/assertions, **not the actual JUnit engine**) passed
**343/343 new and 4,515/4,515 total** invocations with zero failures or
skips (Linux, 768 MiB heap). An initial combined run lacked the unchanged
manifest schema fixture; the hash-verified original schema was restored
to the local verification workspace and the full combined run passed.
No baseline files were changed.

The exact Spring Boot 4.2.1 POM was left unchanged. Both offline Maven
parent resolution and an ordinary clean-verify attempt failed before
compilation because the uncached parent could not be resolved from Maven
Central (DNS unavailable). No actual Maven/JUnit regression or historical
semantic characterization is claimed by the assistant. Developer
subsequently confirmed ordinary Maven clean verify at implementation
commit `ca3b1f82f721b62ebce02f4f8c2a188852c3d368`: **BUILD SUCCESS; 4,515 tests run,
4,495 passed, 0 failures, 0 errors, 20 established Windows capability-based
skips.** The result matches the expected regression count and skip
baseline. All 36 Task 6b acceptance criteria are accepted; Task 6b is
closed. Task 6c is ready for design review.


## 12. Task 6c — Declaration recognition and symbol indexing (implemented and developer verified)

The developer approved all sixteen design recommendations and 34 acceptance
criteria against the Task 6b closeout at
`b5622ead97bf8457db369ca9bbe9f9582f9598eb`. This is the first executable
semantic pass, not a completed semantic analyzer. The six new production
types are package-private in `parser.source.zil.semantic`:

| Component | Responsibility |
| --- | --- |
| `DeclarationPass` | Stateless default/supplied-limit orchestration; one private session per invocation. |
| `DeclarationDocumentAnalyzer` | Iterative source-preorder AST traversal, exact context and original expression index. |
| `DeclarationShape` | Effective-child recognition, header arity, symbol type/eligibility and required structural component assessment. |
| `SymbolIndexBuilder` | Ordered invocation-local accumulation, duplicate iteration and immutable groups. |
| `DeclarationPassResult` | Immutable internal evidence, independently charged candidate count, traversal completion and optional usable index. |
| `DeclarationLimits` | Nonnegative deterministic first-pass operation allowances. |

Consume only accepted `ResolvedSource`, in its existing first-discovery
document order and each document's complete source-local expression order.
Repeated include edges do not repeat declarations; unreferenced inventory
is not visited. Original source, nodes, tokens, spans and source/importer
identities are retained. No reacquisition, parsing or evaluation.

### Recognition, context and validation

Only a FormNode with an exact supported effective SYMBOL head is a
candidate. Skip immediate SEMICOLON-prefixed children for effective
operand selection, not traversal. The seven supported shapes and six
domains are the approved §3–4 grammar. ROOM and OBJECT establish headers
with a name and defer all remaining body/property validation to 6d.
ROUTINE requires a name and a structural ListNode; GLOBAL, CONSTANT and
PROPDEF require exactly name plus one expression; DIRECTIONS requires
one or more symbol members. No body evaluation, property annotations or
reference resolution are attempted.

The iterative walker visits all compound children and prefix/typed
operands, including descendants of invalid or inert forms. Only direct
top-level active candidates establish headers. Precise top-level quote
prefix or a two-effective-child QUOTE form establishes DIRECTLY_QUOTED.
Ordinary suppression establishes SUPPRESSED, including under directly
quoted syntax. Other nested contexts are UNSUPPORTED_NESTED unless an
inert context is inherited. PERCENT (including adjacent double percent)
establishes READER_EVALUATION and remains dominant beneath further
suppression or quotation. Inert candidates produce no finding; nested
potentially evaluated and reader-evaluated candidates produce
UNSUPPORTED_DECLARATION_CONTEXT at the entire form without header checks.

| Condition / precedence | Disposition and span |
| --- | --- |
| Resource admission | Explicit terminal resource error; see limits below. |
| Inactive context | Retained unaccepted candidate; unsupported-context warning at form, or no warning for directly inert context. |
| Effective arity invalid | INVALID_DECLARATION at entire form. |
| Required identifier not SYMBOL | INVALID_DECLARATION at first offending operand; validate every DIRECTIONS member's token category before any eligibility findings. |
| Escaped (backslash) or oblist-qualified (`!-`) spelling | UNSUPPORTED_IDENTIFIER warning at each affected original symbol; REVIEW_REQUIRED eligibility, no ordinary index entry. |
| Non-ListNode routine parameter list | INVALID_DECLARATION at parameter operand, after any nonfatal identifier review warning. |
| Additional ordinary occurrence of exact key | DUPLICATE_DECLARATION warning at additional symbol span, after completed collection. |

A malformed header is retained as an unaccepted ACTIVE_TOP_LEVEL
candidate. Independent siblings and descendant candidates are still
visited when safe. A malformed DIRECTIONS header contributes no symbol
subset; a structurally valid DIRECTIONS header may mix ordinary and
review-required members. The model's accepted Declaration retains the
original form and an empty property annotation list in this increment;
this does not certify properties or imply their absence in source.

The index uses exact case-sensitive keys, insertion order and ordered
nonempty candidate groups. Ordinary eligible symbols are added once;
the builder freezes each group once. Duplicate warnings count n-1 for
n occurrences of the same key; the first occurrence is merely encounter
order, not a preferred binding. No pairwise duplicate comparison, name
decoding, case conversion, general namespace inference or normalization.
Duplicate analysis is deferred until complete traversal, even if an
independent ordinary header error prohibits successful publication.

### Resource and result contract

| Allowance | Default | Accounting |
| --- | ---: | --- |
| Traversal units | 1,049,600 | Document's decoded UTF-16 span length plus 1 per admitted document (even empty). |
| Candidates | 32,768 | Each discovered candidate, including inert, unsupported and malformed, before context classification. |
| Symbols | 65,536 | All members of structurally valid active headers, including review-required symbols; admit whole header atomically. |
| Ordinary diagnostics | 32,768 | Each semantic warning/error, including duplicate phase. |

The traversal allowance matches the sum of Task 5's default decoded-unit
and document budgets and bounds original child scans and identifier
inspection. No separate unbounded whole-width pending-node stack is
introduced. All allowances are nonnegative and exact exhaustion is
permitted. The first attempted excess emits exactly one
SEMANTIC_RESOURCE_LIMIT_EXCEEDED error (not charged against ordinary
diagnostic allowance), at the document origin, excess candidate form,
first excess symbol, or attempted diagnostic span, respectively.
Subsequent work stops; previous findings remain. An admitted candidate
whose validation is interrupted is retained in unaccepted evidence.
An over-budget candidate never enters the admitted count.

The immutable internal result retains source, accepted headers,
unaccepted candidates, ordered semantic findings, independently charged
candidate count and AST traversal-completion status. It enforces
`candidatesExamined == declarations.size() + unacceptedCandidates.size()`.
A traversal-interrupted result requires exactly one resource diagnostic.
Resource interruption during duplicate analysis leaves AST traversal
complete, but still fails the pass. Any semantic error withholds the
SymbolIndex, so failed evidence cannot become a usable partial index
or public SemanticAnalysisResult.Success. Successful index conservation
and provenance are checked using independent synthetic expectations.
Prior finding identities are retained through the existing combined
diagnostic ordering. The complete public analyzer and integrated limits
remain for the later increments. Expected work is linear in admitted
syntax and symbol spelling/occurrences (expected hash lookup), plus
diagnostic sorting O(k log k); traversal uses O(depth) iterator frames.
No timing guarantee is inferred from stress-suite success.

### Task 6c acceptance criteria and evidence

| ID | Approved criterion / implementation and synthetic evidence |
| --- | --- |
| AC-6c-01 | Consume accepted ResolvedSource without acquisition or reparse. |
| AC-6c-02 | Traverse each reachable document once, existing DFS discovery order; multi-document shared/repeated edge fixture. |
| AC-6c-03 | All seven supported declaration categories recognized through actual lexer/parser/include/first-pass pipeline. |
| AC-6c-04 | Exact SYMBOL head and FormNode type; noncandidate and case tests. |
| AC-6c-05 | Suppression-aware effective operands and arity. |
| AC-6c-06 | Original source node/token identity and positions retained. |
| AC-6c-07 | Five contexts distinguished. |
| AC-6c-08 | Suppressed and directly quoted candidates never indexed. |
| AC-6c-09 | Unsupported nested candidates generate warnings. |
| AC-6c-10 | Reader evaluation dominates ordinary inertness. |
| AC-6c-11 | Descendants of invalid and inert candidates remain discoverable. |
| AC-6c-12 | Deterministic shape validation precedence and original diagnostic spans. |
| AC-6c-13 | Declaration and member provenance independent of spelling. |
| AC-6c-14 | Exact lexical spelling retained. |
| AC-6c-15 | Escaped/qualified identifiers retained with review-required eligibility, excluded from index. |
| AC-6c-16 | All six static domains used. |
| AC-6c-17 | ROOM/OBJECT share ENTITY, independent other domains. |
| AC-6c-18 | Separate DIRECTIONS member identities and original spans. |
| AC-6c-19 | No partial index entries from malformed DIRECTIONS header. |
| AC-6c-20 | All eligible duplicate occurrences retained in encounter order. |
| AC-6c-21 | One warning per additional occurrence, no selected binding. |
| AC-6c-22 | Independently charged candidate count and independently asserted candidate/index conservation. |
| AC-6c-23 | Immutable internal result and index snapshots. |
| AC-6c-24 | Existing prior diagnostic identities and canonical order preserved; same-span tie regression. |
| AC-6c-25 | Error prevents usable index; independent sibling/duplicate findings retained when safe. |
| AC-6c-26 | One terminal resource finding, prior findings retained; default ceilings exercised. |
| AC-6c-27 | Zero/exact/under/over boundaries and aggregate document accounting. |
| AC-6c-28 | Deep (127 forms), wide suppression, 10,000 duplicate declarations and 10,000 direction members; default candidate/symbol/diagnostic ceiling stress. |
| AC-6c-29 | Repeated and concurrent shared/fresh pass isolation across success, ordinary error and resource failure. |
| AC-6c-30 | Independent seed-42 fixtures, reordering, whitespace/CRLF, harmless suppression and repeat-include invariants. |
| AC-6c-31 | Property interpretation, reference analysis and evaluation deferred. |
| AC-6c-32 | No new production dependency, feature flag, engine coupling or baseline behavior change. |
| AC-6c-33 | **Developer verified:** ordinary Java 25 Maven clean verify at `8ccb78bb`: 4,740 tests run, 0 failures, 0 errors, 20 established capability-based skips; BUILD SUCCESS. |
| AC-6c-34 | Approved design, limits, implementation evidence and scope documented here and in F-012 requirements. |

### Test and verification evidence

Seven synthetic test classes add **225** ordinary test invocations:

| Class | Invocations |
| --- | ---: |
| DeclarationShapeTest | 113 |
| DeclarationContextTest | 34 |
| DeclarationIdentifierTest | 21 |
| SymbolIndexBuilderTest | 10 |
| DeclarationPassTest | 12 |
| DeclarationResourceLimitTest | 28 |
| DeclarationDeterminismTest | 7 |
| **Total** | **225** |

By test intent (counting contextual exclusion and nonrecognition as
negative cases, and normal evidence plus an asserted rejection or
limitation as mixed), the matrix has 48 positive-only, 153
negative-oriented and 24 mixed invocations. Expected exclusions and
warnings are not failed tests. The fixtures are independently authored;
no historical source/game data was acquired or reconstructed.

Assistant validation: 295 pinned source-tooling production/test/resource,
POM and documentation inputs were matched to their Git blob SHA-1
before editing (two updated acceptance documents were refreshed
from the pinned head). Java 25.0.1 compiled the source tooling and tests
with the existing Jackson API jars and temporary JUnit-compatible
annotation/assertion reflection runner, **not the actual JUnit engine**.
The initial focused run found three incorrect expected offset assertions;
these were corrected against the synthetic text. Final full local
compatibility run: **4,740/4,740**, zero failures/skips on Linux, including
the 225 new invocations. The exact existing Spring Boot 4.2.1 POM
was unchanged. Offline and ordinary Maven clean verify could not resolve
the uncached parent before compilation; the ordinary attempt reported
Maven Central DNS failure. No actual Maven/JUnit regression, packaging
or historical semantic characterization is claimed by the assistant.
No temporary runner, stubs, reports or generated files are committed.

**Developer verification (2026-12-27):** The developer reported ordinary Maven
clean verify at implementation commit `8ccb78bb3d372728fdb9cbe71f40ba861441aecc`:
**BUILD SUCCESS; 4,740 tests run, 4,720 passed, 0 failures, 0 errors,
20 established Windows capability-based skips.** This matches the predicted
regression count and skip baseline. AC-6c-33 is satisfied; all 34 Task 6c
acceptance criteria are accepted and Task 6c is closed. Task 6d is ready
for design review. This documentation-only closeout does not change the
verified implementation or claim a new assistant Maven run or historical
semantic characterization.

## 13. Task 6d — Property and expression classification (implemented and developer verified)

The developer approved all sixteen design recommendations and 40 acceptance
criteria against the Task 6c closeout at
`10e0f63a937e4c5e0a50a140b2e6884a9d6eaeee`. This increment implements
immutable enrichment between declaration collection and reference analysis.
It does not implement reference binding, interpretation, execution, world
extraction, or a publicly completed semantic analyzer.

### Components and model boundary

All new implementation is in the existing semantic tooling package.

| Component | Responsibility |
| --- | --- |
| `PropertyPass` | Stateless orchestration; private per-invocation session, deterministic evidence and limits. |
| `PropertyClassifier` | Restricted exact-head and operand-shape role contract, including direction/default membership. |
| `ExpressionClassifier` | Original direct operand annotations; bounded nested reader-operation inspection. |
| `PropertyPassResult` | Immutable, internal-only enrichment evidence and independent occurrence accounting. |
| `PropertyLimits` | Nonnegative deterministic stage allowances. |
| `PropertyRole`, `PropertyDisposition`, `PropertyClassification` | Immutable orthogonal role and support information. |

A successful `DeclarationPassResult` is required (unsuccessful input is an
illegal argument). The original accepted resolved source, candidate and
symbol instances, declaration identity, unaccepted occurrences, existing AST
nodes and tokens, index instance and earlier diagnostic identities are
preserved. Only ROOM and OBJECT are enriched, in original first-discovery
document and source-local declaration order. Other declarations remain
unchanged; initializers and routine bodies are retained in the original
AST, not recursively annotated in this increment. No reacquisition,
reparse, rebuilding of the index, evaluation or new dependency.

`PropertyOccurrence` now includes a `PropertyClassification`. Its existing
four-argument constructor remains for immutable model-only construction,
explicitly using UNCLASSIFIED / NOT_CLASSIFIED. Classification output never
uses that state. Roles and dispositions are separate: a known role may be
SUPPORTED, REVIEW_REQUIRED or INVALID. UNKNOWN requires review. SUPPORTED
means the restricted structural role and operand pattern are recognized;
it says nothing about eventual resolution or runtime values.

### Property structure and restricted role contract

Examine each direct effective body child following the original accepted
identifier. Immediate semicolon-suppressed children are not property
candidates; an effective property must be a ListNode with a leading
effective SYMBOL atom. Suppression likewise excludes immediate property
operands from arity and annotation, while retaining original syntax.
Malformed property structure receives INVALID_PROPERTY_DECLARATION at the
non-list node, empty effective list, or offending head. It cannot produce
a PropertyOccurrence; the original node and findings remain evidence.
Independent siblings continue when safe. Structurally valid properties,
including zero-operand, repeated, unknown and malformed *role* occurrences,
are retained in exact source order with ordered annotations and original
provenance. No guessed default, overwrite, or inferred cardinality of
unknown properties.

| Exact name / shape | Role | Restricted supported operands |
| --- | --- | --- |
| DESC | DESCRIPTION | One string literal. |
| SIZE, CAPACITY, VALUE, TVALUE | NUMERIC | One integer literal or ordinary bare symbol (constant-reference position; not resolved). |
| ACTION | ACTION | One ordinary bare symbol (routine-reference position), or the exact integer literal `0` (non-reference operand; Task 6f.1). |
| IN | CONTAINMENT | One ordinary bare symbol (entity-reference position), except directional patterns discussed below. |
| FLAGS | FLAGS | One or more ordinary bare symbols; order and duplicates preserved, no flag-value or namespace inference. |
| SYNONYM, ADJECTIVE | VOCABULARY | One or more ordinary bare symbols, no reference inference. |
| Eligible exact DIRECTIONS member | Directional roles below | Explicit supported operand patterns. |
| Other eligible exact PROPDEF member | DECLARED_DEFAULT | Arbitrary effective operand sequence, no type or cardinality inferred from the declaration's value. |
| Other name | UNKNOWN | Structurally retained, review required. |

Head spelling is exact and case-sensitive. Escaped or oblist-qualified
heads are retained as UNKNOWN / REVIEW_REQUIRED, not normalized.
Direction/default recognition tests membership in the completed exact
index, never selects a candidate or binds a reference. Duplicate groups
remain intact. A fixed role conflicting with direction membership is
retained but review-required; a PROPDEF does not override a fixed role.
For IN, one bare symbol other than TO/PER remains a containment candidate
even when IN has direction membership; explicit directional patterns and
other ambiguous shapes of a registered IN are treated as directional
candidates. TO/PER in an unregistered IN is retained for review without
asserting eligible direction membership. Unregistered arbitrary heads
do not establish a direction merely by resembling a directional pattern.

Directional role vocabulary follows the restricted historical compiler
shape evidence already in §1 and is not a runtime-navigation contract.

| Effective operand pattern | Role |
| --- | --- |
| TO destination | DIRECT_DESTINATION |
| TO destination IF predicate [ELSE message] | CONDITIONAL_DESTINATION |
| TO destination IF object IS OPEN [ELSE message] | OBJECT_STATE_DESTINATION |
| PER routine | ROUTINE_DIRECTION |
| A single string literal | MESSAGE_DIRECTION |
| Other unrecognized directional pattern | DIRECTIONAL / REVIEW_REQUIRED |

Destination, predicate, object and routine positions accept ordinary bare
symbol syntax, and message positions require a string literal. The literal
and identifier shape requirements are not a statement about the runtime
type or truth of the expression. Conditional alternatives retain their
original markers and operand sequence (the optional alternative is not
a separate runtime edge). Exact marker spelling is required. Missing
required operands and demonstrably incompatible literals in a recognized
pattern are invalid; unfamiliar continuations, states, computations and
qualified representations require review. Fixed-role arity errors are
invalid except when unsupported reader operations make expansion/arity
uncertain. Unsupported nonliteral representations are review-required,
rather than guessed invalid. A recognized role survives unsupported
operands. No location reconstruction or game-specific assets are used.

### Expression and reader-context behavior

Every effective direct property operand is annotated exactly once with
one of the existing eleven ExpressionKind values. Literal tokens remain
unchanged, including arbitrarily large integer lexemes and escaped
string/character tokens. COMMA/DOT preserve global-/local-value syntax;
simple exact names are optional for complex operands. Bare symbols keep
their spelling even if later resolution must review eligibility. Forms
are COMPUTED except exact two-effective-child QUOTE, which is QUOTED_DATA;
an exact QUOTE head with another arity requires review. QUOTE-prefix
operands are quoted, lists structured, and typed nodes type-designated.
There is no recursive duplicate semantic AST, unescaping, fixed-width
conversion, type interpretation or constant folding.

Iterative iterator-frame inspection for reader operations is O(depth)
in pending traversal state; PERCENT anywhere in an admitted operand
(including adjacent double percent and ordinary quoted/suppressed nested
syntax) dominates its outer classification and segment expansion. An
EXCLAMATION segment outside syntactically inert quotation/suppression also
requires review. The containing direct operand is ReviewRequiredExpression
and retains its entire original node. Each such annotation emits one
UNSUPPORTED_PROPERTY_FORM warning. An immediate suppressed body/operand
subtree is never annotated, but its first percent marker is independently
reported at the original marker token; a recognized otherwise-supported
property with this finding is REVIEW_REQUIRED. Suppressed body candidates
do not become properties. The scanner does not infer that nested
declarations are active; Task 6c context recognition remains unchanged.
Malformed effective heads do not trigger speculative role/operand
classification; independent directly suppressed reader findings may
still be reported. No reference binding or reference diagnostics occur.

### Diagnostics, resource limits and result contract

Structure checks precede role interpretation. Original exact property head,
offending operand, full list or original reader marker spans are used as
appropriate. INVALID_PROPERTY_DECLARATION is fatal, UNSUPPORTED_PROPERTY_FORM
is a warning. Independent property and expression limitations can each
produce a finding; an expression-review finding is not duplicated merely
because it also leaves the recognized role review-required. Existing
semantic diagnostic ordering and earlier diagnostic identities remain
unchanged, including stable ties of a Task 6c finding and a new finding at
the same span. No change to the preceding-stage contracts or POM.

| Stage allowance | Default | Accounting |
| --- | ---: | --- |
| Traversal units | 1,049,600 | Whole nonoverlapping accepted ROOM/OBJECT source-span length before its body is inspected, including all suppressed/nested syntax. |
| Property candidates | 32,768 | Each effective body child admitted, even if malformed. |
| Expression annotations | 65,536 | Each generated effective direct operand annotation. |
| New ordinary diagnostics | 32,768 | Each new classification warning/error, excluding prior-stage findings. |

Each allowance is nonnegative, exact exhaustion allowed. On the first
attempted excess, emit precisely one SEMANTIC_RESOURCE_LIMIT_EXCEEDED
terminal finding (not charged to ordinary allowance), at the excess
declaration, property candidate, operand, or attempted diagnostic span,
respectively; no subsequent work. Previously observed findings remain.
A failed classification may retain an enriched prefix, including the
admitted header and completed properties of an interrupted declaration.
The interrupted property's uncommitted expression annotations are charged
but not published as a partial property. If the final role diagnostic
exceeds its allowance after a property is fully constructed, that
occurrence remains internal evidence. The result independently charges
candidates, malformed structural candidates and generated annotations;
on completed traversal candidate count equals retained plus malformed,
and annotation count equals retained direct annotations. On interrupted
traversal at most one admitted candidate can lack a completed disposition.
Ordinary fatal findings do not stop independent siblings. Any error or
interruption withholds the usable index; only a complete error-free pass
can proceed downstream. Overall cross-pass limit policy and the public
completed analyzer remain deferred to 6f.

Expected work is linear in admitted syntax/occurrences and lexical
spelling (expected constant-time index membership), plus existing
diagnostic sorting O(k log k). The nested walker has iterator-frame
O(depth) pending state; direct annotation collections are bounded by
allowances. Stress verification is not a wall-clock guarantee.

### Task 6d acceptance criteria and evidence

| ID | Approved criterion / implementation and synthetic evidence |
| --- | --- |
| AC-6d-01 | Successful DeclarationPassResult consumed directly. |
| AC-6d-02 | Failed declaration pass rejected before classification. |
| AC-6d-03 | No reacquisition, lexing or parsing; deletion-after-collection fixture. |
| AC-6d-04 | All new types in the existing semantic tooling package. |
| AC-6d-05 | Declaration and symbol index identities conserved; original candidate/symbol instances. |
| AC-6d-06 | Input snapshot and AST unchanged. |
| AC-6d-07 | Only active ROOM/OBJECT property bodies; other declarations and inert candidates unaffected. |
| AC-6d-08 | Effective list/SYMBOL-head structural grammar. |
| AC-6d-09 | Original malformed-property error spans, with sibling recovery. |
| AC-6d-10 | Unknown valid properties retained, including zero operands. |
| AC-6d-11 | Separate role and disposition, validated immutable classification. |
| AC-6d-12 | Documented restricted role table, independent positive/negative fixtures. |
| AC-6d-13 | All supported directional patterns, no navigation/evaluation. |
| AC-6d-14 | Unknown, computed, qualified and conflicting patterns retain explicit review. |
| AC-6d-15 | Original property and operand occurrence order and repetition. |
| AC-6d-16 | Exact lexical property spelling, original name/list/operand provenance. |
| AC-6d-17 | All eleven expression categories exercised. |
| AC-6d-18 | Independent annotation accounting and exactly one annotation per effective direct operand on completion. |
| AC-6d-19 | Original syntax node identity, source index and span. |
| AC-6d-20 | Exact original tokens, no decoding/conversion/normalization. |
| AC-6d-21 | Quote prefix, exact effective QUOTE shape, case and malformed quotation fixtures. |
| AC-6d-22 | Effective suppression and original syntax retained. |
| AC-6d-23 | Percent dominates quote/suppression/segment; independent suppressed-reader evidence. |
| AC-6d-24 | Computed/list/typed annotations remain unevaluated. |
| AC-6d-25 | Complex and qualified symbolic syntax retained for later analysis. |
| AC-6d-26 | Malformed error versus unsupported warning. |
| AC-6d-27 | Deterministic validation and malformed-head cascade avoidance. |
| AC-6d-28 | Independent sibling properties/declarations examined after ordinary errors. |
| AC-6d-29 | Prior-stage diagnostic identity and order, including same-span tie fixture. |
| AC-6d-30 | Negative, zero, under/exact/over allowance tests across all four dimensions. |
| AC-6d-31 | Exactly one terminal resource finding with first-excess location and no subsequent work. |
| AC-6d-32 | Fatal/incomplete evidence withholds downstream index. |
| AC-6d-33 | Immutable snapshots, defensive annotation copy and value equality. |
| AC-6d-34 | Shared/fresh pass repeatability and concurrent success/error/resource isolation. |
| AC-6d-35 | Independent seeded, whitespace/CRLF, suppression, reordering, include and count invariants. |
| AC-6d-36 | Default property, expression and diagnostic ceilings; 10,000 repeated properties and wide/deep/suppressed expressions. |
| AC-6d-37 | No symbolic resolution, runtime evaluation, interpretation or world construction. |
| AC-6d-38 | No new dependency, feature flag, runtime coupling or existing POM change. |
| AC-6d-39 | **Developer verified:** ordinary Java 25 Maven build at `a19e3bd6`: 5,010 tests run, 4,990 passed, 0 failures, 0 errors, 20 established capability-based skips; BUILD SUCCESS. |
| AC-6d-40 | Design, implementation, scope, acceptance and verification documented here and F-012 requirements. |

### Test and verification evidence

Eight synthetic test classes and one fixture helper add **270**
ordinary parameterized or standalone invocations:

| Class | Invocations |
| --- | ---: |
| PropertyShapeTest | 25 |
| ExpressionClassifierTest | 43 |
| PropertyRoleTest | 82 |
| DirectionalPropertyTest | 45 |
| PropertyContextTest | 29 |
| PropertyPassTest | 7 |
| PropertyResourceLimitTest | 34 |
| PropertyDeterminismTest | 5 |
| **Total** | **270** |

By test intent (normal shape/classification only versus expected exclusion,
review, error or limit; combined normal/negative evidence counted as mixed),
68 are positive-only, 158 negative-oriented, and 44 mixed. Warnings and
expected rejections are not failed tests. All fixtures are independently
authored; no historical source or game data was acquired or reconstructed.

Assistant validation: 308 pinned source-tooling production/test/resource,
POM and documentation inputs were matched to the approved branch's Git
blob SHA-1s. Two documentation inputs were refreshed from the pinned
head. Java 25.0.1 compiled source tooling and tests directly, using
existing Jackson API jars and the temporary JUnit-compatible
annotation/assertion reflection runner (**not the actual JUnit engine**).
The initial focused run passed 264/266; two expected-offset assertions
were wrong (matching declaration-head letters instead of operands).
Corrected independent expectations and added four focused tests for
same-span diagnostic identity, defensive copying and default eligibility.
Final focused run **270/270**, full compatibility run **5,010/5,010**,
zero failures/skips (Linux, 768 MiB heap). Exact Spring Boot 4.2.1 POM
unchanged. Both offline and ordinary Maven clean verify attempts failed
before compilation because the uncached parent could not be resolved;
the ordinary attempt reported Maven Central DNS failure. Actual Maven,
JUnit engine, packaging and historical semantic characterization are
not claimed. No temporary runner, stubs, reports or generated files
are committed.

**Developer verification (2026-12-27):** The developer reported ordinary
Maven verification at implementation commit `a19e3bd68feec13b6903d655310cf7f68714b336`:
**BUILD SUCCESS; 5,010 tests run, 4,990 passed, 0 failures, 0 errors,
20 established Windows capability-based skips.** This matches the expected
regression count and skip baseline. AC-6d-39 is satisfied; all 40 Task 6d
acceptance criteria are accepted and Task 6d is closed. Task 6e is ready
for design review. This documentation-only closeout does not change the
verified implementation or claim a new assistant Maven run or historical
semantic characterization.

## 14. Task 6e — Symbolic reference analysis (implemented and developer verified)

The developer approved the Task 6e design, coding/testing recommendations
and 28 acceptance criteria following the Task 6d closeout at
`d4e45df836b63cf89c5d72b76d12a9aebc8d6a64`. This increment is generic
static language tooling for independently authored source, not a
world-model extractor, interpreter or completed public analyzer. It
introduces five package-private components in the existing semantic package.

| Component | Responsibility |
| --- | --- |
| `ReferencePass` | Stateless accepted-input orchestration; invocation-local limits, binding evidence and diagnostics. |
| `ReferenceSites` | Identify reference positions from the completed property classifications and explicit symbolic expressions; stop on exhaustion. |
| `ReferenceBinder` | Bind a typed occurrence against the existing exact index; retain one disjoint immutable outcome. |
| `ReferencePassResult` | Immutable internal evidence, conservation, source order and index identity checks; no usable index on failure. |
| `ReferenceLimits` | Independent deterministic traversal, occurrence and new-finding allowances. |

### Reconciliation with the accepted contracts

The pass consumes a successful `PropertyPassResult` only; it preserves the
original accepted `ResolvedSource`, source/importer identity, declarations,
unaccepted candidate instances, property operand annotations and original
syntax nodes, index instance, and prior findings. The completed index covers
eligible declarations from the resolved entry-rooted source only. No
additional source acquisition, parsing, source mutation, runtime lookup,
index construction or historical source extraction occurs.

The agreed architectural outcome names are realized by the already approved
Task 6b types: `ResolvedReference`, `UnresolvedReference`,
`AmbiguousReference` and `ReviewRequiredReference`. They are not four new
symbols or a second hierarchy. `ReferenceAnalysis` pairs a `SymbolReference`
(lookup domain, exact optional symbol name, original semantic expression
and provenance) with one outcome. Source path, top-level expression index
and precise span preserve occurrence identity and its containing declaration;
repetition is not deduplicated. Case-sensitive matching and the six domains
in §4 remain authoritative, including the shared ROOM/OBJECT ENTITY domain.
No case folding, namespace rewriting, additional room/object subtype
filter, or fallback to a different domain is performed.

### Restricted reference positions

Identify references from the roles and direct annotations of Task 6d,
not from arbitrary symbol-shaped syntax. The following table is an explicit
restricted analysis convention, not a compiler-equivalence or runtime type
assertion. Positions are zero-based within the effective operand sequence
(role-specific markers and suppressed children are not extra references).

| Classified role | Reference position and domain |
| --- | --- |
| NUMERIC | Single non-integer operand, CONSTANT. Integer is literal, not a reference. |
| ACTION | Single operand, ROUTINE; omit the site for a SUPPORTED exact integer literal `0` (Task 6f.1). |
| CONTAINMENT | Single operand, ENTITY. |
| DECLARED_DEFAULT | Exact property head, PROPERTY_DEFAULT; explicit direct comma/global-value operands, VARIABLE. Other value forms do not establish domains. |
| UNKNOWN | Explicit direct comma/global-value operands retain VARIABLE review evidence, without binding or inference from the unknown property's name. |
| DIRECT_DESTINATION | Head DIRECTION; operand 1 after exact TO, ENTITY. |
| CONDITIONAL_DESTINATION | Head DIRECTION; operand 1 after TO, ENTITY; operand 3 after IF, VARIABLE. This models a restricted named predicate reference, never its value, truth or execution. No general flag domain is added. |
| OBJECT_STATE_DESTINATION | Head DIRECTION; operand 1 after TO and operand 3 after IF, ENTITY. Neither IS nor OPEN denotes a declaration reference in this profile. |
| ROUTINE_DIRECTION | Head DIRECTION; operand 1 after PER, ROUTINE. |
| MESSAGE_DIRECTION | Head DIRECTION; message remains literal. |
| DIRECTIONAL | Head DIRECTION review evidence; if no approved pattern, no speculative operand lookup. |
| DESCRIPTION, FLAGS, VOCABULARY | No inferred declaration references. |

Only legal reference positions in a SUPPORTED property can ordinarily bind.
A recognized position within a REVIEW_REQUIRED property is kept as review
evidence, even if its local spelling is simple: a reader-dependent or
otherwise unsupported context may alter its interpretation. This is a
deliberately conservative property-wide restriction. An unregistered
directional-looking IN property retains review evidence without asserting
direction membership. The prior role rules still govern registered IN
versus containment, conflicts with fixed roles, and ordinary invalid-shape
rejection. No binding of malformed or inactive declarations occurs.

A normal role-defined operand expects bare symbolic identifier syntax.
An explicit direct global-value occurrence requires the existing GLOBAL_VALUE
annotation and exact ordinary symbol operand. Computed, typed, quoted,
complex prefix operands, qualified/escaped spelling, and unsupported
contexts in an otherwise identifiable reference position retain their
whole original annotation as `ReviewRequiredReference`. A review value
cannot acquire a fabricated synthetic name or target. A local-value
annotation has no approved standalone lookup domain; it remains prior
annotation evidence unless occupying a known reference position, in
which case the expected reference is review-required. Unsupported
arbitrary nested/quoted/list syntax does not generate speculative
descendant reference occurrences. Routine bodies, declaration initializers
and other non-property syntax remain original AST evidence, not new
recursive annotations. Head references are restricted to approved
direction/default roles; ordinary property heads, marker tokens, strings,
flag/vocabulary data, and declaration identifiers are not reference sites.

### Binding, diagnostics and resource protection

For each recognized occurrence in discovery document and original
source-local declaration, property and operand order:

1. Admit the occurrence under the independent reference allowance.
2. Construct a provenance-bearing `SymbolReference` from the direct
   annotation (or an annotation of the original eligible property head).
3. If the context, representation or identifier is unsupported, retain
   review evidence without lookup.
4. Otherwise perform exactly one lookup by the approved exact
   `SymbolKey` in the completed index. Zero candidates are unresolved,
   one is resolved by original symbol instance, two or more are
   ambiguous by the **same immutable candidate-group instance**.
5. Retain the outcome. Emit one location-bearing UNRESOLVED_REFERENCE,
   AMBIGUOUS_REFERENCE or UNSUPPORTED_REFERENCE warning for nonresolved
   outcomes. Candidate count is included for ambiguity; full candidate
   data and exact spelling remain in the reference and index rather than
   copying large lists into diagnostic strings. Earlier-stage findings
   retain identity and precede new findings at an equal span.

Self-reference, cycles, forward/backward references and cross-document
references require no target traversal, recursion, second evaluation
pass, or precedence based on the location of declarations. An incompatible
lookup domain cannot supply a target even if its exact name matches.
Unresolved and review-required are distinct limitations of the profile,
not proof of an error in the original language or runtime behavior.

| Allowance | Default | Accounting |
| --- | ---: | --- |
| Traversal units | 1,049,600 | Accepted declaration span length for each declaration with classified properties; no charge when no properties are present. |
| Reference occurrences | 98,304 | At most one admitted occurrence per classified property head or direct operand (32,768 + 65,536 from the preceding defaults). |
| New ordinary diagnostics | 32,768 | Each new reference finding; excludes prior-stage findings. |

Each allowance is nonnegative; exact exhaustion is permitted. The first
attempted excess produces exactly one terminal SEMANTIC_RESOURCE_LIMIT_EXCEEDED
error at the excess declaration, occurrence, or attempted diagnostic span,
respectively. An over-budget occurrence is not admitted; if the diagnostic
budget is exhausted after binding, the admitted outcome remains internal
evidence. Processing stops immediately with earlier findings and admitted
occurrences retained, but the usable index is withheld. Completed evidence
enforces occurrence-count conservation, strict document/source order,
original top-level expression span consistency and original indexed target
or candidate-group identity. No partial public model is exposed. Overall
cross-pass acceptance and public orchestration remain Task 6f.

The traversal and occurrence admissions are bounded by the accepted
property output and the stage allowances. Expected work is linear in
admitted property spans/occurrences and name lengths, with expected
constant-time index lookups, plus O(k log k) canonical diagnostic sorting
for k findings. Large duplicate groups are not repeatedly scanned,
copied, or formatted per reference. The 10,000-candidate/10,000-reference
synthetic stress test asserts shared group identity, not a wall-clock or
heap-size performance guarantee.

### Task 6e acceptance criteria and implementation evidence

| ID | Approved criterion / current evidence |
| --- | --- |
| AC-6e-01 | Contextual reference discovery from accepted classifications. |
| AC-6e-02 | No ordinary reference inference for operators, literals, declaration names, or unmodeled property/data names. Direction/default heads are explicit typed exceptions. |
| AC-6e-03 | Supported direct reference slots preserve their annotations; unsupported nested representations remain whole review evidence, not speculative nested bindings. |
| AC-6e-04 | Reuse completed Task 6c index by identity. |
| AC-6e-05 | Exact case-sensitive approved domains; explicit role-position table. |
| AC-6e-06 | Forward and backward binding synthetic cases. |
| AC-6e-07 | Cross-document binding through existing resolved discovery order. |
| AC-6e-08 | Repeated/shared include, unused inventory, incompatible domain, independent input isolation. |
| AC-6e-09 | Self and cyclic reference cases; no target traversal. |
| AC-6e-10 | Exactly one indexed symbol instance for unique resolution. |
| AC-6e-11 | Explicit unresolved outcome and source-located warning. |
| AC-6e-12 | Complete shared ambiguity group in original encounter order, no selected winner. |
| AC-6e-13 | Explicit review outcome for identifiable unsupported contexts/representations. |
| AC-6e-14 | No synthesized target, normalization or cross-domain fallback. |
| AC-6e-15 | Original node, containing expression, exact span and target provenance retained. |
| AC-6e-16 | Distinct repeated occurrences and independent conservation. |
| AC-6e-17 | Immutable internal result and existing completed-model contract exercised. |
| AC-6e-18 | Deterministic reference/candidate order and canonical diagnostic ordering, including same-span ties. |
| AC-6e-19 | Preceding artifacts and finding identities retained, no modification or reacquisition. |
| AC-6e-20 | Shared/fresh and concurrent success, unresolved and exhausted invocation isolation. |
| AC-6e-21 | No evaluation, runtime condition inference or execution. |
| AC-6e-22 | No dependencies, feature flags or runtime graph infrastructure. |
| AC-6e-23 | Restricted static contract above; resource and diagnostic limits, no public analyzer or historical source extraction. |
| AC-6e-24 | 120 new focused synthetic invocations passed local compatibility execution. |
| AC-6e-25 | Seed-42, reordering, case, whitespace, suppression, candidate add/remove, rename and independent-input metamorphic cases passed. |
| AC-6e-26 | Synthetic characterization of binding outcomes and lookup domains only; representative historical metadata characterization remains deferred to 6f, not performed or claimed. |
| AC-6e-27 | Local compatibility regression passed 5,130/5,130; developer verified ordinary Maven regression: 5,130 tests reported, zero failures/errors, 20 established skips. |
| AC-6e-28 | **Developer verified:** ordinary Maven build succeeded at the Task 6e implementation revision; 5,130 reported tests, 0 failures, 0 errors, 20 established skips. |

### Test and verification evidence

Four independently authored synthetic test classes and one fixture helper add
**120** ordinary parameterized or standalone invocations.

| Class | Invocations |
| --- | ---: |
| ReferenceRoleTest | 63 |
| ReferenceResolutionTest | 15 |
| ReferenceDeterminismTest | 17 |
| ReferenceResourceLimitTest | 25 |
| **Total** | **120** |

They exercise the real source verification, lexer, parser, deterministic
include, declaration and property passes before reference analysis. No
historical game source, narrative, geography or assets were acquired or
reconstructed. The targeted historical metadata characterization proposed
in design is not an executed Task 6e result. All evidence here is synthetic
or existing ordinary tooling regression.

Assistant validation matched 325 pinned source-tooling, test/resource, POM
and documentation inputs with their Git blob SHA-1s, including the
supplementary manifest schema needed by a regression fixture. Java 25.0.1
compiled the source tooling and tests directly with cached Jackson API
jars and a temporary JUnit-compatible reflection runner (**not the actual
JUnit engine**). The initial broader run of 5,127 invocations had one
failure because the supplementary schema had not been copied to the
workspace; the schema was fetched and independently SHA-verified, and
three model/diagnostic consistency tests were added. Final compatibility
run **5,130/5,130 passed**, zero failures/skips, including all 120 new
invocations (Linux, 768 MiB heap). Ordinary and offline Maven clean verify
attempts both failed before compilation: unavailable cached Spring Boot
4.2.1 parent and, in ordinary mode, Maven Central DNS resolution failure.
The exact POM remains unchanged; no actual Maven, JUnit engine, packaging
or profile execution is claimed. No temporary runner, stubs, reports or
generated files are committed.

**Developer verification (2026-12-28):** The developer reported a successful
ordinary Maven build at the Task 6e implementation revision
`e5300cd1763ae2ce63f173bc0950cbf22da26c39`: **5,130 tests run, 0 failures, 0 errors,
20 skips (5,110 passed)**. The report exactly matches the expected
regression count and established skip baseline. AC-6e-27 and AC-6e-28 are
satisfied. Task 6e is accepted and closed for the restricted synthetic
language-tooling scope; the historical metadata characterization component
of AC-6e-26 remains explicitly deferred to Task 6f. No new assistant
Maven run, packaging audit or historical characterization is claimed.
This documentation-only closeout does not change the verified implementation.
Full semantic integration and final acceptance remain Task 6f.

## 15. Task 6f — Integration and final acceptance (implemented, pending developer verification)

Developer approved the unified facade, fixed pass order, invocation-local
state, aggregate accounting, canonical diagnostic aggregation, source/model
invariants, synthetic integration and metamorphic coverage, and metadata-only
historical characterization on 2026-12-28, following the Task 6e closeout at
`99910e6e6ead52f8391f0d2a2b1245b2903c5dec`.

### 15.1 Public boundary and lifecycle

`StaticSemanticAnalyzer.analyze(ResolvedSource)` (or its explicit
`SemanticAnalysisLimits` overload) is the sole public orchestration
boundary. The package-private component entry points remain independent
for testing. There is no configurable pass order, framework, execution
engine or filesystem/network access. Declaration recognition must establish
an error-free complete symbol index before classification; classification
must be error-free and complete before binding. The reference pass must
complete before assembly of the existing `SemanticModel` and
`SemanticAnalysisResult.Success`. Every unsuccessful pass produces
`SemanticAnalysisResult.Failure` with the original `ResolvedSource` and
accumulated findings, never an authoritative partial model or index.
Warnings (including unsupported, unresolved and ambiguous occurrences) do
not block subsequent passes. Fatal shape findings allow independent siblings
within the current pass to be inspected, but no dependent pass runs.
Unexpected programming/invariant failures remain explicit.

All sessions and the aggregate `SemanticBudget` are invocation-local.
The facade does not reparse, resolve includes, walk the AST again for
assembly, or implement additional language rules. Existing model and
pass-result constructors enforce provenance, ordering, occurrence
conservation, indexed-symbol consistency, property ownership, complete
classification, and binding consistency. The complete pipeline preserves
original nodes, source/importer identity, warnings, repeated properties,
unaccepted candidates and shared ambiguity groups. Diagnostic publication
uses the existing comparator: path, start offset, end offset, stage
precedence, stable emission order for remaining ties; no deduplication.
Previously accepted diagnostics are carried through the passes once.
All current lexical, syntactic and include findings prevent accepted input;
the combined diagnostic contract still retains prior diagnostics.

### 15.2 Budget reconciliation

Existing local allowances are unchanged, now exposed as public immutable
configuration records so callers can supply an explicit analysis policy.
The facade owns two additional shared ceilings.

| Allowance | Declaration | Property | Reference | Aggregate default |
| --- | ---: | ---: | ---: | ---: |
| Traversal units | 1,049,600 | 1,049,600 | 1,049,600 | 3,148,800 |
| Candidates / properties / references | 32,768 | 32,768 | 98,304 | Not combined |
| Declared symbols / annotated expressions | 65,536 | 65,536 | N/A | Not combined |
| New ordinary semantic findings | 32,768 | 32,768 | 32,768 | 32,768 |

The aggregate traversal charge uses exactly the same units and admission
sites as the existing local traversal contracts: a document span length + 1
for recognition, eligible declaration span length for classification, and
property-bearing declaration span length for references. A span visited in
multiple passes costs units each time. No speculative weighted sum,
wall-clock limit, additional source scan, or new parser nesting limit is
introduced. The default aggregate traversal cap equals the three local
defaults combined; callers may set a lower aggregate cap. The diagnostic
allowance counts newly emitted semantic findings once at the emission site,
not cumulative result copies or prior lexical/syntax/include findings.
The first exhausted local or aggregate allowance terminates the appropriate
pass, with local precedence when both limits are exceeded simultaneously.
The terminal `SEMANTIC_RESOURCE_LIMIT_EXCEEDED` finding is reserved outside
the ordinary diagnostic allowances. Zero is valid and exact-limit admission
succeeds. No subsequent pass runs after exhaustion. No shared mutable global
state survives the invocation.

### 15.3 Metadata characterization and regression

New opt-in Maven profile `semantic-corpus` executes `SemanticCorpusIT`
against an explicitly supplied local, byte-verified source inventory.
It does not fetch, alter or copy source. The existing reviewed release
119 / serial 880429 manifest is the default; an external manifest requires
its independently reviewed canonical JSON and SHA-256. No independently
reviewed manifests for the other two requested corpora are currently
committed and no historical checkouts were available in this execution
environment. These remain acceptance prerequisites, not inferred from source
or generated automatically.

The test characterizes include and semantic outcomes independently, executes
twice, compares deterministic report bytes, verifies the original inventory
again, and atomically publishes
`target/semantic-corpus-results/semantic-report.json`. Any stale report is
removed before prerequisites. A rejected include or semantic pass produces
a location-bearing metadata-only rejection report and the explicit profile
fails rather than falsely reporting successful semantic acceptance.
Prerequisite rejection produces no report. Baseline mismatch also fails.
An initial complete characterization without a reviewed baseline is an
observation, not final historical acceptance.

The report includes manifest fingerprint, importer identity, completion
status, aggregate classification and reference counts by category and
domain, diagnostic codes/severity/locations, and an occurrence-metadata
SHA-256 incorporating provenance, classification, index membership and
binding dispositions/target identities. This fingerprint is non-reconstructive:
no source spelling, literal, AST, diagnostic message, symbol names,
individual relationships, or detailed game-specific content are serialized.
Groups are fingerprinted once and ambiguous references use group ordinals,
avoiding per-reference group expansion. A synthetic regression verifies
that changing a binding with unchanged aggregate counts changes the
fingerprint. The baseline SHA-256 excludes importer identity so a reviewed
metadata baseline remains comparable across importer revisions. The report
itself includes importer identity; output is UTF-8 with explicit LF.

After verifying the ordinary build, run (PowerShell; use an authorized
local source root and current clean importer revision):

```powershell
$revision = git rev-parse HEAD
.\mvnw.cmd clean verify -Psemantic-corpus "-Dzork.source.root=C:\path\to\verified-source" "-Dzork.importer.revision=$revision"
```

The command above now performs strict verification by default; see §18
for the explicitly approved baseline and revised execution procedure. For
investigations, explicitly add `"-Dzork.semantic.mode=characterize"`.
Preserve and review the metadata report externally before the next clean
build. An optional `"-Dzork.semantic.baseline.sha256=<reviewed-baseline-sha256>"`
compares a characterization with a separately supplied digest; it never
overrides the committed baseline in verification mode. To characterize a
different independently reviewed inventory, also add
`"-Dzork.semantic.manifest=<canonical-manifest-path>"` and
`"-Dzork.semantic.manifest.sha256=<independently-reviewed-sha256>"`.
No baseline is auto-approved. Reconcile rejected input and findings with
the approved restricted language profile before closure.

### 15.4 Acceptance criteria (approved Task 6f review)

| ID | Disposition |
| --- | --- |
| AC-6f-01 | Implemented public stateless facade. |
| AC-6f-02 | Fixed declaration/classification/reference dependency order. |
| AC-6f-03 | Synthetic full-pipeline reconciliation with existing passes and complete compatibility regression. |
| AC-6f-04 | Repeated, independent and concurrent synthetic success/failure isolation. |
| AC-6f-05 | All component allowance contracts preserved; facade boundary coverage. |
| AC-6f-06 | Aggregate traversal and diagnostic admission, exact boundary and default shared-ceiling tests pass. |
| AC-6f-07 | Canonical diagnostic order, same-span finding conservation, prior-stage contract retained. |
| AC-6f-08 | Fatal declaration/property short-circuit and recoverable reference findings tested. |
| AC-6f-09 | Existing immutable model invariants and occurrence conservation exercised end to end. |
| AC-6f-10 | Forward, backward and cross-document reference tests pass; repeated includes do not duplicate analysis. |
| AC-6f-11 | Ambiguous, unresolved, and review-required outcomes preserved and characterized. |
| AC-6f-12 | Repeated, relocated and concurrent analyses compared; fresh budget after failure. |
| AC-6f-13 | Seed-42 synthetic conservation, suppression, case/domain, whitespace/CRLF, independent additions, and candidate addition/removal regressions. |
| AC-6f-14 | **Original criterion:** historical executions for all three approved/pinned inventories. **Developer-approved scope amendment (§19):** satisfied for the complete pinned release 119 inventory; release 63 and release 25 obligations transferred to mandatory gates AC-6f-14-II and AC-6f-14-III, not satisfied or waived. |
| AC-6f-15 | Satisfied within the amended release 119 scope: historical metadata and all diagnostics reconciled in §16–18. Remaining inventory-specific reconciliation belongs to the deferred gates. |
| AC-6f-16 | Satisfied within the amended release 119 scope: strict reviewed baseline comparison verified (§18); independently reviewed baselines for the other two inventories remain required by the deferred gates. |
| AC-6f-17 | No runtime evaluation, world-model construction, game-specific extraction or new production dependencies. |
| AC-6f-18 | Developer verified ordinary Maven regression: 5,177 reported, 5,157 passed, 20 established skips, zero failures/errors. |
| AC-6f-19 | **Developer verified:** successful ordinary Maven build at the Task 6f implementation revision; 5,177 reported, 0 failures/errors, 20 established skips. |
| AC-6f-20 | Satisfied for the developer-approved restricted release 119 scope: synthetic integration, developer Maven regression and reviewed historical metadata baseline verified (§18–19). No other historical inventory certified. |

### 15.5 Verification evidence

The source-tooling snapshot (331 source/test/resource blobs) was verified
against the exact GitHub feature-branch tree preceding implementation.
Java 25.0.1 compiled the source tooling and tests directly using cached
Jackson API jars and the previous temporary JUnit-compatible
annotation/assertion reflection runner (not the actual JUnit engine).
Three new ordinary synthetic test classes add **47** invocations:
16 unified analyzer, 25 budget and 6 characterization/report tests.
Focused tests **47/47**, full compatibility regression **5,177/5,177**,
zero failures/skips in this Linux environment. Synthetic profile method
smoke execution produced identical report bytes and baseline digest on
repeat, rejected a mismatched baseline, and removed stale output after a
missing-root failure. That method smoke test is not actual Maven/Surefire
profile execution. No temporary stubs, reports, or generated source are
included in the implementation.

Actual Java 25 Maven offline `clean verify` stopped before compilation:
the Spring Boot 4.2.1 parent is absent from the local repository; external
Maven Central access is unavailable. The POM adds the opt-in test profile
only, with no dependency or ordinary lifecycle change.

**Developer verification (2026-12-28):** The developer reported a successful
ordinary Maven build at Task 6f implementation revision
`5772d023fef228fd5b4dd4b785739c557b27e72d`: **5,177 tests run, 0 failures,
0 errors, 20 established skips (5,157 passed)**. This exactly matches the
expected regression and skip baseline. AC-6f-18 and AC-6f-19 are satisfied.
This documentation-only update does not change the verified implementation
or claim a new assistant Maven run or historical profile execution. At this initial implementation checkpoint, parent Task 6 and Task 6f
remained open pending historical metadata characterization,
reconciliation and reviewed baselines (AC-6f-14 through AC-6f-16 and
AC-6f-20). The subsequent release 119 evidence and approved scope
disposition in §16–19 supersede that pending status. No compiler-equivalence
claim is made.


## 16. Task 6f.1 — Historical semantic contract reconciliation

Developer-approved recommendations R-01 through R-05 and AC-6f.1-01
through AC-6f.1-28. The initial historical report at importer revision
`0cdb8cefa24e174fc0217acdf4702421fe151646` returned SEMANTIC_REJECTED:
10 inventory/resolved documents, nine include occurrences, no unreferenced
files, 244 semantic diagnostics (243 warnings and one error). All diagnostic
locations were reconciled with the reviewed source inventory by category.
No game-specific source expressions, identifiers, narrative, level data,
or binding relationships are reproduced in this documentation.

| Finding | Count | Approved disposition |
| --- | ---: | --- |
| Unknown property role | 236 | Review required; unchanged restricted vocabulary |
| Escaped vocabulary operand | 1 | Review required; no identifier decoding |
| Duplicate declarations | 2 | Preserve all candidates; no redefinition evaluation |
| Unsupported nested/reader contexts | 4 | Preserve review evidence; no promotion or evaluation |
| Invalid ACTION operand | 1 | Amend exact operand grammar below |

### 16.1 Restricted amendment

A single `ACTION` operand may be an eligible bare routine symbol or the
exact INTEGER token with lexeme `0`. Preserve the literal annotation and
provenance; do not convert numeric spellings or assign runtime meaning.
Other integer spellings (including `00` and `-0`) and string literals
remain invalid. Lexical symbols remain subject to the existing identifier
contract; this does not add a new numeric syntax. Arity, suppression,
reader precedence, direction-conflict detection and all other roles remain
unchanged.

`PropertyClassifier.isNonReferenceActionOperand` is the shared exact
literal predicate. `ReferenceSites` skips the operand only when its ACTION
classification is SUPPORTED and the predicate is true. Review-required
contexts retain their existing binding-review evidence. There is no
new expression kind, symbol domain, role, resource rule, dependency or
runtime evaluation. A genuine fatal property error still prevents binding
and publication of a semantic model.

### 16.2 Regression and acceptance

| Approved criteria | Implementation / verification status |
| --- | --- |
| AC-6f.1-01 | Read-only reconciliation accounted for 244/244 diagnostic records. |
| AC-6f.1-02–09 | Contract amended; exact integer literal, noncanonical integers, string, arity, reader/quote regression cases and provenance assertions added. Execution pending. |
| AC-6f.1-10–17 | Shared predicate, reference-site exclusion only for supported zero, mixed binding outcomes, independent accounting, resource boundary, repeatability and review-context tests; existing fatal and isolation tests retained. Execution pending. |
| AC-6f.1-18–25 | Historical recharacterization, reconciliation of newly observable reference findings, reproducibility and independently reviewed successful baseline pending developer verification. No historical manifest or corpus edit. |
| AC-6f.1-26 | Ordinary Java 25 Maven verification pending: this workspace has only Java 21 runtime, no javac, no Maven and no cached dependencies. |
| AC-6f.1-27 | Change confined to generic static tooling, synthetic tests and documentation. No dependency, runtime, game-content or engine change. |
| AC-6f.1-28 | This reconciliation record is present; successful semantic baseline remains pending. |

Added 9 parameterized invocations in PropertyRoleTest and 8 invocations in
StaticSemanticAnalyzerTest (17 total; projected ordinary count 5,194,
including the existing 20 platform-dependent skips). No execution or
successful compilation is claimed. The rejected report established repeatable
rejection and unchanged local source through the existing harness; it did not
run the reference pass, and its digest is not an accepted successful baseline.
After ordinary regression, rerun the opt-in semantic-corpus profile using
the reviewed local inventory and current importer revision. The 243 existing
warnings should remain traceable; further reference diagnostics may appear.
Do not pin a successful digest until review and repeated verification.


## 17. Task 6f — Reference diagnostic reconciliation (2026-12-28)

Developer-approved review-first increment (AC-01 through AC-15 of the
reference diagnostic reconciliation review). No implementation amendment
is indicated. This section supersedes the pending-verification statements
in §16.2 for the reported regression and historical recharacterization;
it does not accept the historical baseline.

### 17.1 Evidence and provenance

- Historical source revision `97b7b3d68c075dd9af7da499c3e9690ada3471fd`;
  reviewed manifest SHA-256
  `63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33`.
  Characterizing importer revision
  `94272ab44f89fe0027f5c8ec3670142484e9f98f`, version 1.0.0.
  The feature branch matched this revision before this documentation edit.
- Developer-reported ordinary Maven regression: **5,194 tests run, zero
  failures/errors, 20 established skips (5,174 passed)**. Supplied actual
  Java 25 Surefire TXT/XML for the opt-in SemanticCorpusIT: **1 test,
  zero failures/errors/skips**. The harness compares repeated report bytes
  and verifies the original source snapshot again before publication.
  No new assistant Maven run is claimed.
- Supplied report status COMPLETE: 10 inventory/resolved documents, nine
  include occurrences, zero unreferenced files; 947 declarations, 959
  indexed occurrences, 957 distinct keys, 1,795 properties, 2,856
  expressions. All 959 symbols have ordinary eligibility. Two keys have
  multiple occurrences; 1,071 references: 1,069 resolved, two ambiguous
  (VARIABLE), zero unresolved and zero review-required.
- Independently read and counted all 245 unique diagnostic code/path/span
  records, in canonical path/start/end order, all SEMANTIC WARNING:
  237 unsupported property forms, four unsupported declaration contexts,
  two duplicate declarations and two ambiguous references. The other
  241 warnings are reserved for baseline acceptance.
- Candidate occurrence metadata SHA-256:
  `34f335a6b2766b541c5591fcfdd502398ebf43d29edf4c8207e784c869a8ceeb`.
  Candidate baseline SHA-256:
  `601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33`.
  Independently recalculated the baseline digest from the supplied LF
  report by excluding the importer identity and baseline-digest fields
  while retaining field order and final LF. It matches. This verifies
  reported metadata consistency, not correctness of an evaluated language
  model. A second occurrence fingerprint was not independently generated.

### 17.2 Per-finding source evidence and dispositions

Read-only cross-check against the pinned Git blobs: all four reported
half-open offsets, lines, columns and exact identifier spellings match.
Full decoded LF blob positions were used, rather than range-only displays
which can shift line numbers. Relevant blob identities:

| Path | Git blob |
| --- | --- |
| 1actions.zil | `9c0f3fc86f736f479e089d2f06747189c284eab2` |
| gverbs.zil | `309103ac9f351b4d0e3abdd3ad4b24bd8a470ada` |
| 1dungeon.zil | `7486f21e3e37b14d646fed350b643ad794fa4e60` |
| Entry point zork1.zil | `6d0a7f249d9f5788c162599966c949027a767899` |

Both duplicate keys are ordinary GLOBAL declarations in VARIABLE. Each
has exactly two eligible declaration occurrences. One pair has distinct
initializer representations; the other has matching explicit empty-form
initializers (not missing operands). The root's nine include directives
corroborate the relative first-discovery order: 1dungeon.zil before
gverbs.zil before 1actions.zil. This is not an evaluated inclusion stream.

| Duplicate review group | First encountered identifier span | Additional identifier span |
| --- | --- | --- |
| Distinct initializer representations | `gverbs.zil:1886:9` [52141,52146) | `1actions.zil:969:9` [29811,29816) |
| Matching explicit empty-form initializers | `1dungeon.zil:1234:9` [28536,28544) | `gverbs.zil:1849:9` [51343,51351) |

Both ambiguous sites are supported named VARIABLE occurrences at the
direct IF operand position of the restricted role contract; exact
spelling equality was checked for both and there are two eligible
candidates for each. Occurrence identities are recorded using source
locations and domain, not reproducing historical identifier spellings,
initializer expressions or individual reference-to-target relationships.
Candidate completeness is supported by source evidence, report counts
and the reviewed implementation; the report itself does not expose
historical model objects for inspection.

| Finding | Span (UTF-16, half-open) | Domain | Disposition |
| --- | --- | --- | --- |
| DUPLICATE_DECLARATION, `1actions.zil:969:9` | [29811,29816) | VARIABLE | EXPECTED — distinct occurrences retained |
| AMBIGUOUS_REFERENCE, `1dungeon.zil:1248:30` | [28924,28932) | VARIABLE | EXPECTED — two eligible declarations |
| AMBIGUOUS_REFERENCE, `1dungeon.zil:1249:30` | [28963,28971) | VARIABLE | EXPECTED — independent reference occurrence |
| DUPLICATE_DECLARATION, `gverbs.zil:1849:9` | [51343,51351) | VARIABLE | EXPECTED — equal initializer representation does not coalesce occurrences |

### 17.3 Historical compiler evaluation is a separate concern

The previously pinned
[early ZILCH GLOBAL implementation (lines 271–277)](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L271-L277),
blob `0be0b2a13e5dcd33da67cce280fcc6e94531f4b1`, removes a same-name
constant from the compiler constant oblist, looks up an existing name
in its variable oblist or inserts it if absent, and assigns an evaluated
initializer using SETG. This is evidence that repeated declarations
can assign an existing compiler symbol/value in that early implementation,
not proof of exact 1988 release-era compiler behavior, any resulting final
value, or source-to-binary equivalence. No historical compiler was run.

The finding is consistent with §4 and the approved reference-pass
contract: declaration occurrence identity is distinct from evaluated
symbol/value identity; redefinition, general namespace interpretation
and evaluation are expressly deferred. The warnings are EXPECTED static
evidence, not claims about diagnostics emitted by a historical compiler.
Historical evaluation is DEFERRED outside the current profile. No
contract gap or implementation defect is indicated. Neither initializer
equality nor encounter order permits merging candidates or selecting a
winner. No change to the binding or warning policy is justified.

### 17.4 Existing invariants and regression coverage

Reviewed existing implementation and synthetic tests at the characterizing
revision; the immutable index groups by exact name and domain, not
initializer; the binder retains the full group for multiple candidates.
Existing generic coverage suffices for this review; no new production code
or tests are introduced.

| Concern | Existing evidence |
| --- | --- |
| Duplicate retention within/across documents; domain and occurrence identity | DeclarationPassTest, SymbolIndexBuilderTest, IndexReferenceTest, ReferenceResolutionTest.crossDocumentOrderIncludesRepeatedAndSharedEdgesOnlyOnce |
| Identical and differing initializer representations do not cause merges | DeclarationDeterminismTest (seed-42 GLOBAL multiplicities), ReferenceResolutionTest.directionAndDefaultDuplicatesRetainExactIndexedGroup; SymbolIndexBuilder never examines initializer values |
| Candidate add/remove, exact case/domain and conditional VARIABLE role | ReferenceDeterminismTest.addingAndRemovingEligibleCandidatesChangesExactlyTheDisposition, ReferenceResolutionTest.exactCaseAndDomainLookup, ReferenceRoleTest |
| Multiple references retained separately, full candidate group shared | StaticSemanticAnalyzerTest.largeAmbiguousGroupIsSharedThroughPublishedModel, ReferenceResolutionTest.separateOccurrencesShareTargetButNotProvenance |
| Reordering, deterministic findings, provenance conservation | DeclarationDeterminismTest, ReferenceDeterminismTest, StaticSemanticAnalyzerTest.sameSpanWarningsRetainAllThreeStagesAndStableOrder; actual SemanticCorpusIT repeatability |
| Binding-sensitive fingerprint even with unchanged aggregate counts | SemanticCorpusReportTest.stableOccurrenceFingerprintDetectsChangedBindingEvenWithUnchangedCounts; SemanticOccurrenceFingerprint incorporates group membership provenance and group ordinals |

### 17.5 Acceptance disposition

| Criteria | Result |
| --- | --- |
| AC-01–04 | Four findings reconciled, exact occurrence locations/domain, declaration-group metadata, initializer categories, include-relative order, compiler evidence and restricted scope reviewed; exact historical spellings cross-checked read-only and not exported under the existing metadata-only boundary. |
| AC-05–08 | Full candidate retention reviewed; four EXPECTED dispositions, no unapproved precedence/suppression and no identified correctable contract gap. Evaluation/redefinition remains expressly deferred. |
| AC-09–10 | Existing invariants and tests reviewed against the verified revision, report ordering and recomputed baseline digest verified. |
| AC-11–12 | The remaining 241 warnings are reserved for the separate baseline gate; no source-specific exceptions, warning suppression or implementation changes. |
| AC-13–14 | Conditional corrective-change regression/recharacterization not applicable; the existing actual developer regression and successful characterization are recorded. |
| AC-15 | Reviewed baseline acceptance remains an explicit separate gate. |

Reference diagnostic reconciliation is complete as a metadata-only review.
Do not mark the candidate digest reviewed or accepted yet. Next gate:
review the remaining 241 warnings (including their previously approved
§16 dispositions), explicitly approve the metadata digest and perform
the existing pinned baseline comparison before closing parent Task 6.


## 18. Task 6f — Reviewed baseline acceptance (2026-12-28)

Developer approved the seven recommendations and AC-6f-BA-01–27.
This increment promotes the previously reviewed metadata only, and adds
a strict regression gate. It does not evaluate ZIL, construct a game world,
or reproduce historical source text, identifiers, relationships or game assets.

### 18.1 Reviewed candidate and diagnostic accounting

The accepted canonical baseline is
`src/test/resources/zil/baseline/zork1-r119-880429-semantic.json`.
It contains 62,908 UTF-8/LF bytes, schema version 1. The supplied complete
report (63,143 bytes, SHA-256
`a8367c133dc30280eb384413d0a2aabc712f814d983cd46fd761a3fe3bac2ef7`)
was produced by importer 1.0.0 revision
`94272ab44f89fe0027f5c8ec3670142484e9f98f`; the documentation-only
reconciliation commit `c4c723d72c9f92616b853802eaa2238471797659`
was the implementation starting point. The baseline was obtained by
removing exactly the four report-only importer identity/digest lines,
without regenerating, reordering or reserializing the remaining bytes.

| Identity | SHA-256 |
| --- | --- |
| Canonical reviewed semantic baseline | `601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33` |
| Source manifest | `63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33` |
| Semantic occurrence metadata | `34f335a6b2766b541c5591fcfdd502398ebf43d29edf4c8207e784c869a8ceeb` |

The source manifest pins release 119, serial 880429 and revision
`97b7b3d68c075dd9af7da499c3e9690ada3471fd`. The baseline includes 86
aggregate counters, all 245 ordered diagnostic records and a non-reconstructive
fingerprint of occurrence metadata. Exact bytes were independently
authenticated against the developer-reviewed digest. All diagnostic records
have exactly the eight allowed location/classification fields, unique
records, semantic stage and warning severity. No source text is included.

Compared the initial SEMANTIC_REJECTED report from §16 with the COMPLETE
candidate as multisets of all diagnostic fields, not merely counts:
243 warnings unchanged, one INVALID_PROPERTY_DECLARATION error removed,
and two AMBIGUOUS_REFERENCE warnings added. Thus the 241 non-reference
warnings retain precisely the §16 approved dispositions (236 unknown
property roles, one escaped vocabulary operand, four unsupported contexts).
No warning was suppressed or silently reclassified. The two duplicate
declarations and two ambiguous references retain the §17 reviewed
dispositions and spans. Actual source was not reacquired or reanalyzed
in this increment.

| Inventory | Accepted |
| --- | ---: |
| Declarations / indexed occurrences / unique symbol keys | 947 / 959 / 957 |
| Ambiguous symbol keys | 2 |
| References / resolved / ambiguous / unresolved / review-required | 1,071 / 1,069 / 2 / 0 / 0 |
| Unsupported property / unsupported context | 237 / 4 |
| Duplicate declaration / ambiguous reference | 2 / 2 |
| Diagnostics / error severity | 245 / 0 |

### 18.2 Strict verification and explicit characterization

The existing opt-in `semantic-corpus` profile defaults to
`zork.semantic.mode=verify`. It authenticates the committed read-only
resource against the independently pinned SHA-256, authenticates the
reviewed source manifest, repeats analysis, confirms source immutability,
publishes the candidate report separately, and compares actual canonical
baseline bytes exactly. A missing/corrupt/incompatible accepted resource,
different manifest, wrong digest, unknown mode, incomplete result or
different semantic bytes fails; the exact-byte digest pin also rejects
schema changes and malformed JSON. An externally provided manifest is
allowed in verification only if it equals the independently reviewed
manifest. The optional legacy digest property cannot override the pin.
Neither mode has an update/promote operation.

To verify (PowerShell, using your existing authorized local source root):

```powershell
$revision = git rev-parse HEAD
.\mvnw.cmd clean verify -Psemantic-corpus "-Dzork.source.root=C:\path\to\verified-source" "-Dzork.importer.revision=$revision"
```

To explicitly characterize for investigation, add
`"-Dzork.semantic.mode=characterize"`. An independently reviewed
external manifest and its SHA-256 may be supplied as documented in §15.3;
a separately supplied baseline digest is optional in this mode only.
The generated report is still
`target/semantic-corpus-results/semantic-report.json`. Save it before
the next clean. A successful characterization is not acceptance.

Changes to a baseline require explicit contract/defect review, comparison
and reconciliation of all differences even if aggregate counts match,
updated independently reviewed source/occurrence/canonical metadata
identities where relevant, and verification in the ordinary and opt-in
lifecycles. Only then may the committed test resource and separate hash
pin be changed by a reviewed commit. The ordinary build does not depend
on an external checkout. The baseline is test-only; enforce LF in Git
so Windows checkout does not alter authenticated bytes.

### 18.3 Verification evidence and acceptance criteria

The 341 pinned source-tooling/test/fixture/schema blobs were recovered
from the verified branch snapshot (337 local exact blob matches and four
updated blobs fetched and hash checked). Java 25 direct compilation with
cached Jackson APIs and the existing temporary JUnit-compatible runner
passed **5,205/5,205** synthetic tests (zero failures/skips in this Linux
environment), including **11** new baseline tests and the six existing
report tests. This is a compatibility runner, not actual JUnit Platform;
its result does not establish Maven lifecycle or timeout enforcement.
Synthetic profile method smoke passed repeated report bytes, explicit
characterization, supplied digest mismatch, default verification rejecting
an alternate manifest, invalid mode rejection and stale-report removal.
Ordinary offline Maven `clean verify` could not resolve the uncached
Spring Boot 4.2.1 parent before compilation. No historical source root
was available in this workspace; no historical execution of the new
gate is claimed. Expected developer Maven count: 5,205, including the
20 previously accounted-for filesystem-capability skips.

| Criteria | Disposition |
| --- | --- |
| AC-6f-BA-01–06 | Exact reviewed candidate promoted; baseline, manifest, occurrence hashes, pinned source provenance and metadata-only fields verified. |
| AC-6f-BA-07–12 | Reviewed inventory, two ambiguous symbol keys, four reconciled reference findings and all 245 warnings conserved; no error or unresolved reference. |
| AC-6f-BA-13–19 | Strict byte comparison, equal-count binding mismatch, missing/corrupt/changed-schema resource, manifest pin, no overwrite or promotion, repeated comparison and mode validation tested. |
| AC-6f-BA-20–21 | Synthetic tests use only synthetic data/test resources; external corpus remains explicitly opt-in. |
| AC-6f-BA-22 | Developer Maven regression passed: 5,205 tests, zero failures/errors, 20 established skips. |
| AC-6f-BA-23 | Developer strict historical verification passed: COMPLETE, exact reviewed digest, one test, zero failures/errors/skips. |
| AC-6f-BA-24 | Developer confirmed exactly 20 established platform skips in ordinary regression. |
| AC-6f-BA-25–26 | Provenance, all diagnostic dispositions, verification commands and explicit evolution procedure documented. |
| AC-6f-BA-27 | Test tooling, test resources, opt-in profile, LF rules and documentation only; no unrelated change. |

### 18.4 Developer verification and disposition (2026-12-28)

The developer reported successful ordinary Maven regression for the reviewed
baseline implementation, commit `ccd1513e82e3e1798353edf1021c2cd2c13e884d`:
**5,205 tests run, zero failures, zero errors, 20 established platform
skips (5,185 passed)**. This confirms the projected test total and the
existing skip baseline.

The developer also supplied the Maven Surefire console results from the
explicit historical verification profile. `SemanticCorpusIT` reported:

```text
Semantic corpus VERIFY: COMPLETE; baseline SHA-256 601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The elapsed time for SemanticCorpusIT was 0.913 seconds. This is
developer-reported actual Maven execution evidence, not a new assistant
build or independently obtained local report. The strict verification
gate matched the exact committed canonical bytes and thereby the
approved manifest, occurrence fingerprint, counters and diagnostics,
as required by the test. No new source acquisition or analysis is
performed for this documentation-only closeout.

**Disposition:** All 27 AC-6f-BA criteria are satisfied for the
reviewed release 119 / serial 880429 inventory. The reviewed baseline
acceptance increment is verified and closed. At this checkpoint parent Task 6 acceptance remained pending because
original AC-6f-14 identified two additional historical inventories.
The developer-approved disposition and mandatory deferred gates are
recorded in §19; no acceptance of those inventories is implied.

## 19. Task 6 — Parent acceptance review (2026-12-28)

### 19.1 Review scope, decision and provenance

The developer approved Option B (explicitly defer certification of the
other two historical inventories) and the proposed AC-6-PA-01–13 review
criteria on 2026-12-28. The 28 original parent architecture criteria in
§8 are unchanged. The original integration criterion AC-6f-14 required
historical executions for all three pinned inventories. Its amendment
limits this increment to the complete, independently manifest-verified
release 119 / serial 880429 inventory; it does not assert that the original
three-inventory criterion was met. AC-6f-15, AC-6f-16 and AC-6f-20 apply
to the same amended scope. The remaining obligations are transferred,
not removed or satisfied.

The approved Task 6 contract is restricted, non-evaluating static
analysis. The original two-pass design in §2 was refined in the approved
6b–6f increments into three sequential passes (declarations, properties
and references). Classification separates source evidence from semantic
binding. The S-012 checklist's earlier extraction wording is clarified
to match this accepted boundary: retain original syntax and classify
declarations, properties, expressions and reference sites; do not
export game content, construct a game world or evaluate it. The original
parent architecture, contracts, implementation, tests, manifest and
reviewed baseline otherwise remain unchanged.

Reviewed the exact published feature-branch head
`cff46ad5e60a88ff78bdab58859ed929975ba51d` against the developer-verified
baseline implementation
`ccd1513e82e3e1798353edf1021c2cd2c13e884d`. GitHub comparison and both
complete recursive Git trees show 398 file blobs at each revision, no
additions or removals and only two differing blobs:
`docs/SEMANTIC_ANALYSIS.md` and `docs/requirements/F-012.md`.
All executable, test, POM, manifest and baseline blobs match exactly.
The reviewed baseline was independently decoded from its repository
blob and rehashed without reserialization: 62,908 bytes, no CR bytes,
SHA-256 `601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33`,
equal to §18's reviewed digest.

The developer's recorded ordinary Java 25 Maven evidence for the
verified implementation is 5,205 tests reported, 5,185 passed,
0 failures, 0 errors and 20 established filesystem-capability skips.
The skip policy predates Task 6: explicit test assumptions for unavailable
symlinks, case-sensitive storage, POSIX permission enforcement, FIFO
creation or a relative root on another volume ([Task 2c verification
contract](SOURCE_VERIFICATION.md)).
The unchanged skip count is consistent with that established baseline;
this review does not independently identify individual skipped invocations
from a fresh Surefire report. The separate developer-reported
`SemanticCorpusIT` strict verification passed (1 test, no failures,
errors or skips), status COMPLETE and exact reviewed digest (§18.4).
All 245 warnings are accounted for; zero error severity. This is existing
developer execution evidence, not a new assistant Maven run.

### 19.2 Traceability of all original parent acceptance criteria

The following individually maps the original §8 criteria to the accepted
implementation/test evidence and developer-verified regression. Test
class/method names were cross-checked on the reviewed branch for the
facade, pass/model, budget, determinism and baseline tests. The source
artifact and package boundaries are those approved in §2 and §11–15.
This review identifies no unsatisfied original parent architecture
criterion within the restricted contract; it is not a new execution or
a claim of compiler-equivalent or trilogy-wide semantics.

| Criterion | Evidence / disposition |
| --- | --- |
| AC-6-01 | Satisfied — §11, §12 and §15; `StaticSemanticAnalyzer.analyze(ResolvedSource, SemanticAnalysisLimits)` consumes accepted source directly; empty and full-pipeline tests. |
| AC-6-02 | Satisfied — AC-6b-07–12, AC-6c-06, AC-6d-05, AC-6e-15; `SemanticModelTest.emptyModelRetainsAcceptedSourceAndIdentities` and full-pipeline identity tests. |
| AC-6-03 | Satisfied — AC-6b-34, AC-6c-01, AC-6d-03, AC-6e-19; facade delegates only to in-memory passes; deletion-after-resolution and classification tests establish no reacquisition. The separate opt-in test harness is outside the analyzer boundary. |
| AC-6-04 | Satisfied — AC-6c-06, AC-6d-03/05/06, AC-6e-19; `PropertyPassTest.multiDocumentEnrichmentConservesInputIdentityAndPriorFindings`, `noReacquisitionOrReparseAfterDeclarationCollection`. |
| AC-6-05 | Satisfied — §3–5 approved grammar and AC-6c-03–05; `DeclarationPassTest.realPassRecognizesEveryCategory`; §16 approved narrow operand amendment and its regression. |
| AC-6-06 | Satisfied — AC-6b-07–10 and AC-6c-06/13/18; declaration and member identities anchored to original paths, positions and spans. |
| AC-6-07 | Satisfied — AC-6b-09/22, AC-6c-20–21; `DeclarationDeterminismTest.repeatIncludeDoesNotCreateAdditionalSymbolOccurrences`; duplicate candidate retention and §18 reviewed aggregate findings. |
| AC-6-08 | Satisfied — AC-6c-05/07–08/11; `DeclarationContextTest.contextAndConservation` and `SemanticModelTest.inactiveAndMalformedCandidatesCannotEnterActiveIndex`. |
| AC-6-09 | Satisfied — AC-6a-10–11, AC-6c-07–10, AC-6d-21–23; context fixtures, reader precedence and inert candidate retention. |
| AC-6-10 | Satisfied — AC-6b-16–17, AC-6d-15–16/18; `PropertyPassTest.multiDocumentEnrichmentConservesInputIdentityAndPriorFindings` and property conservation tests. |
| AC-6-11 | Satisfied — AC-6a-17–18, AC-6d-10/14/25–26, AC-6e-13; explicit unknown/unsupported classifications and review findings, not silent omissions; §18 metadata reconciliation. |
| AC-6-12 | Satisfied — AC-6c-12, AC-6d-09/26–28; `PropertyPassTest.invalidPropertyAndUnsupportedPropertyKeepIndependentSiblingFindings` and fatal declaration/property integration tests. |
| AC-6-13 | Satisfied — AC-6e-04/06, AC-6f-02/10; fixed declaration → property → reference facade order and `ReferenceResolutionTest.forwardBackwardSelfAndCyclicReferencesDoNotTraverseTargets`. |
| AC-6-14 | Satisfied — AC-6e-07–08, AC-6f-10; `ReferenceResolutionTest.crossDocumentOrderIncludesRepeatedAndSharedEdgesOnlyOnce`. This is the parent cross-document criterion, not integration AC-6f-14 (historical inventory scope). |
| AC-6-15 | Satisfied — AC-6b-27, AC-6e-12, AC-6f-11; complete indexed candidate groups, no winner; `StaticSemanticAnalyzerTest.largeAmbiguousGroupIsSharedThroughPublishedModel`; §17–18 reviewed ambiguity dispositions. |
| AC-6-16 | Satisfied — AC-6b-25/28, AC-6e-11/13, AC-6f-11; explicit unresolved/review-required outcomes; `SemanticModelTest.completedModelSupportsAllOutcomesIncludingForwardReference`. |
| AC-6-17 | Satisfied — §2, §6–7, AC-6d-24/37 and AC-6e-21; computed/conditional forms remain unevaluated, directional patterns classify rather than navigate. |
| AC-6-18 | Satisfied — AC-6a-15, AC-6e-09/21, AC-6f-17; reference-role and self/cyclic reference tests preserve symbolic evidence without target execution. |
| AC-6-19 | Satisfied — §2, AC-6c-02, AC-6e-07–09; `DeclarationPassTest.sourceGraphOrderIdentityAndConservation`; DFS discovery and lexical order retained without evaluation-order claims. |
| AC-6-20 | Satisfied — AC-6b-03–06/31–32, AC-6d-33, AC-6e-17, AC-6f-09; `SemanticModelTest.aggregateDefensivelyCopiesEveryCollectionAndHasValueEquality`. |
| AC-6-21 | Satisfied — AC-6c-24/30, AC-6d-29, AC-6e-18, AC-6f-07; `StaticSemanticAnalyzerTest.sameSpanWarningsRetainAllThreeStagesAndStableOrder`, deterministic reports and baseline checks (§18). |
| AC-6-22 | Satisfied — AC-6c-24, AC-6d-29, AC-6e-19, AC-6f-07; pass-level same-span prior-finding identity tests and `StaticSemanticAnalyzerTest.acceptedSourcePriorFindingsAreNotFabricatedOrDuplicated`. |
| AC-6-23 | Satisfied — AC-6c-26–28, AC-6d-30–32/36, AC-6e-23, AC-6f-05–06; `StaticSemanticBudgetTest` aggregate traversal, diagnostic limits and exact boundary/default ceiling checks. |
| AC-6-24 | Satisfied — AC-6b-32, AC-6c-25, AC-6d-32, AC-6f-08; facade failure branch never publishes a model; `SemanticModelTest.errorFindingsPreventAuthoritativeModelPublication`. |
| AC-6-25 | Satisfied — AC-6c-29, AC-6d-34, AC-6e-20, AC-6f-04/12; `StaticSemanticAnalyzerTest.concurrentRepeatedSuccessAndFailureDoNotShareState` and independent fresh-budget tests. |
| AC-6-26 | Satisfied — AC-6c-30, AC-6d-35, AC-6e-25, AC-6f-03/09/13; seed-42 synthetic, conservation, metamorphic and full-pipeline tests; developer ordinary regression §18.4. |
| AC-6-27 | Satisfied — AC-6f-18/19 and AC-6f-BA-22/24; actual developer ordinary Maven 5,205 reported, 0 failures/errors, 20 established skips; verified executable tree unchanged. |
| AC-6-28 | Satisfied — §2, AC-6b-34, AC-6d-38, AC-6e-22 and AC-6f-17; tooling package and facade remain separate from engine/runtime with no added production dependencies; POM and production blobs unchanged since developer verification. |

### 19.3 Mandatory deferred historical-inventory certification gates

The pins below are unchanged from [PROVENANCE.md](../PROVENANCE.md).
These gates are separate obligations under S-012; neither blocks this
restricted release 119 parent acceptance once final closure is confirmed,
but each blocks any claim of certified analysis for that inventory.
No source acquisition or characterization of either deferred inventory
is performed here.

| Gate | Pinned inventory | Status |
| --- | --- | --- |
| AC-6f-14-II | Zork II release 63 / serial 860811 / `3da9661098809788a99cef00f00c865c6c204f96` | OPEN — not certified |
| AC-6f-14-III | Zork III release 25 / serial 860811 / `3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8` | OPEN — not certified |

Each gate must independently satisfy the following, including the
transferred inventory-specific portions of AC-6f-15, AC-6f-16 and
AC-6f-20:

1. Review a separately pinned manifest for the intended inventory
   (source identity, encoding, entry point, local-byte integrity and
   provenance). Ordinary tests remain synthetic/metadata-only and
   independent of external checkouts.
2. Validate lexical/structural and include-resolution compatibility
   with the supported contract, source integrity, occurrence conservation
   and deterministic diagnostic/discovery order. Investigate unsupported
   forms against independent language evidence; do not silently discard them.
3. Characterize static semantic **metadata only** on the verified inventory,
   without execution, source-text export or game-content reconstruction;
   reconcile all diagnostics and explicitly document unresolved restrictions.
   If a justified language-contract change is required, approve it and add
   independently authored synthetic regression tests before recharacterizing.
4. Demonstrate repeatable metadata and occurrence-fingerprint results
   with no unaccounted-for discrepancies. Independently review a canonical
   per-inventory baseline and its identity/digest. Explicitly approve any
   inventory-specific verifier design changes: the current strict verify
   mode intentionally authenticates the release 119 manifest and baseline
   only, and characterization is never acceptance.
5. Execute ordinary Java 25 Maven regression and strict opted-in
   verification for the new reviewed inventory, with explicit developer
   approval; preserve (and reverify if tooling changes) the existing
   release 119 regression gate. Record result, verified implementation
   revision and limitations before marking the corresponding gate closed.

No trilogy-wide historical compatibility statement is permitted unless
all three independently reviewed restricted-profile gates are satisfied.
No gate establishes compilation, runtime fidelity or a reconstructed game.

### 19.4 Parent closure-review criteria

| ID | Disposition |
| --- | --- |
| AC-6-PA-01 | Satisfied: all 28 original criteria individually reconciled in §19.2. |
| AC-6-PA-02 | Satisfied: Tasks 6a–6e accepted; 6f and associated reconciliation/baseline increments accepted in the explicitly amended release 119 scope. |
| AC-6-PA-03 | Satisfied: approved restricted contract, sequential facade, pass invariants and §16 approved amendment; §19.2. |
| AC-6-PA-04 | Satisfied by the existing developer Maven verification of the unchanged implementation and the final developer-reported successful ordinary build: 5,205 reported, zero failures/errors, 20 established skips (§19.5). |
| AC-6-PA-05 | Satisfied: documented established capability-based skip policy and unchanged 20-skip baseline (§19.1). |
| AC-6-PA-06 | Satisfied: developer strict verification at exact reviewed digest (§18.4); repository byte hash independently rechecked (§19.1). |
| AC-6-PA-07 | Satisfied: §16–18 all historical diagnostic records reconciled for the reviewed release 119 inventory. |
| AC-6-PA-08 | Satisfied: developer explicitly approved Option B on 2026-12-28; original scope and amendment retained in §15.4 and §19.1. |
| AC-6-PA-09 | Satisfied: mandatory open gates AC-6f-14-II and AC-6f-14-III recorded in §19.3 and F-012 requirements. |
| AC-6-PA-10 | Satisfied: restricted release 119 certification only; no unsupported trilogy-wide claim. |
| AC-6-PA-11 | Satisfied: approved static/non-evaluating boundary and traceability in §19.2; no engine/world construction. |
| AC-6-PA-12 | Satisfied: this review, F-012 checklist and project-plan checkpoint reconcile the current implementation, verified evidence and open obligations. |
| AC-6-PA-13 | Satisfied: developer approved the review recommendation and reported the requested final successful ordinary build (§19.5); Task 6 parent acceptance is closed. |

**Disposition:** All 28 original parent criteria have satisfactory
traceability evidence. All 20 Task 6f criteria are satisfied within
the explicitly amended scope; the two remaining inventory obligations
remain open and mandatory, not counted as executed. Task 6a–6f are closed
within their accepted individual scope. All 13 parent closure-review
criteria are satisfied, including the final developer verification.
Parent Task 6 is accepted and closed for the restricted release 119
scope. S-012 and F-012 remain open.

This review changes documentation only. No new production/test code,
dependency, baseline, manifest, source content or tooling behavior.
The review workspace has Java 21 runtime, no Java 25 compiler or Maven
and no checked-out repository; no fresh Maven execution or historical
corpus run is claimed by the assistant. The strict release 119
verification remains available as in §18.2; the verified gate and
reviewed canonical baseline are unchanged.

### 19.5 Final developer verification and closure

Following the documentation-only review commit
`b8911727382519f47b0ca11eb4460e8794278697`, the developer reported the
requested successful ordinary Maven build (5,205 reported, 5,185 passed,
0 failures, 0 errors, 20 established skips, BUILD SUCCESS). This matches
the expected regression and established capability-based skip count
exactly. The published review commit is the requested verification
target; the developer supplied the summary rather than a local Git
revision transcript or full Surefire report. No new assistant Maven run
or historical profile execution is claimed.

The final developer confirmation satisfies AC-6-PA-04 and AC-6-PA-13.
All 28 original parent criteria and all 13 parent review criteria are
accepted. All 20 integration criteria are satisfied under the amended
release 119 scope. **Task 6 is closed.** AC-6f-14-II and AC-6f-14-III
remain open and mandatory as documented in §19.3. The next S-012
increment is ready for design review. This closure changes only the
acceptance documentation.
