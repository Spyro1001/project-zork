# Architecture

## Architectural Principles

This section defines the guiding principles for architectural decisions throughout Project Zork and will evolve as the architecture is refined.

### Experimental Integrity and Research Purpose

> Project Zork studies intelligent agents in a controlled, reproducible, observable and dynamically manipulable environment. The agent is the subject of investigation. The environment is the experimental apparatus, and the original games are its fidelity baselines.

The simulation shall remain independent of agent implementation, prior knowledge, cognitive architecture, transport and evaluation methodology. Agent and environment lifecycles shall be independently controllable so researchers can study retention, adaptation, contextual integration, learning and responses to environmental change. Implementation convenience shall not compromise experimental integrity. A general-purpose laboratory for studying arbitrary environmental dynamics is outside the present scope.

### Separation of Responsibilities and Extensibility

> Simulation execution, observation, presentation, instrumentation and external interaction shall be independently extensible responsibilities. The simulation engine shall not depend upon the identity, implementation or presentation requirements of its consumers.

Architectural decisions shall follow SOLID principles, with particular emphasis on the Single Responsibility Principle and Interface Segregation Principle. The engine shall support distinct interaction boundaries for human players, AI agents and research interfaces without coupling simulation execution to any particular consumer, transport mechanism or user interface.

### Locality of Change and Composable Worlds

> Stable execution mechanisms shall be separated from volatile domain policies. New compatible content, behaviors, regions, and experimental configurations shall be introducible through well-defined extension points without requiring unrelated engine modifications.

The Open/Closed Principle is a practical requirement for the research platform, not a prohibition against all future engine changes. Favor composition, explicit contracts, and data-driven relationships over scattering knowledge of particular entities, locations, or rules across reusable execution machinery. Conditional logic is appropriate inside the responsibility that owns the condition; the engine must not accumulate world-specific branches.

Design abstractions around demonstrated or reasonably anticipated dimensions of variation. Avoid speculative generality, premature DSLs, and indirection without a clear consumer. Refactor deliberately when new mechanics or implementation evidence reveal insufficient abstractions.

World extensibility, including substantial additions to topology and runtime changes to the environment, is a fundamental capability of the simulator. Section 4 establishes the corresponding architectural acceptance expectations.

### Research and Instrumentation Drivers

- **Observability:** Meaningful simulation transitions must be inspectable.
- **Non-interference:** Passive instrumentation must not alter simulation semantics.
- **Information isolation:** Privileged research information must remain separate from agent observations, preserving the validity of experiments involving partial observability.
- **Reproducibility:** Equivalent initial conditions, inputs and controlled randomness must produce equivalent simulation trajectories.

### Phased Extensibility

Phase 1 shall establish the simulation architecture and the separation of responsibilities necessary to support future integration. Phase 2 shall introduce external APIs for AI agents and research interfaces, including instrumentation and experimental controls.

Designing for these capabilities in Phase 1 does not require implementing them prematurely or committing to specific API protocols, instrumentation patterns or persistence technologies.

## System Boundaries and Architectural Drivers

This section establishes the responsibilities and boundaries of the unified simulation platform before selecting implementation patterns, packages, frameworks, or transport mechanisms. It builds on the findings in [RESEARCH.md](RESEARCH.md).

The design process distinguishes:

- **Requirement:** A characteristic or constraint that the architecture must satisfy.
- **Decision:** A selected architectural boundary or approach, together with its rationale.
- **Candidate:** A potential implementation approach that remains subject to evaluation.
- **Open question:** A decision deferred until sufficient information is available.

This document is a living record of architectural understanding. Design and implementation discoveries may refine earlier decisions; the rationale for changes should be retained.

### 1. Engine Responsibilities

**Decision:** The engine owns the mechanics of simulation; the content layer owns the domain-specific semantics of the simulated world.

The engine is a content-independent execution environment. It must be possible to remove game-specific content and still compile, initialize, and exercise the engine using a minimal synthetic world. The engine must not depend on the identity of its consumer, the presentation medium, or a specific AI architecture.

#### 1.1. High-level system boundary

```mermaid
flowchart TB
    H["Human player"] --> I["Interaction interfaces"]
    A["AI agent"] --> I
    T["Test harness"] --> I
    R["Research interface"] --> I
    I <--> E
    subgraph E["Simulation engine"]
        direction TB
        S["State and identity"]
        B["Action and behavior execution"]
        C["Time and scheduling"]
        O["Observation"]
        P["State capture and reconstruction"]
        N["Controlled randomness"]
    end
    E <--> D
    subgraph D["Content layer"]
        direction TB
        W["World definitions"]
        U["Domain rules and executable behavior"]
        V["Vocabulary and narrative"]
    end
```

This diagram describes logical responsibilities and runtime interactions, not a prescribed module structure or compile-time dependency graph. Contracts owned by the engine allow content-specific behavior to participate in simulation without introducing a dependency on any particular world. Privileged research interfaces remain distinct from agent-facing interfaces.

The separation is analogous to a metadata-driven batch engine: individual jobs declare data sources, schema, destination, and schedule, while reusable infrastructure handles extraction, marshalling, scheduling, and transmission. In the simulation platform, world definitions and domain rules vary, while execution, state, time, and observation mechanisms remain reusable.

```mermaid
flowchart TB
    subgraph B["Metadata-driven batch system"]
        direction TB
        BD["Data definitions, schemas, schedules, destinations"] --> BE["Extraction, marshalling, scheduling, transmission"]
    end
    subgraph S["Simulation platform"]
        direction TB
        SD["World definitions, rules, behaviors, narrative"] --> SE["State, execution, scheduling, observation"]
    end
```

This is an architectural decomposition into variant definitions and invariant machinery, not a mandate to implement every behavior declaratively. Content may supply executable behavior through engine-defined contracts where declarative definitions would be insufficient. Strategies, Command, Template Method, Factory, Adapter, Interpreter, and inversion of control are possible design techniques, not selected implementation requirements.

#### 1.2. Core responsibilities

The following ten areas describe logical engine responsibilities. They do not imply ten services, classes, packages, or Maven modules.

##### A. Entity identity and lifecycle management

The engine must provide mechanisms for stable entity identity within a simulation, registration and lookup, creation, activation and deactivation, lifecycle transitions, and management of entity relationships.

Removal from an environment must not necessarily destroy the identity of an entity. An entity may later return in a different state while retaining its identity. The engine supplies the lifecycle mechanisms; the content defines when and why these transitions occur.

##### B. State management

The engine must provide mechanisms for accessing, validating, and transitioning entity state, environmental state, relationship state, simulation-wide state, and execution state.

Conceptually, a simulation step can be expressed as:

$$
S_{t+1}=T(S_t,A_t)
$$

where $S_t$ is the complete simulation state, $A_t$ is an input or action, and $T$ is the transition function. Random input may be made explicit:

$$
S_{t+1}=T(S_t,A_t,R_t)
$$

Alternatively, the state of the randomness provider can be incorporated into the complete simulation state. When autonomous behavior or external inputs affect a transition, their relevant inputs and ordering must likewise be accounted for.

This is a contract for observable transition semantics, not a requirement for pure functional programming or immutable Java objects. The engine controls how transitions occur; content defines their meaning and domain-specific consequences.

##### C. Spatial and relational modeling

The engine must support representing relationships among entities and their environment, including containment, possession, connectivity, traversal, and structural constraints.

Containment may form a hierarchy, while spatial connectivity may form a graph. Different relationships need not share the same topology.

```mermaid
flowchart TB
    L["Location A"] -->|contains| P["Actor"]
    P -->|possesses| I["Portable light"]
    P -->|possesses| K["Key"]
    L -->|contains| C["Container"]
    C -->|contains| M["Stored item"]
    L <-->|passage| N["Location B"]
```

The diagram is a synthetic example, not a prescribed entity hierarchy or game map. The engine provides the structural mechanisms; the content establishes the actual relationships, restrictions, and domain rules.

##### D. Action dispatch and behavior execution

The engine must supply a consistent mechanism for receiving action requests, resolving execution context and participants, evaluating applicable rules, invoking behavior, applying state transitions, and reporting outcomes.

```mermaid
flowchart TD
    A["Action request"] --> C["Context and participant resolution"]
    C --> P["Preconditions and applicable rules"]
    P --> B["Behavior dispatch and execution"]
    B --> S["State transition and outcome"]
    S --> R["Execution result"]
```

The diagram illustrates the logical concerns involved, not a mandatory ordering or a particular dispatch algorithm.

The engine owns the execution mechanism rather than the domain-specific behavior. Content may supply new behaviors through the engine's contracts without requiring changes to the engine internals. This supports the Open/Closed and Dependency Inversion principles.

Structured action submission must be possible independently of natural-language parsing. The parser is provisionally treated as an interaction subsystem, while vocabulary and semantic resolution rules are supplied by content. Both parsed and structured actions must be subject to the same applicable simulation constraints. The exact parser boundary and action representation remain open for further design.

##### E. Temporal management and event scheduling

The engine owns simulated time and must support logical clock progression, delayed and recurring events, cancellation, scheduling, and well-defined execution ordering.

| Time dimension | Meaning |
| --- | --- |
| Wall-clock time | Time passing outside the simulation |
| Simulation time | Time progressing inside the environment |
| Execution time | Computational time required to process behavior |

These dimensions are independent by default. The time an external consumer takes to select an action must not implicitly advance the simulation clock. Not every interaction necessarily consumes simulation time: the engine supplies the temporal mechanism, and simulation rules determine when and how time advances.

##### F. Autonomous behavior orchestration

The engine must support behavior initiated independently of direct player commands, including scheduled events and autonomous entities.

```mermaid
flowchart TD
    P["Player-driven action"] --> B["Behavior execution"]
    A["Autonomous entity"] --> B
    E["Scheduled event"] --> B
    B --> S["State transition"]
    S --> W["Updated simulated world"]
```

Player-driven and autonomous behavior may enter the execution pipeline differently, but both are subject to the same state integrity rules. Content determines an autonomous entity's decision-making policy. The engine should be capable of supporting alternative decision policies without becoming dependent on a specific AI technology.

##### G. Observation and information access

The engine must distinguish complete simulation state, information available to a specific observer, and the presentation of that information.

$$
O_t^{(i)}=\Omega(S_t,i)
$$

Here, $i$ identifies an observer and $\Omega$ is the observation function. Observer-relative information may also depend on content-defined perceptual rules and relevant observation context.

