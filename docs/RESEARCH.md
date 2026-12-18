# Zork I — Upstream Source Repository Inventory

**Source repository:** [historicalsource/zork1](https://github.com/historicalsource/zork1/tree/97b7b3d68c075dd9af7da499c3e9690ada3471fd)  
**Pinned baseline:** `97b7b3d68c075dd9af7da499c3e9690ada3471fd` (as specified in Project Zork's [PROVENANCE.md](https://github.com/Spyro1001/project-zork/blob/master/PROVENANCE.md))  
**Historical release:** 119; serial 880429 (1988-04-29)  
**Analysis date:** 2026-12-17  
**Scope:** All 20 tracked files, including the compiled story file in the COMPILED directory.

## ZIL source — game-specific layer

- **`1dungeon.zil`** — The game-specific world definitions and initialization. Declares 110 rooms and 122 objects, including their locations, descriptions, vocabulary, containment, flags, properties, exits, and links to action routines. Also defines conditional exit flags, the maximum score, a few specialized routines, and the `GO` startup routine. Primarily declarative world data, but not exclusively so.
- **`1actions.zil`** — Game-specific behavior. Contains the action routines referenced by room and object definitions, dynamic descriptions, puzzle-specific rules, NPC behavior, combat, special movement and vehicle behavior, timed light sources, and environmental events. Also implements game-specific scoring, diagnosis and death behavior. This is where much of the game's state-transition logic resides.

## ZIL source — generic trilogy layer

- **`gclock.zil`** — Turn-based event scheduler. Defines an interrupt table, enables queued callbacks to be invoked after appropriate numbers of turns, processes recurring events, and increments the move counter. `QUEUE`, `INT`, and `CLOCKER` are its core routines. This is simulation time rather than real-world wall-clock time.
- **`gglobals.zil`** — Shared global objects and related behavior, not merely global variables. Defines 18 objects, including object-tree roots, the adventurer, pronoun and number placeholders, universally or locally accessible entities, and responses associated with those entities. Also defines carrying-limit variables.
- **`gmacros.zil`** — Shared language macros and small utility routines. Provides formatted text output, verb/object/room predicates, multi-flag operations, probability and random selection utilities, and event enable/disable operations. These are abstractions over recurring ZIL and Z-Machine idioms.
- **`gmain.zil`** — Main execution loop and action-dispatch framework. Calls the parser, processes resolved direct and indirect objects (including multi-object commands), dispatches actions via actor, room, pre-action, object/container and default verb routines, and advances the turn clock where appropriate. The `MAIN-LOOP` and `PERFORM` routines are central; it is not the game's startup file.
- **`gparser.zil`** — The command parser and contextual object-resolution machinery. Manages input and lexical buffers, recognizes command clauses and grammatical patterns, handles pronouns, repeats, corrections, implicit arguments, ambiguity and disambiguation, multi-object selections, and object visibility/accessibility. Produces the action, direct-object and indirect-object representations used by the execution loop.
- **`gsyntax.zil`** — Declarative command grammar and vocabulary relationships. Defines syntax patterns, verbs, synonyms, ignored words, prepositions, direction aliases, permissible argument counts and object-selection constraints; maps grammatical patterns to verb routines and optional pre-action handlers. Describes which command forms are recognized, rather than their effects.
- **`gverbs.zil`** — Shared default implementations of player commands and world operations. Implements movement, inventory, taking/dropping/manipulating objects, examination, room and object descriptions, visibility and containment helpers, game-management commands (e.g., save/restore), scoring-support machinery and generic fallback responses. Game-specific handlers can override or supplement these default behaviors.

## ZIL source — compilation entry point

- **`zork1.zil`** — Top-level compilation unit. Selects the ZIP (Z-Machine version 3) target, identifies the game as Zork I, defines default object properties, enables frequent-word processing, and imports the nine other ZIL modules in an explicit order. It assembles the game program; the actual runtime entry routine (`GO`) lives in `1dungeon.zil`.

## Historical development and build artifacts

- **`parser.cmp`** — Historical source-comparison report comparing `SS:<ZORK1>GPARSER.ZIL.37` against `SS:<Z6>PARSER.ZIL.273`. Contains differences between two parser revisions, including changes in input handling and object resolution. It is a historical comparison artifact, not the parser compiled by the current top-level source.
- **`zork1.chart`** — Compact build-statistics summary. Records the April 29 release 119 build as 86,838 bytes, with 19,284 preload bytes, 250 objects, 155 globals and 684 vocabulary words.
- **`zork1.errors`** — Historical assembler diagnostics and assembly report dated April 29, 1988. Identifies release 119, records the offsets and sizes of assembled sections, lists unused symbols, and reports final file, memory, object, global and vocabulary statistics. Despite the filename, it is more than an error log.
- **`zork1.record`** — Detailed historical compilation transcript from Combined ZIL Compiler Version 2.0 (MIM). Records original TOPS-20 filenames and revisions, module loading order, compiled routines, and symbol inventories including objects, properties, flags and vocabulary. The report identifies 30 properties and 32 flags.
- **`zork1.serial`** — A tiny historical metadata file containing only the integer `1` and a newline. Its precise compiler/build-system role is not established from the files in this snapshot. It is not the six-character serial number in the compiled story header.
- **`zork1freq.xzap`** — Generated assembler-format table of the 96 most frequent words and string fragments, with frequency-related annotations and a pointer table. Used by Z-Machine string compression to reduce story-file size; not the input parser vocabulary.

## Compiled story files

- **`zork1.zip`** — Historical compiled Z-Machine story binary. Despite its extension, it is not a ZIP archive. Its header identifies Z-Machine version 3, release 119, serial 880429, and a length of 86,838 bytes.
- **`COMPILED/zork1.z3`** — The same compiled story binary with a conventional Z-Machine version 3 extension. The two files have identical contents and share Git blob SHA `e447402828441d44375b2b067befcd0ef02b37b7`. The story file is executable through a compatible interpreter and can serve as a candidate behavioral reference; source-to-binary equivalence has not been independently established by recompilation.

## Documentation and licensing

- **`README.md`** — Historical source-collection documentation. Describes the game's origins, the provenance of the source archive, the original development environment, the ZIL toolchain, community compiler options and the archive's educational and historical purpose. Notes that archived sources may not correspond exactly to a particular production version.
- **`LICENSE`** — MIT License, with a 2025 Microsoft copyright notice. Records the licensing terms for the repository's open-source release.

## Architectural observations

The 20 files comprise ten ZIL sources (two game-specific modules, seven generic modules, and one compilation entry point), six development/build artifacts, two byte-identical story binaries, and two documentation/licensing files.

The source makes a useful distinction among world definitions, game-specific behavior, shared simulation rules, language parsing, and turn orchestration. These are conceptual boundaries rather than fully isolated components: the generic layer includes game-number conditionals, some initialization and logic live among the world declarations, and global state is distributed throughout the source.

A useful numerical cross-check: the 110 room declarations and 122 object declarations in `1dungeon.zil`, plus the 18 object declarations in `gglobals.zil`, account for the 250 objects reported in the historical build. Rooms participate in the same object model as other world entities.

This is a static source inventory, not a runtime behavioral verification. The binary header was independently inspected, but the archived source was neither compiled nor executed.

---

# Zork II and Zork III — Comparative Upstream Source Analysis

**Analysis date:** 2026-12-17  
**Scope:** Repository inventories and static source comparison at the baselines specified in [PROVENANCE.md](../PROVENANCE.md). Compiled story files are identified in the inventories but excluded from binary inspection and runtime analysis.

## Source baselines

| Game | Repository and pinned baseline | Historical release | Tracked files |
|---|---|---:|---:|
| Zork I | [`97b7b3d68c075dd9af7da499c3e9690ada3471fd`](https://github.com/historicalsource/zork1/tree/97b7b3d68c075dd9af7da499c3e9690ada3471fd) | 119 | 20 |
| Zork II | [`3da9661098809788a99cef00f00c865c6c204f96`](https://github.com/historicalsource/zork2/tree/3da9661098809788a99cef00f00c865c6c204f96) | 63 | 34 |
| Zork III | [`3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8`](https://github.com/historicalsource/zork3/tree/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8) | 25 | 58 |

All three primary compilation units consist of exactly ten ZIL source files: the top-level compilation unit, seven generic modules and two game-specific modules. Differences in repository file counts arise primarily from historical source revisions, development artifacts and intermediate assembly-language files.

## Generic source comparison

The Git blob hashes of all seven generic modules are identical between Zork II and Zork III. Two are also byte-identical to Zork I; the other five differ only in comments, disabled ZIL expressions and associated whitespace.

| Generic module | Zork I versus Zork II | Zork II versus Zork III |
|---|---|---|
| `gclock.zil` | Identical | Identical |
| `gglobals.zil` | Comment differences only | Identical |
| `gmacros.zil` | Comment differences only | Identical |
| `gmain.zil` | Identical | Identical |
| `gparser.zil` | Comment differences only | Identical |
| `gsyntax.zil` | Comment differences only | Identical |
| `gverbs.zil` | Comment differences only | Identical |

Line-by-line comparison of the five nonidentical files yielded:

| File | Additional lines in Zork II/III | Nature of differences |
|---|---:|---|
| `gglobals.zil` | 33 | Disabled object-resolution routines and associated commentary |
| `gmacros.zil` | 3 | Disabled text-formatting routine |
| `gparser.zil` | 39 | Disabled parser routines and declarations |
| `gsyntax.zil` | 11 | Disabled grammar and synonym declarations |
| `gverbs.zil` | 54 | Disabled verb implementations and utility routines |

All differing lines are additions; no active source lines were removed or replaced. Static inspection of those additions found only whitespace or semicolon-commented ZIL expressions. Thus the pinned repositories share the same active generic ZIL source, although game-specific conditional compilation means that sharing source does not establish identical runtime behavior.

# Zork II — Upstream Source Repository Inventory

**Source repository:** [historicalsource/zork2](https://github.com/historicalsource/zork2/tree/3da9661098809788a99cef00f00c865c6c204f96)  
**Historical release:** 63; serial 860811 (1986-08-11)  
**Total tracked files:** 34

## Primary ZIL source files

- **`2dungeon.zil`** — Game-specific world definitions and initialization, including rooms, objects, properties, conditional exits and specialized object handlers.
- **`2actions.zil`** — Game-specific action handlers, NPC behavior, magical effects, vehicle mechanics, combat, environmental events, scoring and death handling.
- **`gclock.zil`** — Generic turn-based event scheduler.
- **`gglobals.zil`** — Generic global and special-purpose object definitions.
- **`gmacros.zil`** — Generic macros and utility routines.
- **`gmain.zil`** — Generic execution loop and action-dispatch mechanism.
- **`gparser.zil`** — Generic command parser and contextual object resolution.
- **`gsyntax.zil`** — Generic declarative command grammar.
- **`gverbs.zil`** — Generic verb implementations and world-manipulation routines.
- **`zork2.zil`** — Top-level compilation unit identifying Zork II and importing the nine primary modules.

## Additional historical ZIL source

- **`crufty.zil`** — Small historical source file containing an alternative lantern-timing routine. It is neither imported by `zork2.zil` nor listed in the release compilation transcript.

## Intermediate assembly-language files

The ZAP files contain intermediate assembly-language representations rather than executable binaries.

- **`2actions.zap`** — Game-specific action routines.
- **`2dungeon.zap`** — World initialization and specialized routines.
- **`gclock.zap`** — Clock routines.
- **`gglobals.zap`** — Global object routines.
- **`gmacros.zap`** — Generic utility routines.
- **`gmain.zap`** — Execution loop.
- **`gparser.zap`** — Parser implementation.
- **`gsyntax.zap`** — Empty assembly module apart from an end-of-module directive; syntax tables are emitted into the data module.
- **`gverbs.zap`** — Generic verb routines.
- **`zork2.zap`** — Top-level assembler inclusion file.
- **`zork2dat.zap`** — Generated object tables, properties, flags, globals, vocabulary, syntax tables and action-dispatch tables.
- **`zork2str.zap`** — Generated game text and string definitions.
- **`zork2freq.xzap`** — Frequency table of 96 common string fragments supporting text compression.

## Historical development artifacts

- **`gsyntax.diffs`** — Historical comparison of Zork I and Zork II grammar revisions.
- **`gverbs.diffs`** — Historical comparison of Zork I and Zork II verb implementation revisions.
- **`zork2.chart`** — Compilation statistics for releases 49–63.
- **`zork2.errors`** — Assembler diagnostics and build statistics for release 63, dated August 11, 1986.
- **`zork2.record`** — Historical compiler transcript and symbol inventory.
- **`zork2.serial`** — Historical metadata file containing the integer `15`; its exact purpose remains unverified.

## Remaining files

- **`zork2.zip`** — Compiled Z-Machine story file.
- **`COMPILED/zork2.z3`** — Compiled story file with the conventional Z-Machine version 3 extension.
- **`README.md`** — Historical repository documentation.
- **`LICENSE`** — MIT License.

# Zork III — Upstream Source Repository Inventory

**Source repository:** [historicalsource/zork3](https://github.com/historicalsource/zork3/tree/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8)  
**Historical release:** 25; serial 860811 (1986-08-11)  
**Total tracked files:** 58

Zork III preserves both the consolidated trilogy architecture and an earlier, more distributed source organization. The top-level ZIL compilation unit and release compilation transcript distinguish the primary modules from the historical alternatives.

## Primary ZIL source files

- **`3dungeon.zil`** — World definitions, global objects, properties and initialization. Fewer world definitions reside here than in the preceding games' dungeon modules.
- **`3actions.zil`** — Game-specific behavior, NPC interactions, environmental events, scoring, combat, spatial puzzles and numerous additional room and object definitions.
- **`gclock.zil`** — Generic turn-based event scheduler.
- **`gglobals.zil`** — Generic global and special-purpose object definitions.
- **`gmacros.zil`** — Generic macros and utility routines.
- **`gmain.zil`** — Generic execution loop and action-dispatch mechanism.
- **`gparser.zil`** — Generic command parser and contextual object resolution.
- **`gsyntax.zil`** — Generic declarative command grammar.
- **`gverbs.zil`** — Generic verb implementations and world-manipulation routines.
- **`zork3.zil`** — Top-level compilation unit identifying Zork III and importing the nine primary modules.

## Historical ZIL source modules

The following eleven files are not imported by the pinned `zork3.zil` compilation unit:

- **`actions.zil`** — Earlier game-specific action handlers, spatial puzzle mechanics and endgame logic.
- **`clock.zil`** — Earlier implementation of the event scheduler.
- **`demons.zil`** — Earlier autonomous event routines, particularly sword-related behavior.
- **`dungeon.zil`** — Earlier world and object definitions.
- **`macros.zil`** — Earlier macro and utility implementation.
- **`main.zil`** — Earlier execution loop and action-dispatch implementation.
- **`parser.zil`** — Earlier command parser implementation.
- **`shadow.zil`** — Earlier collection of world definitions, object behaviors, NPC interactions and combat routines.
- **`syntax.zil`** — Earlier command grammar and vocabulary definitions.
- **`tm.zil`** — Earlier collection of time-dependent world definitions and time-machine-related behavior.
- **`verbs.zil`** — Earlier generic verb implementations and game-management routines.

The consolidated `3actions.zil` file includes explicit section markers identifying material originating in `actions.zil`, `tm.zil` and `shadow.zil`. This is direct evidence of historical consolidation and refactoring.

## Intermediate assembly-language files — primary architecture

- **`3actions.zap`** — Game-specific behavior.
- **`3dungeon.zap`** — World initialization code.
- **`gclock.zap`** — Clock routines.
- **`gglobals.zap`** — Global object routines.
- **`gmacros.zap`** — Utility routines.
- **`gmain.zap`** — Execution loop.
- **`gparser.zap`** — Parser routines.
- **`gsyntax.zap`** — Empty module apart from its termination directive.
- **`gverbs.zap`** — Generic verb routines.
- **`zork3.zap`** — Top-level assembler inclusion file corresponding to the consolidated architecture.
- **`zork3dat.zap`** — Generated object, property, vocabulary, global and action-dispatch tables.
- **`zork3str.zap`** — Generated game text and string definitions.
- **`zork3freq.xzap`** — Frequency table of 96 common string fragments.

## Intermediate assembly-language files — historical architecture

- **`actions.zap`** — Assembly counterpart of `actions.zil`.
- **`clock.zap`** — Assembly counterpart of `clock.zil`.
- **`demons.zap`** — Assembly counterpart of `demons.zil`.
- **`dungeon.zap`** — Assembly counterpart of `dungeon.zil`.
- **`macros.zap`** — Assembly counterpart of `macros.zil`.
- **`main.zap`** — Assembly counterpart of `main.zil`.
- **`parser.zap`** — Assembly counterpart of `parser.zil`.
- **`shadow.zap`** — Assembly counterpart of `shadow.zil`.
- **`syntax.zap`** — Assembly counterpart of `syntax.zil`.
- **`tm.zap`** — Assembly counterpart of `tm.zil`.
- **`verbs.zap`** — Assembly counterpart of `verbs.zil`.
- **`zork3.xzap`** — Historical top-level assembler inclusion file referencing the earlier, nonconsolidated modules. The tracked `zork3.zap` inclusion list, rather than this historical list, matches the primary module organization reflected in the release 25 assembly report.

## Historical development artifacts

- **`gmain.cmp`** — Historical comparison between the generic Zork II execution loop and the earlier Zork III execution loop.
- **`syntax.diffs`** — Historical comparison between generic and earlier Zork III grammar implementations.
- **`verbs.diffs`** — Historical comparison between generic and earlier Zork III verb implementations.
- **`zork3.chart`** — Compilation statistics for selected releases 1–25.
- **`zork3.errors`** — Assembler diagnostics and build statistics for release 25, dated August 11, 1986.
- **`zork3.record`** — Historical compiler transcript and symbol inventory.
- **`zork3.serial`** — Historical metadata file containing the integer `12`; its exact purpose remains unverified.

## Remaining files

- **`invisicluesiii.mss`** — Historical typesetting source for the Zork III InvisiClues hint book.
- **`zork3.zip`** — Compiled Z-Machine story file.
- **`COMPILED/zork3.z3`** — Compiled story file with the conventional Z-Machine version 3 extension.
- **`README.md`** — Historical repository documentation.
- **`LICENSE`** — MIT License.

# Trilogy — Comparative Architectural Findings

## World model statistics

| Metric | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| Room declarations | 110 | 86 | 89 |
| Game-specific object declarations | 122 | 147 | 121 |
| Generic object declarations | 18 | 18 | 18 |
| **Total objects** | **250** | **251** | **228** |
| Compiled global variables | 155 | 168 | 203 |
| Property types | 30 | 30 | 31 |
| Vocabulary words | 684 | 689 | 600 |

The room and object declaration counts match the total object counts in the historical compilation reports for all three games. Rooms are part of the common object model. Global variable totals are from the assembly reports; property totals are from the compilation records.

Zork III has fewer objects than either preceding game but more global variables. The difference warrants investigation into the use of global state and does not itself establish greater behavioral complexity.

## Game-specific source organization

| Metric | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| Dungeon source lines | 2,661 | 2,735 | 961 |
| Action source lines | 4,178 | 4,039 | 5,399 |
| Total game-specific source lines | 6,839 | 6,774 | 6,360 |

These are simple source line counts, including blank lines and commentary, not measures of executable code or complexity.

Zork III places 54 room declarations and 63 object declarations within `3actions.zil`, rather than exclusively in `3dungeon.zil`. Analysis must therefore consider both game-specific modules when inventorying world definitions.

## Compile-time behavioral specialization

All three top-level compilation units set a compilation variable named `ZORK-NUMBER` to distinguish the game. Direct references to this variable occur in the following generic modules:

| Module | Game-specific specialization |
|---|---|
| `gclock.zil` | No direct references identified. |
| `gmacros.zil` | No direct references identified. |
| `gglobals.zil` | Specialized global object interactions. |
| `gmain.zil` | Game-specific environmental event initialization. |
| `gparser.zil` | Specialized contextual object resolution. |
| `gsyntax.zil` | Game-specific grammar and vocabulary variations. |
| `gverbs.zil` | Game-specific movement, interaction, description, scoring and other behavioral variations. |

This represents compile-time behavioral specialization of a shared engine. Identical active generic source code does not necessarily imply identical runtime behavior across the games.

## Historical architectural evolution

The retained historical modules, comparison reports, source headers and compilation transcripts are consistent with a progression from game-specific implementations toward a common trilogy-level architecture. The generic module headers date the shared work to 1983. The evidence points to a historical refactoring by Infocom, extracting reusable functionality while retaining game-specific world definitions and behavior.

## Research implications

- The trilogy shares one common active generic source architecture.
- The common modules contain game-specific specialization points.
- Zork III distributes its world definitions differently from Zork I and II.
- Historical source alternatives coexist with the primary compilation sources and should be distinguished when establishing source traceability.
- Identifiers are reused across game repositories and may refer to distinct entities or state in each environment.
- A subsequent analysis of the object model, property system, flags and state representation can therefore be conducted comparatively across the trilogy.

**Qualification:** These findings derive from static analysis of the pinned source files, Git blob identity checks, line-by-line comparisons and the archived compilation and assembly reports. No Zork II or III story binary was inspected, compiled or executed. The conclusions describe the source organization and do not establish independently verified runtime behavioral equivalence.


---

# Trilogy — Common Object Model, Properties, Flags, and State Representation

**Analysis date:** 2026-12-17  
**Scope:** The primary game-specific and generic ZIL modules and archived compiler/assembly data at the pinned source baselines in [PROVENANCE.md](../PROVENANCE.md). No compiled story files were inspected or executed in this analysis.

## Comparative world model statistics

| Metric | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| Room declarations | 110 | 86 | 89 |
| Game-specific object declarations | 122 | 147 | 121 |
| Generic object declarations | 18 | 18 | 18 |
| Total object entities | 250 | 251 | 228 |
| Compiled property identifiers | 30 | 30 | 31 |
| Named object flags | 32 | 32 | 31 |
| Compiled global variables | 155 | 168 | 203 |
| Game-specific `GLOBAL` declarations | 65 | 77 | 113 |

The game-specific global declaration counts include both game-specific primary ZIL modules per title, excluding commented-out forms. They include tables and values that may never change, not solely mutable variables. Compiled global totals come from the historical assembly reports and are a separate measure.

Zork III has approximately 74% more game-specific global declarations than Zork I despite having fewer total object entities. That difference does not independently establish complexity, but it demonstrates why object counts alone are insufficient for understanding the representation of world state.

## Common object model and containment

All three games use the same fundamental object representation for rooms, actors, inventory items, containers, vehicles, doors, environmental features, global objects, and special-purpose parser references. The distinct source-level `ROOM` and `OBJECT` declarations participate in the underlying common object model. Every room declaration in the three primary source sets specifies the common room containment root.

The common model represents containment through parent and ordered child/sibling relationships:

| ZIL operation | Conceptual role |
|---|---|
| `LOC` | Obtain an entity's immediate parent. |
| `FIRST?` | Obtain its first child. |
| `NEXT?` | Obtain its next sibling. |
| `IN?` | Test direct containment. |
| `MOVE` | Change an entity's parent. |
| `REMOVE` | Detach an entity from the containment hierarchy. |
| `META-LOC` | Resolve an enclosing spatial location or global context. |

The object hierarchy represents physical containment and possession, not the spatial connectivity graph. Nested relationships permit contained entities to accompany their parent as it moves. Detachment is not necessarily the deletion of an object's identity or the end of its lifecycle.

The generic global and parser modules distinguish physical containment, generally available global entities, context-dependent local-global entities, and pseudo-object references resolved through the parser. One environmental feature can be contextually present in multiple locations without having multiple physical parents. Object existence, spatial location, visibility, accessibility, and discoverability are distinct concepts.

**Architectural implications:** A reusable simulation engine should support stable identity, explicit containment and contextual relationships, ordered traversal where behavior depends upon it, and lifecycle state independent of spatial placement. Shared entity abstractions need not imply that every kind of entity is represented by the same concrete Java class.

### Entity identity and lifecycle

A design clarification from the research discussion: removing or destroying an entity in the simulated environment must not automatically invalidate its persistent identity. Absence, destruction as a world condition, subsequent restoration or reappearance, and permanent identity retirement are distinct lifecycle concepts. In a fantasy simulation, an entity may leave the environment and return later. A stable identity and explicit lifecycle/condition state allow those distinctions to be represented without conflating absence with deletion from a registry.

This is a modeling requirement to consider during architecture design, not an assertion that the source games implement a particular Java lifecycle API.

## Property system

The combined compiled property inventories contain 32 distinct named property identifiers, 29 common to all three games.

| Property inventory | Zork I | Zork II | Zork III |
|---|:---:|:---:|:---:|
| Common identifiers (29) | Yes | Yes | Yes |
| `TVALUE` | Yes | No | No |
| `CROSS` | No | Yes | Yes |
| `ENTER` | No | No | Yes |
| Total | 30 | 30 | 31 |

The printed compiler record for Zork II lists 29 named properties while reporting 30; Zork III lists 30 names while reporting 31. The generated `zork2dat.zap` and `zork3dat.zap` property definitions establish that both include `STRENGTH`, reconciling the totals. Source-level declaration syntax and compiled property identifiers are not identical concepts; for example, short descriptions and containment declarations are not necessarily ordinary compiled properties.

| Semantic category | Representative source properties |
|---|---|
| Linguistic | `SYNONYM`, `ADJECTIVE` |
| Descriptive | `FDESC`, `LDESC`, `TEXT` |
| Physical | `SIZE`, `CAPACITY` |
| Behavioral | `ACTION`, `CONTFCN`, `DESCFCN` |
| Spatial | Directional properties |
| Contextual | `GLOBAL`, `PSEUDO` |
| Numerical state | `VALUE`, `STRENGTH` |

Properties are not all immutable: source routines change descriptions, numerical values, and references to executable action handlers. This implies that behavior selection may depend on evolving state rather than being fixed at entity creation.

Some properties also have context-dependent interpretations. For example, `SIZE` ordinarily contributes to a load/weight calculation, but the Zork II initialization code also assigns directional property identifiers to it. This is evidence of storage reuse in the original model, not a reason for a new simulation engine to conflate those distinct concepts.

### Direct mutation and scheduling sites

| Source operation | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| `PUTP` (property write) | 23 | 17 | 0 |
| `FSET` / `FCLEAR` (flag mutation) | 120 | 81 | 43 |
| `MOVE` / `REMOVE` (containment mutation) | 69 | 145 | 109 |
| `SETG` (global assignment) | 106 | 174 | 184 |
| `QUEUE` (callback scheduling) | 29 | 37 | 59 |

These are counts of direct source-form occurrences in the two primary game-specific modules per title, excluding semicolon-commented forms. They include initialization and code that may be conditionally executed or compiled. They exclude the shared generic modules, indirect writes through helpers and macros, and mutations expressed through other operations (such as table writes). They are not execution frequencies or measures of behavioral complexity. In particular, zero direct game-specific `PUTP` occurrences in Zork III does not mean that its properties are immutable.

**Architectural implications:** Prefer semantic, typed properties and/or composable state components with explicit extension points. Avoid both an undifferentiated property bag and a monolithic entity class containing every possible optional property. Distinguish immutable definitions/defaults from per-instance runtime state, and make behavior selection state-dependent where appropriate. Do not treat historical storage formats or numeric property assignments as stable domain identifiers.

## Object flags

The compiled flag inventories comprise 33 distinct named flags across the trilogy, 31 of which are common to all three games.

| Flag inventory | Zork I | Zork II | Zork III |
|---|:---:|:---:|:---:|
| Common named flags (31) | Yes | Yes | Yes |
| `MAZEBIT` | Yes | No | No |
| `NWALLBIT` | No | Yes | No |
| Total | 32 | 32 | 31 |

The compiled bit positions are not consistent across titles. For example, `TOUCHBIT` is assigned bit 2 in Zork II and bit 9 in Zork III. The name, source usage, and semantic context matter more than the numeric assignment.

The original bit field combines multiple categories of information:

| Semantic category | Representative flags |
|---|---|
| Interaction capabilities | `TAKEBIT`, `READBIT`, `CLIMBBIT` |
| Structural characteristics | `CONTBIT`, `SURFACEBIT`, `DOORBIT` |
| Actor characteristics | `ACTORBIT`, `FIGHTBIT` |
| Physical characteristics | `BURNBIT`, `TRANSBIT` |
| Current condition | `OPENBIT`, `ONBIT`, `INVISIBLE` |
| Interaction history | `TOUCHBIT` |
| Environmental characteristics | `RLANDBIT`, `NONLANDBIT` |
| Presentation/description | `NDESCBIT` |

These categories are an analytical classification rather than a formal ZIL type system. The same flag can have different interpretations depending on entity type and context. `TOUCHBIT`, for instance, participates in room-description selection as well as object-interaction history. Capabilities are not necessarily immutable: direct mutations of taking and reading flags are present in Zork II.

**Architectural implications:** Separate affordances, physical or behavioral characteristics, current operational conditions, interaction history, and presentation policy. Permit runtime changes to capabilities. Represent semantic identifiers independently of storage encoding; there is no architectural need for a fixed 32-bit mask.

## Spatial state and topology

Spatial connectivity is represented through room properties. The shared movement routine distinguishes unconditional, explicitly blocked, condition-dependent, door-dependent, and function-resolved exits. The containment hierarchy and connectivity graph serve different purposes.

The static scan counted 7, 11, and 59 function-resolved (`PER`) room movement property declarations in Zork I, II, and III, respectively, for the enumerated directional properties (excluding `ENTER`, counted separately). These are declaration counts rather than execution frequencies.

Zork III's greater use of runtime-resolved movement is evidence that a purely static room-to-room graph would not adequately describe the possible transitions of an interactive simulation.

**Architectural implications:** Model spatial transitions and their conditions independently from containment. A topology presented to an actor is a state-dependent view of possible movements and need not be constant across an experiment.

## Distributed simulation state

The source games represent state in several different places:

| Mechanism | Role |
|---|---|
| Object containment | Location, possession, nesting |
| Object properties | Descriptions, numerical values, behavior references |
| Object flags | Characteristics, capabilities, current conditions and history |
| Global variables | Shared environmental conditions, counters, and subsystem data |
| Mutable tables | Structured environmental and subsystem state |
| Interrupt table | Scheduled and recurring environmental behavior |
| Parser variables and buffers | Command resolution and conversational context |

Zork III makes extensive use of game-specific globals and tables, including mutable structured spatial and environmental state. Individual entity declarations alone therefore do not provide a complete description of the environment.

### Temporal and scheduling state

The byte-identical shared `gclock.zil` module contains a turn-based interrupt scheduler. Its entries include enabled state, remaining tick count, and routine reference, together with scheduler boundaries, clock-suppression state and a move counter. Both the clock and the pending events are relevant to future world evolution.

A reproducible snapshot should restore relevant scheduling state, including event ordering where significant, not merely the physical positions and properties of entities.

### Interaction and parser state

Parser variables represent previous command information, pronoun references, arguments, ambiguity and disambiguation context, and object-resolution data. Some are transient to a command, while others persist across turns. These are different from physical world state, but persistent interaction context may influence future results and therefore belong in a complete experiment snapshot. Multiple actors or experimental agents may require independent interaction contexts.

### State decomposition for reproducible experiments

An initial conceptual state decomposition is:

```text
S(t) = (E(t), R(t), W(t), Q(t), C(t), RNG(t))
```

- E: entity conditions, state, and currently applicable capabilities.
- R: containment, contextual and spatial relationships.
- W: shared environmental and subsystem state.
- Q: temporal state, turn clock, scheduled events and relevant ordering.
- C: persistent actor/interaction and parser context.
- RNG: pseudorandom generator state needed for deterministic continuation.

This is a proposed research-oriented abstraction, not a historical ZIL data layout. Snapshot completeness also depends on the definition/rule version, the chosen transaction or turn boundary, and any external dependencies. Derived data may be recomputed when that process is deterministic and does not lose meaningful state.

An actor's observation should be an appropriately limited projection of the simulation state. The privileged researcher view and the participant's available observations must remain distinct, so that experimental agents cannot obtain information that the simulated environment should require them to infer.

## Preliminary architecture recommendations

The analysis supports one extensible, architecture-neutral interactive simulation model rather than separate foundational models for each environment. A proposed separation is:

- **World definition:** stable entity identities, initial conditions, semantic properties, vocabulary and behavior definitions.
- **Entity state:** current conditions, properties, capabilities, lifecycle and containment.
- **Environmental state:** shared conditions, subsystem data and spatial relationships.
- **Temporal state:** clock, scheduled events and controlled random state.
- **Interaction state:** actor-specific command and conversational context.
- **Simulation behavior:** rules that validate actions, evaluate conditions, perform state transitions and produce events.
- **Observation interface:** information appropriately accessible to a participant.
- **Research interface:** privileged instrumentation, snapshots, branching and inspection.

This is consistent with the repository's existing package skeleton: `model`, `world`, `behavior`, `engine`, `parser`, and `data`. These conceptual responsibilities are directional recommendations, not approved package APIs or finalized class designs.

### Composition-oriented OOP versus a full Entity Component System

An Entity Component System (ECS) separates entity identity, data components, and processing systems; systems operate on entities possessing relevant component types. Apache Avro, by contrast, provides schema-based data serialization and is not itself an ECS. Serialization technology may be compatible with ECS-style data, but it does not determine the simulation's architectural pattern.

For this research environment, composition-oriented Java OOP is the current recommendation. It can combine stable entity identity, typed components, encapsulation, and Strategy/State-style behavior delegation without necessarily adopting the full systems-oriented ECS infrastructure. A full ECS remains an option if future requirements justify it. Neither a specific persistence format nor ECS is selected by this examination.

## Integration risks identified early

| Premature assumption | Comparative finding |
|---|---|
| Every meaningful entity has a physical location. | Contextual and parser-mediated references also exist. |
| Removing an entity is equivalent to deleting its identity. | Detachment and subsequent placement are separate from permanent identity retirement. |
| Object properties are immutable. | Properties and behavior references may change. |
| Flags are permanent object characteristics. | Flags also express evolving condition, capability and interaction history. |
| Numeric flag identifiers are semantically portable. | Bit positions differ across compiled games. |
| Spatial connectivity is fixed. | Movement may be condition- or function-resolved at runtime. |
| All meaningful state belongs to individual objects. | Global variables and structured mutable tables are significant, especially in Zork III. |
| Entity snapshots alone provide reproducibility. | Temporal events, persistent interaction context and random state also matter. |
| A participant's observed world is authoritative world state. | Existence, visibility, accessibility, and discoverability are distinct. |

## Recommended next research activity

Examine the common action-dispatch and behavior execution pipeline before settling on the final model and engine class structure. The analysis should characterize action/context representation, actor and room behavior, pre-action logic, direct and indirect entity behavior, container behavior, generic fallbacks, post-action processing and turn/event advancement, including the distinction between static shared code and compile-time specialization.

## Source references

All references use the project-pinned revisions.

- [Zork I primary compilation unit](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/zork1.zil), [game-specific definitions](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1dungeon.zil), [behavior module](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1actions.zil), and [compiler record](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/zork1.record).
- [Zork II definitions](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2dungeon.zil), [behavior module](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2actions.zil), [compiler record](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/zork2.record), and [generated data definitions](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/zork2dat.zap).
- [Zork III definitions](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3dungeon.zil), [behavior module](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3actions.zil), [compiler record](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/zork3.record), and [generated data definitions](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/zork3dat.zap).
- Shared modules at the Zork I pinned baseline: [gglobals.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gglobals.zil), [gparser.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gparser.zil), [gverbs.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gverbs.zil), [gmain.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gmain.zil), and [gclock.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gclock.zil). See the preceding comparative analysis for qualifications regarding shared-module identity and game-specific conditional compilation.

**Qualification:** The findings are from static analysis of source declarations, direct mutation sites, and compiler/assembly symbol inventories. They do not establish the equivalence of archived source and compiled story files, prove runtime semantics for every property or flag, or exhaustively capture indirect or conditional state changes. The architecture recommendations are proposals for a general simulation engine, not implementation decisions or a behavioral validation result.
