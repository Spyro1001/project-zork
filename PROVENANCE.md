# Project Zork — Provenance

## 1. Purpose and Scope

Project Zork is an independent software engineering and artificial intelligence research project intended to produce a faithful, unified Java implementation of the original Zork trilogy:

- Zork I: The Great Underground Empire
- Zork II: The Wizard of Frobozz
- Zork III: The Dungeon Master

The project seeks to preserve the narrative, environmental semantics, game mechanics, and observable behavior of the original games while establishing a modern, extensible software architecture suitable for artificial intelligence and cognitive architecture research.

The resulting environment is intended to support research in areas including biologically inspired cognitive architectures, world modeling, memory, planning, causal reasoning, exploration, and decision-making under uncertainty.

This document establishes the provenance of the project's source material, intellectual property, derived implementations, development methodology, and research-specific extensions. It is maintained as a living document throughout the project's development.

## 2. Historical Origins and Acknowledgments

Zork originated in 1977 as a mainframe-based interactive fiction game developed at the Massachusetts Institute of Technology (MIT). The original game was implemented in MDL and developed principally by Tim Anderson, Marc Blank, Bruce Daniels, and Dave Lebling.

The original mainframe game was subsequently adapted and expanded into a trilogy of commercial interactive fiction games published by Infocom:

| Game | Original commercial release |
|---|---|
| Zork I: The Great Underground Empire | 1980 |
| Zork II: The Wizard of Frobozz | 1981 |
| Zork III: The Dungeon Master | 1982 |

The commercial games were implemented using the Zork Implementation Language (ZIL) and executed through the Z-Machine, a virtual machine designed to support interactive fiction across multiple computing platforms.

On November 20, 2025, Microsoft announced the open-source release of the source code for the original Zork trilogy under the MIT License.

The announcement is available at:

