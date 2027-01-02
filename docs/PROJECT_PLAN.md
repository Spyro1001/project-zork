# Project Zork — Development and Research Runbook

**Draft v0.1 — December 16, 2026**

| Project attribute | Value                                                        |
|---|--------------------------------------------------------------|
| Project name | Project Zork (working title)                                 |
| Project owner | Raymond Hedgecock                                            |
| Current phase | Phase 1 — Core architecture                                  |
| Primary language | Java 25                                                      |
| Development methodology | Incremental, feature-driven                                  |
| Project type | Legacy software modernization and AI research infrastructure |
| Source license | MIT, subject to repository verification                      |
| Research framework | Affective Constellation Framework (ACF)                      |
| Current status | Architecture design in progress                              |

Planning hierarchy: **Epic → Features → Stories → Tasks**. Each work item will have a unique identifier, dependencies, acceptance criteria and completion status. Use rolling-wave planning: elaborate features as they approach implementation rather than specifying every task upfront.

## 1. Epic definition

### EPIC-001 — Interactive Cognitive Research Environment

#### Epic statement

Design and implement a faithful, modern Java port of the original Zork interactive fiction game, establishing an extensible, lightweight, reproducible virtual environment for human gameplay and experimental artificial intelligence research.

The resulting platform shall support the integration, evaluation, and refinement of experimental cognitive architectures, including the Affective Constellation Framework (ACF) and its constituent subsystems.

#### Vision

Create a virtual laboratory in which artificial agents can interact with a persistent, dynamic, partially observable environment, enabling controlled investigation of cognition, alignment, affectation, memory, deliberation, decision-making, and agency.

#### Primary objectives

1. Preserve the original Zork gameplay experience.
2. Modernize the original implementation using idiomatic Java and appropriate object-oriented design principles.
3. Establish an extensible, domain-independent interactive simulation engine.
4. Support interchangeable human and artificial player implementations.
5. Provide controlled mechanisms for experimental scenario creation and environmental manipulation.
6. Enable reproducible experiments through deterministic execution, state management, and replay.
7. Provide instrumentation for observing agent behavior and cognitive subsystem interactions.
8. Maintain source provenance, licensing compliance, and comprehensive technical documentation.

#### Definition of done

- [ ] The original Zork game is playable from beginning to end.
- [ ] Original gameplay behavior has been validated against a reference implementation.
- [ ] The simulation engine operates independently of its player interface.
- [ ] An external artificial agent can observe and interact with the environment.
- [ ] Researchers can construct, execute, and repeat controlled experimental scenarios.
- [ ] Environmental and agent-provided telemetry can be captured for subsequent analysis.
- [ ] At least one ACF integration experiment demonstrates the platform's intended research capabilities.
- [ ] The implementation, architecture, licensing, and research interfaces are documented.

## 2. Architectural guiding principles

| ID | Principle | Description |
|---|---|---|
| GP-01 | Fidelity | Preserve original game content and behavior within the licensed scope. |
| GP-02 | Separation of concerns | Decouple the simulation, presentation, player, and research layers. |
| GP-03 | Extensibility | New scenarios and world elements should not require engine redesign. |
| GP-04 | Determinism | Support reproducible environmental execution. |
| GP-05 | Observability | Make relevant system behavior measurable and traceable. |
| GP-06 | Agent neutrality | Avoid coupling the engine to any particular cognitive architecture. |
| GP-07 | Epistemic boundaries | Separate player-accessible observations from privileged world state. |
| GP-08 | Testability | Make components independently testable. |
| GP-09 | Provenance | Maintain traceability to original source material. |
| GP-10 | Simplicity | Avoid architectural complexity that does not serve gameplay or research. |
| GP-11 | Experimental isolation | Prevent research instrumentation from inadvertently influencing experimental results. |

GP-07 and GP-11 are particularly important: the experimental agent must not obtain omniscience through an API or be influenced by instrumentation intended to measure it.

## 3. High-level feature roadmap

**Current completion: 11 of 36 features (30.6%).** Update the checkboxes and completion count as features are accepted.

### Phase 0 — Foundation

- [x] F-001 — Project planning and governance
- [x] F-002 — Source acquisition and license verification
- [x] F-003 — Original source analysis
- [x] F-004 — Development environment and tooling

