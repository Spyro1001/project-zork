# Construct review and consumer eligibility

**F-012 / S-012 / Task 8 — 2026-12-30**

**Status:** Parent architecture recommendations R1–R10 and acceptance
criteria AC-8-01–AC-8-28 developer-approved. Task 8a contract, all eleven
recommendations and AC-8a-01–AC-8a-28 developer-approved on 2026-12-30;
ordinary developer Maven regression verified (5,496 tests, zero failures/errors,
20 established skips). Task 8a is accepted and closed. No executable
implementation, assistant-side test execution or baseline change is claimed.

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
| 8b | Immutable review and eligibility model | Pending |
| 8c | Deterministic review finding aggregation | Pending |
| 8d | Consumer eligibility evaluation and enforcement contract | Pending |
| 8e | Integration, verification and parent acceptance | Pending |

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
Task 8b is next for design review; parent Task 8 and Tasks 8b–8e remain open.