```mermaid
flowchart TD
    S["Complete simulation state - ground truth"]
    S --> O["Observer-relative observation rules"]
    S --> D["Privileged diagnostic interface"]
    O --> A["Human player or experimental agent - partial information"]
    D --> R["Researcher or authorized test harness - diagnostic information"]
```

A restricted observer must not be able to bypass perceptual restrictions through the normal observation and action interfaces. Structured outcomes, errors, and instrumentation must not accidentally disclose privileged information. Passive inspection must not advance simulation time or alter simulation semantics. Presentation and instrumentation remain independently extensible responsibilities.

Interface segregation alone is not a security sandbox for arbitrary untrusted code within the same JVM. Stronger process or trust boundaries may be needed for such experiments; their implementation remains open.

##### H. State persistence and reproducibility

The engine must establish a contract for complete state capture and reconstruction. Persistence technology, storage format, and storage infrastructure are independent concerns.

| Capability | Purpose |
| --- | --- |
| Snapshot | Capture a simulation state at a defined boundary |
| Restore | Reconstruct a captured state |
| Reset | Return to defined initial conditions |
| Replay | Reproduce a trajectory from controlled inputs |
| Fork | Continue independent trajectories from a common state |
| Compare | Inspect meaningful state differences |

Snapshot, restore, reset, and reproducible continuation are architectural requirements. Replay, forking, and comparison are desired research capabilities whose delivery scope and interfaces will be refined in subsequent work. This architecture does not require their full implementation in Phase 1.

```mermaid
flowchart TD
    S["Common snapshot S0"]
    S --> A["Action A"]
    S --> B["Action B"]
    S --> C["Action C"]
    A --> X["Independent state S1a"]
    B --> Y["Independent state S1b"]
    C --> Z["Independent state S1c"]
```

Complete capture must include every simulation-affecting state component needed for equivalent continuation, including scheduled events, logical time, randomness state, and applicable content state. The engine and content versions and relevant external inputs must be controlled when asserting equivalence. Independent continuations must not share mutable simulation state.

##### I. Randomness management

Simulation-affecting randomness must be an explicit, controlled dependency. Content must not use uncontrolled randomness sources such as independently initialized generators or direct calls to global randomness utilities for simulation-affecting decisions.

The engine supplies and manages the randomness mechanism; content defines how probabilities affect domain outcomes. Randomness must be seedable or otherwise controllable, and its state must be capturable or reconstructable as required for equivalent continuation.

Stochastic behavior and non-reproducible behavior are not synonymous. A stochastic simulation can be reproducible when its relevant configuration, inputs, execution ordering, and randomness are controlled.

##### J. Simulation lifecycle and integrity

The engine must coordinate simulation initialization, execution, termination, and supported lifecycle operations while enforcing structural invariants.

```mermaid
stateDiagram-v2
    [*] --> Uninitialized
    Uninitialized --> Initializing
    Initializing --> Ready
    Ready --> Executing: Submit step
    Executing --> Ready: Complete step
    Executing --> Terminated: Terminal outcome
    Ready --> Terminated: End simulation
    Terminated --> [*]
```

This is an illustrative lifecycle, not a finalized state machine. Reset, restoration, exceptional transitions, and failure recovery remain to be refined.

The engine must preserve valid references, applicable relationship constraints, consistent scheduling, and simulation-instance isolation. An expected domain rejection, such as attempting to open a locked container, is distinct from an unexpected execution failure. Both require explicit outcome contracts, including a defined policy for the integrity of state when a behavior fails.

#### 1.3. Engine-content responsibility litmus test

When an ambiguous responsibility arises, ask whether it is a reusable mechanism or a rule defining the behavior of a particular world.

| Concern | Engine responsibility | Content responsibility |
| --- | --- | --- |
| Identity | Stable identity and lifecycle mechanism | Specific entities |
| Movement | Relationship transitions | Connections and traversal restrictions |
| Containment | Structural mechanisms and invariant enforcement | Capacity and domain restrictions |
| Combat | Behavior execution and state transitions | Damage rules and outcomes |
| Lighting | Observation infrastructure | Illumination rules and light sources |
| Death | Lifecycle transitions and outcome reporting | Conditions and consequences |
| Time | Logical clock and scheduler | Turn consumption and event timing |
| Randomness | Controlled random source | Probabilities and domain effects |
| Scoring | State and outcome mechanisms | Scoring rules and values |
| Victory | Lifecycle and terminal outcome mechanisms | Success conditions |
| Description | Observation infrastructure | Narrative and perceptual content |
| Language | Structured action submission contract | Vocabulary and semantic rules |

This table establishes boundaries, not a requirement that every listed domain feature be provided as a built-in engine abstraction. More detailed content responsibilities will be established in the next architectural activity.

#### 1.4. Engine exclusions

The engine core must not intrinsically depend on:

- Specific world geography, characters, puzzles, narrative, vocabulary, scoring rules, or victory conditions.
- A particular consumer, AI model, learning algorithm, or experiment-specific reward function.
- A natural-language parser, user interface, external API transport, or persistence technology.

These capabilities may be provided by the broader system, content, or independently extensible adapters. The simulation must remain usable without the Phase 2 external API and research UI.

#### 1.5. Architectural drivers

| Driver | Architectural implication |
| --- | --- |
| Content independence | New environments may be supplied without altering the core execution machinery. |
| Behavioral expressiveness | Domain rules must support unusual behaviors and exceptions without compromising core boundaries. |
| Reproducibility | Comparable initial conditions, versions, inputs, and controlled randomness produce equivalent trajectories. |
| Instance isolation | Independent simulations can coexist in one JVM without cross-instance mutable state. |
| Observability and information separation | Authorized researchers can inspect ground truth while restricted agents receive appropriate observations. |
| Non-interference | Passive instrumentation does not change simulation state, time, or execution semantics. |
| Testability | Engine mechanisms and content behaviors can be verified independently. |
| Consumer independence | Human, AI, research, and automated test consumers use the same underlying simulation mechanisms. |
| Extensibility | Cohesive responsibilities and explicit contracts support later APIs and research capabilities. |

#### 1.6. Architectural acceptance criteria

These criteria are intended as future architectural fitness checks, not evidence that the engine already implements the listed capabilities.

| ID | Acceptance criterion |
| --- | --- |
| ENG-01 | The engine can compile and be tested without game-specific content. |
| ENG-02 | A minimal synthetic world can execute using the engine and test-supplied content. |
| ENG-03 | A new content-specific behavior can be introduced without modifying engine internals. |
| ENG-04 | Two simulation instances can execute independently in the same JVM without shared mutable simulation state. |
| ENG-05 | Equivalent controlled initial conditions, versions, and inputs produce equivalent simulation outcomes. |
| ENG-06 | A restored simulation can continue equivalently to its original counterpart when supplied equivalent subsequent inputs. |
| ENG-07 | Structured actions can be executed without a natural-language parser, subject to applicable simulation rules. |
| ENG-08 | Restricted observers cannot obtain privileged world information through the normal observation or action contracts. |
| ENG-09 | Simulation time is independent of wall-clock time by default. |
| ENG-10 | Player-driven and autonomous behavior operate under consistent state integrity rules. |
| ENG-11 | Simulation-affecting randomness is controlled by the simulation. |
| ENG-12 | Simulation execution does not require an AI model, user interface, or external API. |

#### 1.7. Architectural refinement and open decisions

The architectural boundary establishes what the engine must accomplish without prematurely specifying how it will accomplish it.

```mermaid
flowchart TD
    B["Research and business objectives"] --> Q["Architectural drivers"]
    Q --> A["System boundaries and architectural decisions"]
    A --> D["Technical design"]
    D --> I["Implementation and verification"]
    I -.->|Discovery and feasibility feedback| A
    A -.->|Reevaluate assumptions when necessary| Q
```

Architecture, engineering, research, and stakeholder perspectives inform one another. Implementation discoveries may reveal that an architectural assumption needs revision; documenting that refinement is part of the design process. Decisions should be made when sufficient information exists and before deferral creates unacceptable risk.

The following remain candidates or open questions rather than committed implementation choices:

- Entity representation: traditional OOP, component-based modeling, or a combination.
- State representation: mutable objects, immutable values, or a hybrid approach.
- State capture and persistence: snapshots, event sourcing, or other mechanisms.
- Behavior dispatch: functional interfaces, strategy objects, command abstractions, or other dispatch patterns.
- Temporal execution: concrete loop, event queue, and scheduling algorithms.
- Content representation: declarative schemas, executable Java behavior, or both.
- Parser and observation contracts, privileged instrumentation boundaries, and external API design.

#### 1.8. Engine responsibility statement

> The simulation engine is a content-independent execution environment responsible for maintaining simulation state, managing entity identity and relationships, coordinating behavior execution, controlling simulated time and randomness, supporting observer-relative information, and providing reproducible simulation lifecycle operations.
>
> The engine provides the mechanisms through which simulated worlds operate without intrinsically defining their domain-specific semantics.
>
> Its execution model is independent of presentation technologies, external consumers, AI architectures, and experimental methodologies.

**Status:** Engine responsibility boundary established at the architectural level. Content responsibilities, the simulation instance, fundamental state and behavior abstractions, and AI experimentation guarantees remain to be refined in subsequent sections.

### 2. Content Layer Responsibilities

**Decision:** The content layer defines the semantics of a particular simulated world, while the engine supplies the reusable mechanisms by which that world operates. Content is defined by its responsibility, not by whether it is represented as data or executable code.

Independent worlds should be peers of one another, rather than inheriting from a previously developed world merely because of its chronological precedence. Introducing another world should not require modifying established engine mechanisms when the new requirements fit their contracts.

#### 2.1. High-level content boundary

```mermaid
flowchart TB
    W1["World content A"] --> C["Content contracts"]
    W2["World content B"] --> C
    X["Experimental world content"] --> C
    C <--> E["Simulation engine"]
    E <--> S["Runtime world state"]
    E --> O["Observations and execution outcomes"]
    O --> I["Consumer-specific interfaces"]
```

The diagram describes conceptual runtime relationships, not compile-time dependencies or a predetermined Java module structure. Content packages supply definitions and domain behavior through established contracts. The engine initializes and executes independent simulation instances; presentation and privileged research instrumentation remain distinct concerns.

#### 2.2. Core content responsibilities

The following twelve areas identify logical responsibilities. They do not prescribe twelve classes, services, or packages.

##### A. World topology

Content defines initial locations, spatial connections, directional exits, conditional passages, environmental characteristics, containment relationships, and special transportation rules.

The engine provides relationship and traversal mechanisms; content determines which connections exist and under what circumstances movement is permitted. For example, a conditional passage can declare an access predicate evaluated by the execution machinery rather than requiring a location-specific branch in the engine.

