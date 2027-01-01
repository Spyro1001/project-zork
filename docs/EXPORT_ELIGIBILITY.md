# Construct review and consumer eligibility

**F-012 / S-012 / Task 8 — 2026-12-30**

**Status:** Parent architecture recommendations R1–R10 and acceptance
criteria AC-8-01–AC-8-28 developer-approved. Task 8a contract, all eleven
recommendations and AC-8a-01–AC-8a-28 developer-approved on 2026-12-30;
ordinary developer Maven regression verified (5,496 tests, zero failures/errors,
20 established skips). Task 8a is accepted and closed. Task 8b recommendations R1–R13 and
AC-8b-01–AC-8b-36 are developer-approved and the immutable review/eligibility
model is implemented and developer-verified; Task 8b is accepted and closed.
Task 8c recommendations R1–R14 and AC-8c-01–40 are developer-approved;
policy-neutral aggregation is implemented, assistant-side Java 25 compatibility
verified and ordinary developer regression verified (5,721 tests, zero
failures/errors, 20 established skips). Task 8c is accepted and closed.
Task 8d R1–R16 and AC-8d-01–44 are developer-approved and implemented;
assistant-side Java 25 compatibility regression and ordinary developer Maven
regression verified (5,738 tests, zero failures/errors, 20 established skips).
Task 8d is accepted and closed. Task 8e R1–R18 and AC-8e-01–40 are
developer-approved on 2027-01-01. Task 8e.1 synthetic integration acceptance
tests are implemented and developer-verified. Task 8e.2 regression and scope
verification is complete (5,772 reported, 5,752 passed, zero failures/errors,
20 established skips). The developer explicitly approved the consolidated
acceptance disposition on 2027-01-01 after repeating the ordinary regression
with identical results. All 40 Task 8e and 28 parent criteria are accepted;
Task 8e.3, Task 8e and parent Task 8 are closed within the approved scope.
S-012, F-012 and the deferred historical inventory gates remain open.

## 1. Approved parent architecture