### Phase 1 — Core architecture

- [x] F-005 — Simulation engine architecture
- [x] F-006 — World and spatial model
- [x] F-007 — Object and entity model
- [x] F-008 — World state and lifecycle management
- [x] F-009 — Action and event processing
- [x] F-010 — Parser and natural language command processing
- [x] F-011 — Simulation clock and randomization

**Architecture complete.** The checkmarks above record design acceptance, not implementation or test results.

**M1 implementation checks:** Apply [ARCHITECTURE.md](ARCHITECTURE.md) §§1–6 to the playable slice. F-006–007 separate conditional connectivity and stable entity identity from mutable relationships. F-008–011 must isolate instances and preserve parser context, pending events, logical time and random state across supported restore points. Test replay, sibling isolation, observation filtering and tracing neutrality before building external research tools.

### Phase 2 — Faithful Zork port

- [ ] F-012 — Original world geography and room content
- [ ] F-013 — Original objects and inventory
- [ ] F-014 — Game mechanics and puzzle implementation
- [ ] F-015 — NPCs and autonomous world entities
- [ ] F-016 — Scoring, progression and game completion
- [ ] F-017 — Human player interface
- [ ] F-018 — Original game behavioral validation

Validate Zork I first, then use II and III to test whether new content can reuse the engine. Track engine changes separately from content additions. Compare reference transcripts independently of replay tests.

### Phase 3 — Research infrastructure

- [ ] F-019 — External agent integration interface
- [ ] F-020 — Observation and epistemic boundary management
- [ ] F-021 — Experimental scenario definition
- [ ] F-022 — Environmental event injection
- [ ] F-023 — State snapshots and branching
- [ ] F-024 — Deterministic replay
- [ ] F-025 — Telemetry and event instrumentation
- [ ] F-026 — Experiment orchestration

F-019–026 expose the core guarantees through separate player and researcher capabilities. Record intervention timing, provenance and agent-memory policy; verify adapter equivalence and replay using the acceptance matrix in ARCHITECTURE.md §6.9.

### Phase 4 — Cognitive architecture integration

- [ ] F-027 — Baseline artificial player
- [ ] F-028 — ACF integration adapter
- [ ] F-029 — Cognitive subsystem instrumentation
- [ ] F-030 — Controlled cognitive experiments
- [ ] F-031 — Ablation and comparative experiments
- [ ] F-032 — Research results collection and analysis

### Phase 5 — Documentation and release

- [ ] F-033 — Technical and architectural documentation
- [ ] F-034 — Researcher and developer documentation
- [ ] F-035 — Licensing and provenance audit
- [ ] F-036 — Packaging and distribution

The canonical roadmap should live in the Git repository so progress is version-controlled.

## 4. Major project milestones

| ID | Milestone | Completion criteria | Phase |
|---|---|---|---|
| M0 | Project foundation established | Source baseline selected, requirements documented, development environment configured, architectural direction established. | 0 |
| M1 | First playable vertical slice | M1 implementation checks pass and a player can navigate a small collection of rooms, examine objects, manipulate inventory, and interact with the simulation. | 1 |
| M2 | Zork gameplay parity | The original game can be completed using the Java implementation, with validated behavioral fidelity. | 2 |
| M3 | Operational virtual laboratory | Researchers can define scenarios, manipulate environmental conditions, restore snapshots, and execute reproducible experiments. | 3 |
| M4 | First artificial inhabitant | An external artificial agent independently observes and interacts with the environment. | 4 |
| M5 | First ACF research experiment | An ACF-controlled agent participates in a controlled, instrumented, repeatable cognitive experiment. | 4 |
| M6 | Research platform v1.0 | A documented, validated, extensible research environment ready for continued experimentation. | 5 |

### 4.1 Minor project milestones

| ID | Milestone | Completion criteria | Phase |
|---|---|---|---|
| M1.1 | First world representation | Rooms, spatial relationships, and connectivity. | 1 |
| M1.2 | First world interaction | Player movement and environmental observation. | 1 |
| M1.3 | First object manipulation | Object properties, containment, inventory, and affordances. | 1 |
| M1.4 | First state-dependent interaction | Actions whose outcomes depend on existing world conditions. | 1 |
| M1.5 | First autonomous environmental event | Turn processing and events independent of direct player actions. | 1 |
| M1.6 | First validated gameplay sequence | A complete interaction sequence compared against the original Zork I. | 1 |