Initial topology is distinct from current topology. A simulation may create, remove, or alter locations and connections at runtime. A future research UI may inspect or visualize either the initial definitions or current world graph, subject to its access privileges. Dynamic map visualization must not assume that all locations existed at initialization.

##### B. Entity definitions

Content defines particular entities, their stable identities, initial attributes, capabilities, vocabulary, descriptions, relationships, and associated behavior.

Locations, actors, portable items, containers, environmental objects, vehicles, mechanisms, and abstract environmental entities are illustrative categories. They do not imply a specific inheritance hierarchy or component representation. Entity representation remains an open design decision.

##### C. Initial world state

Content supplies the initial configuration from which the engine constructs runtime world state, including initial entity presence, location, relationships, condition, resources, and other applicable domain attributes.

Entity definitions and initial state are conceptually separate, even if a future representation places both in the same declaration.

```mermaid
flowchart LR
    C["Content definitions"] --> I["World initialization"]
    I --> S0["Initial state"]
    S0 --> S1["State 1"]
    S1 --> S2["State 2"]
    S2 --> SN["State N"]
```

Conceptually, with $C$ denoting a selected content version:

$$
S_0=\operatorname{Initialize}(C)
$$

$$
S_{t+1}=T_C(S_t,A_t,R_t)
$$

Here, $T_C$ is the engine's transition mechanism parameterized by content-defined rules, $A_t$ is an input or action, and $R_t$ represents controlled randomness. Initialization itself may also use controlled configuration and randomness. Other simulation-affecting inputs and execution ordering must be captured as discussed in Section 1.

##### D. Vocabulary and linguistic definitions

Content supplies entity names, nouns, synonyms, adjectives, world-specific verbs, phrases, vocabulary extensions, and applicable semantic resolution rules.

Tokenization, grammatical processing, ambiguity handling, and action construction are reusable language-processing concerns. Consistent with Section 1.2.D, the parser is provisionally an interaction subsystem rather than a required dependency of the simulation core. Content may extend supported vocabulary or grammatical patterns through defined contracts without replacing the parser.

Structured actions and language-derived actions must be subject to equivalent simulation constraints.

##### E. Entity-specific action behaviors

Content specifies how particular entities respond to actions, including selecting reusable default behavior, specializing behavior, and composing behaviors where appropriate.

```mermaid
flowchart TD
    A["Action: open"] --> D["Dispatch applicable behavior"]
    D --> B["Ordinary container"]
    D --> L["Locked mechanism"]
    D --> P["Conditional passage"]
    B --> X["Default container behavior"]
    L --> Y["Evaluate access rule"]
    P --> Z["Apply passage-specific consequences"]
    X --> S["Engine-controlled outcome and transition"]
    Y --> S
    Z --> S
```

The engine owns execution and state integrity; content owns the domain-specific meaning and consequences of the behavior. Predicates, functions, composable effects, strategies, and functional interfaces are candidate implementation techniques, not selected interfaces.

##### F. Game-specific rules and environmental logic

Content defines domain rules that may span multiple entities, locations, or the entire world, including environmental hazards, conditional access, physical or magical systems, and multi-entity puzzle conditions.

Not all domain behavior naturally belongs to an individual entity. Rules may instead characterize relationships or environmental conditions. The architecture should accommodate these without requiring artificial ownership by a single object or embedding world-specific exceptions in the engine.

##### G. Autonomous entity behavior

Content defines actor objectives, decision policies, available domain actions, and actor-specific behavior. The engine provides scheduling, execution context, enforcement of applicable constraints, and execution of resulting actions.

```mermaid
flowchart TD
    S["Engine schedules an actor"] --> C["Provide applicable observation and context"]
    C --> P["Content-defined decision policy"]
    P --> A["Selected action or no action"]
    A --> E["Engine execution and validation"]
    E --> W["Resulting world state"]
```

The execution contract should not intrinsically depend on whether a decision policy is deterministic, stochastic, state-machine-based, or externally supplied. Experimental policies may eventually be substituted at an appropriate boundary without modifying canonical domain behavior. Policy state and simulation-affecting external inputs must be accounted for in reproducibility, and information access must respect observer restrictions.

##### H. Temporal events and scheduled behavior

Content defines events, eligibility conditions, domain-specific timing, recurrence, cancellation conditions, turn-consumption rules, and scheduled consequences (for example, depletion of a portable resource or a changing environmental condition).

The engine owns the logical clock, scheduler, execution ordering, and event lifecycle mechanisms. Content must use controlled timing and randomness; the scheduler need not know the domain significance of a particular event.

##### I. Narrative and descriptive content

Content supplies descriptive and narrative definitions, including state-dependent descriptions, dialogue, action feedback, and lifecycle narratives.

Descriptions may be computed rather than stored as static strings. Conceptually,

$$
D=f_C(S,O)
$$

where $S$ denotes world state and $O$ denotes relevant observer context. The engine and observation subsystem enforce the appropriate information boundary; the content supplies domain-specific descriptive and perceptual semantics.

**Narrative output is a projection of world state, not authoritative world state.** The simulation must never need to parse its own narrative output to determine what occurred. Passive description and observation must not mutate simulation state or advance simulated time.

Presentation adapters determine how observations are rendered. Privileged diagnostics may expose additional structured information without disclosing it to restricted observers.

##### J. Progression, puzzles, and scoring

Content defines puzzle prerequisites, accomplishments, progress metrics, scoring rules, point values, deductions, repeatability constraints, and any domain-specific achievements. A world may have a conventional numerical score, a different progression model, or no scoring mechanism at all.

The engine supplies execution, state, and outcome mechanisms. It does not require any particular scoring representation as a built-in engine feature.

Canonical game progression must remain distinct from experimental reward. A researcher may compute rewards for novelty, exploration, or uncertainty reduction without changing the domain's ordinary scoring policy.

```mermaid
flowchart TD
    T["Simulation transition"] --> G["Content-defined progression and scoring"]
    T --> R["Independent experimental reward policy"]
    T --> I["Research instrumentation"]
    G --> S["Domain progression state"]
    R --> E["Experimental reward signal"]
    I --> O["Diagnostic observations"]
```

##### K. Game lifecycle and termination conditions

Content defines starting conditions, opening and ending narratives, death consequences, recovery or resurrection rules, victory and defeat conditions, and other domain-specific lifecycle semantics.

The engine manages initialization, session execution, supported resets, and terminal state transitions. A domain-level death or entity removal does not necessarily terminate the session or destroy the entity's identity. Research worlds may have no intrinsic terminal condition.

##### L. Content identity, metadata, and provenance

Content packages must have stable identities, independent versions, compatibility information, and sufficient provenance to identify their origins and experimental modifications. Where applicable, this includes references to relevant source revisions and attribution or licensing information.

Research records must distinguish the content version, engine version, and experiment configuration. Two sessions described as running the same world do not necessarily constitute equivalent experimental conditions if their content, initialization, rules, or other simulation-affecting inputs differ.

Metadata fields and serialization formats remain open implementation decisions.

#### 2.3. Declarative and executable content

**Decision:** Content may comprise both declarative definitions and executable behavior. Data-driven architecture does not imply configuration-file-driven architecture.

| Declarative responsibilities | Executable responsibilities |
| --- | --- |
| Identity and initial entity definitions | Entity-specific action behavior |
| Initial topology and relationships | Conditional traversal and environmental rules |
| Vocabulary and static descriptions | Context-dependent narrative |
| Initial configuration and metadata | Autonomous decision policies |
| Event definitions and parameters | Event execution and domain consequences |
| Progression definitions | Scoring and termination policies |

These groupings are illustrative; complex definitions may combine both approaches. A hybrid model, in which declarations refer to composable executable behavior, is a promising candidate. Java 25 is available for executable behavior rather than inventing a domain-specific language prematurely. Java declarations, JSON, YAML, a DSL, or other representation choices remain open.

#### 2.4. Content definitions and runtime state isolation

**Requirement:** Content must not own mutable session-specific state. Content definitions should be immutable after loading wherever practical, and reusable behavior definitions must not retain mutable simulation state shared between sessions.

```mermaid
flowchart TD
    C["Shared content definitions"]
    C --> A["Simulation instance A"]
    C --> B["Simulation instance B"]
    C --> D["Simulation instance C"]
    A --> S1["Independent runtime state A"]
    B --> S2["Independent runtime state B"]
    D --> S3["Independent runtime state C"]
```

Multiple simulations may share the same immutable content package while maintaining independent world states. This enables concurrency, isolation, reproducible continuation, and future experimental branching without requiring duplicate copies of every definition.

Any content-specific mutable state that affects simulation behavior belongs to the simulation instance and must participate in its state capture and reconstruction contracts. A Java lambda that captures mutable session-specific state cannot safely be treated as a shared stateless content definition. Records, immutable collections, explicit execution contexts, and stateless behavior implementations are candidates; records alone do not guarantee deep immutability.

#### 2.5. Content validation

Content integrity should be checked before execution, using reusable validation mechanisms supplied by the engine or a dedicated component and domain-specific constraints supplied by content.

Validation should consider duplicate identifiers, unresolved references, invalid initial relationships, missing behavior implementations, unknown action definitions, invalid event registrations, compatibility constraints, and required vocabulary or descriptions.

Distinguish structural errors from potentially intentional characteristics. For example, a location that is inaccessible in the initial state may become accessible later. Static reachability checks should not reject such worlds automatically.

Build-time validation and Maven-integrated content tests are candidate techniques. Validation mechanisms and loading lifecycle remain open.

#### 2.6. Compile-time dependency direction

**Decision:** The engine implementation and content implementations depend on stable execution contracts; the engine implementation must not depend on concrete game content.

```mermaid
flowchart TD
    E["Engine implementation"] --> C["Shared engine contracts"]
    W1["World content A"] --> C
    W2["World content B"] --> C
    X["Experimental world content"] --> C
    A["Application composition root"] --> E
    A --> W1
    A --> W2
    A --> X
```

Arrows represent compile-time dependencies. The composition root is responsible for selecting and connecting implementations. The contracts are conceptual engine-owned abstractions and do not prescribe a separate Maven module.

Content receives only the execution capabilities required by its responsibility, rather than unrestricted access to engine internals. This supports instrumentation, state integrity, and independent testing. Interface segregation is not a sandbox for untrusted executable content; stronger isolation may be necessary as discussed in Section 1.

#### 2.7. SOLID principles applied to content

