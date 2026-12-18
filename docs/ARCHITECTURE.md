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
