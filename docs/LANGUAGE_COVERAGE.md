# Restricted ZIL language coverage and completeness

**F-012 / S-012 / Task 7a — 2026-12-29**

Status: Task 7 parent design approved; Tasks 7a and 7b closed following
developer review and ordinary Maven verification (5,205 and 5,328
reported tests respectively, zero failures/errors, 20 established skips).
Task 7c is developer verified and closed (5,403 tests, zero failures/errors,
20 established skips). Task 7d is developer verified and closed (5,451 tests, zero failures/errors,
20 established skips). Task 7e design and all 30 acceptance criteria are approved;
7e.1 synthetic integration verification is developer verified and closed
(5,482 tests, zero failures/errors, 20 established skips). The mandatory release 119 historical characterization and reviewed baseline
are developer verified (5,496 ordinary Maven tests, zero failures/errors,
20 established skips; strict historical verification passed with one test
and no skips, failures or errors; §16). The developer approved the eleven
parent closure criteria on 2026-12-30; Tasks 7e.4, 7e and parent Task 7 are
accepted and closed for the restricted release 119 scope (§17).
Expanded all-three characterization remains a separately tracked deferred
obligation pending independently reviewed manifests. The restricted coverage
contract remains version 1.0.0.
The accepted Task 6 result is unchanged. This contract applies to generic
static source analysis, including independently authored source. It is not
a compiler, interpreter, game-content extraction contract, claim of
behavioral equivalence or game-world reconstruction.

## 1. Purpose, profile identity and boundaries

The initial coverage profile is **ZIL restricted static coverage, version
1.0.0**. Coverage is assessed against this named, versioned contract,
not against the entire ZIL/MDL language. Version identity is independent of
source identity, build options and importer implementation revision. A
report must carry all applicable identities; neither a matching source
revision nor a successful implementation revision implies matching coverage.
Changes to supported roles or obligations require explicit review and an
appropriate new contract version (minor for compatible support additions,
major for incompatible obligation changes, patch for non-semantic
clarifications); do not silently reinterpret a previously issued report.

The existing contracts are normative for their respective dimensions:

| Dimension | Supported responsibility / boundary |
| --- | --- |
| Lexical | Supported tokenization, original tokens, spans, diagnostic and resource policies under the Task 3 lexical contract. |
| Structural | Supported grammar, reader wrappers, typed expressions, token conservation and recovery under Task 4; structural acceptance does not prove semantics. |
| Dependency | Static literal include recognition and verified deterministic traversal under [Task 5](INCLUDE_RESOLUTION.md); no execution, macro expansion or dynamic include inference. |
| Static semantic | Accepted declaration contexts, headers, property roles and operand shapes, expression categories, reference sites/roles and lookup domains under [Task 6](SEMANTIC_ANALYSIS.md), including the approved operand amendment in §16. No expansion of that support is implied by Task 7. |
| Behavioral | Explicitly outside this profile: evaluate routines, variable values, computed conditions, macros, type designators or runtime availability; reproduce compiler or game behavior. |

