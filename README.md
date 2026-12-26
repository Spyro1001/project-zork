# Project Zork

*From the Great Underground Empire to a virtual laboratory for artificial intelligence.*

![Java 25](https://img.shields.io/badge/Java-25-orange)
![Build tool: Maven](https://img.shields.io/badge/build-Maven-blue)
![License: MIT](https://img.shields.io/badge/license-MIT-green)
![Status: Pre-development](https://img.shields.io/badge/status-pre--development-lightgrey)

## The vision

Project Zork is an independent software engineering and artificial intelligence research project to create a faithful, unified Java implementation of the original Zork trilogy.

The goal is twofold: preserve the narrative, environmental semantics, game mechanics, and observable behavior of a landmark in interactive fiction, while transforming its world into an extensible, reproducible research environment for artificial intelligence and experimental cognitive architectures.

- **Zork I — The Great Underground Empire (1980)**
- **Zork II — The Wizard of Frobozz (1981)**
- **Zork III — The Dungeon Master (1982)**

Zork I will serve as the initial implementation target, with Zork II and III incorporated incrementally into a common simulation environment.

## Why Zork?

Beneath its text-based interface, Zork offers a dynamic, partially observable world filled with spatial relationships, object affordances, causal dependencies, autonomous entities, and puzzles whose solutions require more than simple navigation.

These characteristics make it a compelling virtual laboratory for investigating world modeling, memory, exploration, planning, causal reasoning, affect, agency, alignment, and decision-making under uncertainty.

The platform is intended to support human players and artificial agents alike, including experimental architectures such as the Affective Constellation Framework (ACF), without coupling the simulation engine to any particular cognitive architecture.

## Engineering philosophy

**Preserve the behavior. Reimagine the implementation.**

Rather than reproduce the original ZIL implementation or emulate the Z-Machine, Project Zork will use modern Java software engineering practices to preserve the observable semantics of the original games.

Zork itself should be a content implementation of the simulation engine, not the simulation engine itself. This separation is intended to enable entirely new experimental environments without redesigning the underlying research infrastructure.

Planned capabilities include:

- Architecture-neutral interfaces for human and artificial players.
- Controlled experimental scenarios, state snapshots, branching, and deterministic environmental replay.
- Event tracing, telemetry, and world-state instrumentation.
- Explicit epistemic boundaries separating agent observations from privileged research information.
- Behavioral validation against original game implementations, with documented deviations and research extensions.

## Research integrity

Project Zork emphasizes source traceability, behavioral fidelity, experimental isolation, and reproducibility. Significant architectural decisions and AI-assisted development contributions will be documented where appropriate.

AI systems assisting in the development of the platform are distinguished from AI systems participating in experiments. Prior knowledge of Zork and its puzzles is treated as a potential experimental confound rather than evidence of successful reasoning.

## Project status and documentation

The project is currently in pre-development, establishing source baselines, engineering requirements, and research infrastructure plans. The capabilities described above are objectives, not claims of completed functionality.

| Document | Description |
| --- | --- |
| [Project Plan](docs/PROJECT_PLAN.md) | Vision, scope, architecture, roadmap, and milestones |
| [Provenance](PROVENANCE.md) | Historical sources, licensing, derivation methodology, and research integrity |
| [External source verification](docs/SOURCE_VERIFICATION.md#task-2e--reproducible-external-source-baseline) | Optional offline historical baseline checks using an external checkout; ordinary Maven builds do not require it |
| [License](LICENSE) | Licensing and copyright notices |

## Origins and acknowledgments

Zork originated at MIT in 1977 and was subsequently adapted into the commercial trilogy by Infocom. In November 2025, Microsoft [announced the open-source release of the original trilogy](https://opensource.microsoft.com/blog/2025/11/20/preserving-code-that-shaped-generations-zork-i-ii-and-iii-go-open-source/) under the MIT License.

Project Zork builds upon the preserved [Zork I](https://github.com/historicalsource/zork1), [Zork II](https://github.com/historicalsource/zork2), and [Zork III](https://github.com/historicalsource/zork3) source repositories, with the [original MIT mainframe implementation](https://github.com/MITDDC/zork) serving as a historical reference.

We acknowledge the original authors, Infocom, Microsoft, and the historical preservation community for making this work possible.

Project Zork is an independent research project and is not affiliated with or endorsed by the original developers or rights holders.

---

*There is a whole world beneath the surface. This time, we're sending artificial minds into it.*
