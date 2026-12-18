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