The remaining S-012 requirement is to report macros, conditional compilation
and computed forms requiring review and reject incomplete authoritative
exports. Task 7 supplies coverage evidence; Task 8 supplies a distinct,
consumer-specific eligibility decision over that evidence. The existing
[coverage contract](LANGUAGE_COVERAGE.md#7-coverage-gaps-source-defects-and-traceability)
explicitly does not authorize an authoritative export even when coverage is
complete. Task 8 operates on generic static tooling, independently authored
synthetic source and non-reconstructive historical metadata; no historical
game-content export or reconstruction, runtime semantics or execution.

| ID | Developer-approved recommendation |
| --- | --- |
| R1 | Separate language coverage from downstream eligibility. |
| R2 | Consumer-specific eligibility contracts, rather than a global validity flag. |
| R3 | Fail closed when required evidence is unavailable, contradictory or unsupported. |
| R4 | Preserve independent language, reference, integrity and prerequisite findings. |
| R5 | Reuse Task 7 recognition; no macro expansion, evaluation or new parser. |
| R6 | Determine blocking consequences by applicable consumer requirement, not severity alone. |
| R7 | Explain decisions with policy, evidence, rationale, identities and provenance. |
| R8 | Immutable deterministic decisions and ordering; no local paths or time. |
| R9 | Prefer explicit Java types and deterministic evaluation, no rules engine, policy scripting, Spring registry or feature flags. |
| R10 | Assess eligibility separately from publication; Task 9 owns artifact contracts. |

| Increment | Responsibility | Status |
| --- | --- | --- |
| 8a | Consumer eligibility and construct review contract | Developer verified and closed |
| 8b | Immutable review and eligibility model | Developer verified and closed |
| 8c | Deterministic review finding aggregation | Developer verified and closed |
| 8d | Consumer eligibility evaluation and enforcement contract | Developer verified and closed |
| 8e | Integration, verification and parent acceptance | Developer accepted and closed (8e.1–8e.3; §7.6) |

Tasks 9–11 are proposed sequential planning identifiers for deterministic
metadata artifacts/graph-input contracts, end-to-end verification and
source-provider abstraction. Their designs remain deferred. The accepted
Task 6 and 7 release 119 scopes, reviewed baselines, and open additional
inventory gates are unchanged.

## 2. Approved parent acceptance criteria

| ID | Criterion |
| --- | --- |
| AC-8-01 | Construct review consumes existing upstream analysis results. |
| AC-8-02 | Coverage status remains independent of eligibility status. |
| AC-8-03 | Consumer eligibility policies have explicit identities and requirements. |
| AC-8-04 | Eligibility requires positive evidence for every applicable prerequisite. |
| AC-8-05 | Missing required evidence prevents authoritative eligibility. |
| AC-8-06 | Contradictory required evidence prevents authoritative eligibility. |
| AC-8-07 | Unsupported required capabilities prevent authoritative eligibility. |
| AC-8-08 | Unclassified applicable constructs remain visible and traceable. |
| AC-8-09 | Macro-related review requirements are preserved without expansion. |
| AC-8-10 | Conditional compilation review requirements are preserved without execution. |
| AC-8-11 | Computed expressions remain unevaluated. |
| AC-8-12 | Reader evaluation review requirements are preserved. |
| AC-8-13 | Duplicate declarations retain their independent integrity findings. |
| AC-8-14 | Unresolved and ambiguous references retain their independent findings. |
| AC-8-15 | Blocking decisions identify the applicable consumer requirement and supporting evidence. |
| AC-8-16 | Non-blocking findings remain available for inspection. |
| AC-8-17 | Failed and incomplete upstream results cannot produce false eligibility. |
| AC-8-18 | Source, importer, coverage and policy identities remain distinguishable. |
| AC-8-19 | Original source provenance is preserved without fabricating unavailable locations. |
| AC-8-20 | Results and findings are immutable. |
| AC-8-21 | Finding ordering and policy decisions are deterministic. |
| AC-8-22 | Resource consumption is explicitly bounded. |
| AC-8-23 | Repeated, isolated and concurrent invocations produce equivalent results. |
| AC-8-24 | No evaluation, game-engine coupling or new external dependencies are introduced. |
| AC-8-25 | Existing reviewed baselines and upstream contracts remain unchanged. |
| AC-8-26 | Independently authored synthetic integration fixtures establish correct acceptance and rejection behavior. |
| AC-8-27 | Ordinary Java 25 Maven regression passes without unexpected failures or skips. |
| AC-8-28 | Documentation, requirements and acceptance evidence are reconciled before parent closure. |

## 3. Task 8a — Approved consumer eligibility and construct review contract

### 3.1 Responsibility and identity

Eligibility is a technical determination for a named consumer contract and
explicit evidence scope, not a global property of a source, permission to
publish, legal authorization, validation of a downstream schema or a claim
of runtime behavior. It is logically independent of Task 7 assessment
execution and coverage. Reuse the existing source/tool/profile identities
and provenance; do not redefine them.

A policy identifies its consumer, version, bounded declared purpose,
required stage contracts, required capability/obligation categories, required
integrity conditions and explicit applicability/exclusion rules. Stable
requirement identifiers identify the individual conditions. A decision binds
the exact policy identity, exact input/source and importer identities,
coverage identity and evidence snapshot/scope. A decision for one policy,
input, scope or profile must not authorize another. Missing or incompatible
identity evidence blocks authoritative eligibility. A policy cannot be
chosen implicitly based on which one happens to pass. Proposed policy
version semantics follow existing project conventions: compatible additions
are minor, incompatible requirement changes major, and non-semantic
clarifications patch; a decision cannot silently migrate across versions.

For initial implementation, prefer a fixed strict static-analysis reference
policy for independently authored synthetic material, requiring accepted
source, dependency, structure and semantics, completed exhaustive coverage,
all applicable static capability requirements and relevant integrity checks.
Actual downstream specification policies must wait for their own contracts.
A narrower policy is a future independently reviewed contract, not an
escape hatch for unsupported or unknown evidence. No permissive
authoritative override or user-editable policy language.

### 3.2 Three independent axes

Retain the upstream assessment execution and coverage statuses verbatim.
Proposed eligibility decision values: ELIGIBLE or BLOCKED. Separately
record the evaluation execution status (complete, incomplete, failed) and
the reason for blocking; an evaluation that cannot establish a decision
completely remains blocked. A completed evaluation can legitimately be
blocked. A failure is not evidence that every requirement failed.

| Upstream assessment | Strict reference eligibility | Reason |
| --- | --- | --- |
| COMPLETE / COMPLETE | Eligible only if all other required evidence is satisfied | Complete coverage is necessary, not sufficient. |
| COMPLETE / PARTIAL | Blocked | Strict reference scope requires all applicable support. |
| COMPLETE / UNDETERMINED | Blocked | Exhaustive accounting unproved. |
| INCOMPLETE / UNDETERMINED | Blocked | Required evidence unavailable. |
| FAILED / UNDETERMINED | Blocked | Required stage failed. |

Conceptually a future narrower authoritative policy could accept globally
partial coverage only with positive, independently established exhaustive
coverage in its own required scope and proof that every remaining gap is
outside that scope. No such policy is approved here. Undetermined relevance
is blocking; do not filter out unsupported obligations to obtain a pass.
Diagnostic availability is separate: partial metadata findings can be
reported with their original status and uncertainty even when authoritative
eligibility is blocked. They are not an eligible authoritative artifact.

### 3.3 Requirements and evidence

Evaluate named requirements against the original accepted results (and their
typed evidence), not diagnostic text, warning counts, a reviewed baseline
match or a caller-supplied Boolean. Proposed requirement dispositions:

| Disposition | Meaning |
| --- | --- |
| SATISFIED | Positive, scope-matched evidence establishes the requirement. |
| UNSATISFIED | Positive evidence establishes a violation or unsupported required capability. |
| UNDETERMINED | Required evidence missing, contradictory or not sufficiently scoped. |
| NOT_APPLICABLE | Explicit policy rule and positive scope evidence establish irrelevance. |

Eligibility is granted only when evaluation completed successfully,
the required population has been independently established and reconciled,
all applicable requirements are satisfied, and any exclusion is justified.
An absent or unrecognized requirement is not NOT_APPLICABLE. An incomplete
evaluation retains known findings and explicitly accounts for pending
requirements; it cannot be eligible. No vacuous success for an empty or
unrecognized policy. No threshold/percentage, severity-based shortcut,
manual suppression or default-to-success path. Distinguish missing evidence,
contradictory evidence, failed stage, coverage gap, integrity defect,
unknown applicability and resource exhaustion in review outcomes.

### 3.4 Construct review findings

Preserve existing exact context rules and provenance in [Task 7](LANGUAGE_COVERAGE.md).
Classification is occurrence- and obligation-specific, not symbol spelling.
Do not reparse, expand, evaluate or attempt to guess source semantics.

| Evidence | Review treatment |
| --- | --- |
| Recognized macro-related capability gap | Retain the established role and unsupported obligation; block if applicable. |
| Possible macro or conditional context without positive classification | Retain unclassified/review outcome; do not infer execution or branch choice. |
| Recognized conditional compilation or computed form | Preserve only the established role, capability and context; no evaluation. |
| Percent/double-percent or other reader-evaluation review | Preserve existing context precedence including nested/inert contexts. |
| Unknown active form/property/reference representation | Preserve its exact upstream classification and applicability; no silent omission. |
| Duplicate declarations or ambiguous/unresolved references | Preserve the independent integrity finding; no arbitrary target choice. |
| Missing source or failed stage | Retain available stage evidence; no fabricated accepted model or span. |
| Explicitly out-of-scope evaluation or suppression | Retain justification; exclude only affected responsibility, not all neighbors/descendants. |

One finding can affect multiple requirements; distinguish occurrence
identity from requirement identity. Preserve independent findings at the
same location, relate multiple pieces of evidence without reclassifying
them, and do not multiply the same finding merely because several
requirements depend on it. A blocking effect is policy-relative and must
identify its affected requirement, rationale and source evidence.
Informational findings remain inspectable. No independent evidence may be
silently erased by aggregation or a blocking decision.

### 3.5 Boundaries, determinism and enforcement

Keep core eligibility evaluation stateless and isolated from runtime,
publication, filesystem/network access or artifact serialization.
Invocation-local immutable results retain exact original checked identities,
stage/requirement/occurrence anchors and deterministic order using
upstream canonical order plus stable policy requirement identity and
tie-breaker. Never construct a missing source span. Preserve source-relative
rather than absolute paths; no timestamps in canonical decision metadata.

Account independently for policy/evidence traversal, requirement/finding
count and evaluation work. Exhaustion yields a blocked result retaining
honest bounded findings; exact ceilings and public Java model/API are
reviewed in 8b–8d. Reuse upstream budgets rather than silently relaxing them.
No additional dependencies or configurable plugin infrastructure.

Task 8 establishes the enforcement contract: a future authoritative
consumer must require matching positive eligibility before invoking its
artifact-building/publication operation, and must reject stale, missing,
blocked or mismatched decisions. A review result is not itself an artifact
or a security credential. Task 9 owns artifact contracts; consumer-side
enforcement remains required at the actual downstream boundary. Task 8
does not create or publish actual historical game specifications or graphs.

### 3.6 Independent synthetic acceptance examples

All examples are generic and independently authored. Expected outcomes
are specified independently of the implementation.

| Case | Expected result under strict reference policy |
| --- | --- |
| Valid minimal authored fixture with verified matching identities and accepted exhaustive static evidence | Eligible; no claim beyond the policy scope. |
| Complete coverage but required duplicate/ambiguous reference | Blocked by integrity, coverage unchanged. |
| Macro/conditional capability unsupported in active context | Blocked by relevant requirement; no execution. |
| Unknown potentially active form | Blocked by unresolved support/applicability. |
| Established suppression or excluded evaluation with all other applicable requirements satisfied | Exclusion retained; does not alone block. |
| Upstream reader-evaluation review in otherwise inert context | Preserve existing precedence; block where applicable. |
| Missing dependency, failed upstream stage, or incomplete coverage assessment | Blocked; retain any justified findings. |
| Different source, importer, coverage profile or policy identity | Blocked; do not combine incompatible evidence. |
| Empty, unrecognized, or incomplete policy/evidence population | Blocked. |
| Evaluation resource exhaustion after observing a gap | Blocked with incomplete/failed evaluation and retained observed gap. |
| Two identical runs, concurrent reuse, shuffled evidence where order is semantically irrelevant | Equivalent decisions and canonical ordering. |
| Attempted use of a decision for another consumer or input | Reject before artifact work. |

### 3.7 Approved Task 8a acceptance criteria

| ID | Criterion |
| --- | --- |
| AC-8a-01 | Define eligibility as scoped technical evidence, not global validity or publication authority. |
| AC-8a-02 | Preserve independent upstream execution and coverage statuses. |
| AC-8a-03 | Specify binary fail-closed eligibility and independent evaluation execution status. |
| AC-8a-04 | Specify consumer policy identity, version and scope. |
| AC-8a-05 | Bind decisions to matching source, importer, coverage and evidence scope identities. |
| AC-8a-06 | Define stable named requirement population, applicability and evidence contract. |
| AC-8a-07 | Define positive satisfaction, unsupported/violated, undetermined and justified exclusion dispositions. |
| AC-8a-08 | Require exhaustive applicable requirement reconciliation before eligibility. |
| AC-8a-09 | Reject absent, unknown, empty or incomplete policy populations. |
| AC-8a-10 | Define strict initial reference policy and prevent permissive overrides. |
| AC-8a-11 | Block partial coverage under strict policy without claiming the assessment failed. |
| AC-8a-12 | Block undetermined coverage, failed/incomplete required stages and mismatched evidence. |
| AC-8a-13 | Require independent source and reference integrity checks even with complete coverage. |
| AC-8a-14 | Define separately reviewed narrower policy requirements; no implied approval here. |
| AC-8a-15 | Preserve established macro, conditional, computed and reader review without evaluation or reclassification. |
| AC-8a-16 | Retain unknown active contexts and unsupported observations without guessing their effects. |
| AC-8a-17 | Retain independent integrity findings and justified exclusions without global suppression. |
| AC-8a-18 | Distinguish finding identity from policy requirement identity and blocking effect. |
| AC-8a-19 | Preserve non-blocking findings and diagnostic availability separately from authoritative eligibility. |
| AC-8a-20 | Record rationale and original provenance, including missing-span reasons. |
| AC-8a-21 | Specify immutable, canonically ordered, invocation-local results. |
| AC-8a-22 | Specify independent bounded accounting and fail-closed behavior on exhaustion. |
| AC-8a-23 | Define enforcement against missing, stale, mismatched or blocked results before artifact work. |
| AC-8a-24 | Separate evaluation, publication and downstream validation, with no runtime coupling. |
| AC-8a-25 | Preserve prior contracts, reviewed baselines and deferred inventory gates. |
| AC-8a-26 | Define independent synthetic positive, negative, integrity, scope and repeatability expectations. |
| AC-8a-27 | No executable changes, source reacquisition, historical content reconstruction or new dependencies in 8a. |
| AC-8a-28 | Developer approval of contract and criteria before Task 8b design; documentation-only regression verification before closing 8a. |

### 3.8 Developer approval (2026-12-30)

The developer explicitly approved recommendations R1–R11 and all 28 Task 8a
acceptance criteria as presented in the design review. The eleven recommendations
are: consumer-specific eligibility; independent status dimensions; independently
versioned policies; four requirement dispositions; fail-closed aggregation;
one strict reference policy; preserved construct review evidence; distinct findings
and policy-relative consequences; prevention of stale decisions; separation of
eligibility and publication; and established engineering constraints. The approved
contract is §§3.1–3.6, with acceptance criteria in §3.7. This is a
documentation-only increment; no executable implementation is claimed.

### 3.9 Developer regression verification and closure (2026-12-30)

The developer reported successful ordinary regression testing after the
approval documentation commits ending at `c4d72cd17c72aa3d16d2005c1650a8818b0752fe`:
**5,496 tests run, 5,476 passed, zero failures, zero errors, 20 established
skips**. This matches the expected unchanged ordinary Maven baseline.
AC-8a-28 is satisfied; all 28 Task 8a criteria are accepted and Task 8a is
closed. This is developer-reported verification; no additional assistant-side
Maven run, historical verification, executable change or baseline regeneration
is claimed. Exact Java records/enums, public interfaces, diagnostic identifiers,
accounting limits and test counts remain deferred to their respective increments.
This recorded checkpoint preceded Task 8b design approval; see §4 for the
subsequent implementation. Parent Task 8 remains open.


## 4. Task 8b — Immutable review and eligibility model

**Status:** Developer approved the 13 recommendations and all 36 acceptance
criteria on 2026-12-30. Implemented and assistant-side Java 25 verification
complete; subsequent ordinary developer Maven regression and Task 8b
acceptance are recorded in §4.6. Implementation starts from pinned branch head
`293925c12d1e578532d07d9c42befc8dea853997`.

### 4.1 Approved design recommendations

| ID | Recommendation |
| --- | --- |
| R1 | Four cohesive model groups: policy, evidence, review, eligibility. |
| R2 | Reuse existing source, importer, coverage and provenance identities. |
| R3 | Explicit immutable policy and independently declared requirements. |
| R4 | Independent upstream assessment, language coverage, evaluation execution and eligibility statuses. |
| R5 | Four distinct requirement dispositions, requiring evidence and justified exclusions. |
| R6 | Keep review findings distinct from policy-relative effects. |
| R7 | Retain independent construct, integrity, prerequisite and evidence-gap categories. |
| R8 | Use typed sealed evidence anchors; do not fabricate missing locations. |
| R9 | Enforce structural consistency, not policy evaluation, in constructors. |
| R10 | Fail closed at the result-model boundary for obviously inconsistent positive decisions. |
| R11 | Explicit pending requirements, review exhaustiveness and resource accounting. |
| R12 | Canonical ordered immutable collections, stable identities and referential integrity. |
| R13 | Java records/enums/sealed interfaces and composition; no rule engine, mutable public builder, framework or serialization dependency. |

### 4.2 Implemented public model

All new production types are under
`com.acf.zork.parser.source.zil.review`, peer to the completeness and
semantic packages. Twenty-seven Java files (including package documentation
and package-private value helpers) introduce the following contracts.

| Group | Types and structural contract |
| --- | --- |
| Policy | `ConsumerIdentity`, `PolicyIdentity`, `PolicyScope`, `RequirementId`, `RequirementCondition`, `EligibilityRequirement`, `ConsumerPolicy`: explicitly versioned, nonempty unique requirement population; typed stage, capability, integrity and identity/coverage prerequisite conditions; only the approved strict static-reference scope is represented. Capability-specific exclusions are explicitly declared using existing `ExclusionRule` values; mandatory prerequisites cannot be excluded. No policy is registered or executed. |
| Evidence | `EvidenceSnapshot` composes optional original `ZilParseRequest`, `ToolIdentity`, `CoverageProfileIdentity`, `CoverageScope` and `Sha256Digest`; `EligibilityContext` distinguishes expected and observed population. The digest is supplied identity text, not a newly computed or verified hash. Incomplete or contradictory evidence can be retained without manufacturing identities. `EvidenceId` names anchors. |
| Evidence anchors | Sealed `EvidenceAnchor` variants Construct, Integrity, Stage, Identity and Policy. Construct retains the exact obligation and optional original outcome, classification, provenance and exclusion. Integrity retains the original immutable semantic diagnostic and optional typed observation. Stage observation variants retain original prerequisite/category proofs, recognized immutable diagnostics, verification failures and unavailable-stage reasons. Identity preserves both claims and per-field structural comparison. Policy anchors retain policy/requirement/rule identity, not proof of applicability. Non-occurrence anchors expose absence and reason, never a synthetic span. |
| Review | `ReviewFindingKind`, `FindingId`, `ReviewFinding`, `ReviewReport`: independently identifiable policy-neutral observations referencing typed evidence. Review execution and exhaustive finding accounting are separate. `UpstreamCoverage` retains both original assessment statuses, optional when no assessment exists. Findings at the same original location stay distinct. |
| Eligibility | `EvaluationExecutionStatus`, `EligibilityStatus`, `RequirementDisposition`, `BlockingReason`, `RequirementOutcome`, `RequirementEffect`, `EligibilityResult`: explicit outcomes and rationales, many-to-many links without duplicated findings, required matching context and policy, retained block causes. |
| Accounting | `ProcessingAccounting` and `RequirementAccounting` hold independent nonnegative observed evidence/requirement/work counts, optional exhausted limit, pending IDs and population-establishment claim. Expected requirement population is the policy's declared list, not a counter invented from discovered evidence. Actual traversal limits and evaluator accounting semantics remain 8c/8d responsibilities. |

Review evidence is sorted by supplied reachable document discovery order,
portable relative path, original offsets and occurrence coordinates,
upstream stage precedence, existing obligation kind/role and stable evidence
ID; findings use the primary evidence order and finding ID. Policies,
outcomes, references, effects, exclusions and pending IDs have stable
canonical ordering. All collection inputs are defensively snapshotted and
duplicate internal identities rejected. ID generation and deduplication
from actual observations are deferred to Task 8c, not implemented by
constructors.

### 4.3 Model safeguards and deliberate limits

The result reconciles outcome IDs and pending IDs exactly against the
independently declared policy; duplicate, unknown, overlapping, missing and
dangling references are rejected. Effects retain known finding evidence in
the associated requirement outcome, while findings themselves have no
intrinsic blocking flag. The model supports a completed, blocked evaluation
over complete language coverage, including independent reference or
declaration integrity findings. It also supports missing policy/evidence,
failed or incomplete processing, and retained partial findings without
certifying a pending requirement. Absence of an assessment is distinct from
a failed assessment.

Supplied satisfaction requires positive non-policy evidence representation.
Exclusion requires a rule declared on the applicable capability requirement
and a matching original construct exclusion or category population proof;
unrelated prerequisite proof and policy text alone are insufficient. The
evaluator still must establish the evidence's truth and scoped sufficiency.
Unsatisfied and undetermined dispositions distinguish established
violations from missing/contradictory evidence and carry typed block reasons.

A supplied positive decision is rejected unless review and evaluation are
complete, review is exhaustive, the original upstream status is
COMPLETE/COMPLETE, identities and declared policy match, a nonempty
requirement population is reconciled, every outcome is satisfied or
justifiably excluded, at least one requirement is satisfied, no block reason
or resource exhaustion remains, and retained evidence is scope-matched. A
missing or unsupported supplied obligation contradicts strict complete
coverage. Blocked results retain reasons, including independent observed
gaps on resource exhaustion. A consistent positive record is **not** proof
of authorized evaluation. The actual fixed strict reference policy,
independent population discovery and capability applicability, trusted
evidence binding/digest construction, and rejection of forged, stale or
mismatched decisions at consumer boundaries remain Task 8d obligations.
No authoritative consumer or historical game-content artifact is implemented.

### 4.4 Approved Task 8b acceptance criteria and verification traceability

Model-level criteria are implemented; final acceptance including AC-8b-36
was established by the developer ordinary Maven verification in §4.6. Test class abbreviations:
P = ReviewPolicyTest; E = ReviewEvidenceTest; O = RequirementOutcomeTest;
R = EligibilityResultTest. All fixtures are independently authored synthetic
metadata, not historical game material or the registered 8d policy.

| ID | Approved acceptance criterion | Implementation/verification evidence |
| --- | --- | --- |
| AC-8b-01 | Consumer/policy identities explicit and immutable. | ConsumerIdentity, PolicyIdentity; P |
| AC-8b-02 | Policy version and declared scope independent. | PolicyIdentity, PolicyScope, ConsumerPolicy; P |
| AC-8b-03 | Stable unique requirement IDs. | RequirementId, ConsumerPolicy; P |
| AC-8b-04 | Reject empty policies and duplicate requirements. | ConsumerPolicy; P |
| AC-8b-05 | Reuse original source/importer/coverage/provenance types. | EvidenceSnapshot, EvidenceAnchor; P/E |
| AC-8b-06 | Explicit snapshot identity/scope; no fabricated absent identities. | EvidenceSnapshot, EligibilityContext; P/E/R |
| AC-8b-07 | Immutable independently identifiable findings. | ReviewFinding, FindingId; E |
| AC-8b-08 | Preserve approved review category distinctions. | ReviewFindingKind; E enum cases |
| AC-8b-09 | Retain upstream classifications/diagnostic identities. | Construct, Integrity, Stage anchors; E |
| AC-8b-10 | Independent co-located findings distinct. | ReviewReport ordering and finding keys; E |
| AC-8b-11 | Typed construct, integrity, stage, identity and policy anchors. | EvidenceAnchor; E |
| AC-8b-12 | Explicit unavailable source location, no invented span. | EvidenceAnchor optional location/reason; E |
| AC-8b-13 | Findings have no intrinsic policy-independent blocking decision. | ReviewFinding, RequirementEffect; E/R |
| AC-8b-14 | One finding may affect many requirements without duplication. | RequirementEffect and linked result; R |
| AC-8b-15 | Represent all four dispositions. | RequirementDisposition; O/R |
| AC-8b-16 | Retain outcome ID, rationale and evidence. | RequirementOutcome; O |
| AC-8b-17 | Satisfaction requires positive evidence representation. | RequirementOutcome and EligibilityResult; O/R |
| AC-8b-18 | Not applicable requires declared rule and supporting evidence. | RequirementOutcome, EligibilityRequirement, EligibilityResult; O/R |
| AC-8b-19 | Distinguish missing, contradictory and unsupported evidence. | BlockingReason, RequirementOutcome; O |
| AC-8b-20 | Independent original execution/coverage axes. | UpstreamCoverage; R |
| AC-8b-21 | Independent evaluation execution and eligibility. | EligibilityResult; R 96-case matrix |
| AC-8b-22 | Reject eligible failed/incomplete evaluation. | EligibilityResult; R matrix |
| AC-8b-23 | Reject eligible unsatisfied/undetermined requirements. | EligibilityResult; R matrix |
| AC-8b-24 | Reject eligible unreconciled population/unavailable identities. | EligibilityResult; R matrix, missing/mismatched policy and evidence tests |
| AC-8b-25 | Explicit pending requirements and incomplete processing. | RequirementAccounting; R |
| AC-8b-26 | Distinguish complete and incomplete zero-finding results. | ReviewReport; E |
| AC-8b-27 | Represent exhaustion and retain observed findings. | ProcessingAccounting, ReviewReport, EligibilityResult; E/R |
| AC-8b-28 | Reject dangling finding/requirement/evidence links. | ReviewReport, EligibilityResult; E/R |
| AC-8b-29 | Reject duplicate identities and contradictory accounting. | ReviewValues, ReviewReport, EligibilityResult; P/E/O/R |
| AC-8b-30 | Defensive immutable collections. | List.copyOf/ordered immutable results; P/E/O/R |
| AC-8b-31 | Canonical ordering independent of irrelevant insertion order. | ReviewValues and ReviewReport; P/E/O/R permutations |
| AC-8b-32 | Equivalent values have equal hash/equality. | Records and canonical collection equality; P/E/R |
| AC-8b-33 | Concurrent construction/access equivalent. | R concurrent independent construction and shared access |
| AC-8b-34 | No discovery, policy evaluation, execution, publication, runtime coupling or dependencies. | New review package only; import/source audit; POM unchanged |
| AC-8b-35 | Upstream contracts, baselines and deferred gates unchanged. | Pinned tree comparison and changed-path audit |
| AC-8b-36 | Synthetic tests, ordinary Java 25 Maven regression, reconciled docs/evidence. | Assistant-side Java 25 compilation and compatibility run passed; developer Maven regression verified in §4.6 |

### 4.5 Assistant-side verification and developer handoff (2026-12-30)

Four new test classes and one fixture helper add **182 ordinary test
invocations**: ReviewPolicyTest 21, ReviewEvidenceTest 33,
RequirementOutcomeTest 14, EligibilityResultTest 114 (including the complete
96-case status/disposition/identity/population matrix). A direct Java 25
compiler build of all pinned source-tooling production and test classes
succeeded using the previously available Jackson dependencies and temporary
JUnit-compatible runner. The complete ordinary source-tooling compatibility
suite executed **5,678/5,678 invocations with zero failures and zero skips**
on Linux (5,496 existing + 182 new). The compatibility runner is not actual
JUnit/Maven verification; neither the runner nor its dependencies were added
to the repository. A first compatibility run encountered one missing
workspace schema document; the exact pinned schema was restored and the
final complete run passed. All 394 pre-existing source-tooling Java/test
resource, schema and POM blobs used for verification matched the pinned
branch Git object IDs. Package audit found no runtime/engine, Spring,
filesystem/network, serialization or time/random-ID imports/calls.

Offline ordinary Maven clean verify was attempted with Java 25 and Maven
3.9.12, but failed before compilation because the unchanged Spring Boot
4.2.1 parent POM was not cached and Maven Central access is unavailable.
No actual assistant-side Maven/JUnit run, application packaging, historical
verification, source acquisition or baseline regeneration is claimed.
Developer should run ordinary Java 25 Maven clean verify on the feature
branch; expected **5,678 reported, 5,658 passed, zero failures/errors,
20 established platform-capability skips** if platform behavior is
unchanged. AC-8b-36 remains open pending that evidence. No changes to
upstream contracts, POM, manifest, reviewed historical baselines or
additional inventory gates. Task 8b is implemented, not closed.

### 4.6 Developer regression verification and closure (2026-12-30)

The developer reported the successful ordinary regression following implementation
commit `2206ccac6fdcc37d5070f430c3c4843ec15d2f8c`: **5,678 tests run, 5,658 passed,
zero failures, zero errors and 20 established skips**. The reported counts
exactly match the expected regression total (5,496 existing + 182 new).
AC-8b-36 is satisfied; all 36 Task 8b criteria are accepted. Task 8b is
closed. This records developer-reported verification; no new assistant-side
Maven execution, executable change, dependency change, historical verification
or baseline regeneration is claimed. Tasks 8c–8e, parent Task 8, S-012,
F-012 and the additional historical inventory gates remain open.
Next activity: Task 8c — deterministic review finding aggregation design.

## 5. Task 8c — Deterministic review finding aggregation

**Status:** Developer approved R1–R14 and AC-8c-01–AC-8c-40 on 2026-12-30.
Implemented starting from pinned branch head
`fa4e97c99ccef8629f36d0f14aa60fe76e9d678a`. Developer ordinary regression
verified and Task 8c accepted and closed; see §5.6.

### 5.1 Approved design recommendations

| ID | Recommendation |
| --- | --- |
| R1 | Stateless invocation-local aggregation service. |
| R2 | Consume existing typed upstream evidence exclusively. |
| R3 | Explicit evidence-to-finding mappings; never infer effects of unsupported constructs. |
| R4 | Deterministic evidence and finding identities using typed coordinates. |
| R5 | Deduplicate equivalent observations, not locations; preserve independent and contradictory evidence. |
| R6 | Retain exact upstream context and classification. |
| R7 | Preserve positive evidence and justified exclusions as well as findings. |
| R8 | Reconcile upstream inventories, outcomes and category population proofs explicitly. |
| R9 | Retain missing and contradictory claims and original provenance without fabrication. |
| R10 | Preserve independent assessment execution, language coverage, review execution and exhaustiveness. |
| R11 | Independently bound traversal, retained evidence, retained findings and logical work. |
| R12 | Reuse model canonical ordering and deterministic bounded traversal. |
| R13 | No policy evaluation, runtime execution, artifact generation or generalized registry. |
| R14 | Verify typed mappings, boundaries, repeatability, permutations, duplicates and concurrent invocations. |

### 5.2 Implementation and explicit boundaries

`ReviewFindingAggregator.aggregate(ReviewAggregationInput[, ReviewAggregationLimits])`
returns the existing immutable `ReviewReport`. It is an invocation-local,
policy-neutral service in the existing `review` package; only its private
session accumulates observations. `ReviewAggregationInput` supplies explicit
expected and observed identity claims, optional original assessment and
recognition results and, for interrupted pipelines, optional original
semantic/dependency results and source-verification failure. The assessment
already contains the upstream lexical, structural, dependency and semantic
diagnostic records and the exact stage/location obligations. Raw earlier
results supplement these observations, not rerun their producers. Earlier
stage success is not a substitute for the independent assessment population.

The assessment supplies the canonical inventory and outcome lists, positive
prerequisite outcomes, original upstream status pair and all category proofs.
Each inventoried identity without an outcome remains explicit. An absent
proof (including for a zero-count category) is not treated as a positive
empty population. Recognition, if supplied, is compared against these
observations and diagnostics; identical outcomes/diagnostics are deduplicated
while contrary or missing observations remain visible. The assessor's
seven independent prerequisite slots are not mistaken for recognition
omissions. Typed direct failures and unavailable stages retain the original
diagnostics, verification codes, stage status and missing-location reasons.
A completed review may be non-exhaustive and may retain a failed or partial
upstream result; it cannot claim a successful downstream decision.

The expected/observed identity claims are compared field by field. Original
producer identity, coverage profile and scope are checked against the
observed claims. Incompatible producer evidence retains its actual identities
rather than being relabeled; the digest is absent in that separate snapshot.
The observed digest is still a supplied claim, **not** a computed or
verified evidence hash. Task 8d establishes trusted binding and policy
applicability. Review exhaustiveness means coherent supplied populations
are reconciled, not independent proof of producer truth, authorization or
runtime equivalence.

| Typed observation | Review treatment |
| --- | --- |
| Recognized unsupported obligation | UNSUPPORTED_CAPABILITY, retaining original obligation and disposition. |
| Unknown active obligation | UNCLASSIFIED_CONSTRUCT, including macro-shaped and conditional-shaped source when no specialized role is positively established. |
| Reader-evaluation obligation/context | READER_EVALUATION; original context and exact obligation retained. |
| Typed computed expression annotation | COMPUTED_EXPRESSION (review information, not a claim of evaluated value); its separately justified evaluation exclusion is retained. |
| Supported ordinary outcome | Positive Construct anchor, no negative finding. |
| Suppressed/out-of-scope responsibility | JUSTIFIED_EXCLUSION and original exclusion rule. |
| Duplicate/unresolved/ambiguous semantic diagnostic code | Distinct Integrity anchor and finding; explicitly linked original construct evidence can supplement the finding without reclassification. |
| Original lexical, syntax, include and other semantic diagnostic | Stage diagnostic anchor; error findings are upstream prerequisites, not automatically language gaps. Other warnings remain available as original evidence. |
| Absent outcome or category evidence | Missing evidence or upstream prerequisite finding as applicable. |
| Conflicting producer observations, scope or identity claims | Distinct contradiction, mismatch or missing-evidence finding; retain both available claims. |

Task 7 does not establish a dedicated macro or conditional compilation role
from an unknown active form. Consequently 8c intentionally does **not**
manufacture MACRO_REVIEW or CONDITIONAL_COMPILATION classifications from
symbol spelling (including names that look familiar). Both synthetic cases
are explicitly tested as unclassified. The future presence of those enum
categories does not imply that their specific upstream support exists.
No extension of recognition, macro expansion, conditional execution,
semantic value evaluation or historical source reconstruction is included.

### 5.3 Identities, canonicalization and accounting

`ReviewKeys` encodes length-delimited typed fields using explicitly encoded
UTF-16 code units and Java SHA-256; evidence and finding namespaces are
`e1:` and `f1:`. Source request, importer/profile, manifest byte identities,
reachable partition, typed stage/obligation kind/role, original portable
path, occurrence and span coordinates provide stable keys. The supplied
evidence digest, diagnostic wording, JVM object identity, wall time and
local absolute paths do not participate. An unrelated observation in the
same source/scope does not rename an existing finding. Scope changes
intentionally distinguish evidence populations. No new digest verification
or export schema is provided.

Equivalent assessment and recognition observations share one anchor and
finding. When the same typed obligation has competing payloads, the
producer variant is separately retained and a contradiction links the
observations. Diagnostics use the full typed coordinate (including code,
related span or include target/cycle payload where present). If diagnostics
share an indistinguishable typed key but have different wording, the
coordinate anchor and one stable DiagnosticAlternatives group retain all
original payloads; wording determines only presentation order within this
group, never variant identities or classification. The group does not claim
that wording alone establishes a new independent occurrence. An identity
collision at the aggregation boundary fails review execution rather than
silently overwriting incompatible evidence.

The existing `ReviewReport.evidenceOrder` comparator is shared for bounded
batch preparation and report canonicalization; assessment inventory and
outcomes already use canonical upstream ordering. Producer traversal
precedence is expected/observed comparison, verification failure, assessment,
recognition, dependency and semantic results, with missing-stage findings
as applicable. Diagnostic and recognition batches reserve traversal/work
allowances before sorting; if admission cannot be bounded, the unadmitted
batch is not used and earlier retained evidence remains. Finalization uses
the canonical review ordering, including deterministic stable ID tie-breakers.

| Resource | Default | Accounting |
| --- | ---: | --- |
| Evidence traversal | 4,194,304 | Producer observations, obligation inventory visits, nested outcome evidence and attached diagnostic links; duplicate visits count. |
| Unique retained evidence anchors | 1,048,576 | Independent anchor admission limit; retained diagnostic alternatives use one coordinate-level group with bounded visits/work for its payloads. |
| Unique retained findings | 1,048,576 | Independent finding admission limit; references to an existing finding do not multiply it. |
| Logical aggregation work | 4,194,304 | Charges traversal, bounded batch preparation, scope/key metadata, comparisons, links and canonical finalization allowances. Logical units, not byte-count or CPU-time measurements; upstream source-tooling limits remain in force. |

Defaults derive from the existing recognition traversal and completeness
obligation/work ceilings. All four allowances accept zero and reject
negative values. `ProcessingAccounting.Limit.EVIDENCE_COUNT` distinguishes
anchor storage exhaustion from traversal and finding exhaustion. On the
first exhausted allowance the review is INCOMPLETE, non-exhaustive and
retains its original upstream statuses and already admitted evidence/findings
without dangling links. Exhaustion is represented in accounting and the
report rationale (a separate synthetic resource finding is not required,
especially when finding or anchor capacity is zero). Requirements visited
is zero: requirement outcomes, their resource budgets and enforcement belong
to 8d. This is a deterministic bounded static metadata operation over
already constructed upstream values; not a source parser, runtime or
hard wall-clock/byte-memory guarantee.

The existing public model is otherwise reused; small additive changes
include the shared comparator, the anchor-limit enum value, typed diagnostic
alternatives and a contradiction reason on unavailable-stage observations.
No upstream producer contracts, dependency, POM, historical reviewed
baseline, inventory gate or downstream artifact changed.

### 5.4 Approved Task 8c acceptance criteria and verification traceability

Design/implementation tests use independently authored synthetic metalanguage
fixtures and metadata; no historical acquisition or content execution. Test
abbreviations: A = ReviewFindingAggregatorTest; I = ReviewIdentityTest;
R = ReviewReconciliationTest; L = ReviewAggregationLimitsTest;
D = ReviewAggregationDeterminismTest; P = ReviewAggregationIntegrationTest.
AC-8c-40 is satisfied by the developer verification in §5.6.

| ID | Approved acceptance criterion | Implementation / verification |
| --- | --- | --- |
| AC-8c-01 | Consume existing typed upstream analysis results. | ReviewAggregationInput, A/P |
| AC-8c-02 | Reuse immutable Task 8b model and existing source identities. | ReviewReport, EvidenceAnchor, I/P |
| AC-8c-03 | Preserve original upstream assessment and coverage statuses. | UpstreamCoverage.from, A/P |
| AC-8c-04 | No reparsing, construct rediscovery or expression evaluation. | Typed mapping, source/import audit, P |
| AC-8c-05 | No consumer policy evaluation or eligibility determination. | ReviewReport-only API, requirementsVisited zero, A |
| AC-8c-06 | Stateless invocation-local aggregation. | Private Session, D |
| AC-8c-07 | Preserve recognized macro-related review obligations. | Existing upstream unknown-role boundary retained; potential macro remains unclassified, P |
| AC-8c-08 | Preserve conditional compilation review obligations. | Existing upstream unknown-role boundary retained; potential conditional remains unclassified, P |
| AC-8c-09 | Preserve computed-expression review obligations. | Typed expression annotation, P |
| AC-8c-10 | Preserve reader-evaluation classifications and context precedence. | Reader-role mapping, A/P |
| AC-8c-11 | Preserve unknown and unclassified applicable constructs. | UNCLASSIFIED_CONSTRUCT, A/P |
| AC-8c-12 | Preserve independent duplicate-declaration findings. | Semantic diagnostic typed mapping, A/P |
| AC-8c-13 | Preserve independent unresolved-reference findings. | Semantic diagnostic typed mapping, A/P |
| AC-8c-14 | Preserve independent ambiguous-reference findings. | Semantic diagnostic typed mapping, A/P |
| AC-8c-15 | Preserve prerequisite and upstream failure evidence. | Stage/construct anchors, A/P |
| AC-8c-16 | Preserve original provenance without fabricating source locations. | Exact original anchors, A/P |
| AC-8c-17 | Preserve justified exclusions and positive supporting evidence. | Construct/category anchors, A/P |
| AC-8c-18 | Generate deterministic evidence identities from stable typed coordinates. | ReviewKeys, I/D |
| AC-8c-19 | Generate deterministic finding identities independent of discovery order. | ReviewKeys, D |
| AC-8c-20 | Deduplicate equivalent observations without losing supporting evidence. | Outcome deduplication and diagnostic group, R |
| AC-8c-21 | Preserve distinct observations sharing a source location. | Typed identity, A/I |
| AC-8c-22 | Preserve equivalent constructs at different locations. | Original coordinates, A |
| AC-8c-23 | Detect contradictory observations without silent replacement. | Producer contradiction, retained anchors, R |
| AC-8c-24 | Preserve missing and mismatched identity evidence. | Exact per-field comparisons, A/I |
| AC-8c-25 | Reconcile observed evidence against established upstream populations. | Inventory/outcome/category reconciliation, A/R/P |
| AC-8c-26 | Distinguish established empty populations from missing population evidence. | Category proof or explicit absence, A/P |
| AC-8c-27 | Produce no dangling finding-to-evidence references. | Atomic anchor/finding admission, model validation, L/P |
| AC-8c-28 | Preserve independent aggregation execution and review exhaustiveness. | Independent execution/exhaustiveness, A/P |
| AC-8c-29 | Distinguish exhaustive zero-finding reports from incomplete zero-finding reports. | A/L/P |
| AC-8c-30 | Enforce independent traversal, evidence, finding and work limits. | ReviewAggregationLimits, L |
| AC-8c-31 | Account for duplicate observations even when deduplicated. | R |
| AC-8c-32 | Preserve valid observed findings on resource exhaustion. | Bounded partial admission, L |
| AC-8c-33 | Identify exhausted limits and prevent false exhaustiveness. | ProcessingAccounting, L |
| AC-8c-34 | Produce canonically ordered immutable reports. | ReviewReport canonical ordering, A/D/R |
| AC-8c-35 | Produce equivalent results for repeated and semantically equivalent permuted inputs, including bounded processing. | D/L/R |
| AC-8c-36 | Produce equivalent results across isolated and concurrent invocations. | D |
| AC-8c-37 | Preserve existing finding identities when unrelated evidence is added. | I/D/R |
| AC-8c-38 | Establish correctness through independent synthetic fixtures, boundary and metamorphic tests. | A/I/R/L/D/P |
| AC-8c-39 | No external dependencies, runtime coupling, historical baseline changes or additional inventory gates. | Changed-path and source/import audit |
| AC-8c-40 | Pass ordinary Java 25 Maven regression and reconcile documentation and acceptance evidence before closure. | Assistant-side Java 25 compilation/compatibility verified; developer Maven verified in §5.6 |

### 5.5 Assistant-side verification and developer handoff

Six new ordinary test classes and one synthetic fixture helper add **43
test invocations**: A 16, I 3, R 8, L 6, D 4, P 6. The tests include the
five disposition cases, all three independent integrity code mappings,
four independent limit axes at zero, one, below/exact/above the required
allowance, and repeated/concurrent permutations under complete and bounded
processing. Synthetic pipeline cases cover complete coverage with
integrity defects, unknown macro/conditional shapes, reader precedence,
computed evidence, an empty source, interrupted dependency resolution and
recognition without assessment.

Direct compilation with Java 25 of the pinned ordinary source-tooling
production and test suite succeeded. The temporary JUnit-compatible
runner and existing Jackson jars (not repository dependencies or changes)
executed **5,721/5,721 invocations, zero failures and zero skips** on Linux
(5,678 existing + 43 new). This is compatibility verification, **not**
actual Maven/JUnit verification. The unchanged POM's offline Java 25 Maven
3.9.12 clean verify failed before compilation because Spring Boot 4.2.1's
parent POM is uncached and Maven Central is unavailable in this environment.
No assistant-side actual Maven build success, historical verification,
game-content export or baseline regeneration is claimed.

Run ordinary Java 25 Maven clean verify on the feature branch. Expected
**5,721 reported, 5,701 passed, zero failures/errors, 20 established
platform-capability skips** if platform behavior is unchanged.
At this implementation handoff, AC-8c-40 and Task 8c closure remained pending.
The subsequent developer verification and closure are recorded in §5.6.


### 5.6 Developer regression verification and closure (2026-12-30)

The developer reported successful ordinary regression following implementation
commit `cad3a523143141f26a531a18f3a1a9dabd1fa560`: **5,721 tests run, 5,701 passed,
zero failures, zero errors and 20 established skips**. The counts exactly
match the expected total (5,678 existing + 43 new). AC-8c-40 is satisfied;
all 40 Task 8c criteria are accepted and Task 8c is closed. This records
developer-reported verification; no new assistant-side Maven execution,
executable change, dependency change, historical verification or baseline
regeneration is claimed. Task 8d (consumer eligibility evaluation and
enforcement contract) is next for design review. Tasks 8d–8e, parent Task 8,
S-012 and F-012 remain open. Additional historical inventory gates remain
deferred and unchanged.


## 6. Task 8d — Eligibility evaluation and enforcement

**Status:** Developer explicitly approved R1–R16 and AC-8d-01–44 on
2026-12-30. Implemented against pinned feature-branch head
`31995a91932e0fc60ddb652b652c11896e32fb18`; developer ordinary Maven
regression verified and Task 8d accepted and closed; see §6.6.

### 6.1 Approved recommendations

| ID | Recommendation |
| --- | --- |
| R1 | Dedicated stateless eligibility evaluator consuming policy-neutral aggregation. |
| R2 | One fixed versioned strict static reference policy. |
| R3 | Independently declared 20-slot requirement population. |
| R4 | Evaluate typed evidence, not diagnostic severity or prose alone. |
| R5 | Exact accepted prerequisite slots for each stage. |
| R6 | Exhaustive category population and obligation reconciliation. |
| R7 | Four dispositions and conservative category exclusion. |
| R8 | Independent source, declaration and reference integrity. |
| R9 | Independent requirement effects over original findings. |
| R10 | Conjunctive, non-permissive fail-closed eligibility. |
| R11 | Internal versioned computed evidence fingerprint, not a supplied claim. |
| R12 | Separate public result record from trusted enforcement. |
| R13 | Reject before entering protected consumer operation. |
| R14 | Independent requirement, evidence traversal, effect and work allowances. |
| R15 | Canonical, isolated and concurrent deterministic evaluation. |
| R16 | Preserve static tooling, existing producer/baseline contracts and Task 9 boundary. |

### 6.2 Implementation and trust boundary

`StrictStaticReferencePolicy.POLICY` declares 20 named requirements for
`static-reference / strict-static-eligibility / 1.0.0`:
six REQ-STG, nine REQ-CAP, three REQ-INT and two REQ-PRE slots. The policy
is a fixed immutable Java value; evaluator selection accepts only its exact
identity. The seven original assessor-owned prerequisites are evaluated
against six stage slots (the completeness stage requires recognition and
assessment evidence). Capability accounting uses the exact category proof
rule, original obligation identities, scope and corresponding typed
outcomes; known empty categories satisfy the requirement. Individual
exclusions require an approved producer role and declared rule; a nonempty
exhaustively accounted category uniformly excluded by one rule may be
NOT_APPLICABLE. Mixed supported and valid excluded obligations satisfy the
category. Preconditions cannot be waived.

`EligibilityEvaluator.evaluate(PolicyIdentity, ReviewAggregationInput)`
calls the existing aggregator itself. An overload accepts an optional
requested policy and explicit evaluation limits. The review remains
policy-neutral and retains original assessment and coverage statuses.
Stage and integrity evidence are independent, including typed unresolved
and ambiguous reference observations. Requirement effects point to the
original findings, and independent defects are not erased when another
requirement blocks. The evaluator visits every requirement unless bounded
termination intervenes; a completed blocked result is not an evaluation
failure.

`EvidenceSnapshotBinder.fingerprint(input)` prepares an internal
version-one SHA-256 fingerprint from the canonical typed decision-metadata
projection of the original producer review. The digest is length-delimited
UTF-16 code units, domain-separated, and includes original source/importer/
profile identities, manifest file identities and reachable partition,
upstream status pair, typed obligations/dispositions and exclusions,
exact prerequisite/category rule and context, semantic occurrence and
decision-relevant classification identities, stage observations and typed
integrity diagnostics. Caller identity-comparison anchors (which include
the digest claim itself) are excluded; the claims are checked separately
against the computed value. Diagnostic wording, rationale wording, source
text and non-decision semantic payload values are not fingerprint
predicates. This is an internal metadata fingerprint, not an artifact
schema, proof of producer truth, byte-level authentication or legal
permission. The caller must independently specify trusted expected input
identities; constructing a matching digest from arbitrary fabricated
producer records does not make those records trusted.

`EligibilityGate.requireEligible(policy, current, decision)` performs
deterministic re-evaluation using the fixed policy and trusted current
immutable input, requiring equality of the entire freshly produced
positive result, not merely its hash or status. The synthetic
`execute(..., Supplier)` operation is entered only after that check; the
consumer is responsible for using the same checked input. No token,
cryptographic signing, permission or new runtime consumer is introduced.
Task 9 will still own the actual downstream artifact contract/boundary.

### 6.3 Accounting

| Resource | Default |
| --- | ---: |
| Requirements visited | 1,024 |
| Evidence traversal | 4,194,304 |
| Requirement effects admitted | 4,194,304 |
| Evaluation work | 4,194,304 |

All allowances are independent, nonnegative and zero-capable. The existing
aggregator has its own independent ceilings; its immutable report is
retained even when the evaluation budget is zero. Evaluation charges
fingerprint preparation, evidence visits, named requirements, effect
admissions and logical work for outcome/link construction. On exhaustion
the current requirement is not committed, prior outcomes/effects remain,
the exact remaining policy IDs are pending and the result is blocked.
`EFFECT_COUNT` distinguishes effect exhaustion from finding count;
existing `ProcessingAccounting` retains visited requirements/evidence,
logical work and the exhausted limit. Effect count is observable from
retained result links. These are bounded logical allowances over already
built immutable upstream metadata, not a wall-clock or hard JVM memory
guarantee. Model construction/structural validation uses the existing
bounded review populations and canonical ordering.

### 6.4 Approved acceptance criteria and verification traceability

I = EligibilityEvaluationIntegrationTest (17 independently authored
synthetic test invocations); P = fixed policy; E = evaluator; B = binder;
G = gate; L = evaluation budget and limits. AC-8d-44 is satisfied by
the developer ordinary Maven verification in §6.6.

| ID | Approved criterion | Implementation / evidence |
| --- | --- | --- |
| AC-8d-01 | Implement explicitly versioned strict static reference policy. | P/I |
| AC-8d-02 | Establish requirement population independently of observed findings. | P/I |
| AC-8d-03 | Reject missing, unknown or incompatible policy identities. | E/G/I |
| AC-8d-04 | Prevent caller-defined permissive policy authorization. | P/E/G |
| AC-8d-05 | Reconcile evaluated and pending requirements against declared population. | E/L/I |
| AC-8d-06 | Consume existing typed upstream evidence and aggregation. | E/I |
| AC-8d-07 | Compute deterministic versioned decision-evidence fingerprint. | B/I |
| AC-8d-08 | Verify supplied digest claims. | B/E/I |
| AC-8d-09 | Preserve source, importer, profile and scope identities. | B/E |
| AC-8d-10 | Reject missing, contradictory or mismatched identities. | E/I |
| AC-8d-11 | Prevent unrelated positive evidence satisfying requirements. | E/I exact missing-stage slot |
| AC-8d-12 | Preserve original evidence/provenance without fabricated spans. | E, original immutable review |
| AC-8d-13 | Evaluate six stage requirements against exact prerequisite evidence. | E/I |
| AC-8d-14 | Evaluate nine capabilities against independently established populations. | E/I |
| AC-8d-15 | Distinguish established empty versus missing population. | E/I |
| AC-8d-16 | Require positive evidence for SATISFIED. | E/I |
| AC-8d-17 | Require established violation for UNSATISFIED. | E/I |
| AC-8d-18 | Represent missing/contradictory evidence as UNDETERMINED. | E/I |
| AC-8d-19 | Permit NOT_APPLICABLE only with declared rule and positive scope evidence. | P/E/I uniform exclusion |
| AC-8d-20 | Prevent local exclusions suppressing unrelated obligations. | E/I reader precedence |
| AC-8d-21 | Independently evaluate source integrity. | E |
| AC-8d-22 | Independently evaluate duplicate declaration integrity. | E/I |
| AC-8d-23 | Independently evaluate unresolved/ambiguous reference integrity. | E/I |
| AC-8d-24 | Associate findings with affected requirements without duplication. | E/I |
| AC-8d-25 | Preserve informational and non-blocking findings. | E/I |
| AC-8d-26 | Preserve original assessment and coverage statuses. | E/I |
| AC-8d-27 | Preserve evaluation execution independently of eligibility. | E/I |
| AC-8d-28 | Require every applicable requirement/global prerequisite. | E/I |
| AC-8d-29 | Block partial or undetermined coverage. | E/I |
| AC-8d-30 | Block incomplete/failed evaluation without losing evidence. | E/L/I |
| AC-8d-31 | Prevent vacuous eligibility or permissive overrides. | P/E/I |
| AC-8d-32 | Explicit reusable enforcement gate. | G |
| AC-8d-33 | Reject missing, blocked, failed/incomplete decisions. | G/I |
| AC-8d-34 | Reject different consumer/policy/source/importer/profile/scope decisions. | G, exact current value re-evaluation |
| AC-8d-35 | Reject stale/altered evidence and fabricated positive decisions. | G/I |
| AC-8d-36 | Reject before protected consumer work. | G/I invocation counter |
| AC-8d-37 | Independent requirement, traversal, effect and work limits. | L/I zero, below and exact |
| AC-8d-38 | Retain outcomes, findings, pending requirements and exhaustion reason. | E/L/I |
| AC-8d-39 | Immutable canonical decisions and effects. | E, original model |
| AC-8d-40 | Repeat and semantically irrelevant permutation equivalence. | B/E/I |
| AC-8d-41 | Isolated and concurrent equivalence. | E/I |
| AC-8d-42 | Synthetic positive, negative, contradictory, forged, stale and resource cases. | I, prior model and aggregation regression |
| AC-8d-43 | No external dependency, runtime coupling, publication, baseline or inventory-gate changes. | Changed-path and import audit |
| AC-8d-44 | Ordinary Java 25 Maven regression and reconciled docs/evidence before closure. | Developer verified in §6.6 |

### 6.5 Assistant-side verification and handoff

Direct Java 25 compilation of ordinary source-tooling production code and
test sources succeeded. The existing temporary JUnit-compatible harness
and existing Jackson jars (not repository dependencies) ran **5,738/5,738
invocations, zero failures and zero Linux skips** (5,721 existing plus
17 new synthetic integration tests). No historical integration test was
executed. The unchanged POM's offline Java 25 Maven 3.9.12 clean verify
was attempted but failed before compilation because the Spring Boot 4.2.1
parent POM is uncached. This is compatibility verification, not actual
Maven/JUnit verification; no Maven build success or historical verification
is claimed.

Developer should run ordinary Java 25 Maven clean verify on the feature
branch. Expected **5,738 reported, 5,718 passed, zero failures/errors,
20 established platform-capability skips**, assuming unchanged platform
behavior. At the implementation handoff, AC-8d-44 and Task 8d closure
remained pending; subsequent developer verification is recorded in §6.6. No downstream authoritative artifact, game-content
reconstruction, source acquisition or reviewed baseline regeneration is
part of this increment.

### 6.6 Developer regression verification and closure (2026-12-30)

The developer reported successful ordinary Maven regression following implementation
commit `8089405d12fbbd8d2d7c4711a96f09c744ddde8b`: **5,738 tests run, 5,718 passed,
zero failures, zero errors and 20 established skips**. The counts exactly match
the expected total (5,721 existing + 17 new). AC-8d-44 is satisfied; all 44
Task 8d criteria are accepted and Task 8d is closed. This records developer-reported
verification, not a new assistant-side Maven execution. No executable code,
dependency, historical verification, reviewed baseline or additional inventory
gate changed. Task 8e — integration, verification and parent acceptance — is
next for design review. Parent Task 8, S-012 and F-012 remain open. Additional
historical inventory gates remain deferred and unchanged.


## 7. Task 8e — Integration, verification and parent acceptance

**Status:** Developer approved R1–R18 and AC-8e-01–40 on 2027-01-01.
Design review is anchored at `f4646299e393324d967c1fb7069157192bc3600a`,
one documentation-only commit beyond developer-verified 8d implementation
`8089405d12fbbd8d2d7c4711a96f09c744ddde8b`. The ordinary regression
baseline is 5,738 reported, 5,718 passed, zero failures/errors and 20
established platform-capability skips.

### 7.1 Approved recommendations

| ID | Recommendation |
| --- | --- |
| R1 | Test and documentation increment by default; explicitly reconcile any production defect before changing implementation. |
| R2 | Exercise existing public APIs from a dedicated acceptance package; no new production facade or private implementation access. |
| R3 | Independently authored synthetic fixtures and independently specified outcomes; reuse accepted infrastructure without self-derived oracles. |
| R4 | Actual verified source through dependency, semantic, completeness, review, eligibility and enforcement, including multi-document references. |
| R5 | Independently establish expected source, importer, coverage and scope identities. |
| R6 | Verify independent status dimensions; no composite validity flag. |
| R7 | Independently establish exact 20-requirement population, evaluated/pending partition and supporting evidence. |
| R8 | Preserve recognition contract; no inferred macro/conditional semantics or extended obligations. |
| R9 | Preserve independent source, declaration and reference defects when other conditions block. |
| R10 | Distinguish positively established empty populations, justified exclusions, absence and contradiction. |
| R11 | Independently reconstructed equivalent inputs and decision-relevant perturbations verify fingerprint binding. |
| R12 | Exercise positive, blocked, missing, stale, mismatched, incomplete and fabricated decisions. |
| R13 | Instrument protected synthetic operations to establish zero work before rejection. |
| R14 | Independently verify upstream, aggregation and evaluation exhaustion, retained evidence, rejection and recovery; no raised limits. |
| R15 | Verify repeatability, isolation, concurrency and irrelevant permutation equivalence. |
| R16 | Preserve reviewed baselines with repository integrity audit; no regeneration or promotion. |
| R17 | Reconcile individually all 28 parent criteria; identify limitations rather than weaken them. |
| R18 | Require actual Java 25 Maven regression and explicit developer acceptance before closing 8e and Task 8; later tasks and deferred gates remain open. |

### 7.2 Approved acceptance criteria and implementation evidence

The five acceptance test classes below use only public source-tooling
contracts, independently authored static-metalanguage samples, and
test-local helper `EligibilityAcceptanceSource`. P = EligibilityPipelineAcceptanceTest,
V = EligibilityEvidenceAcceptanceTest, G = EligibilityEnforcementAcceptanceTest,
L = EligibilityResourceAcceptanceTest, D = EligibilityDeterminismAcceptanceTest.
References identify implemented evidence. The developer verified the
ordinary regression and explicitly accepted every criterion (see §7.6).

| ID | Approved acceptance criterion | Evidence | Final disposition |
| --- | --- | --- | --- |
| AC-8e-01 | Exercise existing public APIs without dependence on private implementation state. | P/V/G/L/D | Accepted |
| AC-8e-02 | Independently authored synthetic fixtures, no historical checkout or network dependence. | helper, P/V/G/L/D | Accepted |
| AC-8e-03 | Independently establish expected policy requirements, statuses, evidence relationships and consumer effects. | helper, P/V/G | Accepted |
| AC-8e-04 | Verified multi-document source through verification, dependency, semantic, recognition, assessment, review, evaluation and enforcement. | P | Accepted |
| AC-8e-05 | Independently establish expected source, importer, coverage and scope identities versus observed claims. | helper, P/G | Accepted |
| AC-8e-06 | Preserve original assessment execution and language coverage status. | P/V | Accepted |
| AC-8e-07 | Distinguish review execution/exhaustiveness and evaluation execution/eligibility. | P/V/L | Accepted |
| AC-8e-08 | Exact 20 requirement identities (six stage, nine capability, three integrity, two prerequisites). | helper, P | Accepted |
| AC-8e-09 | Evaluated and pending requirement IDs exactly and disjointly partition established policy. | helper, P/V/L | Accepted |
| AC-8e-10 | Established empty versus missing/unproved population; no vacuous success. | P/V | Accepted |
| AC-8e-11 | Retain unknown/unsupported classifications, evidence, occurrence identity and blocking effects. | V | Accepted |
| AC-8e-12 | Potential macro and conditional roles remain unclassified absent established specialized roles; no invented semantics. | V | Accepted |
| AC-8e-13 | Retain computed and reader-evaluation classifications, scope and context precedence without evaluation. | V, existing aggregation integration | Accepted |
| AC-8e-14 | Justified exclusions limited to applicable obligations; unrelated constructs not suppressed. | V | Accepted |
| AC-8e-15 | Independent source, duplicate, unresolved and ambiguous integrity findings remain traceable despite combined blockers. | P/V | Accepted |
| AC-8e-16 | Reconcile evidence, findings, outcomes and effects without dangling links, accidental duplication or fabricated provenance. | helper, P/V/L | Accepted |
| AC-8e-17 | Complete language coverage requires all additional positive applicable requirements/prerequisites. | P/V | Accepted |
| AC-8e-18 | Partial or undetermined language coverage never eligible under strict reference policy. | P/V/L | Accepted |
| AC-8e-19 | Actual verification, lexical, structural, dependency and semantic failures cannot establish eligibility; original evidence retained. | P | Accepted |
| AC-8e-20 | Missing, contradictory or incompatible evidence blocks without unsupported positive requirements. | V/G | Accepted |
| AC-8e-21 | Missing/unknown/incompatible policy cannot authorize; no permissive override. | G, existing evaluator | Accepted |
| AC-8e-22 | Independently reconstructed equivalent trusted input yields equivalent fingerprint and decision. | D | Accepted |
| AC-8e-23 | Decision-relevant evidence changes invalidate prior positive decision applicability. | G | Accepted |
| AC-8e-24 | Equal incorrect digest claims rejected; equality alone no authorization. | G | Accepted |
| AC-8e-25 | Reject incompatible consumer, policy, source, importer, profile, manifest or scope. | G | Accepted |
| AC-8e-26 | Missing, blocked, failed, incomplete, stale and fabricated decisions rejected before synthetic operation. | G/V/L | Accepted |
| AC-8e-27 | Matching current positive decision permits one protected operation and expected return value. | P/G/D | Accepted |
| AC-8e-28 | Independent invocation and side-effect instrumentation demonstrates zero consumer work on rejection. | helper, P/V/G/L/D | Accepted |
| AC-8e-29 | Representative upstream exhaustion distinguished and never eligible. | L | Accepted |
| AC-8e-30 | Independently enforce aggregation traversal, anchor, finding and work allowances; prevent false exhaustiveness. | L | Accepted |
| AC-8e-31 | Independently enforce evaluation requirement, traversal, effect and work allowances at zero/exact/insufficient boundaries. | L | Accepted |
| AC-8e-32 | Retain admitted evidence/findings, committed outcomes, pending requirements and exhaustion reason without authorizing consumer work. | L/G, existing model | Accepted |
| AC-8e-33 | Subsequent unrestricted valid invocations recover independently. | L/G | Accepted |
| AC-8e-34 | Repeated/independently reconstructed pipelines yield equivalent ordered evidence, findings, outcomes, accounting and decision. | D | Accepted |
| AC-8e-35 | Irrelevant permutation and checkout relocation preserve canonical decision metadata and fingerprint. | D | Accepted |
| AC-8e-36 | Isolated/concurrent invocations equivalent without mutable leakage. | D | Accepted |
| AC-8e-37 | No new dependency, runtime coupling, artifact production, execution, policy scripting, upstream amendment or unauthorized baseline change. | Changed-path and import audit; satisfied in §7.5 | Accepted |
| AC-8e-38 | Ordinary Java 25 Maven clean verify succeeds with zero failures/errors and no unexpected skips or unexplained regression reduction. | Developer regression verified in §7.5 | Accepted |
| AC-8e-39 | Individually reconcile all 28 parent criteria and disposition all integration criteria. | §7.4 traceability and §7.6 final review | Accepted |
| AC-8e-40 | Reconcile technical docs, requirements, plan, limitations, gates and developer verification before explicit closure. | Developer-approved documentation-only closure in §7.6 | Accepted |

### 7.3 Task 8e.1 test implementation and verification handoff

The independently declared fixture population includes an explicit reachable
root and dependency, unused manifest member, independently computed SHA-256
source file entries, and expected import/profile/scope identities prepared
separately from observed producer results. The actual public pipeline is
exercised without execution or artifact production. The gate's protected
operation returns only a synthetic value and records invocation and local
side-effect counts.

| Test class | Ordinary invocations |
| --- | ---: |
| EligibilityPipelineAcceptanceTest | 9 |
| EligibilityEvidenceAcceptanceTest | 6 |
| EligibilityEnforcementAcceptanceTest | 6 |
| EligibilityResourceAcceptanceTest | 9 |
| EligibilityDeterminismAcceptanceTest | 4 |
| Total | 34 |

The available environment has Java 21 runtime with the compiler module, not
the required Java 25 Maven toolchain. Direct compiler-module compilation
with Java 21 source/target succeeded for the existing static source-tooling
production subset (excluding the two Jackson-dependent codecs/writers) and
the new acceptance tests. A temporary test-only JUnit-compatible reflective
runner executed all **34/34 new invocations**, zero failures/skips.
This is targeted compatibility verification, **not** actual Java 25,
JUnit, Maven or whole-suite regression execution. The temporary harness
is not part of the branch.

Custom aggregation allowances are exercised through the public aggregator;
the evaluator and gate own fresh default-limit aggregation and do not
accept a caller-supplied review as authority. The integration therefore
checks bounded aggregation separately and verifies gate rejection against
bounded evaluation results including a normally eligible current input.
No artificial production injection seam was introduced; a structurally
valid failed decision record and an actual failed completeness assessment
exercise different negative paths. No claim that a real evaluation failure
was induced is made. Repeated, independently constructed and concurrently
mixed inputs check observable accounting as well as decisions.

Expected ordinary developer run: **5,772 reported, 5,752 passed, zero
failures/errors, 20 established skips** if the prior baseline and platform
behavior are unchanged. The expected count is 5,738 existing plus 34 new.
The assistant-side runner did not execute the existing 5,738 tests.
No production Java, POM, reviewed baseline, source manifest, historical
integration profile, or deferred inventory gate is modified.

### 7.4 Parent traceability and final disposition

| Parent criterion | Task 8e evidence IDs (suffixes) | Final disposition |
| --- | --- | --- |
| AC-8-01 | 01–05 | Accepted |
| AC-8-02 | 06–07, 17–18 | Accepted |
| AC-8-03 | 08, 21 | Accepted |
| AC-8-04 | 09–10, 17 | Accepted |
| AC-8-05 | 19–20 | Accepted |
| AC-8-06 | 20 | Accepted |
| AC-8-07 | 11, 18 | Accepted |
| AC-8-08 | 11–12 | Accepted |
| AC-8-09 | 12 | Accepted |
| AC-8-10 | 12 | Accepted |
| AC-8-11 | 13 | Accepted |
| AC-8-12 | 13–14 | Accepted |
| AC-8-13 | 15 | Accepted |
| AC-8-14 | 15 | Accepted |
| AC-8-15 | 16–17 | Accepted |
| AC-8-16 | 14–16 | Accepted |
| AC-8-17 | 19, 29–33 | Accepted |
| AC-8-18 | 05, 22–25 | Accepted |
| AC-8-19 | 16, 19 | Accepted |
| AC-8-20 | 22, 34, 36 | Accepted |
| AC-8-21 | 34–35 | Accepted |
| AC-8-22 | 29–33 | Accepted |
| AC-8-23 | 33–36 | Accepted |
| AC-8-24 | 37 | Accepted |
| AC-8-25 | 37 | Accepted |
| AC-8-26 | 01–36 | Accepted |
| AC-8-27 | 38 | Accepted |
| AC-8-28 | 39–40 | Accepted |

At the original implementation handoff, 8e.1 and 8e.2 were pending developer
verification. Both increments are now closed at the verified scope; see §7.5.
The developer subsequently explicitly approved the consolidated individual
review; every parent and integration criterion is accepted in §7.6.

The release 119 reviewed semantic and completeness baselines remain
unchanged; COMPLETE / PARTIAL remains the reviewed historical completeness
outcome. AC-6f-14-II, AC-6f-14-III and expanded AC-7e.2-01 remain mandatory
deferred obligations. Fresh read-only release 119 strict verification is
optional for this test-only increment absent upstream change; no new
historical execution or certification is claimed. Task 9 owns the actual
downstream artifact boundary. Tasks 9–11, S-012 and F-012 remain open.


### 7.5 Task 8e.2 — Developer regression and scope verification (2027-01-01)

The developer reported ordinary Maven BUILD SUCCESS after the Task 8e.1
implementation handoff at `5f6d10075565ef5f1adaeb33c462dd6ae8772097`:

| Measure | Task 8d baseline | Task 8e.1 verified result |
| --- | ---: | ---: |
| Reported invocations | 5,738 | 5,772 |
| Passed | 5,718 | 5,752 |
| Failures | 0 | 0 |
| Errors | 0 | 0 |
| Established skips | 20 | 20 |

The increase of 34 exactly matches the independently enumerated new
ordinary acceptance invocations. These are developer-reported ordinary
regression results; no fresh assistant-side Maven run or independently
captured build log is claimed.

The repository branch HEAD was independently checked at the implementation
revision above. Comparing it to the developer-verified Task 8d implementation
`8089405d12fbbd8d2d7c4711a96f09c744ddde8b` establishes exactly two intervening
commits, zero behind, and ten changed file paths: six newly added test-only
Java files (five test classes and one helper), and four documentation files.
No existing test, production Java, dependency, Maven profile, historical
source manifest, or reviewed baseline file changed. The six test-only
Java imports were checked: existing public source-tooling contracts,
JDK APIs, and existing JUnit APIs only; no simulation, runtime, publication
or additional external dependency coupling.

A separate recursive Git tree comparison against the previously verified
Task 7 importer revision `3662245da05abfba9842b34211f8f6425e4d05cb`
confirmed that all 175 pre-existing `src/main/` blobs were unchanged.
All 63 selected protected blobs (the existing test-resource tree,
historical baseline test harness package, provenance document, source
manifest schema and POM) retained their exact Git object identities.
The three specific reviewed release 119 evidence blobs were:

| Repository-relative resource | Git blob SHA-1 |
| --- | --- |
| `src/test/resources/zil/manifest/zork1-r119-880429.json` | `93bfa32e3a744e46c963e164419ecb8b734ab65c` |
| `src/test/resources/zil/baseline/zork1-r119-880429-semantic.json` | `e23dc976a4a7ea6fd21606fe6df034d12720f99f` |
| `src/test/resources/zil/baseline/zork1-r119-880429-completeness.json` | `23592ca7166c8e101a62da0368c11e18f3b4348c` |

These repository blob identities are not the independent historical
report SHA-256 fingerprints, which remain separately recorded in Task 7.
This audit establishes unchanged repository evidence, not a new historical
verification execution or expanded language support claim. The release
119 reviewed COMPLETE / PARTIAL outcome is preserved. The approved
test-only scope does not require another strict corpus execution absent
upstream change. No such run or new historical certification is claimed.

AC-6f-14-II, AC-6f-14-III and expanded AC-7e.2-01 remain open and deferred
in F-012/S-012 and the accepted Task 7 documentation. No historical
inventory has been broadened, promoted, regenerated or waived.

**Disposition:** AC-8e-37 and AC-8e-38 are satisfied for the approved
test-only scope. Developer verification completes 8e.1; the regression
and changed-path/baseline audit complete 8e.2. Both are closed.
The consolidated individual reconciliation of AC-8e-01–40 and AC-8-01–28
(AC-8e-39–40) and explicit developer approval remain the 8e.3 gate.
Task 8, S-012 and F-012 remain open; Tasks 9–11 remain pending.
This is a documentation-only closeout, not an implementation change.


### 7.6 Task 8e.3 — Developer-approved parent acceptance and closure (2027-01-01)

The developer reported a second ordinary regression BUILD SUCCESS following
the documentation-only 8e.2 closeout, with exactly the same result:
**5,772 reported, 5,752 passed, zero failures, zero errors and 20 established
platform-capability skips**. The acceptance review independently inspected
branch HEAD `8b776f2142fc37d351bd7b6341240255c92e797e` and confirmed it is
one commit ahead of test implementation `5f6d10075565ef5f1adaeb33c462dd6ae8772097`;
the only changes are the four project documentation files. Neither a new
assistant-side Maven run nor a fresh historical corpus verification is
claimed.

The developer explicitly approved the final consolidated disposition on
2027-01-01. All ten parent architecture recommendations (R1–R10) and all
eighteen Task 8e recommendations (R1–R18) are satisfied within the approved
scope. All **40/40 AC-8e-01–40** and **28/28 AC-8-01–28** are accepted.
The individual evidence/disposition matrices in §§7.2 and 7.4 complete
AC-8e-39. This closure record, the updated architecture, F-012/S-012
requirements and project-plan checkpoint satisfy AC-8e-40 and AC-8-28.
The developer verification and scope audit in §7.5 remain in force.

The acceptance reconciles the original approved contract, the previously
accepted 8a–8d subordinate model/aggregation/evaluation evidence and
the 34 new acceptance invocations, not a change to the approved criteria.
Over Task 8 the reported ordinary suite increased from 5,496 to 5,772
invocations (+276). The four verification layers remain distinct:
original upstream coverage, policy-neutral review, consumer-relative
eligibility, and the re-evaluating enforcement gate. The gate is exercised
only with synthetic protected operations; actual downstream artifact
contracts and their enforcement boundary belong to Task 9.

**Scope and limitations retained:**

- The release 119 reviewed semantic and completeness baselines are unchanged.
  The historical completeness outcome remains COMPLETE / PARTIAL.
- Potential macro/conditional contexts without positively established roles
  remain unclassified; the source-tooling pipeline does not expand or
  execute forms, evaluate computed values, or certify executable translation
  or runtime behavior.
- Resource allowances count deterministic logical work, not hard wall-clock
  or JVM memory limits. The internal metadata fingerprint is not a security
  credential or authentication of an upstream producer.
- Synthetic acceptance covers the fixed strict static-reference policy
  only; no actual game-content artifact or authoritative downstream
  publication is authorized or implemented.
- AC-6f-14-II, AC-6f-14-III and expanded AC-7e.2-01 remain mandatory open
  deferred gates. No additional historical inventory, manifest, baseline
  or trilogy-wide compatibility certification is created or claimed.

**Disposition:** Tasks 8e.3, 8e and parent Task 8 are developer accepted
and closed. Task 9 is next for a separate design review; Tasks 9–11,
S-012 and F-012 remain open. All additional historical inventory gates
remain deferred. This final closeout is documentation-only.