## 5. Conceptual system architecture

```mermaid
flowchart TB
    H["Human<br/>Player"] --- A["Player abstraction layer<br/>Observations · intentions · actions"]
    B["Baseline AI<br/>Player"] --- A
    C["ACF<br/>Player"] --- A
    A <--> E["Simulation engine<br/>Validated actions · filtered observations"]
    E --> I["Isolated simulation instance<br/>State · parser context · scheduler · RNG"]
    X["Privileged research controls"] -->|Scheduled interventions| E
    E --- Z["Zork content<br/>Original game definition"]
    E --- R["Research content<br/>Custom scenarios"]
    I -.-> P["Persistence · telemetry · experiment records"]
```

*Figure 1. Proposed logical architecture, not a finalized implementation design.*

The player abstraction layer supports human, baseline AI, and ACF players through observations, intentions and actions. The simulation engine manages world state, entities, rules and events. Original Zork content and custom research scenarios provide environment definitions; persistence, telemetry and experiment records support research operations.

**Zork itself should be a content implementation of the simulation engine, not the simulation engine itself.** This allows future environments unrelated to Zork to retain the same experimental infrastructure.

## 6. Project scope

Project Zork encompasses the faithful implementation of the original Zork trilogy within a unified Java simulation environment. Zork I shall serve as the initial implementation target and architectural reference. Zork II and III shall be incorporated incrementally, leveraging the common simulation infrastructure established during the implementation of Zork I.

Differences in game mechanics and behavior shall inform the evolution of the simulation engine where appropriate. The introduction of subsequent games shall also serve as a practical evaluation of the engine's extensibility and domain independence.

### In scope

| Area | Scope |
|---|---|
| Original game | Faithful Java implementation of Zork I, provisionally |
| Simulation | Text-based, stateful interactive environments |
| Players | Human, scripted, conventional AI and ACF agents |
| Research | Controlled cognitive and alignment experiments |
| Extensibility | Custom rooms, entities, behaviors, events and scenarios |
| Instrumentation | Environmental state, observations, actions and agent-provided telemetry |
| Persistence | Save, restore, branch and replay |
| Documentation | Development, architecture, research and provenance |

### Out of scope for version 1.0

- Graphical or three-dimensional rendering.
- Physics simulation.
- Multiplayer networking.
- Commercial game distribution.
- Porting the entire Zork franchise.
- Training foundational language models.
- Implementing the entirety of the ACF within the game engine.
- Proving the theoretical validity of the ACF itself.

The project builds the research instrument; successful validation of the ACF theories is not a prerequisite for completing it.

## 7. Project runbook structure

Proposed Git repository documentation hierarchy:

```text
project-zork/
├── README.md
├── LICENSE
├── PROVENANCE.md
└── docs/
    ├── PROJECT_PLAN.md       # Epic, scope and milestones
    ├── RUNBOOK.md            # Current progress and next actions
    ├── BACKLOG.md            # Features, stories and tasks
    ├── REQUIREMENTS.md       # Functional and non-functional requirements
    ├── ARCHITECTURE.md       # System design
    ├── SOURCE_ANALYSIS.md    # Original ZIL implementation analysis
    ├── TEST_STRATEGY.md      # Validation and testing approach
    ├── RESEARCH_PROTOCOL.md  # Experimental methodology
    ├── RISK_REGISTER.md      # Risks and mitigations
    ├── CHANGELOG.md          # Project evolution
    ├── adr/
    │   └── ADR-0001-*.md
    └── experiments/
        └── EXP-0001-*.md
```

Architecture Decision Records (ADRs) capture the context, alternatives considered, rationale, and consequences of consequential design decisions.

## 8. Standard work item template

### STORY-XXX — Story title

**Parent feature:** F-XXX  
**Status:** Not started  
**Priority:** TBD  
**Dependencies:** None identified

#### Description

What capability is being implemented and why it is necessary.

#### Requirements

- Specific functional requirements.
- Applicable non-functional requirements.
- Relevant architectural constraints.

#### Implementation tasks