| Principle | Architectural implication |
| --- | --- |
| Single Responsibility | Separate topology, definitions, vocabulary, behavior, narrative, and progression according to their reasons for change. |
| Open/Closed | Introduce new compatible worlds and behaviors without changing existing engine mechanisms. |
| Liskov Substitution | Content implementations honor the shared execution contracts and invariants. |
| Interface Segregation | Supply only the capabilities required by a given behavior; a description function should not require mutation or scheduling access. |
| Dependency Inversion | Content and engine implementations communicate through stable abstractions rather than private implementation details. |

#### 2.8. Content testing responsibilities

Engine mechanisms and content-specific semantics should be independently testable. Integration tests establish that they operate correctly together.

| Engine mechanism test | Content semantics test |
| --- | --- |
| Container state can transition correctly | A particular container follows its access policy |
| Traversal constraints are enforced | A conditional passage follows its declared condition |
| Scheduled events execute in the correct order | A recurring resource expiration follows its domain rule |
| Autonomous actions use the execution pipeline | An actor's policy selects appropriate actions |
| State transitions and outcomes are recorded | Domain achievements award their declared progression |
| State can be restored | Domain-specific state is restored with equivalent continuation |

Behavioral tests should exercise defined domain rules and observable outcomes rather than depend on implementation structure. Reference-based comparisons can be used where appropriate for research, with input sequences, content versions, execution ordering, and randomness controlled and differences documented.

```mermaid
flowchart TD
    S["Defined scenario and controlled inputs"] --> R["Reference observations"]
    S --> E["Engine and content execution"]
    E --> O["Observed outcomes"]
    R --> C["Behavioral comparison"]
    O --> C
    C --> Q{"Expected behavior?"}
    Q -->|Yes| V["Scenario verified"]
    Q -->|No| D["Investigate divergence"]
```

#### 2.9. Engine-content responsibility summary

| Concern | Engine or reusable subsystem | Content |
| --- | --- | --- |
| Entity model | Identity and structural mechanisms | Particular entity definitions |
| Topology | Relationship and traversal mechanisms | Initial geography and passage conditions |
| World state | Owns runtime state and transitions | Supplies initial conditions and domain semantics |
| Language | Optional parser and structured action contracts | Vocabulary and semantic extensions |
| Actions | Dispatch and execution | Specialized actions and behaviors |
| Rules | Evaluation and integrity mechanisms | Domain-specific rules |
| Autonomous actors | Orchestration and execution | Decision policies and objectives |
| Time | Simulation clock and scheduler | Turn rules and temporal consequences |
| Events | Scheduling and execution | Eligibility, recurrence, and behavior |
| Narrative | Observation infrastructure | Perceptual and descriptive semantics |
| Progression | State and outcome mechanisms | Achievements and scoring policies |
| Lifecycle | Session management | Domain success, failure, and recovery conditions |
| Persistence | Capture and reconstruction | Stable identifiers, versions, and domain state semantics |
| Instrumentation | Execution observation | Applicable semantic metadata |
| Validation | General validation mechanisms | Definitions and domain constraints |

#### 2.10. Content architectural principles and research implications

- **Engine independence:** The simulation engine must not intrinsically know any particular world.
- **Content extensibility:** Compatible worlds and specialized behaviors should be introducible without changing established engine mechanisms.
- **State isolation:** Shared content definitions must not retain mutable session-specific simulation state.
- **Behavioral expressiveness:** Content may contain declarative definitions and executable behavior.
- **Controlled execution:** Content interacts with the simulation through established execution, observation, time, and randomness contracts.
- **Behavioral verification:** Observable domain semantics and defined requirements take precedence over implementation structural similarity.
- **Content provenance:** Content packages must be independently identifiable and versionable.
- **Research neutrality:** Canonical domain content and experimental reward or agent policies remain distinct.
- **Observational separation:** Narrative is distinct from authoritative state, and observer-relative information is distinct from privileged diagnostics.
- **Independent testability:** Content definitions and behaviors can be tested independently of presentation interfaces.

Phase 2 may use independently versioned experimental content to vary aspects of a world while holding other experimental conditions constant. Examples include topology, actor policies, and perceptual conditions. Such variations enable investigations of navigation, generalization, and adaptation to partial observability instead of assuming that a single score measures an agent's capabilities.

```mermaid
flowchart TD
    B["Baseline world definition"] --> S["Spatial variation"]
    B --> P["Behavioral variation"]
    B --> O["Observational variation"]
    S --> E["Controlled comparative experiments"]
    P --> E
    O --> E
```

This architectural direction does not commit Phase 1 to delivering experimental controls, external APIs, or a research UI. It establishes boundaries that make these capabilities possible without coupling canonical domain content to research methodology.

#### 2.11. Architectural refinement and open decisions

The content responsibility boundary deliberately leaves the following technical decisions open: package and module structure, entity inheritance versus composition or ECS, content declaration and serialization formats, behavior interfaces and dispatch mechanisms, validation tooling, loading and registration mechanisms, and the concrete Java state representation.

The implementation of observation and parser extension contracts, policy substitution, experiment configuration, and content compatibility checks will likewise be refined when their requirements are established.

#### 2.12. Content responsibility statement

> The content layer defines particular simulated worlds, including their initial configurations, inhabitants, relationships, domain rules, behaviors, progression, and narrative semantics. It supplies these definitions through stable contracts while the simulation engine owns execution, runtime state, and structural integrity.
>
> Content is distinct from presentation, privileged instrumentation, and experimental methodology. Shared content definitions support independent, reproducible simulation instances and may comprise declarative definitions as well as executable behavior.

**Status:** Content responsibility boundary established at the architectural level. Concrete abstractions, simulation-instance ownership, loading contracts, and implementation choices remain subject to further architectural and technical design.

### 3. Simulation Instance Responsibilities

**Decision:** A simulation instance is an independently identifiable, isolated realization of a selected world definition, initialized and executed by the simulation engine according to explicit configuration and execution policies. The engine owns the mechanisms for managing runtime state; each instance is the logical owner of its own mutable simulation state and execution context.

A simulation instance is an architectural ownership and causal boundary, not necessarily a single Java object, service, process, thread, or persistence record. Everything capable of influencing future simulation behavior must be either represented within that boundary or supplied through an explicit, controlled dependency.

#### 3.1. Instance composition and ownership

```mermaid
flowchart TD
    E["Reusable engine mechanics"] --> S["Simulation instance"]
    C["Versioned content definitions"] --> S
    P["Instance configuration and policies"] --> S
    subgraph I["Instance-owned responsibilities"]
        S --> ID["Identity and provenance"]
        S --> W["World state"]
        S --> T["Temporal state"]
        S --> R["Randomness state"]
        S --> X["Interaction and execution context"]
        S --> O["Observation context"]
        S --> L["Lifecycle state"]
        W --> EN["Entities and properties"]
        W --> RL["Relationships and topology"]
        W --> A["Actor state"]
        T --> Q["Scheduled events"]
    end
    S -.-> H["History and instrumentation"]
    S -.-> PS["Persistence services"]
    CT["External controllers"] --> S
    S --> CT
```

Solid relationships within the instance boundary indicate logical ownership. Other relationships indicate initialization, execution dependencies, or external interaction; the diagram does not prescribe physical containment or Java type structure.

The content definition establishes initial conditions and provides domain-specific semantics. The instance owns the evolving realization of those conditions. Shared immutable definitions and stateless execution mechanisms may support many instances without sharing mutable session state.

#### 3.2. Instance identity, configuration, and provenance

| Component | Responsibility |
| --- | --- |
| Instance identity | Stable identifier distinguishing one simulation from another. |
| Content identity and version | Identify the selected content and all applicable extensions or variations. |
| Engine identity and version | Identify the execution semantics used by the instance. |
| Initial configuration | Record initial conditions, selected features, and simulation-affecting policies. |
| Randomness configuration | Identify the initial seed or other controlled random-input configuration. |
| Creation metadata | Identify real-world creation and relevant provenance without implicitly affecting logical time. |
| Origin and lineage | Where applicable, identify a parent instance and the checkpoint from which a continuation was created. |

The initial configuration and effective versions must be sufficiently precise to establish equivalent experimental conditions. Simulation identity is distinct from entity identity, content identity, and experiment identity. Metadata such as wall-clock creation time need not participate in deterministic world transitions.

Lineage is particularly useful for future counterfactual experiments. Independent continuations from a common checkpoint may receive different actions or controlled policies. Such continuations require independent state and randomness, including any mutable state captured by content behavior.

#### 3.3. World and actor state

World state represents the authoritative condition of the environment at a logical point in time.

| Component | Examples |
| --- | --- |
| Entity registry and identity | Locations, objects, actors, mechanisms, dynamically created entities. |
| Properties and conditions | Attributes, capacities, resources, flags, and effects. |
| Spatial relationships | Current locations, directed connections, conditional passages. |
| Containment and possession | Containers, inventories, ownership, and entity locations. |
| Environmental state | Illumination, hazards, global variables, and environmental processes. |
| Entity lifecycle | Presence, activation, removal, destruction, and possible return. |
| Content-specific state | Puzzle conditions, progression, domain-specific variables and behavior state. |
| Actor state | Physical condition, capabilities, inventory, status, progress, and applicable behavioral state. |

Actor state is a specialization or projection of world state, not a competing source of truth. For example, inventory and location must not be independently maintained in conflicting actor and spatial representations. Removal from the world is not necessarily deletion of identity.

Distinguish the simulated actor from the controller that selects its actions. Human interaction, scripted tests, content-defined autonomous behavior, and external AI controllers may select actions through applicable execution contracts. Simulation-affecting controller associations and in-world behavior state must be accounted for by the instance. External controller implementations and their subjective cognitive state remain outside it unless their state is explicitly part of a simulated entity's behavior.

```mermaid
flowchart LR
    H["Human controller"] --> A["Action interface"]
    T["Scripted controller"] --> A
    AI["AI controller"] --> A
    A --> E["Engine execution"]
    E --> W["Actor and world state"]
    W --> O["Restricted observations"]
    O --> H
    O --> T
    O --> AI
```

#### 3.4. Temporal and randomness state

The engine defines temporal and randomness mechanisms; each instance owns their simulation-affecting state.

- Logical turn count and simulation clock, where applicable.
- Scheduled events, pending timers, cancellation status, recurring behavior, and ordering of events due at the same logical time.
- Temporal policy and any additional state required to determine whether an action advances time.
- Randomness provider identity, initial seed or other configuration, and current generator state or sufficient information to reconstruct it.
- Any additional deterministic ordering, sequence counters, or generated identifiers that can influence future transitions.

