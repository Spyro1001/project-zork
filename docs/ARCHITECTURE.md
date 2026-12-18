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

