# Project Zork research log

A chronological guide to the work so far. See the [project plan](PROJECT_PLAN.md) for status, [source analysis](SOURCE_ANALYSIS.md) for evidence, and [architecture](ARCHITECTURE.md) for design decisions.

## December 14–16, 2026 — Scope and setup

- **Initial port study.** Examined `1dungeon.zil` and discussed comparing AI-assisted ports under identical conditions.
- **Research goal.** Defined a playable, unified Zork I–III world where we can test cognitive architectures.
- **Fidelity standard.** Chose observable game behavior over reproducing Infocom’s implementation techniques.
- **Project plan.** Broke the work into phases and milestones, with Zork I first and the sequels as tests of extensibility.
- **Repository conventions.** Made GitHub’s `master` branch the working reference and separated exploratory notes from accepted decisions.
- **Java toolchain.** Selected Java 25 and single-module Maven. Discussed package boundaries, resource loading, and Maven profiles in IntelliJ.
- **Source acquisition.** Kept local copies of the three ZIL repositories and the earlier MDL mainframe game outside the Java project.
- **Licensing and provenance.** Updated the license and pinned upstream revisions in [PROVENANCE.md](../PROVENANCE.md).
- **Release identification.** Matched releases 119, 63, and 25 to historical serials. This did not establish source-to-binary equivalence.

## December 17–18 — Source analysis and project documentation

- **README.** Explained the project’s dual purpose and checked rendering in GitHub and IntelliJ.
- **Source inventories.** Cataloged each game’s files and distinguished shared engine routines from game-specific content.
- **World model.** Compared rooms, objects, flags, properties, and containment across the trilogy.
- **Action dispatch.** Traced how a command reaches game-specific handlers and default behavior.
- **Time and autonomous behavior.** Examined turn progression, scheduled events, and actors that act independently of player commands.
- **Parser context.** Compared how grammar and the current world resolve references in player input.
- **Observation and presentation.** Distinguished what the world contains from what the player can perceive and what the game prints.
- **Persistence and replay.** Investigated which state, including randomness and pending events, must survive restoration to reproduce a run.
- **Planning checkpoint.** Marked F-001 through F-004 complete and began F-005, architecture design.

## December 18 — Architecture and reference materials

- **Design principles.** Made future agent APIs and research instrumentation explicit concerns without tying game rules to either interface.
- **Engine responsibilities.** Identified reusable mechanics that should work without knowledge of a particular Zork puzzle.
- **Content responsibilities.** Assigned game-specific locations, text, puzzles, and exceptional behaviors to the content layer.
- **Diagram housekeeping.** Replaced the project plan’s external SVG reference with an inline Mermaid diagram.
- **Dynamic maps.** Discussed generating Mermaid from live world data so a research UI could show rooms added during experiments.
- **Simulation boundaries.** Distinguished shared definitions from mutable state owned by each running game.
- **Extensibility test.** Used a hypothetical Zork IV and the rainbow crossing to explore new regions and conditional exits without engine changes.
- **Manual comparison.** Reviewed six 1983 and 1986 manual PDFs. Identified equivalent instruction sections for validation despite differences in promotional pages.
- **State and behavior.** Explored combining object-oriented behavior with composable state. Removing an object from play need not destroy its identity.
- **Containment and access.** Used tree traversal and Colossal Cave’s locked grate to distinguish an object’s location from what a player can do with it.

## December 19 — Experiment design and housekeeping

- **Experiment guarantees.** Refined the architectural position to account for isolated runs, reproducible starting conditions, and controlled randomness.
- **Interface design.** Used hardware abstraction layers to compare adapting an interface with simplifying access to a subsystem.
- **Groundhog Day experiments.** Proposed resetting the game while retaining agent memory to study learning across repeated attempts.
- **Random seed.** Chose `42L` for reproducible examples as a nod to Infocom’s *The Hitchhiker’s Guide to the Galaxy*.
- **Research files.** Swapped the document names so SOURCE_ANALYSIS.md holds the technical findings and RESEARCH.md records how the project developed.

## December 26 — Historical reader investigation (F-012/S-012)

- **Early compiler recovery.** Located archived ZILCH and ZAP sources, the restored ITS toolchain guide, and direct evidence of ZILCH delegating source input to MDL `LOAD`.
- **Native reader inspection.** Located the circa-1981 TOPS-20 MDL assembly implementation. Its ordinary hash branch reads a type designator and a complete operand and invokes `CHTYPE`; it has separate template and numeric byte-string branches. See [historical reader research](HISTORICAL_READER_RESEARCH.md) for pinned sources, line references, dialect qualifications and outstanding review items.
