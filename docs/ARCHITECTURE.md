# Architecture

## Architectural Principles

This section defines the guiding principles for architectural decisions throughout Project Zork and will evolve as the architecture is refined.

### Separation of Responsibilities and Extensibility

> Simulation execution, observation, presentation, instrumentation and external interaction shall be independently extensible responsibilities. The simulation engine shall not depend upon the identity, implementation or presentation requirements of its consumers.

Architectural decisions shall follow SOLID principles, with particular emphasis on the Single Responsibility Principle and Interface Segregation Principle. The engine shall support distinct interaction boundaries for human players, AI agents and research interfaces without coupling simulation execution to any particular consumer, transport mechanism or user interface.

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