The lexical/structural contracts and acceptance evidence are recorded in
[the S-012 requirements](requirements/F-012.md#s-012--build-a-deterministic-zil-source-parser)
and [source verification](SOURCE_VERIFICATION.md). A supported AST or a
successfully published semantic model is necessary evidence for its
applicable obligations, not automatic evidence of complete language
coverage. Merely retaining a form or identifying an expression category
does not establish support for every required semantic role.

## 2. Approved Task 7 processing boundary

Consume existing source/tool identities, lexical and structural evidence,
include/dependency results, static semantic occurrences, dispositions and
diagnostics. Use accepted syntax and existing semantic evidence; preserve
their provenance and failure distinctions. No source reacquisition,
additional lexing/parsing, evaluation, speculative reference binding or
new dependency is authorized. The assessor stays in the dedicated source
tooling completeness package, separate from engine/runtime and downstream
specification/provider work.

The intended sequence is:

1. Establish evidence availability and the bounded population of applicable
   coverage obligations, including exclusions and source-dependent context.
2. Classify each accountable occurrence against the applicable rules and
   preserve supporting, missing or contradictory evidence.
3. Assess obligation conservation, deterministically aggregate dispositions,
   and produce an immutable, identity-bearing completeness assessment.
4. Retain all justified findings, including known gaps from an incomplete
   assessment; never label partial evidence authoritative.

Task 7b defines the immutable completeness model and invariants; 7c defines
unsupported construct recognition; 7d defines assessment, aggregation and
reporting; 7e integrates and verifies the contract. Exact Java types,
numeric limits, diagnostic code identities, reporting format and
implementation details are reserved for their respective design reviews.

## 3. Construct dispositions

Dispositions are assigned to an occurrence **with respect to an obligation
and its context**, not globally to a symbol or token. One source occurrence
may satisfy one obligation and leave another unsatisfied.

| Disposition | Meaning | Coverage effect |
| --- | --- | --- |
| SUPPORTED | Positive evidence establishes that the applicable obligation is satisfied by the restricted profile. | Satisfied obligation. |
| RECOGNIZED_UNSUPPORTED | Positive evidence identifies the construct's relevant role or required capability, but that capability is not supported in the profile. | Known unsatisfied obligation. |
| UNCLASSIFIED | The occurrence is accounted for but evidence does not establish its relevant role or support. Do not invent its interpretation. | Known unsatisfied obligation if the inventory is exhaustive; otherwise contributes to uncertainty. |
| OUT_OF_SCOPE | An explicit rule excludes the specified responsibility in this context. Preserve rationale and the original evidence. | Excluded from that applicable obligation only. |
| SUPPRESSED | The approved reader/context contract establishes suppression of active semantic interpretation. Retain source identity and provenance; still account for applicable reader/structural obligations. | Excluded from affected active semantic obligations only. |

For example, an independently authored object declaration with an unknown
property has a recognized structural property position: lack of supported
property semantics is a recognized unsupported capability, not proof that
the whole declaration is unclassified. An unknown active form head is
unclassified if the existing evidence does not establish its role.
Recognition of a potential macro or conditional form does not amount to
macro expansion or evaluation. If its required static semantics or
dependency effects are unsupported, explicitly account for the gap.
No blanket exclusion is permitted merely because a construct is unfamiliar.

A source integrity defect is not itself a language disposition; preserve
the upstream finding and evaluate the distinct applicable language
obligation using positive evidence. Missing evidence cannot substitute for
any of these positive classifications.

## 4. Context and reader boundaries

Use the exact context, effective-child and reader-precedence policies in
[Task 5](INCLUDE_RESOLUTION.md) and [Task 6 §5](SEMANTIC_ANALYSIS.md#5-context-sensitive-recognition),
not text searches, spelling-only keyword matching or a new reader evaluator.
Respect source-local order, exact symbol spelling and original spans.
Examples are synthetic and describe tooling evidence rather than content
reconstruction.

| Synthetic occurrence / context | Contract treatment |
| --- | --- |
| `<OBJECT AIR-SENSOR (DESC "A sensor")>` at eligible top level | Recognize the declaration and evaluate its header, property and operand obligations separately. |
| `(CALIBRATION 42)` in an eligible object, where CALIBRATION is not a supported role | Recognized property position; supported structure but unsupported role. |
| `<MYSTERY-CONSTRUCT ALPHA BETA>` at active top level | Unclassified when there is no positive evidence of its role; not automatically benign or excluded. |
| `'<OBJECT AIR-SENSOR>` or precisely shaped direct top-level QUOTE | Inert data under the approved context rules, not an active declaration; still account for applicable structural/reader/container obligations. |
| `;<OBJECT AIR-SENSOR>` | Suppressed active interpretation under ordinary suppression, but retained with provenance. |
| `<ROUTINE CHECK-SENSOR () <DO-WORK>>` | Evaluate eligible header and any applicable reader/context obligations; execution of the body is out of scope. No claim of support for DO-WORK behavior. |
| A declaration-shaped form in a potentially evaluated nested context | Follow Task 6's unsupported-context treatment; do not promote it into the active index or waive it merely because it occurs inside a routine. |
| Nested quotation whose inertness is not established | Retain the conservative existing review requirement. |
| Percent/double-percent reader operation, including inside otherwise inert subtrees | Existing reader-evaluation review takes precedence over ordinary quotation/suppression. Do not automatically exclude the subtree or execute it. |

Explicit exclusions are limited to the responsibilities named in §1,
and established inert/suppressed active semantic contexts. For example,
routine execution, evaluating an initializer, validating the truth of
a runtime condition and evaluating a computed expression are excluded.
Any still-applicable static obligation (header/layout, shape, reference
role, reader evaluation review, include context, etc.) remains required.
Quoted contents do not create active declarations; quotation does not
automatically exempt the containing expression or all descendants from
every obligation. Do not prune potentially relevant subtrees or override
the upstream conservative context precedence rules.

## 5. Obligation inventory and positive evidence

A coverage obligation is an independently accountable requirement of the
profile, not necessarily an individual token or AST node. Each relevant
occurrence/context must be accounted for by one or more applicable
obligations. A single occurrence may satisfy more than one distinct
obligation, but the same obligation/occurrence must not be counted twice.

| ID | Category | Required evidence / accounting |
| --- | --- | --- |
| CO-01 | Active top-level forms | Inventory active forms in the assessed document population, establishing recognized roles or explicit unknown/unsupported findings; record justified exclusions. |
| CO-02 | Declaration kinds and contexts | Existing declaration/candidate evidence, eligibility, headers and supported identifier/context rules; preserve recognized malformed or inactive candidates. |
| CO-03 | Declaration property occurrences | Preserve each eligible property's role, disposition, provenance and independent occurrence identity; no elision of unknown/repeated roles. |
| CO-04 | Property value shapes and expressions | Account for required operands, shape/classification and context under the exact approved role grammar; no evaluation or reinterpretation. |
| CO-05 | Symbolic reference sites and supported reference roles | Account for supported and review-required role/site evidence independent of target resolution; do not infer new roles from arbitrary spellings. |
| CO-06 | Reader constructs and semantic effects | Account for relevant prefix/typed/context evidence, suppression/quotation and evaluation review, including the existing precedence rules. |
| CO-07 | Include directives and source dependencies | Account for directive occurrences, eligible/unsupported contexts, resolution evidence, graph/inventory scope and missing evidence; no dynamic expansion. |
| CO-08 | Unclassified active source constructs | Explicit residual accounting for active constructs not otherwise characterized; no silent success based on known-form-only traversal. |
| CO-09 | Availability and integrity of prerequisite analysis evidence | Verify applicable input identities, accepted upstream results, completeness of source/occurrence inventories, diagnostic evidence, and consistency of the assessed scope. |

Maintain distinction between the manifest inventory, reachable documents,
first-discovery order and local source order; repeated include edges do
not create duplicate source occurrences. Identify what is in the
assessment population; unreferenced inventory must not disappear or be
represented as analyzed simply because it is listed. Failure to account
for a required source document or stage is an evidence gap.

Let O be the exhaustive applicable obligation inventory (excluding only
justified exclusions), and S the obligations with positive evidence of
support. Complete coverage requires established exhaustiveness and S = O.
An empty diagnostic list cannot establish either proposition. An empty
input may be complete only when the applicable empty inventory and
prerequisite evidence are themselves established. Each obligation must
have supporting evidence or a recorded non-support/evidence-gap outcome;
avoid duplicate findings for an identical obligation while preserving
independent findings at a shared location.

If the inventory cannot be proved exhaustive, an evaluator must not
infer completeness or partial coverage solely from the accounted subset.
If it is exhaustive but includes known unsupported or unclassified
obligations, coverage is partial even if analysis succeeded. No
percentage-based completeness certification: counts and inventories are
descriptive metadata, not evidence of relative significance, successful
compilation, runtime equivalence or fidelity.

## 6. Independent execution and coverage status

Execution status concerns assessment, not source validity or scope of
language support:

| Status | Meaning |
| --- | --- |
| COMPLETE | Assessment finished normally over its intended evidence; known unsupported findings may be present. |
| INCOMPLETE | Assessment could not finish, or necessary evidence was unavailable. |
| FAILED | Fatal assessment failure prevented completion. |

Coverage status concerns the assessed profile:

| Status | Meaning |
| --- | --- |
| COMPLETE | Exhaustive applicable inventory established and every applicable obligation supported by positive evidence. |
| PARTIAL | Exhaustive applicable inventory established and at least one obligation recognized unsupported or unclassified. |
| UNDETERMINED | Insufficient evidence to establish exhaustive coverage (including missing/inconsistent prerequisites, incomplete execution or failure). |

Valid combinations:

| Execution | Coverage COMPLETE | Coverage PARTIAL | Coverage UNDETERMINED |
| --- | --- | --- | --- |
| COMPLETE | Valid | Valid | Valid (normal assessment completed but proof of exhaustiveness unavailable) |
| INCOMPLETE | Invalid | Invalid | Valid |
| FAILED | Invalid | Invalid | Valid |

The aggregation precedence is deterministic:

1. Fatal failure yields FAILED / UNDETERMINED; interrupted or
   budget-exhausted assessment, or unavailable required evidence that
   prevents completion, yields INCOMPLETE / UNDETERMINED (fatal resource
   failure is FAILED / UNDETERMINED). Never certify a partial inventory.
2. A normally completed assessment with insufficient evidence of
   exhaustive accounting yields COMPLETE / UNDETERMINED.
3. Otherwise, if the exhaustive applicable inventory includes any
   recognized unsupported or unclassified obligations, yield COMPLETE /
   PARTIAL.
4. Otherwise all applicable obligations have positive support, including
   the verified handling of scope exclusions and suppression: COMPLETE /
   COMPLETE.

Steps 1 and 2 take precedence over known gaps; retain those gaps in the
result. A permitted combination is not evidence that the conditions
for it were satisfied. The Task 6 corpus verification status COMPLETE
is a distinct statement about its accepted metadata baseline, not a
Task 7 coverage result. Do not revise the Task 6 status terminology,
baseline or result contracts retroactively.

## 7. Coverage gaps, source defects and traceability

| Evidence | Required treatment |
| --- | --- |
| Unknown property semantics, unsupported applicable expression shape, unsupported active declaration context | Candidate coverage gap; assess against the relevant obligation and existing role/context evidence. |
| Unresolved or ambiguous reference, duplicate declaration | Source/reference integrity finding; not automatically a language coverage gap when the role and resolution policy are supported. Do not select arbitrary targets. |
| Unsupported reference representation | Distinct gap if required role/representation is unsupported; preserve upstream review evidence and any independently justified integrity finding. |
| Missing required included source or inconsistent identities | Prerequisite evidence gap; no exhaustive coverage certification. |
| Malformed syntax, fatal declaration or property shape error | Preserve upstream defect/failure; do not manufacture authoritative structural or semantic evidence. Required unavailable evidence makes coverage undetermined. |
| Unevaluated routine body or runtime condition | Exclude only the explicitly out-of-scope evaluation responsibility, while retaining applicable static/reader obligations. |

A complete language-coverage result would not authorize an authoritative
export or assert source integrity: consumers still require successful
independent prerequisites and their own acceptance contracts. Conversely,
diagnostics have different meanings depending on their roles and contexts.
Do not mechanically convert upstream warnings into unsupported-construct
findings, erase them, or infer completeness from their absence.

Each unsupported or unclassified occurrence must carry the source document
identity and span, occurrence/construct identity and semantic context,
applicable obligation identity, classification rationale and evidence,
and relevant upstream diagnostic identity/provenance where available.
For prerequisite gaps with no available source span, preserve the relevant
input/stage identity and explicitly state why a span is unavailable;
do not fabricate one. Preserve exact upstream evidence and stable ordering
(document and source-local position; existing stage precedence and
stable tie order), immutable snapshots and invocation-local state.
Separate findings at identical locations when they represent distinct
obligations; use deterministic ordering and bounded accounting with no
timestamps or absolute checkout paths in canonical metadata. Detailed
result invariants, error limits and reporting tests are subsequent tasks.

## 8. Historical scope and regression

The contract is corpus-independent; no inventory-specific semantic
exceptions may be hard-coded merely to pass a baseline. Existing
historical evidence is restricted to metadata, not source-text export
or reconstruction.

| Inventory | Release / serial | Scope |
| --- | --- | --- |
| Zork I | 119 / 880429 | Current mandatory historical verification scope; Task 6 reviewed metadata baseline accepted, but no Task 7 coverage certification yet. |
| Zork II | 63 / 860811 | Mandatory deferred Task 6 certification gate AC-6f-14-II remains OPEN. |
| Zork III | 25 / 860811 | Mandatory deferred Task 6 certification gate AC-6f-14-III remains OPEN. |

Pins and independent gate procedures are unchanged in [Task 6 §19.3](SEMANTIC_ANALYSIS.md#193-mandatory-deferred-historical-inventory-certification-gates).
Do not infer trilogy-wide compatibility or withdraw either deferred gate.
No historical execution, characterization or baseline regeneration is
performed in 7a. The existing reviewed baseline digest is
`601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33`.

The last developer-verified ordinary Java 25 Maven build reported 5,205
tests, 5,185 passed, zero failures/errors, 20 established capability-based
skips, BUILD SUCCESS (see [Task 6 §19.5](SEMANTIC_ANALYSIS.md#195-final-developer-verification-and-closure)).
Task 7a introduces no production code, tests, dependencies, runtime
changes, manifests or baseline changes. Expect the same regression count
on developer verification. The current documentation review is not a new
Maven run or a strict historical verification run.

## 9. Independently specified synthetic acceptance examples

All rows assume other applicable obligations are satisfied and prerequisites
available unless specified. The examples are fixture specifications, not
execution claims or a list of historical game constructs. Tests in
7b–7e must be independently authored against the contract rather than
derive expected outcomes from the implementation.

| Scenario | Execution | Coverage / additional expectation |
| --- | --- | --- |
| Exhaustive inventory, all applicable obligations supported | COMPLETE | COMPLETE |
| Recognized unknown property semantics; exhaustive accounting | COMPLETE | PARTIAL; property obligation retains gap |
| Unknown active form with exhaustive accounting | COMPLETE | PARTIAL; UNCLASSIFIED, not guessed |
| Routine body only excluded for execution, remaining static/reader obligations satisfied | COMPLETE | COMPLETE; explicit exclusion |
| Valid ordinary reader-suppressed declaration, no overriding evaluation | COMPLETE | COMPLETE; provenance retained |
| Quoted declaration in supported direct inert data context | COMPLETE | COMPLETE; no active declaration inferred |
| Reader operation inside otherwise suppressed/quoted context; relevant capability unsupported | COMPLETE | PARTIAL; review overrides inertness |
| Required included source missing | INCOMPLETE | UNDETERMINED; prerequisite recorded |
| Budget exhausted before complete accounting | INCOMPLETE (or FAILED if fatal) | UNDETERMINED |
| No diagnostics but exhaustiveness not established after normal completion | COMPLETE | UNDETERMINED |
| Known unsupported occurrence followed by fatal assessment failure | FAILED | UNDETERMINED; known finding preserved |
| Unresolved supported symbolic reference with complete role/site accounting | COMPLETE | COMPLETE for language coverage alone; reference integrity defect retained |
| Two independent obligations at the same span, one supported and one unsupported | COMPLETE | PARTIAL; distinct evidence retained |

Ordinary regression and the reviewed Task 6 baseline remain intact; new
executable tests, synthetic stress suites and metadata-only historical
characterization belong to later implementation/acceptance increments.
No new build execution is claimed for this documentation task.

## 10. Task 7a acceptance criteria (developer approved)

| ID | Criterion |
| --- | --- |
| AC-7a-01 | The language coverage contract is explicitly documented. |
| AC-7a-02 | Coverage is defined relative to a bounded, versioned contract. |
| AC-7a-03 | Lexical, structural, dependency, static semantic and behavioral coverage are distinguished. |
| AC-7a-04 | Behavioral interpretation remains outside the current scope. |
| AC-7a-05 | No full ZIL or MDL compiler-equivalence claim is made. |
| AC-7a-06 | All five construct dispositions are formally defined. |
| AC-7a-07 | Recognized unsupported constructs are distinguished from unclassified constructs. |
| AC-7a-08 | Scope exclusions require explicit contractual justification. |
| AC-7a-09 | Construct classification is context-sensitive. |
| AC-7a-10 | Quoted data is not misclassified as active declarations or executable forms. |
| AC-7a-11 | Reader-suppressed constructs are excluded from active semantic obligations while retaining provenance. |
| AC-7a-12 | Unknown construct semantics are not inferred speculatively. |
| AC-7a-13 | Execution status and coverage status are independently defined. |
| AC-7a-14 | Valid combinations of execution and coverage status are documented. |
| AC-7a-15 | Completeness requires positive supporting evidence. |
| AC-7a-16 | Absence of diagnostics alone cannot establish completeness. |
| AC-7a-17 | Applicable coverage obligation categories are documented. |
| AC-7a-18 | Coverage obligations must be exhaustively accounted for before certification. |
| AC-7a-19 | Missing evidence or incomplete assessment prevents certification. |
| AC-7a-20 | Coverage aggregation rules are explicit and deterministic. |
| AC-7a-21 | Coverage gaps are distinguished from source integrity defects. |
| AC-7a-22 | Known findings remain reportable when overall coverage is undetermined. |
| AC-7a-23 | Existing upstream analysis evidence is reused without reparsing. |
| AC-7a-24 | Findings require source provenance and classification rationale. |
| AC-7a-25 | Coverage contract identity is distinct from implementation identity. |
| AC-7a-26 | The contract is corpus-independent. |
| AC-7a-27 | Historical certification remains bounded to the approved corpus scope. |
| AC-7a-28 | No production code, dependencies or runtime behavior are changed. |
| AC-7a-29 | The existing Maven regression suite and reviewed Task 6 baseline remain intact. |
| AC-7a-30 | Developer review and acceptance are obtained before task closure. |

Traceability: AC-01–05 (§1); AC-06–12 (§3–4); AC-13–14 (§6);
AC-15–18 (§5); AC-19–20 (§5–6); AC-21–22 (§6–7);
AC-23–24 (§2, §7); AC-25 (§1); AC-26–27 (§8);
AC-28–29 (§8–9 and documentation-only Git change review);
AC-30 (developer approval and final review). On 2026-12-29 the developer
reported BUILD SUCCESS after the Task 7a documentation revision
`a54e2876157faf4d5091d47070f3897bb74edc69`: 5,205 tests, 5,185 passed,
zero failures/errors and 20 established skips, and elected to proceed to
Task 7b. Task 7a is accepted and closed. Parent Task 7, S-012 and F-012
remain open.



## 11. Task 7b — Immutable completeness model

The developer approved the sixteen design recommendations and all 42
acceptance criteria on 2026-12-29 against the Task 7a contract at
`a54e2876157faf4d5091d47070f3897bb74edc69`. This increment introduces
passive source-tooling model types only, in
`com.acf.zork.parser.source.zil.completeness`. It neither recognizes
constructs nor performs an assessment, and does not alter prior-stage
contracts or historical metadata baselines.

### 11.1 Concrete representations and invariants

| Type | Responsibility |
| --- | --- |
| `CoverageProfileIdentity` | Stable profile name `zil-restricted-static-coverage`, independent stable semantic version, initial 1.0.0. The assessment constructor only validates the approved initial profile; other identity values do not silently acquire its semantics. |
| `ConstructDisposition`, `AssessmentExecutionStatus`, `LanguageCoverageStatus` | The five dispositions and independent statuses in §§3 and 6. |
| `CoverageObligationKind`, `CoverageObligationId` | All nine explicit CO identifiers, independent of enum ordinals. Original source occurrence or prerequisite address plus stable role token distinguishes independently accountable obligations at the same location. |
| `CoverageLocation` | Sealed source occurrence (existing `SourceProvenance`) or prerequisite (analysis stage, optional document path, explicit lack of a source span). No sentinel/fabricated positions. |
| `CoverageEvidence`, `SemanticEvidence` | Shared exact import identity and manifest, stage, location, stable rule identifier, context and observation; optional declaration identity and typed original declaration candidate, property, expression, reference site or analyzed reference, with exact upstream immutable diagnostic records. Semantic anchors agree with the supplied occurrence. |
| `ExclusionRule` | Behavior evaluation, established inert context or established reader suppression; exclusion must match the disposition and cannot waive prerequisites. |
| `ObligationOutcome` | Sealed Classified (requires positive location-anchored evidence and rationale) or EvidenceGap (requires rationale, optionally preserves available evidence). Non-support of a prerequisite is represented as an evidence gap rather than a construct disposition. |
| `CoverageScope` | Immutable existing manifest, unique reachable paths in supplied first-discovery order, optional established unreferenced partition, and unavailable required document paths. A missing required include may be absent from the manifest. The `fromResolved` factory snapshots an already accepted graph without reacquisition or traversal for recognition. |
| `ObligationInventory` | Unique discovered identities and unique category-wide evidence with independently supplied count for each category, including verified empty categories. `hasExhaustivenessEvidence()` means evidence for all nine categories is supplied; it is not an independently computed proof. Counts are checked against supplied identities. |
| `CompletenessAssessment` | Immutable aggregate of identity, scope, inventory, outcomes, original diagnostics, supplied statuses and execution rationale. Rejects inconsistent identity/manifest, out-of-population locations, duplicate/orphan outcomes, contradictory status and missing evidence certification; retains justified findings even when interrupted or failed. |

The aggregate checks the five valid status combinations and rejects the
four prohibited combinations. Normal completion requires outcomes for
all *discovered* obligations. Certification additionally requires an
established scope, supplied inventory evidence for all nine categories,
no evidence gaps and no current upstream fatal diagnostic (all current
ERROR codes prevent publication of their respective stage). An
exhaustive supported/excluded inventory permits COMPLETE; a known
unsupported/unclassified obligation permits PARTIAL only with exhaustive
accounting. Evidence gaps, unavailable population or unfinished execution
prevent either certification. Existing upstream warnings are not converted
to coverage gaps or suppressed. They retain the stage order of the upstream
contracts and stable emission ties, including reference integrity findings.

The aggregate canonicalizes supplied obligation/outcome ordering by
established document rank, repository-relative path, source position,
expression index, stage for prerequisites, contractual identifier and role.
Unlocated findings are deterministically ordered after located documents;
unknown document discovery rank is distinct from established ranks.
The scope preserves first-discovery order and sorts the unreferenced and
unavailable sets by exact path. Collection snapshots are immutable; shared
upstream AST nodes and manifest objects are not copied. Model construction
does not inspect source text or discover rules, establish a real
exhaustive inventory, verify decoded span boundaries against unavailable
ASTs, or decide whether the supplied observations are truthful. The
recognition/assessment producers retain those responsibilities. The model
adds no timestamps, checkout paths, random IDs, dependencies, services or
feature flags; canonical serialization and budgets remain future tasks.
The future producer must likewise keep transient host-specific information
out of its supplied rationale/observations.

### 11.2 Approved Task 7b acceptance criteria and evidence

| ID | Criterion / implementation evidence |
| --- | --- |
| AC-7b-01 | Dedicated completeness tooling package. |
| AC-7b-02 | Records, enums and sealed interfaces. |
| AC-7b-03 | Required arguments and collection elements reject null. |
| AC-7b-04 | Immutable snapshots and nested collections. |
| AC-7b-05 | Equivalent values retain equality/hash consistency. |
| AC-7b-06 | Existing immutable import, manifest, provenance, semantic and diagnostic types reused. |
| AC-7b-07 | Independent stable coverage-profile version. |
| AC-7b-08 | Source, build options and importer identities preserved. |
| AC-7b-09 | Nine stable explicit CO identifiers. |
| AC-7b-10 | Deterministic obligation identity not based on symbol name. |
| AC-7b-11 | Distinct obligations at shared spans retained. |
| AC-7b-12 | Exact original source provenance retained. |
| AC-7b-13 | Unlocated prerequisites represented without fabricated spans. |
| AC-7b-14 | Inconsistent identity, manifest, scope and supplied anchor rejected. |
| AC-7b-15 | Five dispositions represented. |
| AC-7b-16 | Recognized unsupported distinct from unclassified. |
| AC-7b-17 | EvidenceGap separate from construct dispositions. |
| AC-7b-18 | Positive location-anchored evidence required for classification. |
| AC-7b-19 | Explicit matched exclusion rule and rationale required. |
| AC-7b-20 | Classification rationale and supplied upstream evidence retained. |
| AC-7b-21 | Source integrity diagnostics independent of coverage classifications. |
| AC-7b-22 | Manifest and established reachable population distinct. |
| AC-7b-23 | Unreferenced and unavailable documents distinct. |
| AC-7b-24 | Duplicate obligation identities rejected. |
| AC-7b-25 | Duplicate outcomes rejected. |
| AC-7b-26 | Orphan outcomes rejected. |
| AC-7b-27 | Inventory evidence distinguished from an unestablished inventory. |
| AC-7b-28 | Verified empty applicable inventory representable. |
| AC-7b-29 | Independent execution/coverage statuses. |
| AC-7b-30 | Five valid combinations tested with compatible supplied evidence. |
| AC-7b-31 | Four prohibited combinations rejected. |
| AC-7b-32 | COMPLETE rejects unsatisfied obligations. |
| AC-7b-33 | PARTIAL requires exhaustive accounting and known non-support. |
| AC-7b-34 | Incomplete execution or insufficient evidence prevents certification. |
| AC-7b-35 | Known findings retained after interruption/failure. |
| AC-7b-36 | Deterministic aggregate ordering and stable diagnostics. |
| AC-7b-37 | No generated timestamp/random/absolute path fields; canonical serialization deferred. |
| AC-7b-38 | Defensive copies and nested immutability verified. |
| AC-7b-39 | No recognition, evaluation, reparsing or assessing algorithms. |
| AC-7b-40 | No dependency, runtime or historical baseline changes. |
| AC-7b-41 | Six independent synthetic model test classes, including parameterized and metamorphic cases; local Java 25 compatibility-runner verification below. |
| AC-7b-42 | **Accepted:** developer reported ordinary Maven BUILD SUCCESS, 5,328 tests, zero failures/errors, 20 established skips on the Task 7b revision. |

### 11.3 Verification and checkpoint

Seventeen new Java production files (including package documentation)
and six test classes plus an independent synthetic fixture helper add
**123** ordinary test invocations:

| Test group | Invocations |
| --- | ---: |
| Profile and value types | 19 |
| Obligations and provenance | 27 |
| Evidence and outcomes | 25 |
| Scope and inventory | 12 |
| Assessment model | 25 |
| Determinism and immutability | 15 |
| **Total** | **123** |

Tests use independently authored synthetic source or metadata. The
source-tooling baseline was SHA-checked against the approved branch tree.
Java 25.0.1 compiled the source tooling and tests; a standalone
JUnit-compatible runner (not the actual JUnit engine) is used for the
local regression. Local results: **123/123 new and 5,328/5,328 total
invocations passed**, zero failures/skips. Offline Maven parent resolution
failed before compilation because the uncached Spring Boot 4.2.1 parent
cannot be resolved in this environment. No actual Maven/JUnit or historical
profile run is claimed; the POM, prior production code and reviewed
historical baseline are unchanged. Expected developer ordinary result:
5,328 reported tests, zero failures/errors, the same 20 established
capability-based skips (5,308 passed), subsequently verified by the
developer on 2026-12-29 after revision
`fc15add64b43ceb302a0a05fb29087a2c8ce521f`. The developer reported BUILD
SUCCESS with precisely these counts and elected to proceed to Task 7c.
AC-7b-42 is satisfied; Task 7b is accepted and closed. The parent remains
open.

## 12. Task 7c — Unsupported construct recognition

The developer approved the recognition recommendations, testing strategy
and AC-7c-01 through AC-7c-20 on 2026-12-29 against the Task 7b revision
`fc15add64b43ceb302a0a05fb29087a2c8ce521f`. This increment implements the
read-only generic static-language recognition pass, not completeness
assessment, compilation, game content extraction or behavioral evaluation.
It implements the approved profile 1.0.0 without extending its supported
grammar or changing the Task 6 baseline.

### 12.1 Implementation and boundaries

| Component | Responsibility |
| --- | --- |
| `UnsupportedConstructRecognizer` | Stateless facade accepting existing semantic-analysis or include-resolution results. Invocation-local recognition consumes original graph, syntax, semantic annotations and diagnostics; no reacquisition, lexing/parsing, binding, evaluation or engine dependency. |
| `RecognitionResult` | Immutable profile/import/scope-bearing snapshot of occurrence-level `ObligationOutcome` and original diagnostics, in established discovery and source-local order with stable contractual ties. No category-exhaustiveness claim or aggregate coverage status. |
| `RecognitionStatus` | Machine-readable recognition termination: COMPLETE, MISSING_EVIDENCE, or traversal, outcome or diagnostic-link limit exceeded; not the later assessment execution or language coverage status. |
| `RecognitionLimits` | Nonnegative deterministic allowances for admitted source units and consulted annotations/diagnostics, output occurrences, and linked upstream diagnostic records. |
| `SourceContextWalker` | Shared iterative Task 6 declaration context traversal. The original declaration pass now delegates to it; effective-child quotation, nesting, suppression and reader evaluation precedence are unchanged. The walker retains all descendants and identifies adjacent double-percent notation without evaluating it. |
| `IncludeDirectiveShape.isCandidate(FormNode)` | Read-only entry point to the existing include candidate predicate, not a target mapper or resolver. |

Use the actual Task 6 declaration, property, expression and reference
annotations as positive evidence rather than maintain a duplicate table
of declaration or property spellings. The profile identity is fixed to
the approved initial contract; arbitrary test or future profile identities
are not silently interpreted as 1.0.0. The role-dependent metamorphic
test changes the actual applicable static evidence (a declared property
default), rather than invent a second injectable coverage table.

Recognition consumes separate obligations at the same location where
justified. An accepted header can establish the top-level form role even
when a separately identified identifier or property is unsupported.
A review-required property is a recognized unsupported property
classification; its operand grammar can be unclassified when the role is
unknown. An independent operand expression category may be supported even
then. Accepted expression classification is not evaluation. A supported
reference role and exact representation remain supported when lookup is
unresolved or ambiguous: the original integrity diagnostic remains
independent. An unsupported reference representation is a distinct
recognized gap. These are mappings of existing evidence, not new
reference or property semantics.

CO-01 records eligible top-level forms including explicitly unclassified
unknown heads and established quotation exclusions. CO-08 accounts for
residual top-level non-form expressions without an established active role
and direct quoted/suppressed exclusions; it does not duplicate an unknown
top-level form already accounted for under CO-01. Do not invent an active
role for arbitrary nested forms whose parent context is not established.
The complete syntax walk still discovers independently identifiable
declaration, include, reader and typed occurrences within them.

CO-02–CO-05 use accepted candidates, headers, symbol eligibility,
properties, operand annotations and actual reference-analysis sites.
The explicitly excluded routine parameters/body and initializer
evaluation is retained independently from static header and reader
obligations. CO-06 accounts for reader effects and typed representation;
type and value evaluation are separately excluded. Percent/double
percent remains a review requirement even beneath ordinary suppression
or quotation; adjacent double-percent wrappers denote one reader
operation, not two. Direct top-level quotation establishes the contracted
inert context. Positive quoted-data annotation of a direct property
operand supports its expression representation only; it never promotes
a nested declaration or changes its conservative upstream context.
Operand-local quotation/suppression effects for segment inspection are
kept distinct from declaration context and never override percent review.
Known variable-reader syntax in explicitly excluded behavioral bodies is
retained without claiming value interpretation or a static reference
binding. No spelling-only search through strings or comments occurs.

CO-07 uses the original verified include occurrences, preserving repeated
edges and walking each reachable original document once. Inert
include-shaped forms are excluded from active dependency recognition.
Manifest-only unreferenced documents are not analyzed as if they were
reachable. An unavailable include graph or semantic model produces
prerequisite evidence gaps, retaining available original diagnostics
and missing target identities without inventing source spans or expression
indices. If the semantic stage failed, available independent reader and
accepted dependency observations are still recognized; no semantic
candidate or role is fabricated from an unavailable model. CO-09
prerequisite conservation and category-exhaustiveness proof remain
responsibilities of Task 7d. Failure or incomplete recognition yields no
final completeness claim.

An outcome identity includes the contractual category, original occurrence
location and stable obligation role (including lookup domain for reference
sites). Distinct repeated occurrences and distinct applicable obligations
at a shared span remain separate. Duplicate equivalent outcomes are
rejected; the recognizer does not deduplicate by spelling. Original
immutable evidence and contained upstream diagnostics are retained with
their exact identities. The result snapshots and orders evidence without
mutating original source models.

Default limits are 4,194,304 traversal units, 524,288 outcomes and 262,144
diagnostic links. Traversal charges each admitted document's UTF-16 span
length plus one (even an empty document), each consulted upstream
annotation/diagnostic and diagnostic candidate inspected for linking.
Results have independent outcome and diagnostic-link bounds. Exhausting
an allowance stops immediately, preserving earlier admitted outcomes
and the complete original upstream diagnostic list. The interrupted
status distinguishes an empty bounded result from successful empty
recognition. No elapsed-time, locale, random or host-path dependence
is added. These are proposed implementation defaults for developer
review, not a new language support rule.

### 12.2 Approved acceptance criteria and implementation evidence

| ID | Criterion / evidence |
| --- | --- |
| AC-7c-01 | Dedicated recognition component in source-tooling completeness package. |
| AC-7c-02 | Approved coverage 1.0.0, existing declarations, properties, expression/reference roles and shared reader/context policy; no duplicate supported-spelling inventory. |
| AC-7c-03 | Original immutable Task 7b obligation IDs, evidence, outcomes, dispositions and exclusions reused. |
| AC-7c-04 | Supported static observations and explicitly excluded evaluation do not create unsupported semantic claims; supported-role negative tests. |
| AC-7c-05 | Known unsupported property, identifier, reference, reader and declaration contexts carry positive traceable evidence. |
| AC-7c-06 | Unknown active top-level form and residual expression represented as UNCLASSIFIED; unavailable evidence represented separately. |
| AC-7c-07 | Actual role, expression, declaration and reader contexts determine classifications. |
| AC-7c-08 | Shared iterative walk inspects descendants even within suppression and quotation; independently identifiable nested gaps retained. |
| AC-7c-09 | Unsupported parent cannot taint otherwise positively supported operand observations; independent classification tests. |
| AC-7c-10 | Original document/span/index, import/profile identity, context, stable rule, rationale and upstream evidence retained. |
| AC-7c-11 | Repeated source occurrences and repeated include edges tested; original document population walked once. |
| AC-7c-12 | Obligation identity rejects duplicate equivalent findings while retaining independent obligations at the same span. |
| AC-7c-13 | Stable scope, source-local result ordering, repeated and concurrent invocation tests. |
| AC-7c-14 | Deterministic traversal, outcome and diagnostic-link limits with explicit status, exact boundary and retained-prefix tests. |
| AC-7c-15 | Read-only inputs, reusable immutable original nodes/diagnostics and unmodifiable result snapshots. |
| AC-7c-16 | No reparsing, source acquisition, compilation, interpretation or evaluation. |
| AC-7c-17 | Generic static tooling only; no new dependencies, engine or simulation references. |
| AC-7c-18 | No coverage aggregation, exhaustiveness claim, assessment construction or serialization; reserved for 7d. |
| AC-7c-19 | 75 synthetic unit, parameterized, boundary and metamorphic tests; full local compatibility-runner regression. |
| AC-7c-20 | **Accepted:** developer reported ordinary Maven BUILD SUCCESS, 5,403 tests, zero failures/errors and 20 established skips. |

### 12.3 Verification and checkpoint

New production types: the recognizer, result, status, limits and shared
context walker. The existing declaration document analyzer delegates to
the shared walker; the original quotation rule and include candidate
predicate are reused through their read-only interfaces. Remaining
production changes are package documentation. No historical manifest,
metadata baseline, POM, dependency, engine or runtime changes.

| Test group | Invocations |
| --- | ---: |
| Recognition classifications and reader/context conservation | 48 |
| Provenance, missing evidence, limits and model boundaries | 19 |
| Metamorphic and concurrent recognition | 8 |
| **New total** | **75** |

Baseline source-tooling files and metadata fixtures were checked against
the approved feature-branch Git blob IDs. Java 25.0.1 compiled newly
changed static tooling and the existing source-tooling test sources. The
standalone JUnit-compatible runner (not the actual JUnit engine) reported
75/75 new tests and **5,403/5,403 total invocations passed**, zero failures
and zero compatibility-runner skips. The initial full compatibility run
required restoration of the verified schema fixture in the scratch
checkout; the repeated run was clean. Offline Maven clean verify failed
before compilation because the Spring Boot 4.2.1 parent POM remains
uncached. No actual Maven/JUnit or strict historical profile run is
claimed. Expected developer ordinary result: **5,403 reported tests,
zero failures/errors, 20 established capability-based skips** (5,383
passed). The developer subsequently reported precisely these counts on
2026-12-29 after revision `e5d396b016261c98cbd5f2c100ba68255323fa6d`.
AC-7c-20 is satisfied; Task 7c is accepted and closed. Do not infer a
complete language-coverage result from this recognition regression.


## 13. Task 7d — Completeness assessment and reporting

The developer approved the 14 recommendations and AC-7d-01 through
AC-7d-40 on 2026-12-29, and authorized implementation after the Task 7c
developer verification. This increment implements the approved 1.0.0
profile against upstream evidence, without adding support to that
profile or modifying earlier-stage production implementations.

### 13.1 Public interfaces and responsibilities

| Component | Responsibility |
| --- | --- |
| `CompletenessAssessor` | Stateless assessment of an existing `SemanticAnalysisResult` or `IncludeResolutionResult` and its separately supplied `RecognitionResult`; returns the existing immutable `CompletenessAssessment`. Overloads accept `CompletenessLimits`. No implicit upstream or recognition invocation. |
| `ObligationInventoryBuilder` | Independent identity enumeration using accepted semantic occurrences, include edges and the original syntax/context walk. Does not consume recognition outcomes, assign language dispositions, resolve symbols or reparse. |
| `CompletenessLimits` | Independent immutable assessment work-unit, obligation-count and encoded-report-byte allowances. |
| `CompletenessSummary` | Derived nonnegative inventory/classified/disposition/evidence-gap/pending counts; exact conservation is enforced, including on deliberately incomplete passive assessments. |
| `CompletenessReportWriter` | Stateless canonical version-1 JSON projection, using the existing Jackson dependency; no AST, source-text, semantic graph, diagnostic message, target binding or historical-content export. |

Example orchestration (the upstream result is already available):

```java
RecognitionResult recognition = new UnsupportedConstructRecognizer().recognize(semanticResult);
CompletenessAssessment assessment = new CompletenessAssessor().assess(semanticResult, recognition);
byte[] metadata = new CompletenessReportWriter().write(assessment);
```

The independent inventory schedules distinct role slots from source
provenance, not spelling or recognition-disposition counts. CO-01 and
CO-08 account for eligible top-level forms and residuals; CO-02 through
CO-05 enumerate original candidate/header, symbol, property, operand and
reference-site evidence; CO-06 walks original reader/context occurrences;
CO-07 inventories accepted include edges and independent include-shaped
occurrences. Repeated edges preserve independent directive identities
without revisiting a resolved document per edge. Existing context and
include predicates are reused, not extended. CO-09 explicitly checks the
source/import identity, accepted lexical and structural evidence, dependency
population, static semantic evidence, matching completed recognition
and independent reconciliation. The assessor emits seven assessment-owned
prerequisites, in addition to any required missing-stage/target obligations
from the independent inventory. The accepted graph proves the available
document partition; a failed stage cannot supply a fabricated graph/model.

Expected and recognized obligations reconcile by complete original
identity (category, original occurrence or prerequisite location, role).
Missing outcomes become evidence gaps, not inferred dispositions.
Unexpected outcomes and mismatched rule or semantic anchors are retained
as evidence gaps; their classification is not trusted. A recognition
result whose import identity, scope or original diagnostic records do not
match the supplied input is rejected as a source of findings, rather
than mixing snapshots. Duplicate independent identities terminate the
assessment as FAILED; previously admitted evidence is retained. The
existing immutable model rejects duplicate recognition identities before
assessment. The assessor does not independently reclassify the
recognizer's dispositions. It independently accounts for their population
and checks applicable positive anchors. Only the accepted upstream
inventories are authoritative inputs to that enumeration.

All nine category proofs are supplied only when the independent walk,
prerequisites and identity/anchor reconciliation justify exhaustive
accounting, including explicitly proved zero-count categories. Otherwise
proofs remain unestablished (conservative all-or-nothing proof policy).
A successfully completed walk with missing or contradictory occurrence
accounting may be COMPLETE / UNDETERMINED; an unavailable stage,
incompatible recognition snapshot or interrupted recognition is
INCOMPLETE / UNDETERMINED. Duplicate independent inventory identity is
FAILED / UNDETERMINED. Only exhaustive supported/excluded accounting
is COMPLETE / COMPLETE; exhaustive recognized-unsupported or unclassified
accounting is COMPLETE / PARTIAL. Integrity diagnostics remain independent
and unchanged. Normal completion never means full behavioral support.

### 13.2 Deterministic reporting and bounds

The writer emits UTF-8, no BOM, final LF, fixed field order and explicit
contract IDs/enum names, with canonical inventory ordering inherited from
the accepted model. Its schema version is independent of the coverage
profile version. It records import/source/tool identities, the manifest
metadata and reachable/unreferenced/unavailable partition, both statuses,
execution rationale, summary, per-category proof and counts, per-document
counts (including unlocated prerequisites), canonical upstream diagnostic
code/severity/span metadata, and every inventoried obligation with its
provenance, disposition/exclusion or gap/pending state, rationale and
evidence references. Diagnostic references are zero-based indices into
the original canonical diagnostic list, linking all equal records when
duplicate equal diagnostic values exist. Evidence links use metadata
anchors only; raw ASTs and diagnostic messages are not serialized.
Rationales and observations generated by the assessment and recognizer
describe rules and evidence, not source text. Supplied identity and
evidence strings retain their contractual values. No timestamps, absolute
checkout paths, random identifiers, durations or coverage percentages
are generated.

For every summary, inventoried = classified + evidence gaps + pending;
classified = supported + recognized unsupported + unclassified +
out of scope + suppressed. Counts are derived, never independently set
by callers of the writer. Counts do not constitute coverage certification.

| Allowance | Default |
| --- | ---: |
| Assessment work units | 4,194,304 |
| Admitted obligations | 1,048,576 |
| Encoded canonical report bytes | 134,217,728 (128 MiB) |

Work units charge prerequisite evaluation, independent annotation/node
and edge/document enumeration, expected identities, reconciliation and
proof construction. Admission of already-generated recognition outcomes
is independently bounded by the obligation limit; even a zero-work
assessment retains the admitted prefix. If admission or work is exhausted,
no exhaustive proof is asserted, and execution is INCOMPLETE with a
deterministic reason. The full original upstream diagnostic list is
retained. The byte bound applies to encoded output (not total JVM heap);
an oversized write throws `ReportLimitExceededException` and returns
no truncated document or new coverage decision. The same writer can be
reused after failure. Assessment and serialization are separate operations.

### 13.3 Acceptance evidence and verification

The following grouped traceability records the recovered approved
criteria and implementation evidence rather than substituting a new
numbered acceptance contract. Final developer verification is recorded
below.

| Approved criteria | Evidence |
| --- | --- |
| AC-7d-01–05 | Dedicated source-tooling package; unchanged Task 7b models; separately supplied upstream and recognition results; no acquisition, reanalysis, behavioral evaluation or runtime dependency; stateless concurrent invocation test. |
| AC-7d-06–17 | Independent nine-category population; positive empty proof; complete identity reconciliation; missing, unexpected and contradictory evidence tests; repeated edges and distinct provenance; unavailable versus unreferenced scope; seven assessment-owned CO-09 prerequisites. |
| AC-7d-18–25 | Existing model's independent status matrix and invariants; supported, partial, undetermined, interrupted and fatal-conflict assessment tests; positive exhaustive proof; known gaps retained; diagnostic/coverage separation. |
| AC-7d-26–40 | Independent schema v1, deterministic metadata, reconciled counters and provenance, encoded-byte boundary and reuse tests, deterministic work/obligation budgets, no dependency/profile/runtime/baseline change, ordinary regression; developer Maven verification accepted. |

| New test group | Invocations |
| --- | ---: |
| Assessment, independent inventory, statuses, prerequisites, contradictions, limits and isolation | 41 |
| Canonical metadata, derived counts, diagnostic references and byte limits | 7 |
| **New total** | **48** |

Java 25.0.1 compiled all source-tooling production and test sources with
the existing Jackson APIs. The standalone JUnit-compatible runner (not the
actual JUnit engine) reported **48/48 new tests and 5,451/5,451 total
invocations passed**, zero failures and zero compatibility-runner skips.
Offline Maven clean verify was attempted and failed before compilation
because the Spring Boot 4.2.1 parent POM is not cached. No assistant-side
Maven/JUnit or strict historical profile run is claimed.

**Developer verification (2026-12-29):** the developer reported ordinary
Java 25 Maven BUILD SUCCESS after implementation revision
`383367dab5a8004b02ded9995e20dc6b67090af9`: **5,451 tests run, zero
failures, zero errors, 20 established capability-based skips (5,431
passed)**. The reported counts match the expected regression exactly.
The final developer ordinary Maven verification gate is satisfied;
Task 7d is accepted and closed.

The approved Task 7e integration, historical characterization, reviewed
baseline acceptance and parent closure gates remain separate. The Task 6
semantic baseline, POM, existing upstream production implementations and
historical metadata artifacts are unchanged.

## 14. Task 7e.1 — Synthetic integration verification

The developer approved the Task 7e design and all 30 acceptance criteria
and authorized 7e.1 after the 7d verification. This increment adds
ordinary, test-only acceptance coverage over the already implemented
source-tooling pipeline. It requires no historical checkout, opt-in
profile, dependency, new production facade or source reacquisition.
All source fixtures are independently authored and exercise generic
static tooling only; no game-content extraction or execution is tested.

The existing contract (§§1–9) and approved 7c/7d implementation
contracts govern the tests. The prior approval is documented, but the
individual text of the 30 Task 7e criteria was not recoverable in this
session. The following is evidence against the existing contract and
7e.1 scope, not a replacement numbered acceptance contract or a claim
that all 30 criteria have been individually reconciled.

### 14.1 Integrated synthetic acceptance evidence

| Test group | Invocations | Evidence |
| --- | ---: | --- |
| Independent contract examples, hand-counted multi-document fixture and reachable empty document | 15 | All nine categories, all five dispositions, duplicate edge conservation, distinct occurrence/role identities, established empty categories and document accounting, supported and review-required roles, quotation/suppression precedence, independent integrity diagnostics. |
| Negative evidence, upstream failure and resource gates | 12 | Actual lexical, structural and dependency errors, missing semantic stage, semantic errors and resource exhaustion, changed source digest, mismatched manifest, omitted recognition evidence, fatal independent-inventory conflict, recognition/assessment/report bounds, retained justified findings, all five allowed status pairs. |
| Reproducibility, metamorphic, immutable replay and stress | 4 | Byte-identical independent checkouts with differing manifest insertion order, whitespace and duplicate-occurrence relations, concurrent replay after source files are removed, deterministic 256-occurrence stress fixture. |
| **New total** | **31** | Ordinary tests; no historical profile. |

`CompletenessPipelineIntegrationTest` uses real source verification,
include/structural resolution, semantic analysis, recognition, assessment
and serialization. The independent mixed fixture expects 37 obligations
across CO-01–CO-09 in counts 6, 7, 3, 6, 1, 3, 2, 2, 7:
27 supported, 1 recognized unsupported, 3 unclassified, 3 out of scope,
3 suppressed, no gaps or pending obligations. The assessment is
COMPLETE / PARTIAL and the independent unresolved reference diagnostic
is retained without changing its supported static role. The fixture
oracle checks original spans, identity, retained evidence and the
manifest/reachable/unreferenced partition. Two active directives to the
same document give two dependency obligations but only one analyzed
document population.

`PipelineReportAssertions` independently checks the JSON projection
against the immutable assessment, including complete ordered obligation
identity, rationale and evidence addresses, canonical diagnostic
code/stage/severity/span and references, coverage/import identities,
manifest metadata, category proofs, and per-category, per-document and
overall conservation of all classified/gap/pending counts. The mixed
fixture also checks that synthetic identifier/literal markers and
absolute checkout paths are not exported. No historical report is
created or changed.

### 14.2 Verification and next gate

Base feature-branch revision
`b278b9290595002b71dfce50a57df6403a73a513` (Task 7d developer
verification closure); local reconstructed checkout tree matched the
remote tree exactly. Java 25.0.1 clean direct compilation of all
source-tooling production and test Java sources succeeded. The
standalone JUnit-compatible runner (not actual JUnit/Maven) reported
**31/31 new invocations and 5,482/5,482 ordinary invocations passed**,
zero failures and zero compatibility-runner skips. Offline Maven
`clean verify` was attempted; it stopped before compilation because
the Spring Boot 4.2.1 parent POM is uncached. No assistant-side
Maven/JUnit or strict historical run is claimed. The actual developer
ordinary Maven expectation is **5,482 reported tests, zero
failures/errors, 20 established capability-based skips (5,462 passed)**.

Production files, the POM, existing metadata manifests and reviewed
Task 6 semantic baseline are unchanged; the baseline SHA-256 remains
`601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33`.
**Developer verification (2026-12-30):** the developer reported BUILD
SUCCESS after implementation revision
`bbcf4f2a0bb215e76c3a13afdbb0a828de6d9212`: **5,482 tests run, zero
failures, zero errors, 20 established capability-based skips (5,462
passed)**. These counts match the expected ordinary Maven regression
exactly. The developer verification gate is satisfied; Task 7e.1 is
accepted and closed. Task 7e.2 historical metadata characterization is
next; 7e.3 reviewed baseline acceptance and 7e.4 parent acceptance/closure
remain separate pending gates.
No historical coverage or trilogy-wide compatibility is certified.


## 15. Task 7e.2 — Historical metadata characterization

The developer approved the 13 supplemental acceptance criteria (AC-7e.2-01
through AC-7e.2-13) and authorized implementation on 2026-12-30.
This increment is test tooling and an opt-in Maven profile only. It does
not implement, convert, export or reconstruct game content; it reports
metadata about static-language coverage from independently verified
local inputs.

### 15.1 Scope clarification and execution

The approved mandatory historical scope remains Zork I release 119,
serial 880429, using the committed independently reviewed manifest and its
existing pin. The newer approved recommendations request characterization
of all three inventories. The generic harness therefore also offers an
explicit `trilogy` mode, **conditional on independently reviewed canonical
manifests and SHA-256 pins for II and III**. The mandatory deferred
AC-6f-14-II and AC-6f-14-III certification gates remain open; neither
candidate characterization nor a successful test closes them. The
repository contains no reviewed manifests for II or III at implementation
time, so the all-three execution gate remains pending. No manifest is
generated or automatically approved by this task.

The new `completeness-corpus` Maven profile runs only
`CompletenessCorpusIT` in the integration-test phase, in addition to the
ordinary regression suite. It requires the explicit checkout root and
full importer revision. Use the actual clean implementation commit and
the already independently verified local historical checkout (no source
acquisition is performed):

```sh
mvn clean verify -Pcompleteness-corpus -Dzork.source.root="<verified local checkout>" -Dzork.importer.revision="<full implementation commit SHA>"
```

The default `zork.completeness.scope=zork1` exercises the previously
approved mandatory inventory. To request all three, additionally supply
the following explicit properties; there is no partial-trilogy fallback:

| Property | Required input in trilogy mode |
| --- | --- |
| `zork.completeness.scope` | `trilogy` |
| `zork.completeness.zork2.root` | Verified local release 63 checkout |
| `zork.completeness.zork2.manifest` | Independently reviewed canonical manifest path |
| `zork.completeness.zork2.manifest.sha256` | Independently reviewed exact manifest SHA-256 |
| `zork.completeness.zork3.root` | Verified local release 25 checkout |
| `zork.completeness.zork3.manifest` | Independently reviewed canonical manifest path |
| `zork.completeness.zork3.manifest.sha256` | Independently reviewed exact manifest SHA-256 |

The manifests are authenticated and checked against the full repository,
release, serial and revision pins in §8 and the Task 6 deferred-gate
documentation; each listed source file must match its independent byte
length and digest. Input properties for II/III supplied in single mode
are rejected rather than ignored. Neither manifest authentication nor
source verification proves an arbitrary Git checkout history; the
existing source-verification contract authenticates the reviewed
inventory's bytes and identity.

### 15.2 Candidate characterization, not acceptance

Reuse HistoricalSourceChecks, CorpusPrerequisites, SemanticCorpusIT's
canonical external-manifest reader and atomic publisher, the existing
source verification through completeness assessment pipeline, and the
independent assertion oracle from 7e.1. The oracle verifies canonical
projection including obligation counts by category and document,
diagnostics, and provenance against original AST occurrences. Each
inventory is run independently twice, re-verifying local bytes before
the repeat and after execution. Reports must be byte-identical.
Undetermined coverage, missing exhaustiveness evidence, evidence gaps,
pending obligations or interrupted execution fail the characterization
accounting gate, but recognized unsupported and unclassified findings
with exhaustive accounting do not.

Output is restricted to candidate metadata in
`target/completeness-corpus-results/`:

- `zork1-coverage-candidate.json` (and separate `zork2-coverage-candidate.json`
  and `zork3-coverage-candidate.json` for trilogy mode): canonical existing
  coverage-report schema v1, with independent import and manifest identities,
  all obligations, locations, reasons and diagnostic references.
- `coverage-candidate-index.json`: canonical index schema v1 containing
  `UNREVIEWED_CANDIDATE`, the requested inventory list, manifest and report
  SHA-256 values, per-inventory statuses, exhaustive-accounting flags,
  counts and their exact consolidated sum. This index is published last;
  the aggregate is descriptive only and is not a coverage certification.

Only known candidate outputs are removed before each run, so a failed
prerequisite cannot leave a stale index. Publication is atomic for each
file; an incomplete candidate index is not published until all requested
reports have been produced. Incomplete assessments that are successfully
serialized are retained as unreviewed evidence, then cause the accounting
gate to fail. No accepted baseline file or acceptance digest is writable by
this workflow. Existing reports and baseline resources are unchanged;
7e.3 must independently review the findings and decide what is acceptable.

### 15.3 Verification and acceptance evidence

Test-only `CompletenessCorpusReportTest` adds six ordinary synthetic
invocations: independent checkout reproducibility and source-text
exclusion; per-inventory isolation, index summation and order
independence; dependency failure accounting; invalid byte rejection;
scope, manifest and pin checks; candidate cleanup and baseline
isolation. The historical IT is not selected by an ordinary build.

| Supplemental criteria | Implementation evidence / pending gate |
| --- | --- |
| AC-7e.2-01–04 | Independent per-inventory reports and consolidated index; mandatory Zork I path and explicit all-three path. Release 119 execution verified; the supplemental all-three gate remains open because II/III require independent manifests. |
| AC-7e.2-05–08 | Existing profile and writer, independent projection and occurrence checks, conservation, independently repeated analysis. Developer release 119 historical run and independent candidate metadata reconciliation passed. |
| AC-7e.2-09–12 | Explicit source/tool/manifest prerequisites; opt-in integration profile; read-only reviewed evidence; unreviewed metadata index only. |
| AC-7e.2-13 | Developer ordinary Maven BUILD SUCCESS reported: 5,488 tests, zero failures/errors, 20 established skips (5,468 passed). AC-7e.2-13 satisfied; six new ordinary invocations reconcile with the previous 5,482 tests. |

The implementation environment did not have a Java 25 compiler or Maven
available and direct Git checkout access failed certificate validation;
the repository was inspected and edited via the connected GitHub API.
The available Java 21 compiler API parsed all five modified Java compilation
units without syntax errors (parse-only, not type checking); the updated POM
was parsed as XML and the four profile IDs verified. No actual Java 25
compilation, Maven, JUnit, historical run or independently accepted candidate
is claimed by the assistant-side implementation verification. Developer-side
historical evidence is recorded separately below.


### 15.4 Developer historical characterization and candidate reconciliation

On 2026-12-30 the developer reported BUILD SUCCESS for the opt-in
`CompletenessCorpusIT` after implementation commit
`96174c5d7ff1c97d978c507e6a34a264a4dc8aa9`:
**one integration test run, zero failures, zero errors, zero skips**,
3.261 s test elapsed. The reported statuses were COMPLETE / PARTIAL;
the index remained UNREVIEWED_CANDIDATE with one inventory. The test's
independent repeat, source verification and exhaustiveness gate passed.
The developer subsequently reported a separate ordinary Maven BUILD
SUCCESS: **5,488 tests, zero failures, zero errors, 20 established skips
(5,468 passed)**. This matches the expected six added ordinary invocations
exactly and satisfies AC-7e.2-13.

Both developer-supplied candidate files were inspected. The exact
20,534,952-byte report SHA-256
`799fcedefc63503581f3386e21bbee871c706d6d5eb396bc428a8ae777cedf86`
matches the developer log and candidate index. The exact 835-byte index
SHA-256 is
`00c2fee3fe4b0d670f71900632aa706de17aefa686e3bfa011ae502be5614fc4`.
The index identifies the signed-off manifest digest
`63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33`;
the report identifies release 119, serial 880429, the approved source
revision, implementation revision and coverage profile 1.0.0.

| Metric | Candidate count |
| --- | ---: |
| Manifest / reachable documents | 10 / 10 |
| Unreferenced / unavailable required documents | 0 / 0 |
| Exhaustive categories | 9 / 9 |
| Inventoried and classified obligations | 23,168 |
| Supported | 15,173 |
| Recognized unsupported | 1,167 |
| Unclassified | 764 |
| Out of scope | 5,763 |
| Suppressed | 301 |
| Evidence gaps / pending | 0 / 0 |
| Upstream diagnostics | 245 |

Independent reconciliation confirmed uniqueness of the 23,168 obligation
identities, exact disposition totals, per-category and per-document
conservation, exact index/report summary agreement, evidence presence on
every obligation, 983 in-range diagnostic references covering all 245
upstream diagnostics, and occurrence spans bounded by the corresponding
manifest byte lengths. This metadata review does not independently prove
the semantic correctness of all classifications.

All 245 upstream warnings match the existing reviewed Task 6 semantic
baseline (exact verified SHA-256
`601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33`),
including ordered code, severity, path, start/end offsets and starting
line/column after normalizing SEMANTIC to STATIC_SEMANTIC. The counts are
237 unsupported-property-form, 4 unsupported-declaration-context,
2 duplicate-declaration and 2 ambiguous-reference warnings. Neither the
Task 6 baseline nor any manifest was modified.

The candidate contains 1,931 unsupported or unclassified obligations at
1,693 distinct occurrence locations. All 237 review-required property
shapes are located at exactly the same source occurrences as the 237
recognized unsupported property roles (236 unclassified shapes and one
recognized unsupported shape). These are separate role obligations, not
additional unique underlying occurrences. Reader constructs account for
925 recognized unsupported obligations; top-level forms (379), property
shapes (236) and residual constructs (149) account for the 764 unclassified
obligations. The 17,104 in-scope obligations include 15,173 supported
(88.71% descriptive restricted-profile support, not language or runtime
certification).

**Gate status:** The approved mandatory release 119 historical
characterization is verified. Supplemental AC-7e.2-01's requested
all-three execution remains open pending independent manifests for II and
III; AC-6f-14-II / III are unchanged. The ordinary Maven regression is developer verified and AC-7e.2-13 is
satisfied. The candidate is
UNREVIEWED_CANDIDATE, not an accepted baseline; Task 7e.3 may review the
bounded release 119 evidence without claiming completion of the other
inventories. No implementation or baseline resource changes accompany
this verification record.

## 16. Task 7e.3 — Reviewed baseline acceptance

**Design and AC approved; 7e.3a metadata review completed and exact candidate
explicitly developer-approved. 7e.3b promotion and 7e.3c strict verification
are developer verified; Task 7e.3 is closed.** Scope: release 119 / serial
880429 only. The original candidate index remains UNREVIEWED_CANDIDATE;
reviewed acceptance is represented separately by the authenticated record.

### 16.1 Approved sequence and acceptance criteria

Review and reconcile the candidate against the approved restricted
coverage contract and independent previously accepted evidence (7e.3a).
After explicit developer approval, promote the inventory-specific
deterministic reviewed metadata (7e.3b), then verify unchanged acceptance,
meaningful deviation rejection, source identity rejection, determinism
and read-only operation (7e.3c). Reuse existing generic verification
infrastructure and introduce no new dependencies, source or game-content
exports, evaluation capabilities or coverage-contract amendments.

| Criterion | Requirement | Status |
| --- | --- | --- |
| AC-7e.3-01 | Correct historical source identity | Verified against reviewed manifest |
| AC-7e.3-02 | Candidate integrity against recorded fingerprint | Verified |
| AC-7e.3-03 | Reconcile unsupported classifications against coverage contract | Metadata review favorable |
| AC-7e.3-04 | Verify occurrences, counts and locations | Metadata conservation and span bounds verified; developer 7e.2 original-syntax oracle previously passed |
| AC-7e.3-05 | Independently justify assessment execution and language coverage conclusions | Metadata accounting reconciled; original prerequisite/exhaustiveness evidence from 7e.2 |
| AC-7e.3-06 | Resolve unexpected findings before promotion | No metadata discrepancy found; developer approved |
| AC-7e.3-07 | Explicit developer approval before baseline promotion | Satisfied |
| AC-7e.3-08 | Deterministic, version-controlled accepted baseline | Satisfied: authenticated reviewed fingerprint record committed |
| AC-7e.3-09 | Historical verification reproduces accepted assessment | Verified: strict historical comparison passed |
| AC-7e.3-10 | Meaningful deviations fail verification | Verified: ordinary synthetic regression passed |
| AC-7e.3-11 | Verification does not modify accepted baseline | Verified: read-only synthetic regression passed |
| AC-7e.3-12 | Unreviewed inventories cannot be accepted | Verified: scope-rejection synthetic regression passed |
| AC-7e.3-13 | Ordinary regression succeeds with no unexplained skips | Verified: 5,496 tests, zero failures/errors, 20 established skips |
| AC-7e.3-14 | Record accepted scope, limitations and deferred inventories | Satisfied: developer verification and scoped closure recorded |

### 16.2 Candidate review and reconciliation (7e.3a)

Independently calculated SHA-256 over the exact uploaded candidate bytes
(20,534,952 bytes) and matched the index fingerprint
`799fcedefc63503581f3386e21bbee871c706d6d5eb396bc428a8ae777cedf86`.
The candidate index's SHA-256 is
`00c2fee3fe4b0d670f71900632aa706de17aefa686e3bfa011ae502be5614fc4`.
The version-controlled manifest and Task 6 semantic baseline have the
expected SHA-256 values
`63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33`
and `601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33`.
The report's source identity and every manifest entry match exactly.
The candidate index contains one inventory only.

| Category | Supported | Recognized unsupported | Unclassified | Out of scope | Suppressed |
| --- | ---: | ---: | ---: | ---: | ---: |
| CO-01 | 956 | 0 | 379 | 0 | 0 |
| CO-02 | 1,906 | 4 | 0 | 696 | 3 |
| CO-03 | 1,558 | 237 | 0 | 0 | 0 |
| CO-04 | 4,414 | 1 | 236 | 0 | 0 |
| CO-05 | 1,071 | 0 | 0 | 0 | 0 |
| CO-06 | 5,252 | 925 | 0 | 5,067 | 235 |
| CO-07 | 9 | 0 | 0 | 0 | 0 |
| CO-08 | 0 | 0 | 149 | 0 | 63 |
| CO-09 | 7 | 0 | 0 | 0 | 0 |
| Total | 15,173 | 1,167 | 764 | 5,763 | 301 |

Independent metadata checks confirm all 23,168 unique classified
obligations, category and document conservation, no pending obligations,
no evidence gaps, all nine recorded category proofs, the ten-document
manifest/reachable partition, evidence identities, bounded occurrence and
declaration spans, and exact summary/index agreement. All 245 ordered
diagnostics match the reviewed Task 6 baseline after the previously
documented stage normalization. All 983 diagnostic links are in range,
match the evidence document, overlap the evidence span, and collectively
cover all upstream diagnostics.

The reviewed Task 6 baseline independently reconciles the 947 accepted
declarations (including per-kind counts), seven unaccepted declaration
candidates (including per-context counts), 959 symbols, 1,795 properties
(including all property roles), 2,856 expression classifications
(including per-kind counts), 1,071 references (including per-domain
counts), and nine include occurrences. The 237 review-required property
roles have exact one-to-one matching shape obligations (236 unknown-role
unclassified and one recognized unsupported); supported property roles
likewise pair exactly with supported shapes. Supported reference site
representation remains distinct from the two ambiguous target findings.

The eleven recorded gap rationale groups conform to the restricted
contract's dispositions: four declaration contexts, unknown active
top-level and residual constructs, property role and shape gaps, and
reader review requirements. CO-06's 925 recognized unsupported obligations
comprise 715 contextual reader-operation gaps, 144 quotation/inertness
gaps, 63 reader-evaluation operations and three suppression precedence
gaps. The corresponding accepted reader/value exclusions, typed syntax
and type-evaluation exclusions, and supported suppression/active-
interpretation exclusions pair exactly by occurrence identity. No
review-required suppression was simultaneously classified as suppressed
active interpretation. CO-01 and CO-08 occurrence identities are
disjoint. Exclusions use only the approved behavioral-evaluation and
reader-suppression rules.

**Review conclusion:** COMPLETE / PARTIAL is consistent with the
recorded exhaustive accounting, zero evidence gaps, and 1,931 recognized
unsupported/unclassified obligations at 1,693 distinct locations. This
is acceptance of metadata assessment fidelity under profile 1.0.0,
not complete language support, source semantics certification or
behavioral equivalence.

**Verification limitation:** this review independently checked candidate
metadata, contract rules, and the pre-existing reviewed inventory and
semantic summary/diagnostics. The source-level span verification and
independently repeated analysis remain the developer-reported successful
7e.2 historical execution; its assertion oracle checks occurrence
provenance against original syntax nodes. The review did not reacquire
historical source, independently replay that execution, reclassify every
source node from its raw syntax, or run another Maven build. No baseline
promotion or production-code modification is authorized by this record.
Release 119 is recommended for explicit developer approval of this exact
candidate before 7e.3b. Release 63 and release 25 remain uncharacterized
and unaccepted under the deferred manifest gates.

### 16.3 Explicit approval and reviewed baseline promotion (7e.3b)

The developer approved the exact candidate on 2026-12-30 after the metadata
review in §16.2. The accepted record is
`src/test/resources/zil/baseline/zork1-r119-880429-completeness.json`
(schema v1, REVIEWED_ACCEPTED). Its independently pinned SHA-256 is
`5a2cd2b1b9e6e8dfd736fc917a564ed776bec08b644a74bc96374b2dad2cbb1d`.
It retains the original candidate index and report SHA-256 values, reviewed
manifest digest, coverage profile, original importer revision, byte length,
statuses and counts. The approved report is 20,534,952 bytes; the compact
fingerprint record authenticates every byte without adding a redundant
20 MB report or any source content to the repository. The original candidate
report and index remain unchanged.

### 16.4 Strict reviewed verification (7e.3c)

The separate opt-in `completeness-verify` profile selects only
`CompletenessBaselineIT`. The existing characterization profile remains
unchanged and cannot promote a candidate. Verification accepts only the
reviewed inventory, authenticates the committed record before reading it,
loads the independently reviewed manifest, and reuses the existing
verified-source, repeated metadata assessment and occurrence/projection
assertion harness. No baseline digest override, candidate publication,
update or source acquisition is provided.

The canonical report includes an importer implementation revision that
naturally changes with each tool commit. For comparison only,
`CompletenessBaseline` projects the exact canonical tool object back to its
reviewed revision, preserving every other byte. A missing, duplicate or
mismatched canonical tool identity fails closed; an importer name, version,
profile, source identity, evidence location, rationale, diagnostic, count,
schema or ordering change remains significant. The actual run retains its
real importer identity and raw report SHA-256; unchanged reviewed bytes are
identified by the pinned report SHA-256. This is not a normalization of
assessment evidence. Verification performs no filesystem writes to source,
candidate or accepted resources; Maven writes only its normal build/test
outputs.

From a current checkout of the feature branch with Java 25 and the
independently verified local source checkout, run the ordinary regression
and the historical verification separately:

```bash
./mvnw clean verify
./mvnw -Pcompleteness-verify verify \
  -Dzork.source.root="<external release 119 checkout>" \
  -Dzork.importer.revision="$(git rev-parse HEAD)"
```

Expected historical verification output (the actual report fingerprint and
actual importer revision vary with the checked-out importer commit):

```text
Completeness corpus VERIFY: COMPLETE / PARTIAL; reviewed report SHA-256 799fcedefc63503581f3386e21bbee871c706d6d5eb396bc428a8ae777cedf86; actual report SHA-256 ...; importer revision ...
```

Eight ordinary synthetic tests cover the approved record and manifest,
corruption/missing/oversized record rejection, repeated verification and
read-only behavior, 40- and 64-character importer revision changes,
meaningful report mutation, tool identity validation, rejection of inventory,
manifest and incomplete accounting differences, and unreviewed scope
rejection. The prior 5,488-test ordinary regression is developer verified;
the expected ordinary count after this change is 5,496 (subject to actual
developer execution), with the prior 20 established skips. The Java 25 standalone compatibility runner compiled the generic source
tooling and new verification classes against the available Jackson 3.1.8
libraries, and executed all eight new synthetic test methods with a
standalone assertion shim (not the JUnit engine). All passed. It also
verified the exact approved report bytes, a changed importer revision
with identical remaining bytes, and rejection of altered metadata. The
strict historical checkout test and ordinary Maven/JUnit regression have
subsequently been developer verified (see §16.5). No additional language coverage, game content,
production parser code or earlier baselines are modified. The II/III
manifest/characterization gates remain open.

### 16.5 Developer verification and scoped closure — 2026-12-30

The developer reported a successful ordinary Maven regression on the
reviewed-baseline implementation, with **5,496 tests run, zero failures,
zero errors and 20 established skips (5,476 passed)**. The eight newly
added ordinary synthetic tests reconcile exactly with the prior 5,488-test
baseline.

The separate strict historical verification also reported BUILD SUCCESS
at importer revision `3662245da05abfba9842b34211f8f6425e4d05cb`:
one test (`CompletenessBaselineIT`), zero failures/errors/skips, elapsed
3.243 seconds.

```text
Completeness corpus VERIFY: COMPLETE / PARTIAL; reviewed report SHA-256 799fcedefc63503581f3386e21bbee871c706d6d5eb396bc428a8ae777cedf86; actual report SHA-256 7154b7035d0b40e8749506bbbc87e15df8b42312e664f3a5654fea203deb4d72; importer revision 3662245da05abfba9842b34211f8f6425e4d05cb
```

The differing raw report fingerprint is expected because the actual
importer identity is retained. The strict comparison succeeded with the
reviewed fingerprint after projecting only the canonical importer
implementation revision; the assessment metadata remained unchanged
under that comparison. The developer's reported results satisfy the
remaining AC-7e.3-09 through AC-7e.3-14, in conjunction with the prior
review, authenticated promotion and ordinary synthetic verification
evidence. All fourteen approved AC are satisfied for release 119.

**Disposition:** 7e.3a, 7e.3b, 7e.3c and Task 7e.3 are closed for
release 119 / serial 880429. This is a reviewed metadata assessment
acceptance, not a certification of complete language coverage. The
additional inventory characterization and acceptance gates remain open.
Task 7e.4 was the remaining parent review gate at the end of 7e.3;
its subsequent closure is recorded in §17. No scope expansion, baseline
mutation, production code change or new historical execution is implied
by this documentation-only closure.

## 17. Task 7e.4 — Parent acceptance and closure (2026-12-30)

The developer explicitly approved the consolidated parent acceptance review
and documentation-only closure on 2026-12-30. The decision accepts the
generic restricted static completeness-assessment mechanism, **not**
complete ZIL language support. The historical scope is Zork I release 119,
serial 880429, under the existing reviewed source manifest and coverage
profile 1.0.0. Tasks 7a–7d, 7e.1, release 119 characterization (7e.2) and
7e.3a–7e.3c are accepted within their recorded scopes.

### 17.1 Approved parent closure criteria and evidence

| Criterion | Requirement | Accepted evidence |
| --- | --- | --- |
| AC-7-P01 | Contract conformance | §§1–9 and accepted 7a–7d implementation and verification (§§10–13). |
| AC-7-P02 | Explicit incompleteness | Recognition and independent obligation accounting (§§12–13); reviewed unsupported/unclassified metadata (§§15–16). |
| AC-7-P03 | Independent completeness dimensions | Separate assessment execution and coverage statuses (§6); combined status verification (§§14–16). |
| AC-7-P04 | Deterministic assessment | Canonical reporting, independent repeated synthetic/historical analysis and comparison contract (§§13–16). |
| AC-7-P05 | Provenance preservation | Source/evidence identities and coverage/importer identity separation; verified inventory and authenticated report (§§11, 13, 15–16). |
| AC-7-P06 | Synthetic integration | All 31 new integrated ordinary invocations and developer regression verified (§14). |
| AC-7-P07 | Historical characterization | Pinned release 119 metadata candidate independently characterized and reviewed (§15). |
| AC-7-P08 | Controlled baseline lifecycle | Candidate characterization, explicit developer review, authenticated promotion and read-only strict verification are separate (§§15–16). |
| AC-7-P09 | Regression safety | Developer ordinary Maven BUILD SUCCESS and separate strict historical verification BUILD SUCCESS (§16.5). |
| AC-7-P10 | Scope integrity | Additional inventory characterization and certification explicitly deferred; mandatory remaining obligations retained (§17.3). |
| AC-7-P11 | Documentation and closure | This decision record, S-012 requirements and project-plan status reconciled. |

All eleven parent closure criteria are developer-approved and accepted.
The earlier approval of the 30 Task 7e design/acceptance criteria is
retained without asserting an individual retrospective mapping of their
unavailable text (see §14). The subsequent 13 supplemental characterization
criteria retain the explicit all-three execution deferral described in §15;
all fourteen reviewed-baseline criteria are satisfied for release 119 (§16.5).

### 17.2 Final verification evidence and identity

The ordinary developer Maven build reported BUILD SUCCESS: **5,496 tests,
5,476 passed, zero failures, zero errors and 20 established skips**.
The separate strict historical `CompletenessBaselineIT` reported BUILD
SUCCESS: one test, zero failures/errors/skips, elapsed 3.243 seconds.
The canonical reviewed outcome is **COMPLETE / PARTIAL**: assessment
execution is complete and restricted language coverage is partial.
Partial coverage is an explicit accepted finding, not a failure of the
assessment mechanism or a claim of complete language support.

| Identity | Value |
| --- | --- |
| Reviewed report SHA-256 | `799fcedefc63503581f3386e21bbee871c706d6d5eb396bc428a8ae777cedf86` |
| Actual verification report SHA-256 | `7154b7035d0b40e8749506bbbc87e15df8b42312e664f3a5654fea203deb4d72` |
| Verification importer revision | `3662245da05abfba9842b34211f8f6425e4d05cb` |

As established in §16.5, strict verification succeeded by projecting only
the canonical importer implementation revision; the remaining assessment
metadata matched the reviewed fingerprint. The two raw report identities
remain distinct. A repository comparison confirmed that the pre-closure
feature-branch head `ac23c88c9671a8ab159a1f490e01c3cec8f52c3a`
is one commit ahead of the verified importer revision and changes only
`docs/LANGUAGE_COVERAGE.md` and `docs/requirements/F-012.md`.
No additional implementation change or new test execution is attributed
to either documentation closeout.

### 17.3 Scope reconciliation and disposition

The developer-approved closure applies to the mandatory release 119
inventory only. The supplemental all-three execution obligation
(AC-7e.2-01 expanded scope) remains **OPEN**, deferred until independent
canonical manifests and reviewed pins for releases 63 and 25 are available.
The additional inventories require independent characterization, review
and accepted baseline verification; they have not been executed or
certified here. The mandatory Task 6 gates AC-6f-14-II and AC-6f-14-III
remain open and unchanged. Track these obligations under
[S-012](requirements/F-012.md#s-012--build-a-deterministic-zil-source-parser);
no trilogy-wide certification is implied.

**Disposition:** Tasks 7e.4, 7e and parent Task 7 are accepted and closed
within the approved restricted release 119 scope. Tasks 1–6 and all
accepted Task 7 subordinate results remain unchanged. S-012, F-012 and
the outstanding inventory obligations remain open. No new production or
test code, dependencies, manifests, coverage-profile amendment, baseline
regeneration or fresh Maven/historical run is required or claimed for
this documentation-only closure. This acceptance does not establish
executable translation correctness, runtime semantics, behavioral
equivalence or game-content reconstruction.
