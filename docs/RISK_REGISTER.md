## Initial risk register

|  ID | 	Risk     |	Proposed mitigation |
|-----|-----------|-----------------------|
| R-001	| Loss of original game semantics during translation | Reference implementation and behavioral regression tests |
| R-002	| Overengineering the simulation engine | Incremental vertical slices |
| R-003	| Coupling the engine to ACF | Stable, architecture-neutral player interface |
| R-004	| Non-reproducible experiments | Seeded randomness, snapshots and event recording |
| R-005	| Agent access to privileged information | Explicit observation boundaries |
| R-006	| LLM familiarity with Zork puzzles contaminates experiments | Novel scenarios and modified environments |
| R-007	| Uncontrolled scope expansion | Feature backlog and milestone reviews |
| R-008	| Licensing or provenance issues | Source baseline and license audit |
| R-009	| Disclosure of potentially patentable ACF mechanisms | Separate repositories and controlled disclosure |
| R-010	| AI-assisted implementation inconsistencies | Coding standards, ADRs and automated testing |
| R-011	| Instrumentation influencing agent behavior | Separate researcher and player interfaces |
| R-012	| Non-deterministic LLM behavior | Record model versions, configurations, inputs and outputs |

* R-006 deserves special attention. An LLM may already know how to solve Zork from its training data. We will need to distinguish genuine environmental reasoning from retrieval of previously learned solutions.

Fortunately, our ability to construct novel scenarios gives us a natural way to address that.