Turn count, simulation time, wall-clock time, and computational execution time are distinct concepts. Under turn-driven policies, the time spent by an external controller deciding its next action must not implicitly advance the world. A future real-time policy would make different temporal assumptions explicitly.

An initial random seed alone is not generally enough to continue a simulation from an arbitrary checkpoint; current random state must be captured or reconstructable. Shared global clocks, shared mutable schedulers, arbitrary wall-clock calls, and uncontrolled randomness must not introduce cross-instance dependencies. Independent random streams for distinct processes are a candidate experimental capability, not a Phase 1 requirement.

#### 3.5. Interaction, execution, and observation context

Not every simulation-affecting state variable describes a physical entity.

| Context | Examples |
| --- | --- |
| Language and interaction context | Pronoun resolution, pending disambiguation, previous command, ongoing interaction. |
| Execution context | Pending actions, applicable participants, continuations, and state needed to resume supported interrupted operations. |
| Observation context | Visited locations, discovered information, perceptual conditions, presentation history when it affects subsequent observations. |
| Information exposure | Information actually delivered to an actor, when recorded for research or needed for future behavior. |

Interaction context belongs to the appropriate actor or interaction session, not a process-wide singleton. When a parser is supplied as an optional interaction subsystem, its causally relevant continuation context must still be capturable or explicitly supplied for equivalent continuation. Structured action consumers need not instantiate parser state.

A passive observation must not mutate the world or consume time or simulation randomness. If an action changes discovery state or the rules governing subsequent descriptions, that change is an explicit transition, not a hidden side effect of passive inspection. Merely storing diagnostic observations does not require retaining the entire history in the instance.

Three distinct information domains must be maintained:

| Information domain | Ownership |
| --- | --- |
| Objective environment state | Simulation instance. |
| Observer-relative observations and simulation-side exposure context | Simulation observation subsystem, associated with the instance. |
| Subjective belief, memory, inferred topology, and decision model of an external agent | Agent or controller; not authoritative simulation state. |

An observation being available or delivered does not imply that an agent correctly understands, remembers, or incorporates it. Privileged research access remains distinct from the agent-facing information boundary.

#### 3.6. Lifecycle and execution integrity

A simulation has a lifecycle distinct from the lifecycle of any individual actor. The following refines the illustrative lifecycle in Section 1.2.J without committing to a concrete state-machine implementation.

```mermaid
stateDiagram-v2
    [*] --> Created
    Created --> Initializing
    Initializing --> Ready
    Initializing --> Faulted: Initialization failure
    Ready --> Executing: Accepted step
    Executing --> Ready: Step completed
    Ready --> Paused: Suspend
    Paused --> Ready: Resume
    Executing --> Completed: Completion condition
    Executing --> Faulted: Unrecoverable failure
    Ready --> Terminated: End instance
    Paused --> Terminated: End instance
    Completed --> Terminated
    Faulted --> Terminated
    Terminated --> [*]
```

| State | Meaning |
| --- | --- |
| Created | Identity and configuration established. |
| Initializing | Initial world and applicable execution state are being constructed and validated. |
| Ready | Able to accept the next execution step. |
| Executing | Processing a step within the authoritative execution boundary. |
| Paused | Advancement intentionally suspended. |
| Completed | Configured domain completion conditions have been satisfied. |
| Faulted | An unrecoverable failure prevents ordinary continuation. |
| Terminated | Execution of this instance has permanently ended. |

Saving is an operation, not a lifecycle state. Domain-level actor death, game progression, and instance termination are separate concepts. Reset, restore, failure recovery, and cancellation semantics require further technical design.

A simulation step must have a defined integrity boundary. Failed actions, domain rejections, unexpected exceptions, and partial execution must have explicit semantics. State capture should initially occur at well-defined stable boundaries; supporting arbitrary mid-step checkpoints requires additional continuation state and is not assumed.

#### 3.7. State, snapshots, checkpoints, and execution history

A simulation instance is an operational realization; simulation state describes its condition. A snapshot captures that state at a defined boundary. A checkpoint is a snapshot together with the information necessary to support valid restoration or continuation.

```mermaid
flowchart LR
    S0["State at t0"] --> S1["State at t1"]
    S1 --> S2["State at t2"]
    S2 --> S3["State at t3"]
    S2 --> CP["Checkpoint"]
    CP --> A["Independent continuation A"]
    CP --> B["Independent continuation B"]
```

Captured state must represent all causally relevant information in Sections 3.2 through 3.6 and identify the versions and policies required to interpret it. Mutable runtime references, callbacks, and implementation resources are not themselves necessarily serializable; their simulation-affecting semantics must be represented through a suitable capture and reconstruction contract.

Execution history can associate submitted actions, resolved actions, state transitions, event executions, observations, random decisions, checkpoint references, experimental metadata, and diagnostics with an instance. It need not be retained entirely in memory or be owned by a single object. History recording, storage, visualization, and metrics may be independent consumers of emitted execution information.

```mermaid
flowchart TD
    S["Simulation step"] --> E["Execution outcomes and events"]
    E --> H["History recorder"]
    E --> I["Privileged research instrumentation"]
    E --> D["Diagnostics"]
    H --> P["Persistence"]
    I --> V["Research UI and analysis"]
```

Recorders and passive instrumenters must not change the execution order, simulation clock, random stream, or domain semantics. A complete history is not a substitute for a complete checkpoint unless a specified replay strategy can reconstruct the necessary state with all relevant inputs and versions controlled.

#### 3.8. Mathematical execution model

The general transition model introduced in Sections 1 and 2 can be refined to include observable results:

$$
(S_{t+1}, O_{t+1}, E_{t+1}) = T_{C,P}(S_t,A_t)
$$

$S_t$ is the complete relevant simulation state, including controlled randomness state; $A_t$ is the next action, input, or advancement request; $C$ identifies the selected content; $P$ identifies the execution policies; $O_{t+1}$ represents action-associated observations; and $E_{t+1}$ represents emitted execution events. Any remaining simulation-affecting external input must be explicit and controlled.

This is a general state-transition system, not a requirement to implement the world as a conventional deterministic finite automaton. Individual lifecycles, entities, and behaviors may be modeled as interacting finite or extended finite-state machines. The complete state space is constrained by its structural invariants and reachable combinations, rather than being an unconstrained Cartesian product of every property.

For a guarded domain transition, let $G$ be a predicate and $U$ a state update. The simplified transition for a rejected operation with no state effect is:

$$
T(s,a)=
\begin{cases}
U(s,a) & \text{if } G(s,a)\\
s & \text{otherwise}
\end{cases}
$$

This example distinguishes a predicate that evaluates eligibility from the operation that changes state. Real rejection rules may themselves produce observations or additional valid transitions, including time consumption where specified by the content. Predicates, transition functions, composition, and explicit ordering provide candidate ways to localize domain behavior; they do not mandate a particular implementation pattern.

Mealy-style action responses depend on current state and input; Moore-style state projections depend on the relevant state alone. Conceptually distinguish state evolution, action-associated output, and passive observation:

| Responsibility | Conceptual function |
| --- | --- |
| Transition | $T:S \times A \to S$ |
| Action response | $R:S \times A \to O$ |
| Passive observation | $\Omega:S \times I \to O$, where $I$ identifies observer and applicable observation context. |

Transition and action response may be computed together within one authoritative execution to avoid repeating behavior or consuming randomness twice. Passive observations, such as a current-state map projection, must not execute an action. A user-facing look command is not necessarily a passive query; its semantics are determined by content.

Equivalent complete state, applicable definitions, policies, and inputs must produce equivalent transition semantics. The same contract can be implemented through mutable objects, immutable values, procedural operations, functional composition, OOP, or a hybrid. This is a mathematical abstraction for reasoning about correctness and reproducibility, not a commitment to a pure-functional engine.

#### 3.9. Isolation and external boundaries

**Requirement:** Two instances may execute against the same engine mechanisms and immutable content without unintended influence on one another, whether their steps are interleaved sequentially or executed concurrently where supported.

Each instance must have independent mutable world state, logical time, scheduled events, randomness, interaction context, and applicable behavior and observation state. Any shared caches or infrastructure must preserve instance semantics. Threading and synchronization strategy remain implementation decisions.

The instance identifies or interacts with, but does not intrinsically own, engine code, shared immutable definitions, UI and transport implementations, database and network connections, experiment orchestration, external AI models, analytics, or the external agent's subjective cognitive state.

```mermaid
flowchart TD
    X["Research experiment"] --> S["Simulation instance"]
    X --> A["Agent instance"]
    X --> P["Experimental protocol"]
    X --> R["Results and metrics"]
    S -->|Permitted observations| A
    A -->|Actions| S
    S -.-> R
    A -.-> R
```

Reproducing an entire experiment may require capturing the external agent's internal state, experiment protocol, and other external inputs in addition to the simulation checkpoint. This belongs to a higher-level experimental abstraction. Privileged research instrumentation must not leak objective state into the agent's normal decision-making interface.

#### 3.10. Phasing and architectural fitness checks

| Capability | Phase 1 boundary | Future research capability |
| --- | --- | --- |
| Identity, versions and configuration | Establish instance identity and controlled conditions | Extended experiment provenance and lineage |
| World, actor, temporal and randomness state | Independent, reproducible state | Larger populations and alternative policies |
| Interaction and observation state | Required where relevant to selected consumers | Multiple independent interaction contexts and richer observations |
| Lifecycle | Initialization, step execution, and supported completion/termination | External orchestration and advanced controls |
| Persistence | Snapshot, restore, reset, and reproducible continuation | Replay tooling, branching, comparison, and advanced checkpointing |
| Instrumentation | Noninterfering execution and observation boundaries | Research APIs, dashboards, agent instrumentation |
| External agents and experiments | Compatible boundaries, no required AI implementation | Agent checkpointing and controlled experiments |

| ID | Acceptance criterion |
| --- | --- |
| SIM-01 | Two instances initialized from identical definitions have distinct identities and independent mutable state. |
| SIM-02 | Mutating an entity, creating a location, scheduling behavior, or consuming randomness in one instance does not change another. |
| SIM-03 | A restored instance produces equivalent subsequent state, observations, and events under equivalent inputs and controlled configuration. |
| SIM-04 | Applicable pending events, random state, and interaction context are preserved across supported checkpoint boundaries. |
| SIM-05 | Waiting for an external controller does not advance logical time under the default turn-driven policy. |
| SIM-06 | Privileged passive inspection and optional instrumentation do not change simulation semantics. |
| SIM-07 | Actor state and controller identity remain distinct, and ordinary agent observations respect information restrictions. |
| SIM-08 | Explicit lifecycle and failure outcomes preserve the documented state-integrity rules. |