[Preserving code that shaped generations: Zork I, II, and III go open source](https://opensource.microsoft.com/blog/2025/11/20/preserving-code-that-shaped-generations-zork-i-ii-and-iii-go-open-source/)

Project Zork acknowledges the original authors, Infocom, subsequent contributors, Microsoft, and the historical preservation community for their respective contributions to the creation, preservation, and availability of these works.

## 3. Upstream Repositories and Source Baselines

### 3.1 Primary Upstream Sources

The following repositories constitute the primary upstream source material for Project Zork.

| Game | Repository |
|---|---|
| Zork I | [historicalsource/zork1](https://github.com/historicalsource/zork1) |
| Zork II | [historicalsource/zork2](https://github.com/historicalsource/zork2) |
| Zork III | [historicalsource/zork3](https://github.com/historicalsource/zork3) |

These repositories contain historical ZIL source code representing the original commercial games and serve as the primary references for the implementation and behavioral fidelity of Project Zork.

### 3.2 Historical and Comparative Sources

The original MIT mainframe implementation of Zork is available at:

[MITDDC/zork — Original MDL implementation](https://github.com/MITDDC/zork)

This repository represents the historical mainframe game from which the commercial trilogy evolved.

It is retained as a historical and comparative reference to support investigation of:

- The original unified game world.
- Historical relationships between locations, objects, puzzles, and narrative elements.
- Differences between the mainframe implementation and the commercial trilogy.
- Architectural and behavioral decisions associated with the division of the original game into separate commercial releases.
- Potential approaches to integrating the commercial trilogy into a unified research environment.

The mainframe implementation is not presumed to be an authoritative behavioral specification for the commercial trilogy. Where historical implementations differ, the applicable commercial game serves as the primary reference unless an alternative decision is explicitly documented.

The inclusion of this repository as a historical reference does not imply that its source code is covered by the same licensing terms as the commercial trilogy. The repository is made available under the MIT-0 License to the extent that MIT holds rights to the included files. Its licensing is compatible with Project Zork's intended usage and distribution framework, subject to that qualification.

### 3.3 Source Baseline Identification

To support reproducibility and traceability, Project Zork shall establish explicit source baselines for the primary upstream repositories.

Each baseline shall identify, where available:

- Repository URL.
- Git commit SHA.
- Git commit timestamp, including time zone offset.
- Upstream default branch.
- Original commercial release year.
- Represented historical game release number.
- Historical game serial number.
- Historical compilation date.
- Date of baseline establishment.
- Applicable license and SPDX identifier.
- Relevant commercial and developer release versions.
- Supporting evidence and relevant historical or technical qualifications.

Initial baseline registry:

| Source             | Commit SHA                               | Commit date               | Original Release Year | Represented game release | Serial number | Compilation Date | Baseline date | Default branch | SPDX identifier | Masterpieces commercial version | Latest developer version |
|--------------------|------------------------------------------|---------------------------|-----------------------|--------------------------|---------------|------------------|---------------|----------------|-----------------|---------------------------------|--------------------------|
| Zork I             | 97b7b3d68c075dd9af7da499c3e9690ada3471fd | 2025-11-21T01:27:37+09:00 | 1980                  | Release 119              | 880429        | 1988-04-29       | 2026-12-16    | master         | MIT             | Release 88                      | Release 119              |
| Zork II            | 3da9661098809788a99cef00f00c865c6c204f96 | 2025-11-21T01:32:50+09:00 | 1981                  | Release 63               | 860811        | 1986-08-11       | 2026-12-16    | master         | MIT             | Release 48                      | Release 63               |
| Zork III           | 3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8 | 2025-11-21T01:34:48+09:00 | 1982                  | Release 25               | 860811        | 1986-08-11       | 2026-12-16    | master         | MIT             | Release 17                      | Release 25               |
| MIT mainframe Zork | d94501340842e006791fce0757dc0043b8ec8916 | 2022-08-10T11:19:39-04:00 | N/A                   | N/A                      | N/A           | Undetermined     | 2026-12-16    | master         | MIT-0           | N/A                             | N/A                      |

Changes to established source baselines shall be documented and justified. Previous baselines shall remain identifiable through the project's version history.

The MIT mainframe implementation of Zork predates the commercial Infocom trilogy and does not have a corresponding Infocom release number or serial number. Consequently, these attributes are designated as not applicable (N/A). The authoritative source identity for this historical reference is its pinned Git commit SHA.

#### Historical Version Identification

The historical release numbers of the commercial trilogy were established through examination of the archived compilation diagnostic files contained within the respective upstream source repositories.

Serial numbers were corroborated against historical Infocom release catalogs. Compilation dates were derived from the corresponding date-encoded serial numbers which were retrieved from the Infocom fan archive at https://eblong.com/infocom/.

Examination of the `V-VERSION` routine in `gverbs.zil` confirms that the displayed release and serial numbers are retrieved from the compiled Z-Machine story file header rather than being embedded directly in the version banner text.

The identification of these historical versions does not, by itself, establish equivalence between the archived source code and a corresponding compiled story file. Such equivalence remains subject to separate verification.


#### Zork I — Task 2d evidence review (2026-12-25)

The historical source baseline is unchanged. The published
[commit](https://github.com/historicalsource/zork1/commit/97b7b3d68c075dd9af7da499c3e9690ada3471fd)
resolves to the full selected SHA and tree
`05aa5bb5e917b1c4d38b8dd876957acfe9c9de04` (commit timestamp
2025-11-20T16:27:37Z, equivalent to the recorded +09:00 timestamp).
The [pinned assembly report](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/zork1.errors#L1-L2)
and [build chart](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/zork1.chart#L2) identify release 119
and the 1988-04-29 build. The pinned story blob's header independently
identifies version 3, release 119, and serial 880429, with actual and
declared length 86,838 bytes; the two tracked story paths reference the same
blob. The [independent catalog](https://eblong.com/infocom/) corroborates
the release/serial designation as the final developer version.

The [historical evidence review](docs/SOURCE_ANALYSIS.md#s-012-task-2d--independent-historical-evidence)
records the ten exact compilation-input paths, root directives and inclusion
order corroborated by the compiler transcript, Git blob IDs, independently
computed raw SHA-256 values and lengths, and per-file encoding and line-ending
observations. All ten inputs total 345,199 bytes. Strict ASCII and UTF-8
decoding are byte-compatible; the original encoding designation and complete
historical compiler environment are not established. US-ASCII and no external
definition overrides are selected for static importer acquisition, not asserted
as the original compiler configuration. Git blob bytes, not a normalized
checkout, are authoritative. No historical narrative or compiled game
is introduced into the project by this evidence review.

These observations distinguish the 1988 compilation evidence, the 2025
upstream publication commit, the 2026-12-16 baseline selection and the
2026-12-25 independent verification. No historic compiler was run and
source-to-binary correspondence remains unresolved: the archived release
identity is not a certification of bit-identical recompilation. Task 2d
developer review and fresh Java 25 Maven regression at
`e81c7e179786389329aa9e7fae6f261e02bafd3c` passed (3,189 total,
3,169 passed, 20 capability-based skips, 0 failures/errors).

#### Zork I — Task 2e baseline

The [canonical metadata-only manifest](src/test/resources/zil/manifest/zork1-r119-880429.json)
is derived from the independent evidence above, not from the directory
under verification. Its exact 1,822 canonical bytes have SHA-256
`63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33`.
The [verification procedure](docs/SOURCE_VERIFICATION.md#task-2e--reproducible-external-source-baseline)
records a successful offline direct-Java verification of the pinned
ten-file byte snapshot, mutation rejection and restoration. No historical
source or binary is committed, parsed or executed. The developer subsequently
verified the pinned clean external checkout, successful ordinary build,
expected missing-root profile failure, 142/142 actual historical profile
checks (no skips, errors or failures) and a clean application JAR at
Project Zork commit `20bdd0df`. Task 2 is accepted; see the subsequent
characterization below. Structural certification remains a separate gate.

#### Zork I — Task 4f.3 initial characterization (2026-12-26)

The [initial characterization evidence](docs/SOURCE_VERIFICATION.md#task-4f3--initial-corpus-characterization-2026-12-26)
records two matching 18,953-byte version-1 reports with SHA-256
`9e606a1e656dcbd4d419fd262dff9dfecb8767a5c79eff16b3a4a96697ec50d7`.
The source revision, reviewed manifest and importer contract version are
unchanged; the supplied importer implementation revision was
`f2d262ab5eda895273b2f50d14566baafb8c6a57`. The developer subsequently
committed a default Maven goal edit as `f9f8559b`; its explicit
`clean verify` confirmation reproduced the original aggregate finding.
The runbook records the original implementation provenance qualification.

All ten source inputs passed raw length/digest and postflight snapshot
verification; five documents were structurally accepted and five rejected
with 18 syntax diagnostics and zero lexical diagnostics. All reported
conservation and within-corpus reproducibility checks passed. The
characterization is not semantic validation or source-to-binary equivalence.
The original JSON is retained externally, with only metadata and diagnostic
classification in project documentation. No historical source, binary,
creative content, or generated corpus report is added to the repository.
The initial Windows failure was resolved by preserving exact LF checkout
bytes, not by changing the manifest or verifier.

## 4. Licensing and Intellectual Property

### 4.1 Original Zork Source Code

The original commercial Zork trilogy source code was released under the MIT License, as announced by Microsoft on November 20, 2025.

The MIT License was incorporated into the historical source repositories through upstream pull requests.

Project Zork retains the upstream license and copyright notice in the repository's root [LICENSE](LICENSE) file.

Applicable upstream copyright and permission notices shall be preserved in accordance with the licensing terms governing the original source material.

### 4.2 Project Zork Contributions

Original contributions to Project Zork are intended to be distributed under the MIT License, subject to the applicable licensing obligations associated with incorporated upstream material and third-party dependencies.

Original project contributions may include:

- Java source code and software architecture.
- Research interfaces and instrumentation.
- Testing and validation infrastructure.
- Project documentation.
- Experimental configurations and supporting tools.

Original contributions do not supersede or invalidate existing upstream copyright notices.

### 4.3 Third-Party Material

Additional source code, libraries, documentation, datasets, or other materials incorporated into Project Zork shall be evaluated for licensing compatibility.

Where applicable, additional attribution, copyright notices, and licensing requirements shall be documented and preserved.

Historical reference materials shall not be assumed to be freely redistributable solely because they are publicly accessible.

### 4.4 Trademarks and Affiliation

The open-source release of the original Zork source code does not constitute a general grant of rights to associated trademarks, commercial packaging, marketing materials, or other intellectual property outside the scope of the applicable license.

Project Zork is an independent research project and is not affiliated with, sponsored by, or endorsed by Microsoft, Activision, Infocom, or the original developers.

References to Zork and related names are used for historical attribution and identification of the works upon which this project is based.

## 5. Derivation and Porting Methodology

### 5.1 Porting Philosophy

Project Zork prioritizes behavioral, narrative, and semantic fidelity to the original Zork trilogy rather than implementation-level fidelity to the original ZIL source code or Z-Machine architecture.

The project seeks to preserve the externally observable characteristics of the original games while allowing their internal representations and implementation mechanisms to be redesigned using modern Java software engineering practices.

Architectural changes shall be guided by maintainability, extensibility, testability, and suitability for artificial intelligence research.

Significant architectural decisions and their rationale shall be documented through Architecture Decision Records (ADRs).

### 5.2 Classification of Derived Work

To distinguish original source material from adaptations and newly developed functionality, Project Zork establishes the following provenance classifications.

| Classification | Description |
|---|---|
| Direct Translation | Translation of original source logic into Java while substantially preserving its algorithmic structure. |
| Data Transcription | Representation of original game data, including locations, objects, descriptions, vocabulary, and relationships, in a new format. |
| Behavioral Reimplementation | Independently structured implementation intended to reproduce the observable behavior of an original game mechanism. |
| Architectural Adaptation | Modification necessary to accommodate the Java architecture without intentionally changing original game semantics. |
| Integration Adaptation | Modification necessary to integrate the three commercial games into a unified environment. |
| Original Extension | Newly developed functionality not present in the original games. |
| Research Instrumentation | Functionality introduced to support observation, measurement, experimentation, and reproducibility. |

These classifications are not necessarily mutually exclusive. A component may incorporate multiple forms of derivation.

### 5.3 Source Traceability

Where practical, significant derived implementations shall identify their relationship to upstream source material.

Traceability information may include:

- Original game and upstream repository.
- Established source baseline.
- Original source file, routine, object, or data definition.
- Applicable derivation classification.
- Relevant architectural decisions.
- Known behavioral differences.

Traceability may be maintained through source code documentation, supporting documentation, automated tests, ADRs, or other appropriate project artifacts.

The level of traceability should be proportional to the significance and complexity of the derived implementation.

## 6. AI-Assisted Development

### 6.1 Role of Artificial Intelligence in Development

Project Zork employs generative artificial intelligence as a collaborative software engineering and research development tool.

AI-assisted activities may include:

- Analysis and interpretation of historical source code.
- Software architecture and design exploration.
- Translation and reimplementation of original game logic.
- Source code generation and refactoring.
- Test design and implementation.
- Documentation development.
- Literature exploration and research methodology development.

AI-generated contributions are subject to human evaluation, review, and acceptance. AI-generated interpretations of historical source material shall not be considered authoritative without appropriate verification.

The project maintainer retains responsibility for architectural decisions, accepted implementations, research methodology, and published conclusions.

### 6.2 Development Provenance

Where practical and relevant, significant AI-assisted contributions shall be accompanied by records identifying:

- AI provider and model identifier, where available.
- Date or development period.
- Nature and scope of the contribution.
- Relevant source material or development context.
- Human review and subsequent modifications.
- Applicable verification and validation activities.

Such records may be maintained through Git commits, pull requests, ADRs, development logs, or dedicated supporting documentation.

The objective is to establish meaningful traceability of AI-assisted development without requiring exhaustive preservation of every development interaction.

### 6.3 Development AI and Experimental AI

Project Zork distinguishes between two roles for artificial intelligence:

**Development AI:** Artificial intelligence systems employed in the design, implementation, documentation, and validation of the research environment.

**Experimental AI:** Artificial intelligence systems or cognitive architectures interacting with the research environment as subjects of scientific investigation.

These roles shall be distinguished in experimental design and reporting.

Prior exposure to Zork source code, walkthroughs, puzzle solutions, development conversations, or other relevant information may influence experimental outcomes.

Such exposure, including possible exposure through model training data, shall be considered a potential experimental confound and documented or controlled where practical.

## 7. Fidelity, Validation, and Research Extensions

### 7.1 Fidelity Objectives

Project Zork seeks to preserve the following characteristics of the original commercial games:

| Dimension | Objective |
|---|---|
| Narrative and descriptions | Preserve original narrative content and environmental descriptions. |
| Spatial topology | Preserve locations, connectivity, and spatial relationships. |
| Object semantics | Preserve object properties, relationships, and affordances. |
| Puzzle mechanics | Preserve puzzle requirements, dependencies, and solutions. |
| State transitions | Preserve the consequences of player actions and environmental events. |
| Scoring | Preserve original scoring behavior within the applicable game context. |
| NPC behavior | Preserve observable non-player character behavior. |
| Parser semantics | Preserve the observable interpretation of player commands. |
| Temporal behavior | Preserve turn-dependent events and environmental processes. |
| Internal architecture | Redesign as appropriate for Java and research requirements. |
| Z-Machine compatibility | Not an explicit project requirement. |
| Trilogy integration | Adapt as necessary and document resulting deviations. |
| Research capabilities | Extend without introducing undocumented changes to original behavior. |

These objectives define intended fidelity and do not constitute a claim that behavioral equivalence has already been achieved.

### 7.2 Verification and Validation

Where suitable executable reference implementations are available, Project Zork intends to employ differential testing against the original games.

Validation activities may include:

- Comparison of game transcripts.
- Execution of equivalent command sequences.
- Verification of room connectivity and object placement.
- Comparison of puzzle behavior and state transitions.
- Verification of scoring and completion conditions.
- Evaluation of parser behavior.
- Verification of autonomous and time-dependent events.
- Regression testing against previously established behavior.

Where practical, comparisons shall account for initial conditions, random number generation, game version differences, and other factors affecting reproducibility.

Validation results shall distinguish between demonstrated behavioral equivalence, known deviations, unverified behavior, and intentionally introduced extensions.

### 7.3 Intentional Deviations

Intentional deviations from original game behavior shall be explicitly identified and documented.

Documentation should include:

- Affected game or subsystem.
- Original behavior.
- Modified behavior.
- Rationale for the modification.
- Potential impact on behavioral fidelity.
- Potential impact on experimental validity.
- Relevant architectural decisions and validation evidence.

Particular attention shall be given to deviations introduced through the integration of the three commercial games into a unified environment.

### 7.4 Research-Specific Extensions

Project Zork may introduce capabilities that were not present in the original games to support artificial intelligence and cognitive architecture research.

Potential extensions include:

- Programmatic agent interaction interfaces.
- World-state inspection and serialization.
- Experimental state initialization.
- Controlled random number generation.
- Deterministic replay.
- Event tracing and telemetry.
- State trajectory recording.
- Experimental configuration and control.
- Alternative observation and action representations.

Research-specific extensions shall be distinguishable from original game behavior.

Where practical, privileged research instrumentation shall be separated from the observations and actions available to experimental agents.

Any experimental configuration that exposes information or capabilities beyond those available through the original game interface shall be explicitly documented.

### 7.5 Experimental Reproducibility

Experiments conducted using Project Zork should identify sufficient information to permit independent evaluation and, where practical, reproduction.

Relevant information may include:

- Project Zork version and Git commit.
- Applicable upstream source baselines.
- Experimental configuration.
- Initial world state.
- Random seeds and sources of nondeterminism.
- Enabled research extensions.
- Agent architecture and model identifiers.
- Observation and action interfaces.
- Evaluation criteria and termination conditions.
- Known deviations from original game behavior.

Detailed experimental methodology and results shall be maintained separately from this provenance document.

## Document Maintenance

This document shall evolve alongside Project Zork.

Significant changes to source baselines, licensing, derivation methodology, development practices, fidelity objectives, and research-specific extensions shall be reflected in subsequent revisions.

The project's Git history shall serve as the authoritative version history for this document.

Supporting documentation, Architecture Decision Records, source code, tests, and research records collectively establish the broader provenance of Project Zork.

The guiding objective is to ensure that future developers and researchers can determine:

- Where the research environment originated.
- Which historical source material was used.
- What was preserved, translated, adapted, or independently developed.
- Why significant modifications were introduced.
- How behavioral fidelity was evaluated.
- Under what conditions experimental results were obtained.