- [ ] TASK-XXX — First implementation task.
- [ ] TASK-XXX — Second implementation task.
- [ ] TASK-XXX — Unit testing.
- [ ] TASK-XXX — Integration testing.
- [ ] TASK-XXX — Documentation.

#### Acceptance criteria

- Observable, measurable completion criteria.
- Expected behavior and edge cases.
- Required test results.

#### Source references

Original source files, routines, documentation, or research references.

#### Architectural decisions

Associated ADR identifiers.

#### Completion notes

Implementation observations, deviations, unresolved issues, and lessons learned.

## 9. Initial risk register

| ID | Risk | Proposed mitigation |
|---|---|---|
| R-001 | Loss of original game semantics during translation | Reference implementation and behavioral regression tests |
| R-002 | Overengineering the simulation engine | Incremental vertical slices |
| R-003 | Coupling the engine to ACF | Stable, architecture-neutral player interface |
| R-004 | Non-reproducible experiments | Seeded randomness, snapshots and event recording |
| R-005 | Agent access to privileged information | Explicit observation boundaries |
| R-006 | LLM familiarity with Zork puzzles contaminates experiments | Novel scenarios and modified environments |
| R-007 | Uncontrolled scope expansion | Feature backlog and milestone reviews |
| R-008 | Licensing or provenance issues | Source baseline and license audit |
| R-009 | Disclosure of potentially patentable ACF mechanisms | Separate repositories and controlled disclosure |
| R-010 | AI-assisted implementation inconsistencies | Coding standards, ADRs and automated testing |
| R-011 | Instrumentation influencing agent behavior | Separate researcher and player interfaces |
| R-012 | Non-deterministic LLM behavior | Record model versions, configurations, inputs and outputs |

R-006 deserves special attention: distinguish genuine environmental reasoning from retrieval of previously learned solutions by constructing novel scenarios.

## 10. Decisions pending

| ID | Decision                                    | Answer                                                                                   |
|---|---------------------------------------------|------------------------------------------------------------------------------------------|
| D-001 | Exact original source repository and commit | See PROVENANCE.md                                                                        |
| D-002 | Java version                                | Java 25 LTS                                                                              |
| D-003 | Maven versus Gradle | Maven                                                                                    |
| D-004 | Single-module versus multi-module project   | Single Maven module with logical package boundaries                                      |
| D-005 | World content representation                | Declarative definitions and executable game policies, separate from instance state; encoding open. |
| D-006 | Persistence and serialization strategy      |                                                                                          |
| D-007 | Parser architecture                         |                                                                                          |
| D-008 | Agent communication protocol                |                                                                                          |
| D-009 | Telemetry storage format                    |                                                                                          |
| D-010 | AI model competition methodology            |                                                                                          |
| D-011 | Public versus private repository boundaries |                                                                                          |
| D-012 | Final project name                          | project-zork                                                                             |
| D-013 | Application framework | Spring Boot                                                                              |
| D-014 | Framework coupling | Framework-independent simulation core                                                    |

**Provisional assumptions:** Zork I is the initial target; the ACF implementation remains separate from the simulation engine. The broader project vision includes a unified testbed for Zork I, II and III; validation proceeds in trilogy order, with release scope still open. Delivery dates, source repository audit, and implementation effort estimates remain outstanding.

## 11. Project checkpoints

### CHECKPOINT-0001 — Project inception — December 16, 2026

#### Completed planning activities

- [x] Research purpose established
- [x] High-level project objectives identified
- [x] Initial licensing discussion completed
- [x] Draft epic created
- [x] Preliminary feature roadmap created
- [x] Initial risks identified

#### Current activity

F-001 — Project planning and governance (in progress).

#### Next activity

Review and approve EPIC-001. Decompose Phase 0 into features, stories, tasks, dependencies and acceptance criteria. Establish development workflow, documentation conventions, definition of ready, definition of done, testing expectations, and AI model comparison methodology before original source analysis.

#### Implementation status

No new implementation work started.

### CHECKPOINT-0002 — Foundation complete; core architecture begins — December 18, 2026

#### Completed features

- [x] F-001 — Project planning and governance
- [x] F-002 — Source acquisition and license verification
- [x] F-003 — Original source analysis
- [x] F-004 — Development environment and tooling