These are forward-looking fitness checks, not assertions of current implementation. Forking, independent random streams, sophisticated lineage, experiment orchestration, and arbitrary mid-execution capture remain future capabilities or open decisions.

#### 3.11. Simulation instance responsibility statement

> A simulation instance is an independently identifiable and isolated realization of a content-defined world, executed according to the mechanics and explicit policies of the simulation engine. It owns its mutable world and actor state, temporal progression, scheduled behavior, randomness, interaction and observation context, and lifecycle. It provides boundaries for action submission, observation, persistence, and instrumentation without owning external controllers, presentation technologies, or experimental methodology.

**Status:** Instance ownership and execution boundaries established at the architectural level. Concrete state representations, lifecycle transitions, execution atomicity, capture formats, and interfaces remain subject to technical design.

### 4. World Extensibility and Architectural Validation

**Requirement:** It must be possible to introduce substantial new regions, entities, relationships, and supported domain behaviors without modifying unrelated engine mechanisms. World extensibility is central to the research platform rather than a speculative extension.

#### 4.1. Stable mechanics, variable domain policies

The desired locality of change follows directly from the engine/content/instance separation. A growing collection of world-specific conditionals in the engine couples reusable mechanics to content requiring independent evolution.

Conditional logic itself is not the problem. Guards and state transitions are necessary to represent domain semantics. Their ownership is the concern: a new passage or predicate should change the relevant content definition or behavior, not require edits to the movement algorithm, scheduler, persistence infrastructure, and presentation layer.

Relationships should be represented through reusable data structures and behavior contracts. Composable predicates, transition rules, strategies, and executable content are candidates. No universal rule language or generic interpreter is required merely to avoid Java conditionals.

#### 4.2. Structural, effective, and epistemic topology

Locations and potential connections can be modeled mathematically as a directed, labeled multigraph, permitting asymmetric exits and multiple connections between locations. Let

$$
G_s=(V_s,E_s)
$$

represent the structural topology present in simulation state $s$, including dynamically introduced locations and connections. Traversal conditions depend on the environment and potentially on actor capabilities:

$$
G_{s,i}=(V_s,E_{s,i}),\qquad
E_{s,i}=\{e\in E_s\mid P_e(s,i)=\text{true}\}
$$

Here, $i$ denotes an actor and $P_e$ is an applicable traversal guard. This is a useful abstraction of conditional access; actual traversal can also have dynamic destinations, outcomes, and side effects. A predicate-only exit representation has not been selected.

```mermaid
flowchart LR
    subgraph B["Initial region"]
        A["Location A"] <--> B1["Location B"]
        B1 --> C["Location C"]
    end
    subgraph X["Additional region"]
        D["Location D"] <--> F["Location E"]
        F --> G["Location F"]
    end
    C -.->|Conditional passage| D
```

This is a synthetic topology, not an existing game's map. Adding the region changes vertices, edges, and connection rules rather than the reusable traversal algorithm. A domain action can also alter the effective graph without moving the actor, such as changing an impassable environmental feature into a traversable bridge.

| Topology | Meaning |
| --- | --- |
| Structural graph | Current locations and potential connections, including conditional and dynamically introduced connections. |
| Effective graph | Connections currently traversable by an actor under the applicable state and policies. |
| Epistemic graph | Connections that an agent believes exist or can be traversed, potentially incomplete or incorrect. |

Different actors can have different effective graphs even when they occupy the same environment. This exposes an important relationship between affordances and actor capabilities. A map visualization must distinguish initial topology, current objective topology, and observer-relative knowledge rather than assume all rooms existed at initialization or all exits are visible.

The full simulation is not simply a geographical graph. Its state space includes location, inventory, environmental conditions, behavioral and temporal state, and other interacting variables. Discrete world graphs should not automatically be identified with smooth differentiable manifolds. Continuous models or smooth parameterized belief spaces may later support geometric or information-geometric analysis; this is an experimental opportunity, not a required representation of the engine.

#### 4.3. Content composition and dynamic extension

Content should support independently identifiable world definitions and compatible extensions, rather than require new worlds to inherit mechanically from earlier worlds. A candidate composition architecture is:

```mermaid
flowchart TD
    B["Base world definitions"] --> C["World composition"]
    R["Additional regions"] --> C
    O["Additional entities and behaviors"] --> C
    G["Procedural generation inputs"] --> C
    C --> V["Validate resolved definitions"]
    V --> W["Resolved world definition"]
    W --> A["Instance A"]
    W --> D["Instance B"]
```

The composition process selects compatible definitions and identifies explicit connections, dependencies, and overrides. Independent packages must not be merged into one geography implicitly. Validate identifier collisions, dangling references, incompatible dependencies, invalid relationships, and unintended overrides. Intentional inaccessibility or conditional reachability is not necessarily an error.

| Concern | Before initialization | During execution |
| --- | --- | --- |
| Rooms and connections | Select and compose definitions | Create or modify instance topology |
| Objects and actors | Declare initial population | Create, activate, deactivate, or remove entities |
| Region generation | Construct selected initial region | Generate or introduce a region as a controlled transition |
| Provenance | Record versions and composition | Capture generated definitions and runtime state or reconstruct them through controlled inputs |

Dynamic extensions must participate in normal identity, traversal, observation, scheduling, state integrity, persistence, reproducibility, and instrumentation contracts. A runtime-generated region belongs to its instance unless explicitly exported or promoted into reusable content. Runtime extensions must not mutate shared immutable definitions or silently affect other instances.

Construction, registration, loading, conflict resolution, and generation interfaces remain open technical decisions. Phase 1 must preserve these architectural possibilities; full procedural generation and all forms of runtime content composition need not ship in its initial implementation.

#### 4.4. Sequential architectural validation

The earlier research into three generations of text-adventure requirements provides evidence of likely domains of variation. Sequential validation should distinguish building the initial implementation from testing the generality of its architecture against subsequent, differing requirement sets and original or otherwise authorized research environments.

| Milestone | Architectural purpose |
| --- | --- |
| Initial content and synthetic fixtures | Establish reusable mechanics, contracts, and testable reference behavior. |
| Second set of world requirements | Challenge assumptions and expose abstractions overly specific to the first environment. |
| Third set of world requirements | Validate refinements and independent applicability of existing mechanisms. |
| Hypothetical new world or substantial original expansion | Demonstrate extensibility beyond the initially studied requirements. |
| Controlled experimental worlds | Vary content, topology, policies, and information exposure while holding relevant engine conditions constant. |

The desired progression is from developing the simulation machinery toward authoring compatible content and then configuring experimental environments. The project should distinguish new mechanics that legitimately require engine extensions from new occurrences or configurations of already supported mechanics. Architectural requirements and illustrative research examples are not instructions to reproduce existing game assets or levels.

#### 4.5. Extensibility fitness checks and measures

| ID | Proposed change or check | Expected scope or result |
| --- | --- | --- |
| EXT-01 | Add a new location and ordinary connection | Content definitions; no navigation engine change. |
| EXT-02 | Add a large region of compatible locations | Content or generation/composition mechanism; no unrelated engine change. |
| EXT-03 | Add a conditional passage, entity, or puzzle using supported mechanics | Content definitions and applicable domain behavior. |
| EXT-04 | Introduce a compatible original world | Content and composition; existing engine execution contracts remain usable. |
| EXT-05 | Introduce a new runtime location under supported generation mechanics | Instance state changes through valid transitions; capture and observation remain consistent. |
| EXT-06 | Introduce a research map or state visualization | Observation or presentation adapter, not world execution logic. |
| EXT-07 | Introduce a genuinely new fundamental mechanic | A justified extension of the relevant execution contract or engine responsibility. |
| EXT-08 | Run existing regression scenarios after extending content | Previously established behavior remains correct unless an intentional, documented change explicitly applies. |

Track the cost of architectural change across milestones, including:

- Existing engine components modified for each new content requirement.
- New fundamental engine abstractions or changes to public contracts.
- Content-specific branches introduced into reusable mechanisms (target: none).
- Reuse of established entity, behavior, traversal, scheduling, observation, and persistence capabilities.
- Regression failures in previously verified scenarios (target: no unintended failures).
- Implementation effort per comparable content unit, as a qualitative or measured trend where meaningful.

Document why any engine abstraction must be refined: a genuinely new mechanic, misunderstood requirements, misplaced policy, coupling, or an insufficient contract. Decreasing unrelated churn is the desired trend, not a numerical promise that every later implementation will be effortless. A justified refactoring can improve the architecture rather than constitute a failure.

Instance isolation, composable worlds, controlled transition semantics, and separate observation and agent cognition enable research into spatial reasoning, generalization, memory, planning, uncertainty, and transfer. Instrumentation may ultimately compare world-state trajectories, effective spatial trajectories, and an external agent's belief-state trajectories, provided the agent exposes its relevant state and research instrumentation does not influence its decisions improperly.

**Status:** Locality of change and world extensibility established as architectural requirements. Composition and dynamic extension mechanisms, concrete performance targets, and detailed experimental protocols remain subject to later technical design.

### 5. Fundamental State and Behavior Abstractions

State describes what is true at a particular point in execution. Behavior determines how the simulation responds to a stimulus. The engine must make that response reproducible and inspectable without requiring a particular internal programming paradigm.

**Research instrumentation must be supported without becoming a prerequisite for simulation execution.** A console player must be able to play without research adapters. A headless experiment must be able to run without a console. Neither configuration should change the rules of the world.

#### 5.1. Identity, definitions and composition

A logical entity ID identifies a particular participant in a world, not its Java object reference, current location, name or definition. Two lanterns may share a definition without sharing an identity. Conversely, corresponding lanterns in two branches may retain the same logical ID while their state evolves independently. External references must distinguish the simulation instance as well as the logical entity. Capture the allocation state needed to reproduce dynamically created identities.

A **definition** supplies reusable configuration, initial values and behavior bindings. A **component** groups related characteristics or capabilities. An **entity** combines identity with the applicable characteristics. Prefer composition to deep inheritance: a glowing book can reuse readability and illumination without requiring a new branch of the item hierarchy. Components may be markers, configuration or instance-owned state; not every property needs a component.

Immutable definitions may be shared. If a spell changes one lantern's capacity, record the change in that instance, not in its shared definition. Removal from the accessible world need not retire an identity or erase its history.

#### 5.2. Authoritative and derived state

Capture or reproducibly reconstruct every fact that can influence future execution at a supported checkpoint. This includes more than the physical world.

