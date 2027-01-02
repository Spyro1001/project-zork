# Deterministic metadata artifacts and graph-input contracts

**F-012 / S-012 / Task 9 — 2027-01-01**

**Status:** Ray approved the parent recommendations R1–R18 and
AC-9-01–40, then Task 9a recommendations R1–R16 and AC-9a-01–36 on
2027-01-01. This is the documentation-only record of those approvals.
Task 9a's contract design is approved; Task 9b is next for design review.
No implementation, new regression or historical execution is claimed.
The latest developer-verified ordinary Java 25 Maven baseline remains
5,772 reported, 5,752 passed, zero failures/errors, 20 established skips
(after documentation-only revision `8b776f21`; [Task 8 closure](EXPORT_ELIGIBILITY.md#76-task-8e3--developer-approved-parent-acceptance-and-closure-2027-01-01)).
Task 8 is closed. Task 9, S-012 and F-012 remain open.

## 1. Parent architecture and scope

Three distinct projections of existing immutable analysis results have
different guarantees: metadata inventory, diagnostics report, and validated
static graph input. Inventory and diagnostics can report incomplete or
failed analysis honestly; neither certifies consumer eligibility. Graph
inputs require matching positive eligibility and additional artifact-specific
validation. A result is not a publication permission or proof of runtime
behavior. The approved graph-input contract is restricted to independently
authored synthetic static-reference material; no historical game-content
export, source evaluation, historical graph reconstruction or runtime
world/agent model is in scope. No changes to the Task 8 policy are implied.

The existing `zil.export` package is the dedicated source-tooling boundary.
The upstream source manifest, static semantics, completeness and review
contracts remain authoritative for the observations they establish. In
particular `EvidenceSnapshotBinder` fingerprints evidence used for eligibility,
not all semantic payload values. The artifact service must own both the
eligibility check and projection of the same immutable inputs.
Source-manifest digest, decision-evidence digest and canonical artifact
digest are distinct; neither a fingerprint nor a deserialized decision is
authorization. Actual consumer-side enforcement belongs to Task 9d.

### 1.1 Approved recommendations

| ID | Approved criterion |
| --- | --- |
| R1 | Establish separate metadata inventory, diagnostics and graph-input contracts. |
| R2 | Keep artifact generation independent of parsing, semantic analysis, coverage assessment and eligibility evaluation. |
| R3 | Permit non-authoritative reporting of incomplete or failed analysis with explicit status and scope. |
| R4 | Require matching positive eligibility before constructing authoritative static-reference graph inputs. |
| R5 | Perform additional artifact-specific structural and integrity validation; do not interpret eligibility as schema validation. |
| R6 | Reuse existing immutable identities, provenance and typed analysis results. |
| R7 | Introduce independently versioned artifact schemas, separate from importer, coverage and policy versions. |
| R8 | Use explicitly typed, deeply immutable Java models rather than loosely typed maps or AST serialization. |
| R9 | Assign stable occurrence and relationship identities without relying on random UUIDs, memory addresses or collection iteration order. |
| R10 | Preserve meaningful source encounter order and canonically order unordered populations using explicit comparators. |
| R11 | Define byte-canonical JSON using existing Jackson 3 infrastructure and repository conventions. |
| R12 | Distinguish source, eligibility-evidence and artifact fingerprints. |
| R13 | Use all-or-nothing artifact construction and serialization, with no partially returned authoritative artifact. |
| R14 | Independently bound projection, validation, relationship population, serialization and output bytes. |
| R15 | Keep canonical content independent of timestamps, absolute filesystem paths, runtime environment and invocation timing. |
| R16 | Exclude runtime, simulation, persistence, Spring configuration and publication concerns from the artifact model and codec. |
| R17 | Establish provider-neutral wire contracts that do not depend on ZIL-specific AST classes, preparing for Task 11. |
| R18 | Preserve every previously accepted contract, historical baseline and deferred inventory gate. |

### 1.2 Approved parent acceptance criteria

| ID | Approved criterion |
| --- | --- |
| AC-9-01 | Inventory, diagnostic and graph-input artifacts have independently documented purposes and guarantees. |
| AC-9-02 | Each artifact has an explicit schema identity and version independent of source and importer versions. |
| AC-9-03 | Non-authoritative metadata reporting remains distinguishable from eligible downstream graph-input construction. |
| AC-9-04 | Artifact contracts consume existing typed analysis evidence without reparsing or evaluating source. |
| AC-9-05 | Artifact contracts preserve the distinction between known, unknown, unavailable, unsupported and excluded information. |
| AC-9-06 | Initial graph-input guarantees remain restricted to the approved synthetic static-reference scope. |
| AC-9-07 | Artifact models are deeply immutable and defensively copy supplied collections. |
| AC-9-08 | Source, importer, coverage profile, policy and artifact identities remain independently identifiable where applicable. |
| AC-9-09 | Artifact records retain original source-relative provenance without fabricating missing locations. |
| AC-9-10 | Occurrence identities remain distinct even when names, classifications or locations share characteristics. |
| AC-9-11 | Artifact-local identities are unique and all internal identity references resolve correctly. |
| AC-9-12 | Invalid or contradictory model construction fails explicitly. |
| AC-9-13 | Metadata inventories accurately reconcile available source, dependency, structural, semantic and coverage populations. |
| AC-9-14 | Incomplete and failed processing cannot be represented as exhaustive successful analysis. |
| AC-9-15 | Original typed diagnostic codes, severity, originating stages and available provenance are retained. |
| AC-9-16 | Independent findings are preserved without accidental deduplication or multiplication. |
| AC-9-17 | Diagnostic artifacts preserve applicable requirement outcomes, blocking effects and pending requirements. |
| AC-9-18 | Resource exhaustion and unavailable evidence remain explicitly identifiable. |
| AC-9-19 | Graph-input construction requires a matching positive eligibility decision under the approved consumer contract. |
| AC-9-20 | Missing, blocked, stale, unsupported or mismatched decisions are rejected before graph projection begins. |
| AC-9-21 | The checked immutable input and the projected input are identical in scope and evidence. |
| AC-9-22 | Every graph-input record identifies a positively established static observation within the supported scope. |
| AC-9-23 | Every relationship has valid endpoints, a recognized relationship type and supporting provenance. |
| AC-9-24 | Ambiguous, unresolved, computed or otherwise unsupported relationships are not converted into established graph relationships. |
| AC-9-25 | Artifact-specific validation failures prevent successful graph-input construction even when upstream eligibility is positive. |
| AC-9-26 | A rejected or failed authoritative operation produces no usable partial graph-input artifact. |
| AC-9-27 | Equivalent inputs produce byte-identical canonical JSON artifacts. |
| AC-9-28 | Meaningful source ordering is preserved and unordered populations follow explicit deterministic ordering rules. |
| AC-9-29 | Canonical artifacts exclude volatile environment metadata and absolute checkout paths. |
| AC-9-30 | Artifact fingerprints are calculated from exact canonical bytes and remain distinct from source and eligibility fingerprints. |
| AC-9-31 | Version-1 readers reject unsupported versions, malformed data, duplicate fields, invalid relationships and incompatible field types. |
| AC-9-32 | Accepted serialized artifacts round-trip to equivalent models and identical canonical bytes. |
| AC-9-33 | Projection, validation and serialization enforce explicit independent resource ceilings. |
| AC-9-34 | Resource exhaustion or serialization failure returns no misleading successful or partially serialized artifact. |
| AC-9-35 | Repeated, relocated, isolated and concurrent invocations produce equivalent results without mutable state leakage. |
| AC-9-36 | Independently authored synthetic fixtures and golden artifacts verify positive, negative and metamorphic behavior. |
| AC-9-37 | No new external dependencies, runtime coupling, source evaluation or historical game-content export is introduced. |
| AC-9-38 | Existing upstream contracts, reviewed baseline artifacts and historical inventory gates remain unchanged. |
| AC-9-39 | Ordinary Java 25 Maven regression verification succeeds with zero failures, zero errors, no unexpected skips and no unexplained reduction from the 5,772-test baseline. |
| AC-9-40 | Technical documentation, schemas, requirements, project plan and individual acceptance evidence are reconciled before explicit developer approval and parent closure. |

### 1.3 Implementation increments

| Increment | Responsibility | Status |
| --- | --- | --- |
| 9a | Artifact language, schema and consumer contracts | Developer-approved contract; documentation-only |
| 9b | Immutable artifact models and invariants | Next design review |
| 9c | Deterministic inventory and diagnostic projection | Pending |
| 9d | Graph-input projection, eligibility enforcement and validation | Pending |
| 9e | Canonical codecs and artifact fingerprints | Pending |
| 9f | Integration, verification and parent acceptance | Pending |

Task 10 end-to-end verification and Task 11 source-provider abstraction
remain pending. The provider-neutral wire contract must not serialize AST
class names or assume future provider implementation details. There is no
new dependency, execution, filesystem, network, runtime, persistence,
Spring configuration or publication obligation in these model/codec contracts.

## 2. Task 9a — approved artifact language, schema and consumer contracts

### 2.1 Artifact envelope and version

| Artifact kind (string) | Payload | Positive eligibility required |
| --- | --- | --- |
| metadata-inventory | Observed source and analysis populations | No |
| diagnostics-report | Typed findings, evidence and decisions | No |
| static-graph-input | Validated static relationships in approved scope | Yes at production boundary |

Each version-1 envelope requires `artifactKind` (closed tag),
`schemaVersion` (integer exactly 1), `origins` (ordered catalog of
typed evidence origins), and `payload` (the corresponding typed object).
An origin requires deterministic `originId`; the remaining identity and
scope fields are explicitly present or absent according to actual evidence:
`source`, `importer`, `coverageProfile`, `manifestSha256`,
`evidenceSha256`, `scope`. Reports retain incompatible origins without
merging them into a single positive snapshot. Static graph input requires
exactly one coherent, fully established origin. An absence is not a fabricated
identity, digest, pass or zero. Schema version is independent of release,
serial, Git revision, importer contract version and implementation revision,
coverage and eligibility policy versions. Incompatible wire changes need
a new version and explicit review.

Source identity retains repository, full Git revision, release, serial,
entry path, encoding and deterministic fingerprint of exact build options.
Do not expose arbitrary build-option values; the source manifest retains the
original values. Importer identity retains name, version and implementation
revision. Coverage profile and policy identities retain their separate
names/versions (including consumer identity for policy). Scope uses original
manifest membership/path, reachable discovery order, unreferenced partition
when established and unavailable required paths. Digests are SHA-256 text,
not evidence of authorization by themselves. Exact Java value types, framing
and field representation rules are settled by 9b, byte codec by 9e.

### 2.2 Location

Reuse the existing coordinates without conversion: offset zero-based
UTF-16 code units, line and column one-based (UTF-16 column), half-open
span, document-local zero-based expression index when established.
Paths are exact-case repository-relative. Location variants:
`SOURCE_SPAN` (document path, original start/end and optional expression
index), `DOCUMENT` (document path without a span), `UNAVAILABLE`
(no original source location, typed reason). No invented span or index.

### 2.3 Metadata inventory

Payload is typed observations of source manifest file path, raw byte length
and SHA-256; dependency scope, structural documents/top-level expressions;
accepted declarations and unaccepted candidates by kind; introduced symbol
occurrences by domain; properties by role and disposition; expression kinds;
reference resolution outcomes; coverage obligations and counts; producer
execution and accounting including exhausted limits. Retain the source/evidence
origin and stage for each population. Population dispositions:
`ESTABLISHED` (exhaustively accounted for; nonnegative observed count equals
population size), `PARTIAL` (nonnegative observed count only, no claim
about undiscovered population), `UNAVAILABLE` (no reliable count; absent
numeric count, not zero). Stage execution, coverage status and population
exhaustiveness are independent. Established zero, observed zero and an
unknown count are not equivalent. Reconcile established partitions with
upstream populations, including the seven disjoint coverage counts that
conserve `CompletenessSummary.inventoried`; do not reinterpret recognition,
coverage, scope or approval. Do not export raw source, literal values, ASTs,
symbol spellings or executable behavior.

### 2.4 Diagnostics report

Payload contains separate diagnostic, evidence, finding and decision
populations. Diagnostic identity, origin, stage, original code, severity
where defined, available location and typed details are retained.
Verification failures have their existing code and file or root scope,
not an invented severity/coordinate. Retain original `EvidenceId` and
`FindingId`, typed observations, their respective origins, finding primary
and additional evidence. Reconcile repeated carriage of the same original
diagnostic; retain genuinely independent occurrences and contradictory
observations without conflating or multiplying them. Decisions retain
requested and recognized policies, expected/observed origins, execution,
eligibility, outcomes, pending requirements, blocking reasons, requirement
effects and processing accounting. `RequirementId` is policy-relative.
An effect links a finding to an outcome, not a second finding. Preserve
unavailability, unknown applicability and exhausted resource evidence.
Use typed codes, locations and reasons, not unrestricted diagnostic,
exception or rationale prose or source-bearing semantic payloads. A
reported ELIGIBLE decision is descriptive even after reading the artifact.

### 2.5 Static graph-input

The version-1 graph language is a typed directed multigraph for independently
authored synthetic material. Nodes:

| Node kind | Observation |
| --- | --- |
| DOCUMENT | An accepted reachable document |
| DECLARATION | An accepted declaration occurrence |
| SYMBOL | An individually introduced symbol occurrence |
| REFERENCE | A positively established resolved reference occurrence |

Nodes carry deterministic identity, kind, origin, provenance, typed supporting
observation references and applicable classification/domain. Reference targets
are actual introduced symbol occurrences, not the declaration name or an
arbitrarily selected candidate. Each relationship carries its own deterministic
identity, kind, endpoints, origin, original provenance and typed support.
The closed relationship vocabulary is:

| Relationship kind | From | To |
| --- | --- | --- |
| DEPENDS_ON | DOCUMENT | DOCUMENT |
| DECLARES | DOCUMENT | DECLARATION |
| INTRODUCES | DECLARATION | SYMBOL |
| CONTAINS_REFERENCE | DOCUMENT | REFERENCE |
| RESOLVES_TO | REFERENCE | SYMBOL |

Require unique nodes and relationships, valid existing typed endpoints,
coherent support for each record, and conservation of required populations.
Distinct include occurrences connecting identical endpoints remain parallel
relationships. A declaration introducing several symbols produces distinct
symbol occurrence identities. Preserve established discovery and source
encounter order. Document dependencies retain their rooted DAG guarantee;
do not require the entire graph to be a DAG or synthesize transitive edges.
Unresolved, ambiguous, computed, absent or unsupported relationships cannot
be treated as established links. This is not game geography, executable
behavior, an agent's mental model or historical graph extraction.

### 2.6 Consumer and enforcement contract

Graph-input projection requires the actual successful dependency and semantic
producer results, established/verified source scope, complete execution and
complete applicable coverage, completed exhaustive review, matching positive
eligibility under `static-reference / strict-static-eligibility / 1.0.0`,
coherence of original producer results, and successful graph validation.
Earlier producer results available only as metadata are insufficient. The
protected operation must project the same immutable producer inputs checked
by the existing re-evaluating `EligibilityGate`; no caller substitution
or digest-only authority. Rejection precedes graph construction and returns
no usable partial authoritative artifact. Apply graph-specific invariants
independently of eligibility; reading a valid schema is not an attestation
that the original producer passed its gate. No new policy engine, policy
registry or broadened eligibility contract.

### 2.7 Identities, canonical representation and testing

Retain upstream stable evidence/finding IDs and policy-scoped requirement
IDs. New origin/occurrence/relationship identities are derived solely from
typed, versioned, domain-separated and unambiguously framed identity fields;
no UUID, JVM identity/hash, timestamp, display label or unordered iteration.
Identity is stable within its defined evidence snapshot, not promised across
edits. The exact formats, collision rules and model APIs are 9b decisions.
Canonical JSON follows the [manifest precedent](SOURCE_MANIFEST.md): UTF-8
without BOM, LF, two spaces, exactly one final LF, explicit property order,
case-sensitive deterministic sorting of unordered populations, preserve
meaningful order, canonical integer representations, SHA-256 lowercase
hexadecimal. Exclude volatile metadata, local paths and arbitrary source
payloads. Schema/reader rejects unsupported versions, duplicate fields and
malformed values; canonical artifact digest derives from exact bytes, not
the decision evidence digest. No partial artifact on construction, resource
or serialization failure; resource ceilings and detailed codec mechanics
belong to the appropriate implementation increments. Use independent
synthetic fixtures and golden bytes, positive/negative/round-trip,
conservation, relocation, permutation, concurrency and bounded-operation
testing. No historical content or baseline regeneration.

### 2.8 Approved recommendations

| ID | Approved criterion |
| --- | --- |
| R1 | Establish the three named version-1 artifact contracts and their distinct guarantees. |
| R2 | Use a common versioned envelope with an explicit evidence-origin catalog. |
| R3 | Reuse existing source, importer, coverage and policy identity semantics. |
| R4 | Fingerprint build-option values for artifact identity without projecting unrestricted values. |
| R5 | Preserve the existing source-coordinate system and explicitly represent unavailable provenance. |
| R6 | Distinguish established, partial and unavailable inventory populations. |
| R7 | Preserve typed diagnostics, review evidence, findings and eligibility decisions as separate populations. |
| R8 | Reuse existing stable evidence, finding and requirement identities. |
| R9 | Define static graph inputs as typed, directed multigraphs. |
| R10 | Distinguish declarations, introduced symbols and reference occurrences as independent node kinds. |
| R11 | Establish a closed version-1 relationship vocabulary with explicit endpoint constraints. |
| R12 | Require actual successful producer results and matching positive eligibility for graph-input projection. |
| R13 | Validate graph-input integrity independently of upstream eligibility. |
| R14 | Distinguish schema-valid serialized artifacts from trusted, positively established producer evidence. |
| R15 | Define canonical wire contracts without serializing ASTs, source narrative, arbitrary object internals or volatile environment data. |
| R16 | Keep provider abstraction, executable behavior, historical content reconstruction and broader consumer certification outside this increment. |

### 2.9 Approved acceptance criteria

| ID | Approved criterion |
| --- | --- |
| AC-9a-01 | Document all three artifact kinds, their purposes and consumer guarantees. |
| AC-9a-02 | Establish the common artifact envelope and independent schema versioning. |
| AC-9a-03 | Define artifact-specific required fields, types and absence semantics. |
| AC-9a-04 | Distinguish diagnostic reporting from authoritative graph-input production. |
| AC-9a-05 | Preserve independent source, importer, coverage, policy and artifact identities. |
| AC-9a-06 | Specify evidence-origin representation, including contradictory or unavailable identities. |
| AC-9a-07 | Reuse existing source identity semantics and preserve build-option identity through deterministic fingerprinting. |
| AC-9a-08 | Preserve exact-case, repository-relative source paths. |
| AC-9a-09 | Document the original coordinate and expression-index conventions without conversion. |
| AC-9a-10 | Explicitly distinguish source-span, document-level and unavailable provenance. |
| AC-9a-11 | Prohibit fabricated locations and fabricated evidence identities. |
| AC-9a-12 | Define established, partial and unavailable population dispositions. |
| AC-9a-13 | Distinguish confirmed zero counts from zero observed occurrences and unavailable counts. |
| AC-9a-14 | Document the required source, structural, semantic and coverage inventory populations. |
| AC-9a-15 | Require conservation of established populations using existing upstream accounting semantics. |
| AC-9a-16 | Define the separate diagnostic, evidence, finding and decision populations. |
| AC-9a-17 | Preserve original diagnostic stages, codes, severity where defined, and available provenance. |
| AC-9a-18 | Preserve independent findings and policy-relative requirement effects. |
| AC-9a-19 | Preserve pending requirements, unavailable evidence and resource exhaustion. |
| AC-9a-20 | Prohibit arbitrary diagnostic prose and source-bearing payloads in canonical metadata. |
| AC-9a-21 | Define the graph-input representation as a typed, directed multigraph. |
| AC-9a-22 | Define document, declaration, symbol and reference node kinds. |
| AC-9a-23 | Define the five supported relationship kinds and valid endpoint combinations. |
| AC-9a-24 | Preserve multiple symbol occurrences introduced by a single declaration. |
| AC-9a-25 | Preserve independently established parallel relationship occurrences. |
| AC-9a-26 | Require original typed evidence and provenance for every graph observation. |
| AC-9a-27 | Define graph population, endpoint and identity integrity invariants. |
| AC-9a-28 | Prohibit unresolved, ambiguous or unevaluated observations from becoming established graph relationships. |
| AC-9a-29 | Require actual successful dependency and semantic results from the coherent current input. |
| AC-9a-30 | Require matching positive eligibility under the approved strict static-reference policy. |
| AC-9a-31 | Specify graph-specific validation independently of eligibility evaluation. |
| AC-9a-32 | Distinguish serialized schema conformance from producer trust and authorization. |
| AC-9a-33 | Document deterministic identity, ordering and canonical representation requirements. |
| AC-9a-34 | Preserve existing upstream contracts, reviewed baselines and deferred historical inventory gates. |
| AC-9a-35 | Keep implementation, exact Java APIs, resource ceilings and codec mechanics assigned to subsequent increments. |
| AC-9a-36 | Record the approved contract and traceability to parent Task 9 acceptance criteria. |

### 2.10 Parent traceability

The 9a criteria establish language/contract obligations only. Model,
producer, codec and integration evidence for the parent criteria remains
pending. Parent criterion groups trace to 9a as follows; no parent
implementation criterion is certified by this design approval.

| Parent AC | Task 9a AC suffixes | Subsequent evidence |
| --- | --- | --- |
| 01–06 | 01–06, 12–16, 29–32, 34–35 | 9b–9f |
| 07–12 | 05–11, 21–27, 33 | 9b |
| 13–18 | 12–20 | 9b–9c |
| 19–26 | 21–32 | 9b, 9d |
| 27–32 | 02–03, 05, 07–11, 33 | 9e |
| 33–36 | 19, 27, 33, 35 | 9b–9f |
| 37–40 | 20, 28–36 | 9f |

The developer explicitly approved all parent and 9a recommendations
and criteria. This documentation records that approval and places 9b
next; no ordinary regression has been run for this documentation-only
increment. AC-6f-14-II, AC-6f-14-III and expanded AC-7e.2-01 remain mandatory,
open and deferred pending independently reviewed manifests and pins. The
reviewed release 119 COMPLETE / PARTIAL outcome and existing provenance,
upstream verification, semantic and completeness contracts remain unchanged.


## 3. Task 9b — Immutable artifact models and invariants

Developer approved R1–R18 and AC-9b-01–44 on 2027-01-01. This increment
implements passive Java 25 model values in `com.acf.zork.parser.source.zil.export`
and independently authored synthetic model tests. It does not implement
projection from producer results, graph authorization, JSON encoding/decoding,
or publication. No change to an upstream producer or dependency is needed.

### 3.1 Approved recommendations and implementation decisions

| ID | Recommendation |
| --- | --- |
| R1 | Use a sealed artifact hierarchy with independently validated aggregates. |
| R2 | Use immutable records and validated aggregate factories. |
| R3 | Reuse safe upstream classification and identity values, not source-bearing producer objects. |
| R4 | Make version and kind explicit in the common envelope. |
| R5 | Represent optional origin claims and sealed location variants. |
| R6 | Use separate strongly typed, deterministic, domain-separated identity families. |
| R7 | Fingerprint exact build option values independently of the future codec. |
| R8 | Use a sealed established/partial/unavailable population count. |
| R9 | Use typed population facets and overflow-safe conservation. |
| R10 | Separate diagnostic occurrences, review evidence, findings, decisions, outcomes and effects. |
| R11 | Derive deterministic diagnostic occurrence IDs, including multiplicity. |
| R12 | Use closed graph node and relationship types with original occurrence identity. |
| R13 | Use typed graph supporting observations and resolve every support link. |
| R14 | Check graph identities, endpoints, cardinalities, population and dependency topology independently. |
| R15 | Preserve meaningful discovery/source order and canonicalize unordered populations. |
| R16 | Enforce model resource ceilings, independent of codec byte and producer budgets. |
| R17 | Distinguish model consistency from evidence truth, producer trust or authorization. |
| R18 | Leave projection, enforcement, codecs, runtime integration and historical material out of scope. |

The sealed `Artifact` permits precisely `MetadataInventoryArtifact`,
`DiagnosticsReportArtifact` and `StaticGraphInputArtifact`. Their private
constructors are reached through checked `of` factories, optionally accepting
a stricter `ArtifactModelLimits`. All list fields are snapshots; duplicates
are rejected, not silently normalized away. Canonical order uses exact
case-sensitive identifiers and original document discovery/occurrence
coordinates; unordered origins, manifest members and reference links are
sorted. Meaningful proof and discovery sequences stay in supplied order.
Value equality and hash codes include the immutable payload.

### 3.2 Identity and model boundaries

For version 1, `ArtifactKeys` streams SHA-256 over a length-framed
domain string and typed fields. Every field uses a 32-bit big-endian count
of Java UTF-16 code units followed by the original big-endian code units.
Numeric fields use canonical base-10 strings; optional values use explicit
present/absent fields; sequences use explicit cardinalities. No JSON,
platform encoding, locale, Java object hash, UUID, or timestamp participates.
Build option maps use the existing exact case-sensitive key order and raw
Java string code units (including any isolated surrogate in the original
options); only the resulting digest is retained. Projected text must be
well-formed UTF-16, with no malformed surrogate pairs. This is the identity
framing contract, not the artifact byte codec. Independently tested
fingerprint domains include `artifact-build-options-v1`,
`artifact-origin-v1`, `artifact-diagnostic-v1`,
`artifact-graph-node-v1`, `artifact-graph-relationship-v1` and
`artifact-graph-observation-v1`. IDs use respectively the typed SHA-256
digest or `o1:`, `d1:`, `g1n:`, `g1r:`, `g1o:` and lowercase
hex. All supplied derived IDs are checked. The manifest identity, decision
evidence digest and future canonical artifact fingerprint remain separate.

`ArtifactOrigin` retains availability explicitly, while `ArtifactScope`
can retain an independently claimed manifest identity inconsistent with the
origin. Established scope must partition exact manifest members with the
entry first, no unavailable required paths and disjoint available populations.
Fully identified is a structural predicate, not verification. Locators are
span, document or unavailable, preserving original UTF-16 coordinates.
Inventory uses sealed counts and closed facets, with exact independently
specified totals and established partitions. Coverage categories conserve
the supplied total when all categories are established. Stage observations
and resource accounting remain separate from counts.

Diagnostic IDs combine original typed occurrence fields (including
related span, include target/cycle where applicable) with a contiguous
zero-based multiplicity ordinal. The model preserves distinct occurrences;
reconciliation of repeated carriage of the same original diagnostic is
assigned to the projector. Review evidence retains original IDs and typed
anchors/proofs, not original source-bearing observations or messages.
Findings have primary and additional evidence; outcomes retain their
policy-relative requirements; effects link an outcome and finding.
A positive reported decision requires structurally coherent complete
execution, coverage, accounting, identity, evidence and outcome claims.
This does not re-evaluate the policy, attest truth or certify applicability.

Graph values require one fully identified coherent origin and a matching
reported strict-reference eligibility claim. Graph IDs use typed occurrence
coordinates, owner where applicable, classifications and endpoints. Each
node/relationship must resolve to matching support and origin; unrelated
support cannot remain. Symbol introductions retain ordinary/review-required
classification; resolved targets must be ordinary. The independent totals
must reconcile with node and relationship kinds: documents + declarations
+ symbols + references; includes + declarations + symbols + twice
references. Declarations and includes occupy distinct document-local
top-level expression indexes with consistent source offset ordering.
The document dependency graph is checked for rooted reachability, cycles,
and depth-first first-discovery order, preserving parallel occurrences.
No runtime state or source spelling is retained.

### 3.3 Model construction budgets

| Limit | Hard maximum |
| --- | ---: |
| Origins | 1,024 |
| Manifest entries per origin | 10,000 |
| Graph nodes | 262,144 |
| Graph relationships | 524,288 |
| Logical model records | 4,194,304 |
| Logical links | 4,194,304 |
| UTF-16 code units per string | 65,536 |
| Aggregate string code units | 134,217,728 |
| Logical work units | 67,108,864 |

Smaller nonnegative allowances are supported; no caller can increase
the hard maxima. Budget accounting is local to an invocation and uses
subtraction-before-addition to avoid overflow. Work is a deterministic
logical estimate (records, links, charged visits and sort reservations
based on input size), not a JVM instruction/heap or elapsed-time limit.
Value constructors enforce hard per-value limits; aggregate factories enforce
their requested cumulative budgets. Limit failure is an `ArtifactLimitException`
with a typed limit, without a partial return. Separate projection and wire
resource controls are still required.

### 3.4 Approved acceptance criteria and implementation evidence

The criteria below are scoped to model construction; producer truth, actual
producer authorization and canonical bytes remain separate increments.

| ID | Approved criterion | Model evidence |
| --- | --- | --- |
| AC-9b-01 | Exactly the three version-1 artifact kinds. | ArtifactModelTest |
| AC-9b-02 | Reject inconsistent kind, schema or payload. | ArtifactModelTest |
| AC-9b-03 | All model values are deeply immutable. | All four model suites |
| AC-9b-04 | Defensively snapshot collections and expose immutable values. | ArtifactModelTest, StaticGraphInputArtifactTest |
| AC-9b-05 | Structural equality and matching hash codes. | All four model suites |
| AC-9b-06 | No retained source-bearing AST, prose or arbitrary producer objects. | Closed model types; source review |
| AC-9b-07 | Explicit availability of origin identity claims. | ArtifactModelTest |
| AC-9b-08 | Derive origin IDs independently of source, policy and artifact fingerprints. | ArtifactKeys, ArtifactModelTest |
| AC-9b-09 | Separate noninterchangeable ID types. | ArtifactModelTest |
| AC-9b-10 | Versioned unambiguous field, optional and sequence framing. | ArtifactKeys, ArtifactModelTest |
| AC-9b-11 | Exact build option fingerprint independent of map order. | ArtifactModelTest independent vector |
| AC-9b-12 | All referenced origins resolve. | MetadataInventoryArtifactTest, DiagnosticsReportArtifactTest, graph validation |
| AC-9b-13 | Three provenance variants preserve original coordinates. | ArtifactModelTest |
| AC-9b-14 | Reject duplicates and inconsistent derived identities. | All four model suites |
| AC-9b-15 | Established, partial and unavailable counts remain distinct. | MetadataInventoryArtifactTest |
| AC-9b-16 | Reject negative counts and incompatible facets. | MetadataInventoryArtifactTest |
| AC-9b-17 | Unavailable counts cannot invent a numeric count. | MetadataInventoryArtifactTest |
| AC-9b-18 | Established partitions conserve independently supplied totals. | MetadataInventoryArtifactTest |
| AC-9b-19 | Overflow-safe model arithmetic. | MetadataInventoryArtifactTest, StaticGraphInputArtifactTest |
| AC-9b-20 | Incomplete observations cannot assert exhaustive populations without supporting model evidence. | MetadataInventoryArtifactTest |
| AC-9b-21 | Retain original typed diagnostic stage/code/severity/location. | ArtifactDiagnostic, DiagnosticsReportArtifactTest |
| AC-9b-22 | Distinguish independently occurring projected diagnostics. | DiagnosticsReportArtifactTest |
| AC-9b-23 | Preserve upstream evidence and finding IDs. | DiagnosticsReportArtifactTest |
| AC-9b-24 | Validate evidence and primary finding links. | DiagnosticsReportArtifactTest |
| AC-9b-25 | Preserve and reconcile requirement accounting. | DiagnosticsReportArtifactTest |
| AC-9b-26 | Validate requirement effect links. | DiagnosticsReportArtifactTest |
| AC-9b-27 | Preserve contradictory observations without conflating origins. | DiagnosticsReportArtifactTest |
| AC-9b-28 | Reject contradictory reported positive decisions. | DiagnosticsReportArtifactTest |
| AC-9b-29 | Require exactly one fully identified coherent graph origin. | StaticGraphInputArtifactTest |
| AC-9b-30 | Four graph node and five relationship types. | GraphNode, GraphRelationship, StaticGraphInputArtifactTest |
| AC-9b-31 | Deterministic unique graph IDs. | StaticGraphInputArtifactTest |
| AC-9b-32 | Existing and permitted typed graph endpoints. | StaticGraphInputArtifactTest |
| AC-9b-33 | Graph ownership and cardinality. | StaticGraphInputArtifactTest |
| AC-9b-34 | Domain compatibility and eligible resolved targets. | StaticGraphInputArtifactTest, graph validation |
| AC-9b-35 | Preserve parallel relationship occurrences. | StaticGraphInputArtifactTest |
| AC-9b-36 | Require matching typed graph support. | StaticGraphInputArtifactTest |
| AC-9b-37 | Conserve supplied graph population summaries. | StaticGraphInputArtifactTest |
| AC-9b-38 | Rooted dependency DAG and first-discovery order. | StaticGraphInputArtifactTest |
| AC-9b-39 | Deterministic order, independent of unordered input permutation. | All four model suites |
| AC-9b-40 | Explicit bounded populations, strings, links and logical work. | ArtifactModelLimitsTest |
| AC-9b-41 | Reject invalid/exhausted construction without partial publication. | ArtifactModelLimitsTest |
| AC-9b-42 | Synthetic positive, negative, conservation, immutability, determinism and boundary tests. | Five test suites |
| AC-9b-43 | No projection, gate, codec, runtime, dependency or historical-content changes. | Scoped implementation diff |
| AC-9b-44 | Successful ordinary Java 25 Maven clean verify with no unexpected failure, error, skip or reduction in existing tests. | Pending developer Maven/JUnit verification |

The evidence above is implementation traceability, not final developer
acceptance of model criteria. AC-9b-44 is open; Task 9b is implemented
pending developer verification, not closed. Parent Task 9, S-012 and F-012
remain open. AC-6f-14-II, AC-6f-14-III and expanded AC-7e.2-01 remain
mandatory and deferred, with no new historical inventory runs.

### 3.5 Verification evidence (assistant execution)

The exact upstream parser source/test inputs and supplementary manifest schema
were verified against the feature branch before compiling with Java 25.
The production static parser plus new model classes compiled successfully.
Five JUnit-style synthetic test classes add 77 methods
(`ArtifactModelTest` 14, `MetadataInventoryArtifactTest` 17,
`DiagnosticsReportArtifactTest` 20, `StaticGraphInputArtifactTest` 20,
`ArtifactModelLimitsTest` 6). All 77 passed the available temporary
compatibility runner. The wider static-parser compatibility regression
reported 5,849 invocations, zero failed/skipped in this environment.
The temporary runner is not Maven/JUnit and does not certify JAR packaging,
actual JUnit discovery or the developer's platform-specific skips.
No strict historical integration suites were run. Ordinary Java 25
`mvn -o clean verify` was attempted but stopped before compilation:
the Spring Boot 4.2.1 parent POM is not cached and Maven Central is unavailable
in this environment. No dependency or build configuration was changed to
work around it. Latest actual developer baseline remains 5,772 reported,
5,752 passed, zero failures/errors and 20 previously established skips.
Expected developer count with 77 additions is 5,849 reported, but only the
actual developer run can establish AC-9b-44 and close this increment.
