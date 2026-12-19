# Security considerations

Living design notes for the future public API. These are proposed safeguards, not a description of deployed controls. Add decisions, rationale and verification results here as the API evolves.

## Containment and experimental freedom

Treat agents as untrusted, adaptive clients. An agent pursuing a legitimate objective may discover shortcuts that invalidate an experiment or affect other systems. Containment must hold even when agents cooperate.

Keep the containment boundary fixed while varying the experimental rules. Researchers may allow direct messages, shared memory or indirect communication through changes to a shared world (stigmergy). Leaving a lantern as a trail marker may be a legitimate discovery. Passing information between isolated trials through shared logs is a containment failure, even if neither trial's world state changes.

## Separate agent and experimentation APIs

Give each API its own endpoints, authentication scheme and authorization policy. An agent credential must not grant research privileges.

| API | Permitted operations |
| --- | --- |
| Agent | Submit permitted actions and receive observations for assigned simulations. |
| Experimentation | Manage authorized experiments, configure communication, inspect instrumentation and control snapshots or resets. |

Check access to the specific experiment or simulation on every operation. Authentication establishes identity; authorization determines which operations that identity may perform. The simulation determines what the agent can perceive. Permission to observe a dark room does not reveal its contents.

## Why Spring Security

Spring Boot's default security configuration requires authentication rather than leaving a new service open. Spring Security supports separate, ordered `SecurityFilterChain` beans with distinct request matchers and authentication mechanisms. Because the first matching chain wins, test overlapping routes and provide a final catch-all chain that denies unmatched requests. Do not assume Boot's defaults remain after defining custom chains.

Use method-level authorization at the application service boundary to enforce assignment and ownership independently of URL checks. Keep Spring, credentials and HTTP outside the simulation engine so the same engine can run in the CLI, tests and headless experiments.

## Controls beyond Spring Security

- **Network and runtime isolation:** Keep research endpoints unreachable from agent runtimes where possible. Restrict outbound connections, filesystem access and credentials for hosted agents. API authorization cannot sandbox a process or control an external client's network.
- **Experimental integrity:** Isolate state, clocks, random streams and evaluation data. Review shared caches, errors, timing and telemetry for unintended signals. Record permitted communication channels with each run.
- **Availability:** Bound request rates, concurrent simulations, work per action, snapshot storage and trace volume. Account for aggregate use by cooperating agents.
- **Auditability:** Record denied operations and privileged interventions without exposing credentials or privileged traces to agents. Distinguish attempted access from successful information transfer.
- **Dependency security:** Monitor direct and transitive dependencies for CVEs. Review automated fixes against behavioral fidelity tests. Preserve build provenance for reproducibility without keeping vulnerable builds publicly accessible.

## Questions for API design

Which credentials and network boundaries will separate the two APIs? Which communication channels can each experiment enable, and how will we test isolation when they are disabled? What resource limits and audit events should trigger intervention?

Before public exposure, test unknown routes, cross-simulation access, agent credentials presented to research endpoints, and leakage between otherwise independent trials.