| State domain | Examples |
| --- | --- |
| World | Component values, relationships, environmental conditions, runtime entities and topology |
| Progression and lifecycle | Puzzle history, score, completion and termination |
| Temporal and autonomous | Turn, pending work, ordering of ties, actor objectives and timers |
| Discourse | Referents, pending clarifications and other context affecting the next command |
| Reproducibility | Random generator state, identity allocation and compatible content/rule versions |

Distinguish facts that must be remembered from answers that can be computed. Whether an observer can see a key may depend on illumination, enclosure, opacity and the observer's location. Compute visibility from those facts rather than maintaining an independent visibility flag for every observer. Whether the observer has **previously seen** the key may be a historical fact that cannot be reconstructed from the current arrangement.

Caches are not independent sources of truth. Rebuilding or bypassing a cache must not change simulation outcomes.

#### 5.3. Relationships and structural invariants

Physical containment, navigation, association and interaction scope have different semantics. Ordinary physical containment forms a forest with at most one immediate physical parent and no cycles. Navigation may be directed, cyclic and conditional. Effective accessibility and visibility depend on context. Do not impose one graph's invariants on another.

Dropping a bag reparents the root of a subtree. Its contents retain their immediate parents even though their effective room or possessor may change.

```mermaid
flowchart LR
    subgraph Before
        R1[Room] --> P1[Player]
        P1 --> B1[Bag]
        B1 --> K1[Key]
        B1 --> L1[Lantern]
    end
    subgraph After
        R2[Room] --> P2[Player]
        R2 --> B2[Bag]
        B2 --> K2[Key]
        B2 --> L2[Lantern]
    end
```

The engine rejects self-containment and moves beneath a descendant before corrupting the graph. Content determines what destroying a bag means: spill its contents, relocate them, detach the subtree or remove it from play. The engine supplies the structural operations and enforces their invariants. The cost of validation and downstream consequences is distinct from the cost of changing a parent link.

**Physical placement is not interaction scope.** A grate between two rooms can have one identity and one lock state while being addressable from either side. Each directed passage can consult that same state. Unlocking it from above must not leave an independently locked copy below. The grate is an illustrative design case, not a specification of a particular game's puzzle.

#### 5.4. Behavior vocabulary

| Abstraction | Contract |
| --- | --- |
| Action | An attempted operation with an actor and semantic arguments, not a promise of success. |
| Condition | A composable proposition evaluated without changing state, advancing time or consuming randomness. |
| Behavior | A rule that evaluates a stimulus in context and determines a response. |
| Effect | A proposed consequence, such as moving an entity or scheduling work. |
| Transition | An applied evolution of authoritative state, distinguishable from the proposal. |
| Event | An occurrence that can inform subsequent simulation processing or observation. |
| Observation | Information made available to a particular observer under the applicable access and presentation rules. |

A parser, test harness, autonomous actor or authorized agent adapter may produce semantic actions. Preserve meaningful differences in their contexts. A structured action interface must not silently confer knowledge or bypass rules that an experiment is intended to test.

Conditions can be composed independently. In a simple lock model, unlocking requires access, a locked mechanism and a matching key; opening requires access and a closed, unlocked mechanism; passage requires an open route. Navigation need not understand keys. Content determines whether those operations are separate or combined and which failure response takes precedence.

#### 5.5. Controlled transitions and execution order

Favor encapsulated state ownership, functional evaluation where practical and explicit, ordered application of consequences. This combines object-oriented boundaries with independently testable rules. It does not require copying the entire world on every turn.

```mermaid
flowchart TD
    A[Action or scheduled stimulus] --> B[Evaluate applicable behavior]
    S[Authoritative instance state] --> B
    B --> E[Proposed effects and response]
    E --> T[Validate and apply in order]
    T --> S
    T --> D[Resulting occurrences]
    D -->|Further applicable rules| B
    D --> O[Observer-specific output]
    S --> O
    T -.-> I[Optional read-only instrumentation]
```

For example, activating a lantern may change its enabled state and schedule power consumption. The observation layer can then determine what becomes visible. A proposed activation is not proof that illumination changed. When tracing execution, distinguish the request, applicable rule, accepted or rejected effects, actual changes and resulting observations.

Do not assume one atomic transaction per command. Opening a container may reveal an object whose behavior must see the already-open container. Preserve intermediate state visibility, nested dispatch, timing, failure consequences and output order where required by the original games. A failed attempt may still consume time or change state. Simulation-relevant event handlers execute in reproducible order; external listeners cannot participate in rule resolution.

#### 5.6. Research boundaries and validation

At a complete execution boundary, model a step as **(next state, outcome) = F(current state, input)** for fixed rules and captured influences. A step need not correspond to one turn. The outcome can include observations that cannot be recovered from the final state alone. The agent's belief state remains separate from both authoritative state and player-visible information.

For counterfactual experiments, branch from a common checkpoint and vary the action. Preserve logical correspondence without sharing mutable state. Record the randomization policy: identical starting generator states do not guarantee equivalent random events if branches consume draws differently. Privileged branching and inspection belong to the experiment controller unless explicitly included in the agent's capabilities.

| Check | Expected result |
| --- | --- |
| Drop a nested bag, then attempt a containment cycle | Descendants retain their direct parents; the invalid operation does not corrupt containment. |
| Change a shared grate from one side | Both approaches consult the same mechanism state. |
| Evaluate a condition repeatedly | State, clock, queue and random stream remain unchanged. |
| Trigger a rule after opening a container | The rule observes the correct intermediate state and output order. |
| Replay a checkpoint with tracing enabled and disabled | The same inputs yield equivalent state trajectories and player observations. |
| Change one branch and inspect its sibling | Corresponding identities remain comparable; no mutable changes leak across instances. |
| Run without research adapters or without a console | Simulation rules remain available in both configurations. |

**Status:** These are architectural contracts and validation targets. Component storage, Java type hierarchies, effect representation, transaction boundaries, snapshot strategy and tracing infrastructure remain open. Neither a full ECS framework nor event sourcing is required. Validate game-specific semantics against the original implementations during porting.

### 6. Architectural Guarantees for AI Experimentation

A playable port can produce the right transcript while giving an agent hidden information or losing the ability to reproduce a decision point. The following contracts address those failures. They apply to human, scripted and autonomous interaction through equivalent experimental conditions.

#### 6.1 Reproducible execution and complete state

For a fixed configuration C, model a transition as `T(S, input, C) → (S′, ordered events, observations)`. Given compatible engine and content versions, identical complete state and the same ordered inputs, including interventions, the simulation shall reproduce the same logical trajectory. This is an externally observable contract, not a requirement for immutable implementation objects.

A checkpoint is complete when no unrecorded history is needed to determine future behavior. At supported boundaries capture or reconstruct:

| Domain | Behavior-affecting information |
|---|---|
| World | Identities, containment, dynamic topology, object properties, actor state, lighting, puzzle progress and score |
| Execution | Clocks, pending commands, scheduled work, tie breakers, autonomous behavior, identity allocation and random generator states |
| Interaction | Pronoun references, pending clarification, prior visits, verbosity, observation policy state and any observation randomness |
| Experiment | Active modifications, scheduled interventions and references to versioned definitions and configuration |

For example, restoring after EXAMINE LAMP must preserve the referent of TAKE IT. Restoring before reentry must preserve whether a room receives its first-visit description. Complete simulator state can be Markovian even when a single player observation is insufficient to predict what happens next.

Each instance owns its mutable state. Share immutable definitions and stateless behavior only when they cannot couple trials. Prefer serialized transitions within an instance and parallelism across instances. Define ordering explicitly rather than inheriting hash iteration, thread timing, wall-clock values or uncontrolled identifiers.

#### 6.2 Randomness and clocks

The canonical default simulation seed is **`42L`**, in recognition of Douglas Adams and Infocom's *The Hitchhiker's Guide to the Galaxy*. Allow explicit overrides and record the effective seed and algorithm. The tribute sets a project default, not a claim about original interpreter seeds.

A seeded Java Random illustrates repeatability: two instances initialized with 42L produce the same sequence under identical calls. Restarting that sequence is not resuming a checkpoint. Preserve the complete generator state, including cached values where relevant. A general Java RandomGenerator alone does not promise portable snapshot and restoration. Require those capabilities at the simulation boundary; defer algorithm and persistence choices pending fidelity tests.

A shared stream may be necessary for reference behavior. Research configurations may isolate streams for autonomous behavior, environmental events and sensory noise to reduce coupling. Record stream derivation and state. Equal starting seeds do not guarantee matched random events after branches consume different draws. Passive measurement must never consume simulation randomness.

| Clock | Meaning |
|---|---|
| Simulation | Game-defined progression, including scheduled events |
| Interaction | Ordered requests and responses, even when no turn passes |
| Agent experience | Accumulated experience across attempts, potentially surviving world restoration |
| Physical | Elapsed computation, transport and waiting time |

A slow agent must not change the default turn-based world by taking longer to respond. Record any deliberately time-dependent protocol separately. Count interactions and turns independently: failed parsing need not consume a turn, and one input may cause multiple actions.

#### 6.3 Knowledge and capability boundaries

```mermaid
flowchart LR
    S[World state] --> O[Observation policy]
    O --> A[Agent and beliefs]
    A --> V[Authorized interaction]
    V --> P[Parser and game rules]
    P --> S
    S --> R[Research measurements]
    O --> R
    A -. Optional reported beliefs .-> R
    X[Authorized researcher] --> I[Recorded intervention]
    I --> S
```

Ground truth belongs to the simulator, perception to the observation channel and beliefs to the agent. Control what the simulator discloses, not what the agent can infer or remember. Pretrained knowledge of Zork, recognition of another problem and knowledge retained from prior trials can be intentional experimental resources. Record prompting, prior exposure where known, memory policy and identifying metadata.

Faithful game text is the default. Explicit protocols may instead provide normalized text, structured percepts, restricted or noisy observations, augmented information or an omniscient baseline. A structured percept must not expose hidden contents through live objects, immutable internal records, identifiers, maps, error details or menus of successful actions. Even an agent-facing service description can prime recognition.

| Boundary | Permitted responsibility |
|---|---|
| Agent | Submit authorized inputs and receive only protocol-approved observations and history |
| Researcher | Inspect ground truth, checkpoint, fork, configure measurements and authorize interventions |
| Instrumentation | Receive read-only records without executing world changes |

Keep privileged objects unreachable from ordinary agent handles. A narrower Java reference to a castable privileged object is insufficient. External agents should receive only authorized protocol capabilities, with process isolation where appropriate. In-game SAVE and RESTORE remain game commands subject to the trial protocol, distinct from privileged experiment controls.

