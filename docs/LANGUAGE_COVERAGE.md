# Restricted ZIL language coverage and completeness

**F-012 / S-012 / Task 7a — 2026-12-29**

Status: developer-approved Task 7 parent design and Task 7a recommendations
and acceptance criteria; documentation-only implementation, pending final
developer review of the recorded contract. Tasks 7b–7e are not implemented.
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
AC-30 (developer approval and final review). The approved design
is recorded here; final developer review/closure and any requested
new regression evidence are distinct from that approval. Parent Task 7,
S-012 and F-012 remain open.