#### Current activity

F-005 — Simulation engine architecture (in progress).

Establish system boundaries, architectural drivers, engine and content responsibilities, simulation instance boundaries, fundamental state and behavior abstractions, and guarantees for AI experimentation. Record the evolving architecture in `ARCHITECTURE.md`.

#### Next activity

Complete F-005 before proceeding to F-006 — World and spatial model.

### CHECKPOINT-0003 — Core architecture complete — December 19, 2026

#### Completed features

F-005 through F-011 are complete at the design level. [ARCHITECTURE.md](ARCHITECTURE.md) records the accepted responsibilities, abstractions and experimental guarantees.

#### Next activity

F-012 — Original world geography and room content, beginning with Zork I.
S-012 Task 2a–2e are developer verified. The metadata-only canonical baseline
and opt-in offline verification suite are accepted: ordinary build success,
expected missing-root profile failure, clean pinned external checkout,
142/142 actual historical JUnit tests passed without skips and clean JAR.
See [F-012](requirements/F-012.md) and the
[verification procedure](SOURCE_VERIFICATION.md#task-2e--reproducible-external-source-baseline).
Task 2 is closed. S-012 Task 3 and Tasks 4a–4f are developer verified. The [initial corpus characterization](SOURCE_VERIFICATION.md#task-4f3--initial-corpus-characterization-2026-12-26)
processed the pinned ten-file Zork I inventory: 68,114 tokens including
EOF, zero lexical diagnostics, 18 unsupported hash-prefixed syntax
diagnostics (10 `#DECL`, 8 `#BYTE`), five accepted documents including
`1dungeon.zil`, and equivalent internal passes and independent original
reports. A clean-head confirmation at `f9f8559b` reproduced the aggregate
finding and completed Maven verification (3,290 ordinary invocations,
20 skips, historical integration 1/1 passed; BUILD SUCCESS).
Task 4f.4 reconciliation and recharacterization are complete at tested
implementation `31d6f167`: two independent byte-identical reports, ten of
ten documents accepted, 68,114 tokens including EOF, 1,547 top-level
expressions, zero diagnostics, and every structural/reproducibility check
true. Ordinary Java 25 Maven regression: 3,542 invocations, 3,522 passed,
20 established capability skips, zero failures/errors. The developer's
fresh package-isolation audit returned no matches. [Final structural acceptance](SOURCE_VERIFICATION.md#task-4f5--final-structural-acceptance-verified-2026-12-26)
verified 24/24 harness criteria and the parent Task 4 criteria. Task 4f.5,
Task 4f and Task 4 are closed. No semantic or compiler equivalence is claimed.

S-012 Task 5 preliminary architecture and 25 design acceptance criteria
are developer-approved. Task 5a historical include-language research and
all ten design criteria are accepted; see the
[approved static include contract and archival references](INCLUDE_RESOLUTION.md).
No new executable code, test, build, compiler execution or source acquisition
is claimed. Task 5 remains open.

Task 5b model and 24 acceptance criteria were developer-approved. Immutable
dependency, provenance, result and diagnostic contracts are implemented,
including independent Kahn topology and supplied DFS-order checks. Ten
new synthetic test classes add 152 invocations. Java 25 compilation and
the temporary compatibility runner passed 152/152 new and 3,694/3,694
ordinary source-tooling invocations (zero failures/skips on Linux).
Maven Central DNS was unavailable and the parent POM uncached in the
assistant environment. The developer subsequently verified actual ordinary
Java 25 Maven/JUnit at implementation `73917f4d`: 3,694 run, 3,674 passed,
20 established filesystem-capability skips, zero failures/errors;
BUILD SUCCESS. All 24 Task 5b criteria are accepted and Task 5b is closed.
See [Task 5b model and verification](INCLUDE_RESOLUTION.md#8-task-5b--immutable-dependency-model-implemented-and-developer-verified).

Task 5c directive recognition and all 26 acceptance criteria were
developer-approved. Implemented the stateless document analyzer, shared
effective-child grammar, exact verified target mapping, contextual and
argument diagnostics, and candidate-budget boundary. Three synthetic test
classes add 234 invocations. Java 25 compilation and compatible runner:
234/234 new and 3,928/3,928 ordinary source-tooling invocations passed
(no skips on Linux). Actual Maven verification was blocked before build
execution by uncached Spring Boot parent POM and Maven Central DNS.
The developer subsequently verified actual ordinary Maven/JUnit at
implementation `9af5bd1e`: 3,928 run, 3,908 passed, 20 established
filesystem-capability skips, zero failures/errors; BUILD SUCCESS including
JAR and Spring Boot repackaging. All 26 Task 5c criteria accepted; Task 5c closed.
See [Task 5c contract and evidence](INCLUDE_RESOLUTION.md#9-task-5c--directive-recognition-and-lookup-implemented-and-developer-verified).

Task 5d design and 31 acceptance criteria were developer-approved.
The developer also upgraded Spring Boot to 4.2.1 and confirmed the
unchanged 3,928-invocation ordinary Maven build with no failures/errors
and 20 established skips. Implementation baseline `c74ac441` preserves
that exact POM. The public stateless resolver, iterative DFS session,
parse-once states, occurrence groups, cycle witnesses and four resource
budgets are implemented. Five synthetic test classes add 137 invocations;
Java 25 compilation and the compatible runner with a 768 MiB heap passed
137/137 new and 4,065/4,065 total, no skips on Linux, including the
default-boundary stress cases. Actual Maven verification blocked before
build execution by uncached 4.2.1 parent POM and Maven Central DNS.
The developer subsequently verified ordinary Maven/JUnit at `7f6ba5f4`:
4,065 run, 4,045 passed, 20 established filesystem-capability skips,
zero failures/errors; BUILD SUCCESS. The developer reported an approximately
29-second test phase (local observation, not a performance SLA).
All 31 Task 5d criteria accepted; Task 5d closed.
See [Task 5d contract and evidence](INCLUDE_RESOLUTION.md#10-task-5d--deterministic-traversal-and-resource-protection-implemented-and-developer-verified).

Task 5e design and 22 acceptance criteria were developer-approved.
Added five test classes (107 invocations) and a synthetic fixture helper
in a separate public-API acceptance package. Independent transitive
closure/graph/occurrence oracle, token/span conservation, metamorphic,
permutation, diagnostic/combined-boundary and snapshot/concurrent checks
passed without identifying a production defect; no production or POM
changes. Java 25 compiler and compatibility runner with 768 MiB heap:
107/107 new and 4,172/4,172 total, no skips on Linux. An import/source
audit of the include package found no acquisition/runtime references.
Actual Maven blocked before execution by uncached 4.2.1 parent POM and
Maven Central DNS. All 25 parent Task 5 AC have traceability evidence.
The developer subsequently verified ordinary Maven/JUnit at `8dddbdca`:
4,172 run, 4,152 passed, 20 established filesystem-capability skips,
zero failures/errors; BUILD SUCCESS. All 22 Task 5e and 25 parent Task 5
criteria accepted; both Task 5e and Task 5 closed. See [Task 5e acceptance evidence and parent traceability](INCLUDE_RESOLUTION.md#11-task-5e--synthetic-integration-and-final-acceptance-implemented-and-developer-verified).

See [final Task 5 acceptance](INCLUDE_RESOLUTION.md#12-task-5e-and-parent-task-5--final-acceptance-2026-12-26).

S-012 Task 6 preliminary architecture and 28 parent acceptance criteria
are developer-approved. Task 6a restricted static declaration language
contract and all 20 design criteria are accepted. The approved two-pass
analysis consumes the accepted ResolvedSource, distinguishes declaration
occurrences from symbols, uses category-aware lookup domains and
preserves context, property/expression roles, reference dispositions,
provenance and deterministic diagnostics without evaluation. Historical
compiler evidence and limitations are recorded in
[Semantic analysis](SEMANTIC_ANALYSIS.md). Task 6a is documentation-only;
no new code, tests, POM change, historical characterization or build is
claimed. Parent Task 6 remains open.

Task 6b–6e are implemented, developer-verified and closed. The three
sequential static passes (declaration, property and reference) are unified
behind a stateless analyzer with immutable results, deterministic
diagnostics and aggregate resource limits. The developer verified ordinary
Java 25 Maven regression for the reviewed-baseline implementation
(`ccd1513e`): 5,205 reported, 5,185 passed, zero failures/errors and 20
established filesystem-capability skips. The explicit release 119 semantic
baseline verification passed separately (1 test, zero failures/errors/skips,
COMPLETE and exact reviewed SHA-256). See [reviewed baseline acceptance](SEMANTIC_ANALYSIS.md#18-task-6f--reviewed-baseline-acceptance-2026-12-28).

On December 28, 2026 the developer approved explicit deferral of the
Zork II and III historical-inventory verification obligations (Option B).
Task 6f is closed for the restricted release 119 scope. The parent review
mapped all 28 original architecture criteria and verified that the executable
and test trees match the developer-verified revision; only documentation
changed. The original AC-6f-14 three-inventory requirement is preserved in
the decision record with two mandatory open gates (AC-6f-14-II and
AC-6f-14-III; inventory-specific metadata characterization, reconciliation
and reviewed baselines). No trilogy-wide certification is claimed. See
[Task 6 parent review](SEMANTIC_ANALYSIS.md#19-task-6--parent-acceptance-review-2026-12-28)
and [S-012 requirements](requirements/F-012.md#s-012--build-a-deterministic-zil-source-parser).

The developer reported the requested final ordinary Maven build following
review commit `b8911727`: 5,205 reported, 5,185 passed, zero failures/errors,
20 established skips, BUILD SUCCESS. All 28 original parent criteria and
all 13 parent review criteria are accepted. Task 6 is closed for the
restricted release 119 scope; the mandatory deferred inventory gates
remain open. See [final acceptance](SEMANTIC_ANALYSIS.md#195-final-developer-verification-and-closure).

S-012 Task 7 is developer-accepted and closed for the restricted release 119
scope (2026-12-30). The [language coverage contract](LANGUAGE_COVERAGE.md)
defines profile 1.0.0, five context-sensitive dispositions, nine coverage
obligation categories, independent execution and coverage statuses,
positive evidence/exhaustive accounting, deterministic aggregation and
provenance. Tasks 7a–7d and 7e.1–7e.4 are accepted within their recorded
scopes. The mandatory release 119 characterization and reviewed-baseline
verification are complete; the developer reported ordinary Maven BUILD
SUCCESS with 5,496 tests, 5,476 passed, zero failures/errors and 20 established
skips. The separate strict historical verification passed (one test,
zero failures/errors/skips), with accepted assessment COMPLETE / PARTIAL.
All eleven parent closure criteria are accepted. See
[Task 7 parent closure](LANGUAGE_COVERAGE.md#17-task-7e4--parent-acceptance-and-closure-2026-12-30).
No new production/test code, dependencies, manifests, baseline regeneration
or fresh execution is claimed for this documentation-only closeout.

The supplemental all-three characterization obligation (AC-7e.2-01 expanded
scope) remains open pending independently reviewed manifests and pins for
II and III. The mandatory AC-6f-14-II and AC-6f-14-III gates remain open
and unchanged. No full ZIL language support, runtime equivalence or
trilogy-wide certification is implied.

S-012 Task 8 parent architecture and all 28 parent acceptance criteria
are developer-approved (2026-12-30). Task 8 distinguishes consumer-specific
eligibility from Task 7 coverage, uses existing evidence without evaluation,
retains independent integrity findings, fails closed and separates assessment
from publication. [Approved parent architecture and criteria](EXPORT_ELIGIBILITY.md).
Task 8a consumer eligibility and construct review contract, all eleven
recommendations and 28 supplemental criteria are developer-approved on
2026-12-30. Developer reported successful ordinary regression following
approval commit `c4d72cd1`: 5,496 tests, 5,476 passed, zero failures/errors,
20 established skips. AC-8a-28 satisfied; Task 8a accepted and closed.
[Closure evidence](EXPORT_ELIGIBILITY.md#39-developer-regression-verification-and-closure-2026-12-30).
Task 8b design (13 recommendations and 36 acceptance criteria) is
developer-approved and the immutable review/eligibility model implemented
in the dedicated review package. Four synthetic test classes add 182
invocations; Java 25 direct compilation and temporary compatibility runner
passed 5,678/5,678 ordinary source-tooling invocations, zero failures/skips
on Linux. Offline Maven blocked before compilation by uncached Spring Boot
4.2.1 parent POM. The developer subsequently verified ordinary regression
following implementation `2206ccac`: 5,678 tests, 5,658 passed, zero failures/errors,
20 established skips. AC-8b-36 satisfied; all 36 criteria accepted and Task 8b
closed. No new dependency, upstream contract change, reviewed baseline
modification or historical execution. [Closure evidence](EXPORT_ELIGIBILITY.md#46-developer-regression-verification-and-closure-2026-12-30).
Task 8c design (14 recommendations and 40 acceptance criteria) is
developer-approved, and deterministic policy-neutral aggregation is implemented.
Six synthetic test classes add 43 invocations; direct Java 25 compilation
and temporary compatibility regression passed 5,721/5,721 ordinary
source-tooling invocations, zero failures/skips on Linux. Offline Maven
blocked before compilation by the uncached unchanged Spring Boot 4.2.1
parent POM. Developer subsequently verified ordinary regression following
implementation `cad3a523`: 5,721 tests, 5,701 passed, zero failures/errors,
20 established skips. AC-8c-40 satisfied; all 40 criteria accepted and Task 8c
closed. [Closure evidence](EXPORT_ELIGIBILITY.md#56-developer-regression-verification-and-closure-2026-12-30).
Task 8d implemented fixed-policy eligibility evaluation, decision-evidence
binding and a re-evaluating enforcement gate. Developer ordinary Java 25
Maven regression after `8089405d`: 5,738 tests, 5,718 passed, zero
failures/errors, 20 established skips; Task 8d closed.
Task 8e R1–R18 and AC-8e-01–40 approved on 2027-01-01.
The five test-only public-API acceptance suites add 34 invocations; targeted
Java 21 compilation and temporary compatibility runner passed 34/34
(no actual Java 25 Maven or whole-suite execution claimed). Production,
historical baselines and deferred inventory gates remain unchanged.
[Task 8e design and handoff](EXPORT_ELIGIBILITY.md#7-task-8e--integration-verification-and-parent-acceptance).

Developer reported ordinary Maven BUILD SUCCESS after implementation
`5f6d1007`: 5,772 tests, 5,752 passed, zero failures/errors, 20 established
skips. The repository changed-path/import and Git tree audit confirmed
unchanged production and historical baseline evidence. AC-8e-37–38
satisfied; Task 8e.1 and 8e.2 are closed.
[Regression and scope evidence](EXPORT_ELIGIBILITY.md#75-task-8e2--developer-regression-and-scope-verification-2027-01-01).

Developer repeated the ordinary regression after documentation-only
`8b776f21`: BUILD SUCCESS, 5,772 reported, 5,752 passed, zero failures/errors,
20 established skips. The developer explicitly approved the consolidated
40 integration and 28 parent criteria on 2027-01-01. Task 8e.3, Task 8e
and parent Task 8 are accepted and closed. Historical inventory gates
remain open/deferred; no new historical verification is claimed.
[Final parent acceptance](EXPORT_ELIGIBILITY.md#76-task-8e3--developer-approved-parent-acceptance-and-closure-2027-01-01).

Task 9 parent architecture and all 40 parent AC, followed by Task 9a's 16
recommendations and 36 supplemental AC, are developer-approved on 2027-01-01.
The [artifact contract](METADATA_ARTIFACTS.md) defines separate metadata
inventory, diagnostics report and gated synthetic static-reference graph-input
contracts, a versioned envelope and provenance/origin semantics. Task 9a is
recorded in documentation only; no production/test code, dependency or
historical baseline changes and no fresh regression execution. The developer-
verified Task 8 baseline remains 5,772 reported, 5,752 passed, zero
failures/errors and 20 established skips. Additional historical inventory
gates remain mandatory and deferred.

Task 9b design R1–R18 and AC-9b-01–44 are developer-approved; the three
immutable model aggregates, identities, typed evidence and population values,
static graph invariants and model limits are implemented with synthetic tests.
[Model implementation and evidence](METADATA_ARTIFACTS.md#3-task-9b--immutable-artifact-models-and-invariants).
Next activity: developer ordinary Java 25 Maven clean verify and Task 9b
acceptance before Task 9c design review.
S-012 and F-012 remain open.
M1 remains open until its implementation checks pass.