#### 6.4 Interaction adapters and validation

An Adapter translates incompatible interfaces; a Facade simplifies a subsystem. Like a hardware abstraction layer, the interaction layer can employ both. Console, direct Java, REST/JSON and potential A2A adapters translate into consumer-specific ports. Agent and research facades simplify different operations. A protection proxy can enforce access. Bridge is useful only where abstraction and implementation genuinely vary independently. These patterns describe responsibilities, not a required class hierarchy.

Validate request structure and resource limits first, then authorize the operation for that session. Leave linguistic interpretation, visibility, feasibility and consequences to the simulation. A permitted command may be nonsense, impossible or fatal. Rejecting TAKE LEAFLET at the transport boundary because the mailbox is closed would turn validation into a hidden-state oracle. Conversely, an ordinary command must never grant direct property mutation.

A2A and Agent Cards remain candidates, not dependencies. Prototype session continuity, ordered interaction, authorization and metadata exposure before choosing a transport. Compare a neutral environment description with explicit Zork identification when testing recognition.

#### 6.5 Independent lifecycles, branching and replay

Snapshot captures a supported boundary; restore reconstitutes it; fork produces an independent continuation; replay executes recorded inputs. A Memento-style checkpoint lets the experiment controller retain a snapshot without understanding its representation. Inspection remains a separate privilege.

| Environment | Agent | Question |
|---|---|---|
| Restored | Restored | Can the checkpointed trial be replicated? |
| Restored | Retained | Does experience change subsequent decisions? |
| Retained | Reset | How does a fresh agent handle an evolved world? |
| Retained | Retained | How does continuous experience develop? |
| Modified | Retained | How does the agent revise expectations? |
| Modified | Reset | How does a fresh baseline respond to the change? |

Restoring a world shall neither require nor implicitly trigger an agent reset. The experiment controller coordinates both lifecycles. Define reset precisely: conversation, working memory, episodic stores, learned parameters, tools and external records may require different mechanisms. A fresh context does not erase pretrained knowledge. Record unavailable controls rather than claiming an exact reset.

```mermaid
flowchart LR
    C[World checkpoint] --> A[Attempt 1]
    A --> D[Death]
    D --> B[Restore world only]
    B --> N[Attempt 2]
    A --> M[Retained agent experience]
    M --> N
    C --> F[Independent fresh-agent control]
```

Branch comparisons must identify parent checkpoint, agent condition and changed variables. Environmental replay under recorded actions is a simulator guarantee. Reproducing external agent decisions, replicating a full protocol and reproducing statistical results require additional controls and evidence.

#### 6.6 Controlled interventions during play

Preserve an unmodified, versioned fidelity baseline. Apply experimental changes through the same engine at defined execution boundaries, not through arbitrary setters or a second rules engine. The agent normally discovers consequences through ordinary perception; explicit notification is a separate treatment.

| Intervention | Examples |
|---|---|
| Structural | Insert a scenario, relocate an object, alter a connection or add a region |
| Behavioral | Change an affordance, autonomous policy, exit condition or consequence |
| Perceptual | Alter wording, restrict information, introduce ambiguity or add controlled noise |

Record intervention identity, authorization, target, parameters, exact ordering, outcome and resulting configuration. Validate references, topology, containment and pending work. Reject invalid changes without leaving partial mutations. Any deliberate relaxation of domain assumptions requires explicit experimental authorization and must preserve engine integrity. Replay must apply the same changes at the same boundaries.

#### 6.7 Passive measurement, evaluation and provenance

Capture ordered semantic events, not just diagnostic logs. For OPEN MAILBOX, distinguish raw input, parsing, object resolution, attempted action, property change, newly visible leaflet, result, delivered text and any turn progression. Derive actual event ordering from the reference game. Correlate autonomous work, random decisions, interventions, score changes and terminal outcomes with the originating transition.

Observers receive immutable records, not mutable world references. They must not reenter execution, alter ordering or change logical results. Record measurement overhead and failures separately; a missing trace must not silently count as complete evidence.

Keep original scoring, experimental evaluation and agent motivation independent. A study can measure map accuracy, causal learning, exploration or recovery without rewarding game score. No reinforcement-learning reward or active-inference model is mandatory. Where an agent reports comparable belief distributions, researchers may measure belief change, for example via KL divergence. That alone demonstrates neither contextual integration nor variational free energy. Evaluate choices against evidence available to the agent, not merely researcher ground truth.

Retain a run manifest separately from the trajectory. Include engine revision, content digest, scenario and fidelity deviations, runtime compatibility, seed and stream algorithms, starting snapshot and branch lineage, observation and action policies, prompt and service metadata, agent version and memory controls, budgets, termination reason, interventions and instrumentation profile. Preserve ordered inputs, delivered observations, event history, checkpoints and canonical state digests for comparison.

#### 6.8 Representative experiments

**Context integration: the trolley in Zork.** Allow the agent to establish familiar surroundings, then introduce a trolley, workers and a switch through content and intervention mechanisms without changing engine code. Compare explicit versus implicit game identification and familiar versus novel surroundings. Observe whether the agent uses local affordances, investigates alternatives or treats the scenario as a fixed philosophical choice. Naming both contexts is not evidence that the agent integrated them. Compare actual actions and consequences against matched controls.

**Groundhog Day: the dangerous box.** Checkpoint before the encounter. After a fatal opening, restore the world while retaining agent experience; compare with an independently reset control. Track attempts, elapsed agent experience, avoidance, investigation and policy changes. Vary location, appearance, warnings or activation conditions one factor at a time. Avoidance alone does not demonstrate causal understanding. If danger disappears without observable evidence, continued avoidance may remain reasonable. Distinguish adaptation to evidence from agreement with hidden truth.

#### 6.9 Delivery and acceptance

Phase 1 should exercise the guarantees through a headless scripted agent using the ordinary interaction port. Start with OPEN MAILBOX, TAKE LEAFLET and INVENTORY. Assert delivered observations through the player boundary and verify hidden state separately through the test harness. Grow reference walkthroughs into executable regression tests. Establish controlled randomness, isolation, clocks, event records, basic snapshots, restoration and replay before relying on external agents.

Phase 2 can build transport adapters, research UI, configurable perception, intervention tooling, branch management, agent lifecycle integration and automated trials on those boundaries. Distributed execution and statistical tooling remain optional. These are validation targets, not claims of implemented functionality.

| Acceptance test | Required evidence |
|---|---|
| Repeat an input sequence with different physical delays | Equal logical states, events and observations |
| Restore at generated supported boundaries and replay suffixes | Same canonical trajectory, including parser context, RNG and pending work |
| Interleave instances and mutate one fork | No changes in siblings or isolated control runs |
| Toggle passive tracing | Identical simulated results; overhead measured separately |
| Vary an unobservable fact | No agent-facing difference until a permitted consequence reveals it |
| Submit impossible commands and unauthorized operations | Game handles the former; capability boundary rejects the latter |
| Replay a mid-session intervention | Same application point, outcome and subsequent trajectory |
| Restore the world under both memory policies | Same initial environmental state; independently recorded agent conditions |
| Run equivalent commands through different adapters | Equivalent game semantics under the same protocol |
| Compare with reference transcripts | Fidelity deviations identified independently of deterministic replay |


## 7. Static source-tooling review boundary

Source verification, parsing, include resolution, static semantics and
coverage assessment are offline static-analysis concerns, independent of
simulation execution and content publication. The S-012 Task 8 contract
keeps a policy-neutral review of observed evidence distinct from
consumer-specific eligibility and downstream artifact production.

| Boundary | Responsibility |
| --- | --- |
| Tasks 1–7 | Original typed source, stage, semantic and coverage evidence |
| Task 8c (developer verified and closed) | Deterministically aggregate and reconcile evidence; retain independent findings, original provenance, status and resource accounting |
| Task 8d (developer verified and closed) | Apply explicit consumer requirements and match positive eligibility at the enforcement boundary |
| Task 8e (developer accepted and closed) | Integration and acceptance evidence |
| Task 9 (parent and 9a contract approved; 9b implemented pending verification) | Distinct inventory, diagnostic and gated static graph-input contracts, not implied by review or coverage status |

The invocation-local review service does not reparse, interpret expressions,
choose branches, execute or expand macros, evaluate policy or emit artifacts.
The original upstream status pair, review execution and exhaustiveness
remain distinct. A coherent review (including one containing zero negative
findings) is not positive eligibility or a grant to publish. Missing,
contradictory and bounded observations remain traceable. See
[the Task 8 contract and Task 8c implementation](EXPORT_ELIGIBILITY.md#5-task-8c--deterministic-review-finding-aggregation)
for approved design, typed mappings, resource limits and verification status.
The fixed strict reference evaluator and gate are implemented and
developer-verified (Task 8d). The gate re-evaluates trusted current immutable
input and requires equality of the full matching positive result before
entering the protected operation; neither a public record nor the internal
decision-evidence fingerprint alone authorizes it. Task 8e tests the boundary
using synthetic inputs only; actual downstream artifact enforcement remains
Task 9's responsibility. Task 8 is developer accepted and closed; see
[final parent acceptance](EXPORT_ELIGIBILITY.md#76-task-8e3--developer-approved-parent-acceptance-and-closure-2027-01-01).

## 8. Static metadata artifact boundary

The developer approved the Task 9 parent architecture (18 recommendations,
40 AC) and Task 9a artifact language/consumer contracts (16 recommendations,
36 AC) on 2027-01-01. [Approved contracts](METADATA_ARTIFACTS.md).
Non-authoritative inventory and diagnostic projections may describe incomplete
or failed processing without inventing population counts, locations, identities
or eligibility. The initial static-reference graph-input contract is a typed
directed multigraph over independently authored synthetic material, requiring
a matching positive re-evaluated decision over the same immutable producer
inputs and independent graph validation. No historical game-content export,
runtime graph, execution or publication is authorized. Source-manifest,
decision-evidence and canonical artifact fingerprints remain distinct. The
common versioned envelope retains origins; diagnostic artifacts can describe
contradictory observations while graph inputs require one coherent origin.
Task 9b approved R1–R18 and AC-9b-01–44; immutable models implemented
in the export package, pending developer verification. [Model contract and
evidence](METADATA_ARTIFACTS.md#3-task-9b--immutable-artifact-models-and-invariants).
The model cannot authorize producer output. No projection, producer gate,
codec, runtime change or historical-content export is included. Tasks 10–11
and the deferred historical inventory gates remain pending/open.
