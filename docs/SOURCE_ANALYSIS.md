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

## S-012 Task 2d — Independent historical evidence

**Evidence review:** 2026-12-25. **Project baseline:** `f5dcde4cd3f980260551888dbbf0755ca0cfa1fa`.
**Scope:** Published Git objects for the pinned Zork I revision; no compilation,
execution, semantic extraction, or copying of historical source into Project Zork.
Task 2e owns the committed machine-readable manifest and the end-to-end
offline acceptance/rejection demonstration on a clean external checkout.

Use the following confidence distinctions where material: **observed** means
directly established from a pinned artifact; **corroborated** means supported
by independent evidence; **inferred** means a conclusion from observations;
**unresolved** means evidence is missing, ambiguous, or conflicting. A
deliberate importer configuration choice is not a historical claim.

### Identity and release evidence

| Claim | Classification and basis |
| --- | --- |
| Repository and full revision | Observed: [Git commit object](https://api.github.com/repos/historicalsource/zork1/git/commits/97b7b3d68c075dd9af7da499c3e9690ada3471fd) resolves to `97b7b3d68c075dd9af7da499c3e9690ada3471fd`, with root tree `05aa5bb5e917b1c4d38b8dd876957acfe9c9de04`. GitHub reports a valid signature; no separate key/signature authentication was performed. |
| Publication timestamp | Observed: 2025-11-20T16:27:37Z (2025-11-21T01:27:37+09:00 in the signed commit payload), distinct from the April 1988 compilation date, 2026-12-16 baseline selection and 2026-12-25 evidence review. |
| Inventory | Observed: [recursive Git tree](https://api.github.com/repos/historicalsource/zork1/git/trees/05aa5bb5e917b1c4d38b8dd876957acfe9c9de04?recursive=1) is not truncated; 20 tracked blobs (all mode 100644), including exactly ten ZIL files, plus the COMPILED tree. Independently recomputed the root and COMPILED tree SHA-1 identities from tree entry modes/names/object IDs. |
| Release 119; 1988-04-29 | Corroborated: [zork1.errors](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/zork1.errors#L1-L2) records the April 29, 1988 assembly and release 119; [zork1.chart](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/zork1.chart#L2) records the April 29 release-119 build and 86,838 bytes. |
| Version 3, release 119, serial 880429 | Observed in the binary header of [COMPILED/zork1.z3](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/COMPILED/zork1.z3): version byte at offset 0, big-endian release word at 2, six ASCII serial bytes at 18, version-3 length word at 26 multiplied by 2 = 86,838 bytes, equal to the actual length. [Z-Machine Standard §11](https://www.inform-fiction.org/zmachine/standards/z1point1/sect11.html) and [Appendix B](https://www.inform-fiction.org/zmachine/standards/z1point1/appb.html) describe the header convention. The tree assigns both story files the same blob ID `e447402828441d44375b2b067befcd0ef02b37b7`; the inspected blob has SHA-256 `37084966477dff679282de42974b2077156b1bd68fad92a65d4ea94d8eb64d79`. |
| Catalog corroboration | [The Obsessively Complete Infocom Catalog](https://eblong.com/infocom/) independently lists Zork I release 119/serial 880429 as the final developer version, distinct from release 88. No catalog story file was downloaded. |
| License | Observed: [LICENSE](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/LICENSE) is the MIT license; Git blob `269a8973689dbb250d355f516f8a30c1cc66b8e4`. See [PROVENANCE.md](../PROVENANCE.md) for policy and qualifications. |
| Exact source-to-binary equivalence | Unresolved: the upstream [README](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/README.md) qualifies the archived source/version correspondence. The compiler transcript and binary identify the represented release, not proof that these exact source bytes reproduce that binary. The binary was inspected only as data. |

The archive's small `zork1.serial` contains the integer 1, **not** the six
header serial characters. Do not use it as the source identity's serial.

### Compilation root and configuration

The [root](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/zork1.zil) is the sole compilation entry point (the
[compiler transcript](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/zork1.record#L2-L10) identifies it and the ZIP
target). The root declares the ZIP target at line 5, game number 1 at line 7,
and REDEFINE true at line 9; lines 11–12 conditionally adjust WBREAKS in the
absence of an assigned ZILCH global. A compilation announcement and the
frequent-word invocation precede the nine insertions. All nine insertions
use the true argument. The following source order is observed, and the
archived compiler transcript independently corroborates the nine module loads:

| Include position | Root line | Logical name | Exact tracked path | Transcript load line |
| ---: | ---: | --- | --- | ---: |
| 1 | 19 | `GMACROS` | `gmacros.zil` | 10 |
| 2 | 20 | `GSYNTAX` | `gsyntax.zil` | 15 |
| 3 | 21 | `1DUNGEON` | `1dungeon.zil` | 16 |
| 4 | 22 | `GGLOBALS` | `gglobals.zil` | 22 |
| — | 24–27 | Property-default declarations | In the root (not a file) | — |
| 5 | 29 | `GCLOCK` | `gclock.zil` | 34 |
| 6 | 30 | `GMAIN` | `gmain.zil` | 39 |
| 7 | 31 | `GPARSER` | `gparser.zil` | 44 |
| 8 | 32 | `GVERBS` | `gverbs.zil` | 88 |
| 9 | 33 | `1ACTIONS` | `1actions.zil` | 279 |

Between the fourth and fifth insertions the root declares SIZE = 5, CAPACITY = 0,
VALUE = 0 and TVALUE = 0. Preserve their position. A declaration of a default
does not independently prove every downstream property's effective value.
A case-insensitive, whole-word search of all ten strictly decoded blobs found
exactly nine INSERT-FILE occurrences, all at the root lines above, and none in
the nine included files. This is static evidence of the explicit dependency
closure, not proof of arbitrary evaluated or dynamically generated includes.
The transcript confirms this observed static order.

Keep **manifest path order** (lexicographically sorted exact paths),
**compilation order** (root expressions with inclusions at their original
positions), and **canonical output order** (later serialization contract)
separate. Manifest ordering is not a historical compilation order.

For the Task 2e source descriptor, select **US-ASCII** (the narrowest
supported strict encoding compatible with every observed byte; UTF-8 also
decodes all ten without modification) and an **empty external definitions
map**. These are Project Zork importer choices: the root configuration is
already present in the source, and no required external overrides were
established for static source acquisition. Do not flatten ordered root
directives into that map or assert that the original compiler environment,
macro behavior, unique external keys, unordered definitions, or full historical
build flags are proven. Conditional compiler state and the original encoding
label remain unresolved.

### Authoritative raw fingerprints

Git blob bytes, not a normalized working-tree rendering, establish the
reference values. Entries below are sorted by exact repository-relative
path for review, not in compilation order. All ten have mode 100644.

| Path | Raw bytes | Git blob SHA-1 | Raw SHA-256 |
| --- | ---: | --- | --- |
| `1actions.zil` | 131,099 | `9c0f3fc86f736f479e089d2f06747189c284eab2` | `94be62a8e11e488e866dc1fc126d63bcf2674fa1fd3710cca1d8d01cb3fb4f8b` |
| `1dungeon.zil` | 70,045 | `7486f21e3e37b14d646fed350b643ad794fa4e60` | `8e223dc75ce64cff8542266101742ea73774533787c5257e8df4a262e4f02766` |
| `gclock.zil` | 1,596 | `3bc1f0d6f339be6d5d6bf8d1341131dc32f5b2d8` | `92c4d66f18eeba8de1497215a0e17ade6c2cf1e5e050f016cf99160e41b154c6` |
| `gglobals.zil` | 7,959 | `0955cc586112709920f5f6657faa08d0475d8d96` | `5945abfeeff71cd2b2088653c7572d3c72bf14d5af65c41b4425d945a6bb6e0a` |
| `gmacros.zil` | 3,945 | `78733280cb165bd74eb8a8ae5e34bbcc4c77520d` | `d665c73e9231429a772877357fd56d57c946838a5260a74f705c2dc898ebd8f5` |
| `gmain.zil` | 8,401 | `965fe1dce3699488ac6f6a1dde37a5082bbfaf9a` | `712e27ab29d36f3d36c7994ec6d41011cb869990d8780a03bb2ee8148d3f1740` |
| `gparser.zil` | 42,915 | `65180d3784c31d9d2555553f52c385dec4d1ffe2` | `5c996d3048925ac8781a00c56ce66ec2e58df2c075cc587bceef6355b5c9c1a1` |
| `gsyntax.zil` | 17,933 | `d5681ab185105ab41118dc28ffed34af270e6ad7` | `b0f0b4de6068bb85cf96306a16e07f410518669d12260682d3ac71e2e42b5621` |
| `gverbs.zil` | 60,681 | `309103ac9f351b4d0e3abdd3ad4b24bd8a470ada` | `e1150d6300e262f774b59fe96f8139980dfad3c41f0e93f3af49140b5f57e74e` |
| `zork1.zil` | 625 | `6d0a7f249d9f5788c162599966c949027a767899` | `12bbbe01a0df6f542b06145abdc28a42591bd8333f02cc6761501b1ef018e104` |

**Total: 345,199 bytes.** Both SHA-1 (including the Git blob header) and SHA-256
were independently recomputed; for SHA-1, Git and Python agreed with the
pinned tree; for SHA-256, GNU coreutils and Python agreed. The table is
evidence only, not a second manifest format.

### Encoding and physical line endings

All ten are strictly US-ASCII and UTF-8 compatible, round-trip exactly
under US-ASCII, have zero non-ASCII bytes, zero NUL bytes, no recognized
UTF-8/UTF-16/UTF-32 BOM, no CRLF, and no standalone CR. This establishes
byte compatibility, not the intended historical encoding. The only control
byte other than TAB/LF is form feed (0x0C), in the four files indicated;
no DEL (0x7F) bytes were found;
retain it along with all original whitespace. No conversion, replacement,
newline insertion, or trimming occurred in the fingerprint computation.

| Path | LF bytes | Final LF | Other control bytes |
| --- | ---: | --- | --- |
| `1actions.zil` | 4,177 | No | FF (0x0C), 30 |
| `1dungeon.zil` | 2,660 | No | FF (0x0C), 15 |
| `gclock.zil` | 60 | Yes | None |
| `gglobals.zil` | 308 | No | None |
| `gmacros.zil` | 154 | No | None |
| `gmain.zil` | 313 | Yes | FF (0x0C), 2 |
| `gparser.zil` | 1,407 | Yes | FF (0x0C), 11 |
| `gsyntax.zil` | 561 | No | None |
| `gverbs.zil` | 2,216 | No | None |
| `zork1.zil` | 33 | Yes | None |

There are 11,889 LF bytes in total; six files lack a final LF. This gives
11,895 physical line records if counting an unterminated final line as a line.
The earlier lexical survey's 11,899 count is consistent with counting
LF-delimited segments including the final empty segment for each of four
LF-terminated files. Neither aggregate is a parser token-count oracle.

### Reproducing the evidence independently

The 2026-12-25 audit used the GitHub Git commit/tree and Contents endpoints
at the exact full revision. Request the file contents as base64, decode
strictly as bytes, check the decoded length and reported SHA against the
pinned tree, and recompute the object ID
using `git hash-object --stdin` and Python
`hashlib.sha1(b"blob " + str(len(raw)).encode("ascii") + b"\0" + raw)`.
For each input, Python `hashlib.sha256(raw)` and GNU `sha256sum` matched on
those same bytes. Independently decoded ASCII/UTF-8, counted physical LF/CRLF/CR,
and inspected BOM, null and control bytes. Git 2.56.1, Python 3.12.16 and
GNU coreutils 9.7 were used; Project Zork's verifier, lexer and parser were not.

A maintainer with an external Git checkout can repeat the raw-object
measurement on Linux (do not execute the historical source; keep the
checkout outside Project Zork):

```bash
set -euo pipefail
rev=97b7b3d68c075dd9af7da499c3e9690ada3471fd
git rev-parse "$rev^{commit}"
git ls-tree -r "$rev"
git ls-tree -r --name-only "$rev" -- '*.zil' |
while IFS= read -r path; do
    oid=$(git rev-parse "$rev:$path")
    size=$(git cat-file -s "$oid")
    digest=$(git cat-file blob "$oid" | sha256sum)
    printf '%s %s %s %s\n' "$path" "$size" "$oid" "${digest%% *}"
done
```

Check the results against the table. In a byte-preserving working tree,
`sha256sum -- "$path"` should match for each path. In Windows PowerShell,
`Get-FileHash -Algorithm SHA256 -LiteralPath .\zork1.zil` and
`(Get-Item -LiteralPath .\zork1.zil).Length` inspect working-tree bytes.
Do not pipe binary Git output through a PowerShell text conversion.

For the actual HE-19 audit, store the ten verified blobs in an isolated
temporary Git object database, add only their exact paths/modes to its
index, and read the objects back via `git cat-file blob` (all byte-identical).
Use `git checkout-index --all --prefix=<temporary-directory>/` with
system/global attributes disabled and no repository attributes. The
`core.autocrlf=false` probe matched all ten raw byte lengths/digests;
`core.autocrlf=true` matched **zero** of ten (each grew by exactly its LF
count). The temporary database was not a full clone of the historical
repository: the API supplied the independently verified pinned blobs.
This is a controlled Git materialization check, not the Task 2e full-clean-
checkout test. Direct external clone was unavailable in this environment.
All temporary historical byte material was discarded.

No source, story binary, generated historical data, temporary inspection
scripts or tool artifacts were added to Project Zork. No historical code was
executed. Task 2e reconciles the external checkout through the offline
verifier and the reviewed canonical manifest. The
[committed baseline](../src/test/resources/zil/manifest/zork1-r119-880429.json)
was generated from this independently established inventory. A second
pinned-content acquisition and direct Java verification matched all ten
files, and controlled rejection checks passed. The developer subsequently
confirmed the clean pinned Git checkout and successful actual Maven historical
profile (142/142, no skips), expected missing-root failure, ordinary build
success and clean application JAR at Project Zork commit `20bdd0df`. Task 2
is complete; corpus parsing remains a separate obligation. See
[SOURCE_VERIFICATION.md](SOURCE_VERIFICATION.md#task-2e--reproducible-external-source-baseline)
for byte-preserving acquisition and run evidence, and
[F-012](requirements/F-012.md) for check status.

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

---

# Trilogy — Action-Dispatch and Behavior Execution Pipeline

**Analysis date:** 2026-12-17  
**Scope:** Static comparative examination of the primary ZIL sources at the pinned baselines in [PROVENANCE.md](../PROVENANCE.md). This examination covers execution orchestration, action context, behavior selection, lifecycle callbacks, nested actions, and temporal processing. It excludes historical alternative source modules and compiled story binaries.

## Comparative source verification

Fresh Git blob identity checks confirmed the preceding source inventory findings.

| Module | Zork I versus Zork II | Zork II versus Zork III |
|---|---|---|
| `gmain.zil` | Identical | Identical |
| `gclock.zil` | Identical | Identical |
| `gparser.zil` | Comment/disabled-form differences | Identical |
| `gsyntax.zil` | Comment/disabled-form differences | Identical |
| `gverbs.zil` | Comment/disabled-form differences | Identical |
| `gglobals.zil` | Comment/disabled-form differences | Identical |
| `gmacros.zil` | Comment/disabled-form differences | Identical |

In particular, the central dispatcher and the scheduler have the following identical blob hashes across all three games:

- `gmain.zil`: `965fe1dce3699488ac6f6a1dde37a5082bbfaf9a`
- `gclock.zil`: `3bc1f0d6f339be6d5d6bf8d1341131dc32f5b2d8`

The primary sources therefore contain one shared generic execution framework and three sets of specialized world behaviors, not three independent action-dispatch architectures. Compile-time game-number conditionals and different initialized world states prevent source identity alone from proving runtime behavioral identity.

## Common execution framework

Each title's game-specific `GO` routine establishes the initial world and actor context, initializes relevant scheduled events, and transfers control to the shared `MAIN-LOOP`. The generic framework coordinates several conceptual phases:

- Input, grammatical recognition, and contextual object resolution.
- Action dispatch and behavior selection.
- Execution of generic or specialized behavior.
- Conditional post-command processing.
- Conditional advancement of simulation time and execution of scheduled environmental behavior.
- Continuation of interaction using the updated state and context.

These are conceptual responsibilities rather than isolated, mandatory sequential stages. Actions may delegate to other actions, perform implicit operations, interrupt normal control flow, or advance simulation time explicitly. In particular, the historical parser and observation/description routines are not necessarily free of simulation side effects.

## Action and interaction context

| Historical identifier | Semantic responsibility |
|---|---|
| `PRSA` | Resolved action identifier |
| `PRSO` | Direct object or, for a directional movement, direction |
| `PRSI` | Indirect object |
| `WINNER` | Actor currently performing the action |
| `PLAYER` | Player-controlled actor |
| `HERE` | Current room context |
| `P-IT-OBJECT` | Previously referenced entity |
| `P-SYNTAX` | Matched grammatical structure |

The distinction between `PLAYER` and `WINNER` demonstrates that an action belongs to an acting entity, not necessarily to the player-controlled entity. The originator of a request, its executor, and the entities affected by it can differ.

The parser also maintains contextual resolution state, including previous commands, pronoun references, and incomplete or ambiguous input. Some of this state survives a command boundary. This reinforces the earlier distinction between world state, interaction state, and transient execution context.

## Contextual behavior selection

The central `PERFORM` routine in `gmain.zil` implements an ordered series of contextual behavior handlers. Its behavior-selection responsibilities include actor-specific behavior, location-specific behavior, action-specific preliminary processing, indirect-object behavior, container-mediated behavior, direct-object behavior, and generic verb behavior.

Handlers generally short-circuit when an action has been handled. Unavailable references and directional movement receive special treatment. Location-related callbacks can target the actor's immediate containment location rather than necessarily the enclosing room.

Architecturally, the mechanism is analogous to a Chain of Responsibility combined with contextual polymorphism. Behavior depends not only on the receiving entity's attributes but also on the other participants in an interaction, their relationships, and environmental conditions.

### Handling outcome versus action outcome

The shared source distinguishes three control-flow outcomes:

| Source constant | Value | Meaning |
|---|---:|---|
| `M-NOT-HANDLED` | False | Behavior has not handled the action; other applicable handling may be considered. |
| `M-HANDLED` | 1 | Behavior has handled the action. |
| `M-FATAL` | 2 | Interrupt normal action or command processing. |

A handled action is not necessarily a successful action. A refusal can itself be the appropriate handled response. Similarly, the fatal result is a dispatch/control-flow outcome, not necessarily an application error, an entity's death, a transaction rollback, or a guarantee that time does not advance.

For research instrumentation, distinguish:

- Whether a request was understood and an action resolved.
- Whether a behavior handled the action.
- Whether the intended effect succeeded, failed, or was partially achieved.
- Whether simulation state changed.
- Whether simulation time advanced.
- What information the actor received.

These are separate semantic dimensions, and the historical return values do not directly encode all of them.

## Entity behavior binding

The shared object model supports properties referring to executable behavior, in addition to descriptive and numerical values.

| Property | Responsibility |
|---|---|
| `ACTION` | Context-sensitive entity behavior |
| `CONTFCN` | Container-mediated behavior |
| `DESCFCN` | Dynamic entity-description behavior |

Comparative source declaration counts:

| Declaration | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| `ACTION` | 124 | 149 | 167 |
| `CONTFCN` | 0 | 1 | 0 |
| `DESCFCN` | 1 | 1 | 6 |

These are direct declaration occurrences in the two primary game-specific source modules per title, excluding commented-out forms. They are not counts of unique behavior routines or their runtime invocations, and do not include the generic modules.

Zork III has approximately 35% more game-specific `ACTION` declarations than Zork I despite having fewer total entities. This is evidence of greater use of explicit behavior bindings, not independently a measure of behavioral complexity.

Direct property writes in Zork I and Zork II can change or remove behavior bindings during execution. No direct game-specific `ACTION` property reassignment was identified in Zork III; this does not establish that its effective behaviors cannot change dynamically.

**Architectural implication:** An entity can retain its identity while the behaviors it exhibits change. Stable identity, definition, mutable state, and applicable behavior should be distinguished. This supports composition-oriented OOP and state-dependent behavior delegation rather than a rigid classification of an entity solely by its initial behavior.

## Lifecycle and contextual messages

The generic framework defines messages used to distinguish interaction and lifecycle contexts when invoking behavior routines:

| Message | Context |
|---|---|
| `M-OBJECT` | Ordinary entity interaction (false/default message value) |
| `M-BEG` | Beginning of action processing |
| `M-END` | End of command processing |
| `M-ENTER` | Location entry |
| `M-LOOK` | Location description |
| `M-FLASH` | Abbreviated location description |
| `M-OBJDESC` | Object description |

All three games share the message definitions and use the general mechanism of contextual callbacks. Not every message is explicitly referenced by every title's game-specific source.

This demonstrates that entity behavior is not limited to responding to explicit player commands. Environmental and interaction lifecycle contexts can also invoke behavior. Additionally, description generation may update interaction history or trigger executable behavior; it is not guaranteed to be a read-only projection.

**Research implication:** Distinguish an experimental participant's interaction with its environment from privileged research inspection. The latter should not inadvertently mutate or expose state in a way that affects the experiment.

## Nested actions and implicit operations

| Metric | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| Direct game-specific `PERFORM` call occurrences | 8 | 11 | 11 |

These counts exclude commented forms and calls in the generic modules, which contain additional examples of action delegation.

The generic dispatcher ordinarily preserves and restores the enclosing action identifier and direct/indirect object variables around a nested invocation. This is not a restoration of all interaction or world state. Effects of the subordinate action can persist.

The parser can also invoke an implicit acquisition operation while resolving required arguments. Therefore, state-changing operations are not confined to the main explicit action-dispatch phase.

A single submitted command is not necessarily a single state transition. Conceptually distinguish a command cycle, an atomic or composite action execution, subordinate actions, individual state transitions, and simulation ticks. For reproducible experiments, the chosen inspection or snapshot boundary must be well-defined.

## Simulation time and autonomous behavior

The byte-identical `gclock.zil` module provides logical turn-based time, delayed and recurring callbacks, event enablement/disablement, clock suppression, and a move counter. The main loop conditionally invokes the clock; some operations can invoke it directly.

| Metric | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| Direct game-specific `QUEUE` occurrences | 29 | 37 | 59 |

These are source occurrences in each title's two primary game-specific modules, excluding commented forms, not distinct events or runtime execution frequencies.

Zork III has roughly twice as many scheduling sites as Zork I. Alongside its greater use of game-specific global state and function-resolved spatial transitions, this shows that object count alone does not characterize environmental dynamics.

Some command cycles do not advance the clock. Others may advance simulation time multiple times within one command. Scheduling and time advancement are therefore not synonymous with completing an action.

**Architectural implication:** Treat simulation time, scheduler state, and autonomous environmental processes as first-class aspects of the simulated world. Do not assume the environment changes only through the actions of an external participant.

## Comparative specialization

| Area | Comparative finding |
|---|---|
| Central dispatcher | Same active generic execution mechanism |
| Behavior return protocol | Shared |
| Lifecycle messages | Shared |
| Event scheduler | Byte-identical |
| Explicit behavior bindings | Different declaration counts and game-specific routines |
| Runtime behavior reassignment | Direct examples in Zork I and II |
| Grammar and contextual resolution | Localized compile-time specializations |
| Movement, acquisition, actor conditions, description and scoring | Localized specializations in shared and game-specific code |
| Event initialization | Different game-specific initialization; the shared main loop also contains a Zork III-specific initialization conditional |
| Dynamic spatial transitions | More extensively used in Zork III, as established in the preceding object-model analysis |

The differences do not imply different foundational dispatch contracts. They demonstrate the need to accommodate different policies, behaviors, and environmental conditions within a common conceptual framework.

The primary source includes a diagnostic variant of the dispatcher that can report contextual handling and return outcomes. This is further evidence that tracing behavior selection was already an architectural concern. The existence of this diagnostic source does not establish which diagnostic features were available in the archived production binaries.

## Modern design-pattern and SOLID analogies

The original code exhibits concepts recognizable from later software engineering terminology.

| Historical mechanism | Modern architectural analogy |
|---|---|
| Resolved action representation | Command pattern |
| Ordered contextual handling | Chain of Responsibility |
| Entity behavior references | Strategy pattern |
| State-dependent behavior | State pattern |
| Contextual lifecycle callbacks | Observer or lifecycle hooks |
| Generic execution orchestration | Template Method |
| Delayed and recurring behavior | Event scheduler |
| Contextual behavior selection | Composition and delegation |

These are analytical analogies, not claims that the authors used the later terminology or implemented the formal patterns precisely.

The historical architecture also exhibits characteristics associated with SOLID:

- **Single Responsibility:** distinct generic modules address parsing, grammar, scheduling, execution orchestration, and default behaviors, although their historical responsibilities are not completely isolated.
- **Open/Closed:** game-specific behavior can extend or intercept generic functionality through behavior references; compile-time specialization also shows that this separation is imperfect.
- **Liskov Substitution:** entities participate in common contextual interaction mechanisms, but substitutability in the formal sense requires a semantic contract and cannot be inferred solely from this structural similarity.
- **Interface Segregation:** optional behavior properties allow different entities to expose relevant behavior capabilities, though there is no formal interface type system enforcing the principle here.
- **Dependency Inversion:** generic dispatch accesses contextual behavior via references rather than having to know every specialized routine directly; other parts of the generic source still depend on game-specific identifiers.

A broader research observation from the architectural discussion is that these later formalized software principles may express domain-specific responses to more fundamental pressures of managing complexity, coordinating dependencies, establishing boundaries, and accommodating change. Similar organizational patterns appear in biology, such as cellular specialization and selective signaling. These are conceptual analogies, not assertions that biological systems literally implement SOLID or that the patterns are mathematically equivalent to a Markov blanket.

## Research implications: state transitions and observations

The previous analysis concerned the decomposition and representation of simulation state. This analysis concerns how that state evolves.

A conceptual transition relation for a general interactive research simulation is:

```text
(S(t+1), O(t)) = F(S(t), A(t))
```

- S(t): complete relevant simulation state, including environmental, temporal, interaction and random-generator state as described previously.
- A(t): the resolved action or external input, including the possibility of autonomous simulation advancement.
- F: the applicable transition rules, including environmental and autonomous processes.
- S(t+1): resulting state at the chosen transition boundary.
- O(t): observations available to the relevant participant.

This is a proposed research abstraction, not a historical implementation or a claim that the original games execute atomic deterministic transitions. Deterministic continuation depends on capturing the relevant state, event ordering, rule versions, and any external influences. Different transitions may occur within a single command or tick.

In the context of AI and Free Energy Principle research, a participant's inferred explanation of an environmental change may differ from the simulation's actual causal history. A research interface that distinguishes privileged state and causal instrumentation from participant-visible observations would help make that distinction experimentally accessible.

### Instrumentation as a first-class concern

A research simulation should be able to distinguish and inspect, as appropriate:

- An actor's expressed intent and its resolved meaning.
- The participants and environmental context involved in an interaction.
- Which rules or behaviors contributed to the result.
- The state changes and autonomous events that occurred.
- The passage of simulation time.
- The observations available to the experimental participant, separately from privileged research inspection.

These are desired capabilities for a general research engine, not finalized APIs or implementation decisions.

## Integration risks identified early

| Premature assumption | Comparative finding |
|---|---|
| One player always performs every action. | The acting entity and player-controlled entity are distinct concepts. |
| A handled action always succeeds. | A refusal can be a handled result. |
| Action failure necessarily prevents the passage of time. | Dispatch outcomes and clock advancement are separate. |
| Entity behavior is fixed by its identity. | Behavior references can change without changing entity identity. |
| One command always corresponds to one action and one tick. | Delegation, implicit operations, and explicit clock advancement occur. |
| Parsing and observation are always read-only. | The original source permits state changes during these processes. |
| The environment changes only in response to participant commands. | Scheduled and autonomous processes also affect environmental state. |
| Shared source guarantees identical behavior. | Game-number specialization, behavior bindings, and initial conditions vary. |

## Conclusions and recommended next research activity

The static evidence supports one common action execution framework across the trilogy. Compositional behavior, contextual rules, explicit interaction context, and autonomous environmental processing are important concepts for a general interactive research simulation. No specific implementation pattern has been selected by this analysis.

Recommended sequence of remaining research:

1. Temporal model, event scheduling, and autonomous entity behavior.
2. Parser and contextual language resolution.
3. Observation and presentation.
4. State persistence and reproducibility.

The temporal model is the next recommended subject because it clarifies the distinction between external action processing and the independent evolution of a simulated environment.

## Source references

All references point to the project-pinned revisions.

- Shared execution framework: [Zork I gmain.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gmain.zil), [Zork II gmain.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gmain.zil), [Zork III gmain.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gmain.zil).
- Shared logical clock: [Zork I gclock.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gclock.zil), [Zork II gclock.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gclock.zil), [Zork III gclock.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gclock.zil).
- Representative shared parser, syntax, and verb implementations: [gparser.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gparser.zil), [gsyntax.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gsyntax.zil), [gverbs.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gverbs.zil).
- Zork I: [initialization and definitions](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1dungeon.zil), [behavior module](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1actions.zil).
- Zork II: [initialization and definitions](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2dungeon.zil), [behavior module](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2actions.zil).
- Zork III: [initialization and definitions](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3dungeon.zil), [behavior module and additional definitions](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3actions.zil).

**Qualification:** The findings are from static analysis, Git blob identity comparisons, and counts of direct source occurrences excluding commented-out expressions. Counts can include initialization or conditionally compiled/executed forms, do not exhaustively measure indirect behavior, and are not runtime frequencies or complexity metrics. No binaries were inspected, compiled, or executed. The design-pattern comparisons and architecture implications are research interpretations, not formal conformance proofs or approved implementation decisions.

---

# Trilogy — Temporal Model, Event Scheduling, and Autonomous Entity Behavior

**Analysis date:** 2026-12-17  
**Scope:** Static comparative examination of the primary ZIL sources at the pinned baselines in [PROVENANCE.md](../PROVENANCE.md), focusing on logical time, temporal behavior coordination, autonomous environmental evolution, and their implications for a general interactive research simulation. Historical alternative modules and compiled story binaries are excluded.

## Comparative source verification

| Component | Zork I versus Zork II | Zork II versus Zork III |
|---|---|---|
| `gclock.zil` — scheduler | Byte-identical | Byte-identical |
| `gmain.zil` — execution orchestration | Byte-identical | Byte-identical |
| `V-WAIT` — explicit time advancement | Identical | Identical |
| Event initialization | Game-specific | Game-specific |
| Autonomous behavior routines | Game-specific | Game-specific |
| Environmental evolution rules | Game-specific | Game-specific |

The Git blob hashes of the shared scheduler and execution framework are:

- `gclock.zil`: `3bc1f0d6f339be6d5d6bf8d1341131dc32f5b2d8`
- `gmain.zil`: `965fe1dce3699488ac6f6a1dde37a5082bbfaf9a`

The source evidence supports a common temporal architecture across the trilogy. Variations in environmental dynamics are primarily expressed through game-specific initial conditions, event activation, behavior routines, and localized compile-time specialization, rather than separate temporal engines.

## Logical time and command processing

The historical simulation advances in discrete logical time rather than according to elapsed wall-clock time between external interactions. Ordinary progression is coordinated by the shared command loop, which conditionally invokes the scheduler after command processing.

The following dimensions must be distinguished:

| Dimension | Meaning |
|---|---|
| Command count | Number of submitted external commands |
| Action count | Number of dispatched operations, including subordinate actions |
| Logical tick count | Number of completed temporal advancement cycles |
| Move count | The historical game-maintained counter |
| Event execution count | Number of eligible scheduled callbacks invoked |

These quantities are not interchangeable:

- An unresolved command ordinarily does not advance the clock.
- Some administrative commands are excluded from ordinary clock advancement.
- A recognized but unsuccessful action may still consume time.
- A single command can dispatch multiple subordinate operations.
- Explicit waiting can advance the temporal engine multiple times, and may stop early according to callback outcomes. The shared clock-suppression mechanism avoids an unintended additional ordinary advancement.
- Zork III contains a direct increment of `MOVES` outside the scheduler ([3actions.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3actions.zil#L2735)).

The callback result used by the clock is distinct from the mere fact of callback invocation; it should not be equated with successful action execution, observable output, or the absence of state changes.

**Architectural implication:** A research simulation should explicitly distinguish logical temporal advancement, interaction progress, and any participant-facing counters. A command boundary is not necessarily an action boundary or a clock boundary.

## Shared scheduling mechanism

The historical scheduler maintains registered behaviors together with their enabled status and temporal state.

| Historical identifier | Responsibility |
|---|---|
| `C-ENABLED?` | Whether a scheduled behavior is enabled for processing |
| `C-TICK` | Countdown or temporal scheduling state |
| `C-RTN` | Reference to executable behavior |
| `QUEUE` | Establish or modify temporal scheduling state |
| `INT` | Retrieve or register a behavior |
| `ENABLE` / `DISABLE` | Modify enabled state |
| `CLOCKER` | Advance logical time and evaluate eligible callbacks |
| `CLOCK-WAIT` | Suppress the next clock advancement |

Registration, scheduling, enablement, execution, and deactivation are conceptually distinct. A registered behavior may persist while disabled or dormant, and its future eligibility may be changed without creating a new behavior identity. This parallels the earlier finding that entity identity is independent of its physical presence in the simulated world.

The shared mechanism accommodates one-shot delayed processes, recurring processes, self-rescheduling callbacks, temporary suspension, and later reactivation.

The clock also includes a distinction between ordinary interrupts and demons, associated with parser-success-dependent traversal. No explicit two-argument `INT` registration establishing demon status was identified in the primary calling modules examined across the trilogy. The presence of this facility in the source is not evidence that demons form a separate, actively used autonomous-agent subsystem at runtime.

The original mechanism is a cooperative, sequential temporal dispatcher, rather than concurrent execution or wall-clock scheduling.

## Event ordering and causal semantics

The historical implementation traverses a fixed-size event table in an established order. Callbacks may mutate world state or scheduler state during processing. Consequently, processes eligible during the same tick need not be simultaneous from the perspective of the transition system.

For a general simulation, the following semantics should be made explicit:

- Deterministic ordering among otherwise equally eligible events.
- The relationship between external actions and scheduled environmental processing.
- How cancellation, suspension, and rescheduling affect future behavior.
- How events created or changed during processing become eligible.
- The boundaries at which state inspection and snapshots are valid.

For example, if an independent power failure and a sensor observation occur within one logical tick, their order may determine whether the observation is available. Identical scheduled events and initial conditions can therefore yield different results if execution ordering differs.

A wall-clock executor or concurrent task system is not inherently appropriate for this problem. Deterministic logical-time scheduling, potentially using an ordered event collection, is a conceptual alternative; no concrete Java data structure or scheduling policy is selected by this analysis.

## Comparative autonomous behavior

| Source metric | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| Direct game-specific `I-` prefixed routine definitions | 16 | 23 | 24 |
| Direct game-specific `QUEUE` occurrences | 29 | 37 | 59 |

The counts concern the two primary game-specific modules for each title, excluding commented-out scheduling forms. Routine-name counts are a naming-convention proxy, not a count of unique active events. Scheduling occurrences are static source sites and do not establish execution frequency, maximum concurrent event count, or behavioral complexity.

Zork III contains approximately twice as many direct scheduling sites as Zork I, while the number of `I-` prefixed definitions increases by 50 percent. This is consistent with increasing coordination and reuse of temporal processes; it does not independently prove higher runtime activity.

All three source trees exhibit temporal resource consumption, autonomous character behavior, environmental state changes, randomized behavior, interaction-dependent event activation, and event chaining. The generic scheduler does not distinguish these processes according to whether they belong to a character, an object, or the environment. Game-specific routines determine their effects.

## Reactive, autonomous, and lifecycle-driven behavior

Three useful behavior categories emerge from the object, execution, and temporal analyses:

| Category | Trigger |
|---|---|
| Reactive behavior | A resolved action or interaction involving an entity |
| Autonomous behavior | Advancement of logical time and eligibility of a temporal process |
| Lifecycle-driven behavior | A contextual environmental or interaction lifecycle change |

These categories describe how behavior is invoked, not mutually exclusive entity types. A single entity may exhibit all three.

Autonomy is therefore a behavioral capability rather than necessarily a class in an entity inheritance hierarchy. Environmental conditions, relationships, and non-character objects may also exhibit temporal behavior. This reinforces composition-oriented design and the separation of identity, mutable state, applicable behavior, and behavior invocation established in previous analyses.

## Agent-environment coupling and research implications

The game-specific autonomous processes exhibit several characteristics recognizable in agent-based modeling: persistent identity, internal state, context-sensitive behavior, independent action initiation, stochastic decisions, and environmental modification.

These similarities do not establish that the historical routines implement active inference, a generative model, variational free energy minimization, or expected free energy calculation.

The relevant feature for AI research is that the environment has dynamics independent of the experimental participant. Changes in available observations can result from:

- The participant's own actions.
- Actions by other entities.
- Independent environmental processes.
- Stochastic transitions.
- Delayed effects of previously initiated processes.

An experimental participant's inferred causal explanation may differ from the privileged causal history of the environment. This provides a richer inference problem than an environment in which every state change is a direct consequence of the participant's most recent action.

## Temporal state decomposition

Two environments with identical currently observable entity states may have different latent temporal states and future trajectories. For example, two otherwise identical laboratory environments may have powered sensors, but only one may have a pending power-loss event.

A conceptual decomposition of complete relevant simulation state is:

```text
S(t) = (W(t), E(t), I(t), R(t), T(t))
```

| Component | Responsibility |
|---|---|
| W(t) | World and entity state |
| E(t) | Registered and scheduled event state, including relevant ordering |
| I(t) | Interaction and contextual state |
| R(t) | Random-generator state |
| T(t) | Logical temporal state |

Equivalence of W(t) alone does not imply equivalence of S(t) or of future transition distributions. Omitting relevant latent temporal state may make a representation insufficient for Markovian prediction. Conversely, this decomposition is not itself a proof that the resulting representation is Markovian or supports deterministic continuation.

Pending temporal behavior belongs to the simulation's present state, even before its consequences become observable.

## Provisional architectural responsibilities

The following names describe possible responsibilities for an original general-purpose Java interactive simulation engine. They are not approved class names, interfaces, packages, or implementation decisions.

| Conceptual responsibility | Candidate name |
|---|---|
| Logical temporal state | `SimulationClock` |
| Scheduling and eligibility | `EventScheduler` |
| Persistent scheduling state | `ScheduledEvent` |
| Invocation of eligible behaviors | `EventDispatcher` |
| Autonomous behavior evaluation | `AutonomousBehavior` |
| Coordination of interactions and temporal progression | `SimulationEngine` |
| Reproducible stochastic decisions | `RandomSource` |
| Causal transition instrumentation | `SimulationTrace` |

Distinguish what can happen (behavior), a pending or actual occurrence (event), when it becomes eligible (scheduler), and the conditions and effects of its execution (world state). Ownership of a temporal process need not always be an individual entity; a process may belong to an environmental system or a relationship.

These conceptual boundaries are consistent with the Single Responsibility, Open/Closed, and Dependency Inversion principles discussed in prior research. They do not require any specific historical table representation or concurrency model.

## Instrumentation and reproducibility

A general interactive research environment should be able to distinguish, where appropriate:

- Logical temporal boundary and ordering within it.
- External command or action that initiated advancement, if any.
- Temporal process identity and initiating source.
- Relevant state transitions and random decisions.
- Changes to scheduled future behavior.
- Observations actually available to the experimental participant.

Privileged causal inspection should remain distinct from participant-visible information. The resulting trace can support comparisons between an AI participant's inferred causal model and the simulated environment's actual causal history.

Reproducible continuation depends on relevant scheduler state and ordering, complete pertinent world and interaction state, random-generator state, and consistent transition rules. Capturing object state alone is insufficient.

## Integration risks identified early

| Premature assumption | Comparative finding |
|---|---|
| One command always equals one clock tick. | Administrative commands and explicit waiting invalidate this assumption. |
| Move count must equal temporal advancement count. | Zork III directly increments its move counter outside the shared scheduler. |
| Disabling an event destroys its identity. | Registered scheduling state can persist. |
| Each scheduled behavior executes only once. | Recurring and self-rescheduling processes exist. |
| Events within one tick are interchangeable. | Sequential processing can make ordering causally significant. |
| Autonomous behavior is exclusively an NPC capability. | Environmental processes and objects also participate. |
| Every invocation produces a participant-visible observation. | Invocation, state mutation, and observation are separate concepts. |
| Entity snapshots suffice for reproduction. | Pending events, ordering, temporal state, interaction state, and stochastic state matter. |

## Conclusions and recommended next research activity

The trilogy shares a discrete logical-time, sequential event-processing framework. Increased temporal complexity is accommodated through game-specific processes and their coordination without changing the shared clock module.

Time is not merely an attribute of the simulated world; it is a mechanism through which the world evolves. Scheduled future behavior is part of its present state.

Recommended remaining research:

1. Parser and contextual language resolution — the boundary between an external participant's expressed intent and its resolved action representation.
2. Observation and presentation.
3. State persistence and reproducibility.

## Source references

All references use the project-pinned revisions.

- Shared scheduler: [Zork I gclock.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gclock.zil), [Zork II gclock.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gclock.zil), [Zork III gclock.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gclock.zil).
- Shared execution and clock integration: [gmain.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gmain.zil), [gmacros.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gmacros.zil), [Zork I gverbs.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gverbs.zil#L1514), [Zork II gverbs.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gverbs.zil#L1558), [Zork III gverbs.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gverbs.zil#L1558).
- Zork I: [1dungeon.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1dungeon.zil), [1actions.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1actions.zil).
- Zork II: [2dungeon.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2dungeon.zil), [2actions.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2actions.zil).
- Zork III: [3dungeon.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3dungeon.zil), [3actions.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3actions.zil).

**Qualification:** These are static comparative source findings and conceptual research interpretations. Counts of direct source sites and routine names are not runtime event counts, and shared code does not guarantee identical execution under different initial conditions or compilation settings. No historical binaries were compiled, inspected, or executed for this analysis. The proposed abstractions and agent-model analogies are research recommendations, not approved implementation decisions or formal demonstrations of active inference.

---

# Trilogy — Parser and Contextual Language Resolution

**Analysis date:** 2026-12-17  
**Scope:** Static comparative analysis of the project-pinned primary ZIL sources, focusing on lexical processing, declarative grammar, contextual reference resolution, conversational state, actor-directed language, and the boundary between interpretation and behavior execution. The architectural implications concern an original general-purpose interactive simulation testbed for AI research.

## Shared source and conditional specialization

The primary parser-related modules were retrieved at the three baselines in [PROVENANCE.md](../PROVENANCE.md). Comparison confirms the earlier generic-module findings.

| Module | Zork I versus Zork II | Zork II versus Zork III |
|---|---|---|
| `gparser.zil` | 39 added lines, exclusively disabled expressions, commentary, or whitespace | Identical |
| `gsyntax.zil` | 11 added lines, exclusively disabled expressions or whitespace | Identical |
| `gmain.zil` | Identical | Identical |
| `gglobals.zil` | 33 added lines, exclusively disabled expressions, commentary, or whitespace | Identical |
| `gverbs.zil` | 54 added lines, exclusively disabled expressions, commentary, or whitespace | Identical |

The shared active source does not establish equivalent language behavior: compilation-time conditions based on `ZORK-NUMBER`, vocabulary associated with game-specific entities, and behavior routines that interpret parser state introduce differences.

| Historical compilation vocabulary metric | Zork I | Zork II | Zork III |
|---|---:|---:|---:|
| Vocabulary entries | 684 | 689 | 600 |

These figures are from the historical compilation reports recorded earlier in this document. They include game-specific vocabulary and are not counts of distinct supported commands, nor measures of linguistic sophistication.

The active compilation units use the generic parser and grammar rather than the earlier standalone parser and syntax modules preserved in Zork III's archive. Historical disabled routines and comparison artifacts are not evidence of enabled runtime capabilities.

## Language-processing pipeline

The historical architecture separates several conceptual stages:

1. Input acquisition and dictionary-based lexical processing.
2. Identification of verbs, prepositions, directions, and noun clauses.
3. Selection of a declared grammatical pattern.
4. Contextual binding of references and inference of omitted arguments.
5. Validation of argument multiplicity and grammar-specific possession requirements.
6. Handoff to the action-dispatch framework.

World state and conversational history participate in interpretation. The parser cannot be characterized as a context-independent conversion of a string into an action identifier. These are conceptual stages, not fully isolated software components; the historical implementation uses shared globals and some stages have observable side effects.

## Lexical analysis and declarative grammar

The Z-Machine `READ` operation supplies the initial input and lexical information. The parser maintains a raw input buffer (`P-INBUF`), lexical table (`P-LEXV`), dictionary identities, token positions and lengths, and part-of-speech information. Original input remains available for diagnostics and specialized language processing.

The same word can occupy multiple grammatical roles. Its interpretation depends on its lexical classifications and position within the utterance. The parser also recognizes numerical arguments, punctuation, command delimiters, and direction shorthand.

The shared `gsyntax.zil` module defines command forms declaratively, rather than implementing their effects. A grammar entry can describe:

- A verb and alternative words or synonyms.
- Prepositions and the number of noun clauses (zero, one, or two).
- Object-search scope and location preferences.
- Flags relevant to inference of missing arguments.
- Whether multiple entities can be referenced by an argument.
- Possession requirements or implicit acquisition.
- An action identifier and, where applicable, a preliminary behavior handler.

The same linguistic verb can map to different internal action identifiers according to its grammatical structure. This is analogous to overload resolution in programming languages, although the signatures in this case are linguistic and semantic rather than Java method signatures.

The grammar's object flags must not be confused with universal semantic validation constraints: the `FIND` information, for example, participates in the inference of omitted arguments, while other feasibility checks are performed elsewhere.

Relevant routines include `PARSER`, `WT?`, `CLAUSE`, `NUMBER?`, `SYNTAX-CHECK`, and `SYNTAX-FOUND`.

## Contextual object resolution

Words identifying an entity are not themselves entity identities. Binding a noun phrase to a world entity requires both lexical matching and contextual evidence. Multiple entities can share vocabulary without sharing identity.

| Historical routine | Responsibility |
|---|---|
| `SNARF-OBJECTS` | Resolve direct and indirect noun clauses into candidate collections |
| `SNARFEM` | Interpret noun and adjective references, quantification, enumeration, and exclusions |
| `GET-OBJECT` | Obtain candidate entities and handle successful, ambiguous, or unsuccessful resolution |
| `SEARCH-LIST` | Traverse relevant containment relationships |
| `THIS-IT?` | Match lexical descriptors and applicable flags against an entity |
| `GLOBAL-CHECK` | Examine locally applicable, pseudo, and universally available object representations |
| `ACCESSIBLE?` | Check physical accessibility |
| `LIT?` | Evaluate the illumination relevant to an interpretation context |

Resolution draws on the current location, player inventory, synonyms, adjectives, containment, illumination, visibility, and container openness or transparency. Grammar-specific search scope can help distinguish candidates that share lexical descriptions. The resolver can initially search broadly and narrow competing matches according to those scope preferences.

The room's local-global and pseudo-object relationships extend the set of possible referents beyond ordinary containment. This is not evidence of an unrestricted search across all world entities. Disabled historical whole-world search routines should not be treated as active capabilities. A known dictionary word with no suitable referent can also be represented by a special missing-object placeholder, allowing subsequent processing to report contextual failure rather than treating every such case as an unknown word.

### Existence, perception, accessibility, and feasibility

Visibility and physical accessibility are not equivalent: a closed transparent container can permit identification of its contents while preventing direct manipulation.

For example, consider an original laboratory environment in which a sensor is visible inside a sealed transparent enclosure. These questions have different answers and require different information:

1. Does the sensor exist?
2. Can the participant currently observe it?
3. Can the participant identify it from an utterance or observation?
4. Is it physically reachable?
5. Is a proposed action feasible under its current state and the participant's capabilities?

This reinforces the earlier architectural distinction between persistent entity identity and present environmental availability. The simulation's privileged world knowledge is also distinct from a participant's perceptual or epistemic state.

## Ambiguity, implicit arguments, and dialogue state

The parser is stateful across interactions. A clarification response need not constitute a complete sentence or command in isolation.

| Historical routine | Responsibility |
|---|---|
| `ORPHAN` | Preserve an incomplete or ambiguous grammatical structure |
| `ORPHAN-MERGE` | Integrate subsequent input into a pending interpretation when appropriate |
| `WHICH-PRINT` | Request clarification among competing referents |
| `ACLAUSE-WIN` | Incorporate an adjective clarification |
| `NCLAUSE-WIN` | Incorporate a replacement noun clause |
| `GWIM` | Seek an implicit argument using relevant grammar information and world context |

For example, in an original laboratory scenario, a participant requests that a sensor be examined while two sensors are available. A clarification identifying the wall-mounted sensor can resolve the pending intent without requiring the entire command to be repeated.

This is a resumable intent-resolution interaction: a system preserves incomplete interpretation state and solicits additional information when needed. Implicit argument inference and explicit clarification are different responses to incomplete information. A unique suitable inferred candidate can permit continuation, whereas competing candidates or missing information may require a question.

The original mechanism is bounded by its grammar and parser tables, and does not amount to arbitrary natural-language dialogue or unrestricted probabilistic inference.

## Referential memory and command history

The shared special-object definitions include a pronoun placeholder associated with several pronoun words. The `P-IT-OBJECT` reference supplies limited referential memory. Action dispatch, descriptive routines, and some game-specific routines update this reference; accessibility is checked when relevant during binding and execution.

This is a limited form of anaphora resolution rather than a general model of linguistic gender, plurality, or discourse. Remembering a referent does not establish that the entity is still accessible.

The parser also retains input and interpretation state for repetition and lexical correction. Repetition reuses prior command information rather than unconditionally replaying a previously resolved action against stale world state. Correction can replace a previously unrecognized token. These are explicit stateful command-processing operations, not a general natural-language correction model.

## Collections, quantification, and sequential processing

The generic parser supports enumerated references, universal selection, exclusions, and indefinite selection. Direct and indirect object tables (`P-PRSO` and `P-PRSI`) may contain multiple candidate or resolved entities. `MANY-CHECK` constrains multiplicity according to the grammar; the execution loop subsequently handles the selected entities, with additional action-specific filtering.

Indefinite selection can use randomness when multiple candidates are available. The symbolic interpretation mechanism is therefore not universally deterministic independent of random-generator state.

Multiple instructions can also be separated within the same input. The continuation state (`P-CONT`) allows later instructions to be processed after the earlier instruction has changed the environment. Some errors and behaviors can discard the remaining input.

A multi-instruction utterance is not necessarily an atomic simulation transaction. Candidate resolution, temporal advancement, and state transition boundaries are pertinent when instrumenting or reproducing interactions.

## Actor-directed language

The shared source distinguishes the player-controlled entity from the actor associated with an addressed command.

| Historical state | Responsibility |
|---|---|
| `PLAYER` | Player-controlled entity |
| `WINNER` | Actor interpreting or performing the current action |
| `HERE` | Current location context |
| `QUOTE-FLAG` | Quoted-command interpretation state |
| `P-CONT` | Remaining command input |

The generic `V-TELL` behavior can change the executing actor and location context before the remaining instruction is processed. Game-specific actor behaviors can accept, reject, or further constrain the interpreted instruction.

The historical parser is not a complete per-actor perceptual or epistemic model. Some shared search mechanisms still explicitly use `PLAYER`, and some clarification paths differ for addressed actors. Actor-relative interpretation is therefore a useful conceptual extension for a general research environment, not a capability established in full by the historical sources.

## Differences across the trilogy

| Observed capability | Zork I | Zork II | Zork III |
|---|---|---|---|
| Shared lexical processing and grammatical pattern matching | Present | Present | Present |
| Contextual object binding and clarification | Present | Present | Present |
| Limited pronoun memory | Present | Present | Present |
| Numerical arguments | Present | Present | Present |
| Directional movement | Present | Present | Present |
| Conditional direction-as-object resolution path | Absent | Absent | Present |
| Specialized behavior consumers of parser state | Present | Present | Present |

- **Zork I:** Certain environment-specific behaviors temporarily bypass the ordinary parser and consume lexical input themselves. Game-specific behavior also uses the shared numerical argument representation.
- **Zork II:** Conditional grammar definitions enable additional command forms involving omitted weapon arguments. The vocabulary includes additional magical terminology. Some behavior routines inspect remaining lexical input for spoken content, and some actor handlers constrain argument multiplicity independently of grammar.
- **Zork III:** The conditional branch in `GET-OBJECT` explicitly supports a direction as an object-position argument through a dedicated placeholder (`INTDIR`) and direction state (`P-DIRECTION`), which are consumed by game-specific behavior. Numerical arguments also support specialized interactions. A conditional grammar declaration omits at least one synonym available in Zork I and II.

The strongest evidence for structural variation in the generic resolver is the Zork III conditional direction branch. The differences support a shared general-purpose language-processing architecture with extensible grammar, vocabulary, argument types, and interpretation policies, rather than three separate parser architectures.

## Provisional architectural responsibilities

For an original interactive simulation engine, interpretation may be conceptualized as:

```text
I = R(U, W, C, G)
```

| Symbol | Meaning |
|---|---|
| U | Utterance or command |
| W | Relevant world and relational state |
| C | Actor and conversational context |
| G | Grammar, vocabulary, and interpretation rules |
| I | Interpretation outcome, including a resolved or unresolved intent |

A complete stochastic interpretation model may also need relevant random state. The formulation represents a dependency relationship; it is not a formal inference algorithm.

| Conceptual responsibility | Candidate name |
|---|---|
| Lexical and grammatical analysis | `LanguageParser` |
| Configurable vocabulary and grammar | `GrammarRegistry` |
| Reference binding and contextual inference | `ContextualResolver` |
| Relevant relationships and state queries | `WorldQueryService` |
| Actor-specific observations | `PerceptionService` |
| Referents, pending questions, and discourse state | `DialogueContext` |
| Inference and clarification policy | `InterpretationPolicy` |
| Structured interpretation output | `ActionIntent` |
| Unresolved interpretation outcome | `ClarificationRequest` |

These names describe possible responsibilities, not approved Java classes, packages, interfaces, or implementation decisions.

Typed arguments can represent such concepts as entity references, entity collections, numeric values, directions, utterances, and unresolved references without treating every possible value as a physical world entity.

### Interpretation versus state mutation

An important historical coupling is that the parser's `TAKE-CHECK` and `ITAKE-CHECK` routines can initiate implicit acquisition operations to satisfy grammar-associated possession requirements. Consequently, the original parser is not entirely free of simulation side effects.

For a general-purpose research engine, distinguish the responsibilities of parsing (linguistic structure), resolution (intended referents), validation (feasibility), planning (prerequisite operations), and execution (state transitions). Explicit separation would allow the research trace to distinguish failures of comprehension from failures of action feasibility and expose any implicitly performed actions.

This is a proposed architectural improvement, not a claim that the historical parser has such isolated stages.

## Interaction-state persistence and reproducibility

Conversational state has temporal continuity and may influence future world transitions. Two simulations with identical physical world state can interpret the same next utterance differently if their prior conversational histories differ.

The temporal-state decomposition discussed earlier should include relevant distinctions among:

- World state: actual entities, attributes, and relationships.
- Actor state: location, capabilities, and internal conditions.
- Epistemic state: participant knowledge or beliefs.
- Dialogue state: discourse referents, pending clarification, and command history.
- Execution state: pending actions, remaining input, scheduled events, and logical temporal state.
- Stochastic state: random-generator state and relevant ordering information.

These categories are conceptual and may overlap. A reproducible continuation requires sufficient relevant state, not simply a snapshot of the physical entity graph. A persistent entity reference must not imply that the entity is visible, accessible, or currently present.

## Symbol grounding and AI research implications

The parser illustrates a constrained symbol-grounding problem: a linguistic symbol corresponds to a candidate set whose members must be distinguished using contextual evidence. The grounding mechanism links vocabulary to world identities through perceptual and environmental relationships and limited discourse history.

This creates a useful comparison point for AI research. An agent confronted by ambiguous observations may have multiple compatible hypotheses. Further evidence can reduce ambiguity; where existing evidence is insufficient, the agent may actively solicit another observation. The historical clarification mechanism is an example of information acquisition in a bounded symbolic system.

This conceptual parallel does not establish that the historical routines implement active inference, variational free energy, expected free energy minimization, or a formal generative model. A controlled symbolic interpretation baseline could nevertheless support comparisons with alternative approaches to reference resolution, perception, and inference.

For research instrumentation, distinguish raw utterance, selected grammatical interpretation, candidate reference set, contextual evidence, inferred arguments, clarification outcomes, action feasibility, actual state transitions, and observations available to the participant. Privileged world inspection must remain distinct from participant-visible information.

## Integration risks identified early

| Premature assumption | Comparative finding |
|---|---|
| The three games need independent parsers. | Shared active parser and grammar source, with conditional and data-driven variation. |
| The same noun always identifies one entity. | Resolution depends on context and can be ambiguous. |
| Entity existence guarantees visibility or accessibility. | Existence, perception, reachability, and feasibility differ. |
| Every input is a complete standalone command. | Clarification fragments and command history affect interpretation. |
| Every action argument must be a physical entity. | Numeric and directional representations also participate. |
| Interpretation is necessarily free of world-state effects. | Historical implicit acquisition may occur during parsing. |
| A multi-instruction utterance is atomic. | Continuation and subsequent resolution may observe modified state. |
| Player and executing actor are identical. | Addressed commands can alter actor and location context. |
| Symbolic resolution is always deterministic. | Indefinite selection can involve randomness. |
| Restoring physical state suffices to resume dialogue. | Referent memory, pending interpretation, and remaining input also matter. |

## Conclusions and recommended next research activity

Contextual language resolution is a first-class architectural subsystem connecting linguistic representation, persistent entity identity, environmental state, actor perspective, and conversational memory. The principal differences across the historical trilogy concern vocabulary, conditional grammar, specialized argument types, and game-specific consumers of parser state.

The shared machinery demonstrates the importance of separating action intent from execution and recognizing clarification as an information-gathering interaction.

Recommended remaining research:

1. Observation and presentation — the boundary between simulated state and participant-visible information.
2. State persistence and reproducibility — the relevant state required to continue or repeat controlled experiments.

## Source references

All references use the project-pinned historical revisions.

- Generic parser: [Zork I gparser.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gparser.zil), [Zork II gparser.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gparser.zil), [Zork III gparser.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gparser.zil).
- Grammar: [Zork I gsyntax.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gsyntax.zil), [Zork II gsyntax.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gsyntax.zil), [Zork III gsyntax.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gsyntax.zil).
- Interpretation and dispatch integration: [gmain.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gmain.zil), [gglobals.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gglobals.zil), [gverbs.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gverbs.zil).
- Game-specific consumers: [Zork I 1actions.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1actions.zil), [Zork II 2actions.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2actions.zil), [Zork III 3dungeon.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3dungeon.zil), [Zork III 3actions.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3actions.zil).

**Qualification:** The common-source comparison and conditional branches were verified through static source inspection. The hypothetical laboratory examples illustrate general concepts and are not historical gameplay transcripts. The original sources were not compiled or executed for this analysis, and identical shared code does not establish identical runtime behavior. The proposed conceptual boundaries and AI research connections are recommendations, not finalized design decisions or formal demonstrations of active inference.


---

# Trilogy — Observation and Presentation

**Analysis date:** 2026-12-18  
**Scope:** Static comparison of the three pinned commercial-trilogy source baselines, focusing on observation, description selection, visibility, accessibility, text output, and relationships with the parser and action lifecycle. Later games, including Beyond Zork and the Enchanter trilogy, are outside the source-comparison scope.

## Comparative finding

The three archived releases share the same fundamental observation and presentation architecture. The comparison examined the active generic modules identified by the respective game entry-point files, rather than assuming that every similarly named archival file participates in compilation.

| Module | Responsibility | Comparative result |
|---|---|---|
| `gmain.zil` | Main loop and action lifecycle | Identical source across all three |
| `gverbs.zil` | Generic observation commands, descriptions, and action feedback | Identical between II and III; selected observation routines also identical in I |
| `gparser.zil` | Contextual discovery, illumination, and accessibility | Identical between II and III; selected relevant routines shared with I |
| `gmacros.zil` | Text-output primitives and macros | Shared core output mechanism; files identical between II and III |
| `gglobals.zil` | Shared environmental entities and responses | Identical between II and III; I differs |
| Game-specific dungeon definitions | Rooms, objects, description properties, and behavior references | Game-specific |
| Game-specific action modules | Dynamic descriptions and specialized environmental behavior | Game-specific |

The generic description infrastructure supports compile-time variation by game number. Identical source bodies therefore establish common source architecture, not necessarily identical compiled or runtime behavior.

The generic verbs source identifies itself as belonging to the trilogy, consistent with deliberate consolidation of shared responsibilities. The archived baselines are later historical releases; this observation alone does not establish precisely when each shared mechanism was introduced in the original commercial release history.

## Observation as an interface to the environment

Conceptually, the observed architecture can be decomposed as:

```mermaid
flowchart TD
    W["World state and relationships"] --> C["Observer and environmental context"]
    C --> V["Visibility and illumination"]
    V --> D["Description selection and dynamic behavior"]
    D --> O["Participant-visible output"]
    D -. "Possible state effects" .-> W
```

This diagram is an analytical abstraction, not a literal representation of module boundaries. In the historical implementation, these responsibilities intersect with parser state, shared globals, behavior routines, and the output mechanism.

A player's observations constitute a selective projection of the simulated environment rather than a complete disclosure of world state. Different underlying states can generate identical observations. Accordingly, an agent may need to gather information across multiple actions to distinguish compatible hypotheses.

## Description properties and dynamic behavior

All three source bases support a shared set of description-related properties.

| Property | Observed role |
|---|---|
| `DESC` | Short entity name or identifying description |
| `LDESC` | Long description |
| `FDESC` | Initial object description, associated with interaction history |
| `TEXT` | Examinable or readable content |
| `DESCFCN` | Object-specific dynamic description routine |
| `ACTION` | Room or object behavior routine, including description-related callbacks |

Static attributes and computed descriptions coexist. Description routines may inspect environment state, object properties, containment, prior interaction, or specialized conditions. The engine's common description protocols invoke dynamic behavior without requiring separate generic presentation systems for every kind of entity.

This distinction extends the preceding entity-model investigation: persistent entity identity, mutable state, executable behavior, and observer-dependent presentation should be considered separate conceptual concerns.

An original illustrative example is a mechanical clock whose identity remains unchanged while its presentation varies according to its operational condition, accessibility, or concealment. The different descriptions are observations of its state, not distinct entity identities.

## Shared observation routines

The following selected routine bodies were found to be identical across the three pinned sources.

| Routine | Responsibility |
|---|---|
| `V-LOOK` | Explicit room observation |
| `V-FIRST-LOOK` | Automatic observation |
| `V-EXAMINE` | Detailed object inspection |
| `V-LOOK-INSIDE` | Inspection of containers or doors |
| `V-LOOK-ON` | Inspection of surfaces |
| `V-READ` | Presentation of readable content |
| `V-INVENTORY` | Inventory presentation |
| `DESCRIBE-ROOM` | Room description selection and output |
| `DESCRIBE-OBJECTS` | Description of room contents |
| `DESCRIBE-OBJECT` | Individual entity description |
| `PRINT-CONT` | Recursive content presentation |
| `PRINT-CONTENTS` | Inline enumeration of contents, with potential referent effects |
| `FIRSTER` | Contextual heading for displayed contents |
| `SEE-INSIDE?` | Container visibility determination |

Movement, explicit inspection, environmental events, action handlers, and parser responses may all result in participant-visible output. The generic room description routines interact with the room action callback through description-specific invocation contexts, including `M-LOOK` and `M-FLASH`; object-specific descriptions use `M-OBJDESC`. The common movement lifecycle also invokes the applicable entry behavior and automatic observation.

These callbacks illustrate reuse of the broader behavior architecture identified in the action-dispatch investigation.

## Existence, visibility, accessibility, and illumination

The source comparison reinforces the distinction between several related predicates:

- An entity exists.
- An entity is present in an environmental context.
- An entity is visible to an observer.
- An entity may be discovered by the contextual resolver.
- An entity is physically accessible to the acting participant.
- A participant remembers or knows about the entity.
- A particular action involving the entity is feasible.

None should be assumed equivalent to all the others.

| Relevant flag | Observed significance |
|---|---|
| `INVISIBLE` | Exclusion from ordinary discovery and presentation |
| `NDESCBIT` | Suppression from ordinary object descriptions; not equivalent to nonexistence |
| `TRANSBIT` | Transparency |
| `OPENBIT` | Open condition, relevant to access and inspection |
| `ONBIT` | Illumination-related state |
| `TOUCHBIT` | Prior room observation or prior object interaction, depending on usage |
| `SURFACEBIT` | Support relationship for objects placed on surfaces |
| `SEARCHBIT` | Participation in contextual nested-object search |

The shared parser routines `LIT?`, `ACCESSIBLE?`, `SEARCH-LIST`, and `THIS-IT?` demonstrate the close relationship between perception and context-sensitive language resolution. Illumination is not exclusively an intrinsic room attribute: light-producing objects in relevant environmental containment relationships can also affect the result. The illumination routine reuses object-search machinery and temporarily changes contextual globals during its calculation.

The distinction between visual and physical accessibility is especially clear for a closed transparent container: its contents may be visible without being immediately reachable. Conversely, darkness does not necessarily imply that every action with a known entity is physically impossible. The predicates must account for the observer, action, context, and relevant rules.

The original mechanisms do not establish a complete independent perception or epistemic subsystem. Such separation is a research-oriented architectural recommendation.

## Presentation policy and observation history

The generic verbosity routines and associated flags are common across the trilogy.

| Mode | Automatic presentation policy |
|---|---|
| Verbose | Requests fuller descriptions on entry |
| Brief | Primarily presents full room descriptions on initial observation |
| Superbrief | Suppresses most automatic detail and ordinary room-content listings |

Explicit observation can request greater detail, subject to environmental constraints and specialized behavior. Some compile-time and game-specific exceptions modify the generic description conditions.

This illustrates a distinction between information available to a participant and information automatically disclosed to that participant. Presentation policy can be an experimental variable when studying the role of memory and information acquisition. A comparison must distinguish changes to information selection from changes merely to the representation or formatting of identical information.

## Observation is not always read-only

The historical observation pathway is not universally a pure query of existing physical state.

- The common room description routine can update `TOUCHBIT`, recording prior observation.
- The common inline contents routine can update the parser's pronoun referent via `THIS-IS-IT`.
- In Zork II, `WIZARD-QUARTERS-FCN` selects a description using randomness and records its previous selection in `WIZQLAST`.
- In Zork III, `MRDEW` and `MRCEW` set `GUARDIANS-SEEN` during description callbacks.

These examples establish that description generation may modify observation history, dialogue state, game-specific state, or stochastic state. Consequently, repeated observation need not be idempotent.

A general conceptual representation of a pure observation is:

```text
O_t = f(S_t, C_t)
```

A stateful observation action may instead be represented as:

```text
(S'_t, O_t) = f(S_t, A_t, C_t)
```

| Symbol | Meaning |
|---|---|
| S_t | Relevant state before observation |
| S'_t | Relevant state after observation |
| A_t | Observation-producing action |
| C_t | Observer, information policy, and contextual conditions |
| O_t | Resulting observation |

Relevant state includes stochastic state where applicable. These expressions are conceptual dependency relationships, not formal definitions of every historical routine.

For a research environment, distinguish an agent-requested observation action from read-only research inspection and from the act of rendering an already-created observation. Repeated rendering or debugging must not inadvertently advance logical time, consume random selections, alter discourse memory, or trigger environmental behavior unless explicitly intended by the experiment.

An explicit observation command may also participate in the turn-based lifecycle; observation should not automatically be assumed to be a free, out-of-band query.

## Text-output abstraction and coupling

The shared `TELL` macro in `gmacros.zil` provides a common interface for producing output from literal strings, object descriptions, numbers, characters, property values, and line breaks. It expands into lower-level printing operations.

This abstracts the emission of text but does not fully isolate presentation from domain behavior. Parser routines, generic action handlers, specialized behavior, and scheduled events may directly emit messages. The main loop also emits contextual diagnostics and handles the lifecycle of participant interaction.

Consequently, text output may convey more than static world observations:

- Action results and rejection reasons.
- Dynamic descriptions and changes in the environment.
- Parser clarification and interpretation feedback.
- Autonomous-event notifications.
- Inventory, scoring, and diagnostic information.
- Conversation and interaction prompts.

The historical source architecture distinguishes some output concerns but is not equivalent to a modern, independent observation event model, rendering service, or research telemetry pipeline.

## Trilogy comparison and extensibility

| Capability | Zork I | Zork II | Zork III |
|---|---|---|---|
| Shared observation commands and descriptions | Present | Present | Present |
| Containment-aware listing | Present | Present | Present |
| Illumination-dependent observation | Present | Present | Present |
| Distinct visibility and accessibility conditions | Present | Present | Present |
| Configurable verbosity | Present | Present | Present |
| Dynamic description callbacks | Present | Present | Present |
| Observation-dependent state changes | Present | Present | Present |
| Specialized environmental observation behavior | Present | Present | Present |
| Game-specific scoring and diagnostic responses | Present | Present | Present |

The meaningful differences are primarily in game-specific content, specialized state-dependent behavior, and conditional variations within generic routines. No fundamentally separate observation or presentation architecture was identified within the scope of the comparison.

## Provisional architectural responsibilities

For an original interactive simulation research framework, consider the following responsibilities:

| Conceptual responsibility | Purpose |
|---|---|
| World model | Authoritative entities, state, and relationships |
| Actor or observer context | Relevant observer identity, location, and capabilities |
| Perception policy | Information available under environmental and experimental conditions |
| Observation action | Explicit information acquisition, including any state effects |
| Observation result | Structured information actually disclosed to the participant |
| Presentation policy | Selection of automatic detail and disclosure granularity |
| Renderer | Representation of already-resolved information, such as text or structured data |
| Research instrumentation | Separate privileged access to ground truth and execution traces |

These are provisional responsibilities, not finalized classes or interfaces. An independent research renderer can present equivalent information in different formats without implicitly granting an agent privileged access to hidden world state. Action outcomes and autonomous notifications should remain distinguishable from full environmental observations where useful.

The architectural significance is the distinction between what exists, what may be perceived, what was actually observed, and how the result is communicated.

## AI research implications

The distinction between authoritative simulated world state and accessible participant observations makes this class of interactive environment partially observable from an agent's perspective.

The observation channel can be regarded as a potentially lossy projection of the relevant environmental state. An agent may use prior evidence, its internal model, and additional information-seeking actions to resolve uncertainty. The agent's action may itself alter the world or observation history.

Potential controlled experimental dimensions include:

- Natural-language versus structured representations of equivalent observations.
- Restricted versus expanded perceptual information.
- Automatic disclosure granularity and explicit information-seeking behavior.
- Observer location and differing capabilities.
- The use and persistence of observation history.
- Separation of task-directed actions from actions primarily intended to acquire information.

The perception-action boundary is conceptually related to the research interest in Markov blankets and active inference. The analogy does not demonstrate conditional independence, establish a formal Markov blanket, or imply that the historical source implements free-energy minimization. Any such claim requires a separate formal model and empirical validation.

Preserve the distinction between agent-visible observations and privileged ground-truth records. Otherwise, information leakage through research instrumentation could invalidate an experiment. Observation-side effects, logical time, random-state consumption, and message ordering are relevant to reproducibility.

## Broader design discussion

The shared infrastructure illustrates a useful distinction between engine evolution and content evolution. New environmental behaviors can be introduced using existing composition and extension mechanisms without requiring a separate engine architecture for every content set.

The user and assistant discussed analogous modularity at multiple scales in biology and the relationship to software design patterns. These are illustrative analogies, not empirical biological claims or evidence about the original developers' design intentions. Several familiar patterns suggest useful vocabulary for later architectural exploration:

- Composite for hierarchical composition and containment.
- Strategy for interchangeable behavior and presentation policies.
- State for state-dependent behavior.
- Command for representing executable actions.
- Chain of Responsibility for ordered handling and dispatch.

These are analytical correspondences rather than assertions that the historical source implements formal GoF patterns or that Project Zork has adopted them. Architectural patterns should be selected after identifying the actual responsibilities and constraints of the problem domain.

## Conclusions and recommended next research activity

1. Observation and presentation mechanisms are substantially shared across the three pinned code bases.
2. Entity identity, mutable state, behavior, and presentation are distinct conceptual responsibilities.
3. Existence, visibility, contextual discoverability, accessibility, and action feasibility are not interchangeable.
4. Observation can be stateful and can affect later interpretation or simulation outcomes.
5. Verbosity and information-disclosure policy are useful independent research considerations.
6. Shared output primitives do not establish a fully independent presentation layer.
7. Observer-specific information and privileged research inspection should remain separate.
8. The sources support investigating a common general-purpose observation architecture with mechanisms for specialized behavior.

Recommended remaining research: **state persistence and reproducibility**, with particular attention to observation history, contextual language state, scheduled events, stochastic state, and the requirements for deterministic continuation or repeatable experiments.

## Source references

All links refer to the historical source baselines identified in Project Zork's PROVENANCE.md.

- Generic description routines: [Zork I gverbs.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gverbs.zil#L1630-L1840), [Zork II gverbs.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gverbs.zil#L1674-L1883), [Zork III gverbs.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gverbs.zil#L1674-L1883).
- Shared contextual search, illumination, and accessibility: [Zork I gparser.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gparser.zil), [Zork II gparser.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gparser.zil#L1241-L1446), [Zork III gparser.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gparser.zil).
- Shared output abstraction: [Zork II gmacros.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gmacros.zil#L9-L50).
- Shared action lifecycle: [Zork II gmain.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gmain.zil).
- State-dependent observation examples: [Zork II 2actions.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2actions.zil#L3822-L3836), [Zork III 3actions.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3actions.zil#L678-L695).
- Data and description properties: [Zork I 1dungeon.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1dungeon.zil), [Zork II 2dungeon.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2dungeon.zil), [Zork III 3dungeon.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3dungeon.zil).

**Qualification:** These findings are based on static inspection and direct source-body comparison of selected routines. No story binaries were executed, runtime transcripts compared, or interpreter-level status-bar rendering examined. The architecture diagrams, original examples, pattern analogies, and proposed experimental boundaries are conceptual analysis, not historical gameplay reproductions or approved implementation decisions.


---

# Zork Trilogy — State Persistence and Reproducibility

**Analysis date:** 2026-12-18  
**Scope:** Static comparison of persistence commands, execution-state boundaries, initialization, scheduler state, and testing facilities in the three pinned historical source repositories; interpretation using the Z-Machine Standard; provisional implications for an original interactive simulation research framework.

## Comparative findings

The three pinned source baselines share the same active persistence architecture. Game-specific code defines the mutable state and initialization of each environment; common command routines delegate the actual checkpoint and restoration operations to the Z-Machine interpreter.

| Capability | Zork I | Zork II | Zork III |
|---|---|---|---|
| Save, restore, and restart primitives | VM-managed | VM-managed | VM-managed |
| Generic persistence command handlers | Shared | Shared | Shared |
| Persistence and replay grammar | Shared | Shared | Shared |
| Scheduler representation | Identical | Identical | Identical |
| Random-generator control routines | Shared | Shared | Shared |
| Command recording and playback routines | Shared | Shared | Shared |
| World initialization | Game-specific | Game-specific | Game-specific |
| Game-specific save-file serialization | None identified | None identified | None identified |

Direct comparison confirms that lines 1–147 of `gverbs.zil`, including the relevant persistence, recording, and randomization routines, are identical across all three source trees. The first 77 lines of `gsyntax.zil`, containing their grammar declarations, are likewise identical. The complete `gmain.zil` and `gclock.zil` files are byte-identical across the trilogy. The complete `gverbs.zil` and `gsyntax.zil` files match between Zork II and III; Zork I differs elsewhere in those files, as documented in the earlier comparative inventory.

| Module | Zork I blob SHA | Zork II/III blob SHA |
|---|---|---|
| `gverbs.zil` | `309103ac9f351b4d0e3abdd3ad4b24bd8a470ada` | `642b11fea8bc6eb74fca1bad1d396d5c44733e99` |
| `gsyntax.zil` | `d5681ab185105ab41118dc28ffed34af270e6ad7` | `d3efab5cb48dd716f9aac4ab0d48606706504e08` |
| `gmain.zil` | `965fe1dce3699488ac6f6a1dde37a5082bbfaf9a` | Same |
| `gclock.zil` | `3bc1f0d6f339be6d5d6bf8d1341131dc32f5b2d8` | Same |

Shared source does not imply identical runtime behavior. Game-specific content, conditional compilation, and interpreter capabilities can affect the state and execution paths being persisted.

## Persistence at the virtual-machine boundary

The common handlers in `gverbs.zil` provide the application-level interaction around the underlying VM operations.

| Routine | Responsibility |
|---|---|
| `V-SAVE` | Invoke the VM save primitive and report its result |
| `V-RESTORE` | Invoke restoration and handle the continuation/failure path |
| `V-RESTART` | Confirm and request reinitialization |
| `V-QUIT` | Confirm and request termination |
| `FINISH` | Offer restart, restoration, or termination after play concludes |

There is no separate game-level traversal of object graphs, scheduled events, global variables, or individual state records for ordinary save operations. The VM owns the state checkpointing mechanism.

Section 6 of the Z-Machine Standard defines the persisted execution state in terms of four components: dynamic memory, the evaluation stack, the program counter, and routine-call context including local variables. Restore reconstructs this state with specified exceptions for interpreter-managed header settings. In version 3, successful restoration resumes at the earlier save location rather than ordinarily returning to the later restore caller. This is closer to VM checkpointing than application-level data loading. The concrete save-file format is not defined by the core state contract; portable formats such as Quetzal are a separate concern.

Restart resets execution to the initial story state under the applicable VM rules and runs the game's startup logic. The game-specific `GO` routines initialize actor state, environmental references, parser context, and scheduled behavior differently for each content set. These differences affect the initial state, not the underlying persistence primitive.

The distinction illustrates separation of concerns: game code communicates intent while the interpreter provides persistence and execution-state services. This is an architectural analogy, not a claim about the original developers' use of later SOLID terminology.

## What is captured and what is not

The memory-based approach captures mutable object attributes, containment links, mutable properties, global variables, parser buffers, references, tables, and scheduler data insofar as they reside in the VM's saved dynamic memory or execution state.

| State domain | Examples |
|---|---|
| Entity state | Identity references, mutable flags, properties, and conditions |
| Spatial and relational state | Containment, object location, inventory links, and other relationships |
| Actor state | Location, health or condition, autonomous behavior variables |
| Temporal state | Move count, pending events, activation flags, countdowns, ordering |
| Language context | Pronoun referents, previous input, clarification and pending clauses |
| Presentation-related state | Description settings and visitation/observation flags |
| Execution state | Active routine frames, local variables, evaluation stack, instruction position |

This is not an exhaustive application schema and does not establish that all interpreter-private state, external files, output streams, terminal state, or host interactions are rolled back. Saving mutable world state does not undo an already-emitted transcript or an external side effect.

The scheduler is particularly significant. In the shared `gclock.zil`, the mutable interrupt table `C-TABLE` includes enabled status, countdown, and callback references (`C-ENABLED?`, `C-TICK`, `C-RTN`). The table boundary variables `C-INTS`, `C-DEMONS`, and the clock-suppression flag `CLOCK-WAIT` also participate in mutable game state. Consequently, the VM mechanism can preserve pending events without a distinct game-level scheduler serializer.

Entity identity and containment are separate concepts. Removal from an active environment need not destroy the entity's persisted identity. Referential integrity matters when restoring relationships involving objects that are not currently visible, active, or contained.

## Administrative interactions and logical time

The shared main loop excludes SAVE, RESTORE, and RESTART from the ordinary `CLOCKER` invocation. These are administrative interactions rather than ordinary simulation actions.

However, an interaction that does not advance the usual logical clock is not necessarily a read-only operation. Parsing, interaction context, and end-of-action processing can still modify state. The Zork III conditional initialization path in `gmain.zil` lines 164–168 can schedule a randomized event before the ordinary clock gate. The main loop also contains a commented-out history-update expression; commented expressions should not be mistaken for active command-history behavior.

Specialized interaction paths can call the common persistence routines directly rather than proceeding through the ordinary command dispatch. The Zork I special input loop and dead-actor handler in `1actions.zil` are examples of context-specific administrative command handling, not alternative save formats.

For a research framework, distinguish agent actions, explicit observation actions, administrative operations, and read-only privileged inspection. Define their effects on logical time, random-number consumption, discourse, event scheduling, and observation history independently.

## Reproducibility facilities

All three versions share command grammar and handlers for random-number control, player-input recording, and file-based input playback.

| Command | Routine | Function |
|---|---|---|
| `#RANDOM` | `V-RANDOM` | Pass a negated numeric seed argument to the VM random primitive |
| `#RECORD` | `V-RECORD` | Select command-recording output stream 4 |
| `#UNRECORD` | `V-UNRECORD` | Deselect command-recording output stream 4 |
| `#COMMAND` | `V-COMMAND-FILE` | Select file-based input stream 1 |

The standard distinguishes positive random ranges, negative seed requests, and a zero argument requesting nondeterministic reseeding. Starting or restarting a game normally returns the generator to nondeterministic operation. The standard also describes repeatable sequences in predictable mode and explicitly mentions comparable debugging functionality in Enchanter.

Input recording differs from a narrative transcript: command recording captures player input, while ordinary transcription includes output. File-based input can substitute for keyboard input during a test. This is conceptually similar to modern record-and-replay testing, including Selenium IDE, though it does not establish a complete assertion framework or how extensively these tools were used historically. Interpreter support and behavior should be validated independently.

These debugging commands are not all included in the main loop's no-clock exclusion list. They should not be assumed to be entirely free of simulation effects.

## Persistence, determinism, and reproducibility

These concepts should be treated as independent requirements.

- **Persistence:** Recover a previously captured state.
- **Determinism:** Equivalent relevant state and inputs produce equivalent transitions under fixed execution rules.
- **Reproducibility:** Reconstruct an experiment under documented conditions and repeat it to the required standard of equivalence.

The VM's required saved execution state does not explicitly include the interpreter's private random-generator state. Thus restoring an equivalent historical game position is not by itself evidence of identical future stochastic choices. The generator algorithm and implementation may also vary between interpreters. A seed is useful for reproducing a sequence from its beginning; restoring a checkpoint partway through a sequence may require capturing its current internal generator state or an equivalent continuation mechanism.

An abstract research simulation can be described by:

```text
S[t + 1] = F(S[t], A[t], Xi[t])
O[t]     = H(S[t], C[t])
```

Here S is relevant simulation state, A is an action, Xi represents stochastic/external influences, F is the transition function, O is an observation, and C is observer context. If observation itself changes the state, it must be represented as an appropriate transition rather than assumed pure. To guarantee exact continuation, relevant stochastic and external state must be captured or controlled. Engine/content versions, stable ordering, numeric behavior, scheduler semantics, and experiment configuration are also relevant.

Agent-visible observation must remain distinct from privileged ground truth. Replaying an experiment is not the same as disclosing its hidden state to the agent.

## Provisional Java architecture

Rather than serializing the JVM execution stack or persisting arbitrary live objects, an original simulation framework could define explicit versioned snapshots at supported, well-defined boundaries. A snapshot at an input or turn boundary can avoid capturing transient call frames if pending interactions and continuation phases are explicitly represented. Arbitrary mid-action checkpointing is a different and more demanding requirement.

| Conceptual state responsibility | Representative contents |
|---|---|
| World state | Stable entity identities, mutable attributes, spatial and other relations |
| Actor state | Conditions and internal behavior state, where modeled |
| Scheduler state | Pending events, callback identifiers, logical time, ordering, enablement |
| Interaction state | Parser context, referents, pending clarification and commands |
| Stochastic state | Algorithm identity and state necessary for the next draw |
| Session/observation state | Relevant execution phase, observation history, disclosure preferences |
| Snapshot metadata | Schema version, content identity, engine version, logical time, configuration |

Java records are promising for snapshot value representations, but a record containing mutable collections or mutable objects is not deeply immutable. Explicit defensive copying or appropriate immutable/persistent collections may be required. Callback identifiers and their data should be distinguishable from executable closures or live runtime references. Restore should validate identities, schema compatibility, and graph consistency before publishing the restored state.

Keep checkpoint creation, storage format, content definitions, action execution, and observation policy conceptually separate. Static content/assets need not be duplicated in every checkpoint; dynamic state may be represented as a complete logical snapshot or as validated deviations from a pinned baseline. Physical storage and logical snapshot semantics are separate concerns.

Potential patterns include Memento for checkpoints, Command for replayable actions, Strategy for stochastic and storage policies, State for explicit interaction phases, Factory Method for environment creation, and Facade for administrative operations. These are candidates, not selected implementation requirements.

## Broader architectural discussion: evolving graphs, Git, and Event Sourcing

A simulated world can be conceptualized as a dynamic typed attributed graph. Entities have persistent identities; relationships such as containment, ownership, location, knowledge, dependency, and social connections may be mutable and may themselves carry attributes. A containment relationship can change without modifying an entity's intrinsic identity. This makes referential consistency a central persistence concern.

Distinguish two levels:

1. A world-state graph represents entities and relationships at a particular logical instant.
2. A history or transition graph relates configurations of the complete world. A branching checkpoint history may be represented as a directed acyclic graph even if the underlying space of possible simulation transitions contains cycles.

These models do not mandate using a literal graph database. Object references, identifier-indexed data structures, relational storage, and entity-component representations can all encode graph relationships.

Git provides a useful analogy for versioned logical snapshots, stable content identifiers, parent links, branches, and restoring earlier configurations. Unchanged immutable content may potentially be shared between snapshots rather than duplicated. Stable entity identity should not be conflated with content hashes: entity identity persists as its state changes, whereas a content hash identifies a particular representation/version. Simulation branches are not necessarily meaningfully mergeable as source-code branches are; merging independent histories would require domain-specific semantics and consistency rules.

Recorded commands and event sourcing are also distinct. Commands describe requested actions, while events describe accepted domain changes or outcomes. A hybrid system could use periodic checkpoints and replay between them, provided the relevant event or input semantics, stochastic outcomes, versions, and external dependencies are sufficiently captured. Replay from commands re-executes behavior; replay from authoritative events reconstructs changes under an event interpretation contract. Neither automatically implies reproducibility without appropriate guarantees.

The broader discussion drew connections to contract versioning, persistent data structures, and cognitive decomposition. A large world state is difficult to reason about as an undifferentiated whole; well-chosen boundaries, invariants, and composable abstractions make local reasoning practical. Game states can include discrete and continuous variables, constraints, and changing structures; describing such a state space as a hybrid state space is more precise than assuming it is a smooth manifold.

## Multiparadigm design

Functional, object-oriented, and imperative techniques can be complementary at different abstraction levels. A state-transition function can have a pure externally observable contract even when its private implementation uses local mutation or imperative loops. Java functional interfaces describe a callable type, not a guarantee of purity or deep immutability.

A generic transition pipeline can compose domain transformations while preserving explicit identity and relationships in the world model. For deterministic operation, inputs must include or control every relevant dependency, and intermediate mutable state must not leak across checkpoints or independent branches. Functional composition is therefore a candidate for locally manageable and testable behavior, not a requirement to write every implementation in a purely functional style.

## Research capabilities and verification goals

A research-grade implementation could branch independent experiments from one checkpoint, compare policies under equivalent conditions, repeat trials with controlled seeds, reproduce failures, and investigate counterfactual trajectories. These possibilities are proposed applications, not verified capabilities of the historical games.

| Verification goal | Expected invariant |
|---|---|
| Snapshot round trip | Restored relevant state is equivalent to captured state |
| Continuation | Restore and continue produces the expected subsequent trajectory |
| Deterministic replay | Same initial state, controlled inputs, and versions yield equivalent results |
| Random-state restoration | Subsequent draws match uninterrupted execution |
| Scheduler restoration | Pending events retain identity, ordering, and due times |
| Branch isolation | Changes in one restored environment do not affect another |
| Identity preservation | Entity identity and relationships remain valid across restoration |
| Snapshot independence | Later updates cannot mutate an earlier checkpoint |
| Restart reproducibility | Controlled initialization yields equivalent initial configuration |
| Observation isolation | Privileged inspection and rendering do not unintentionally change state or leak information |
| Version compatibility | Incompatible checkpoints fail explicitly or undergo validated migration |

Select the equivalence standard appropriate to each experiment: logical world equivalence, observation equivalence, or exact deterministic trajectory equivalence. Canonical state hashes may be useful for detecting divergences if serialization is deterministic and excludes irrelevant host artifacts; a matching hash is not a complete behavioral proof.

## Conclusions

1. The three pinned historical repositories use shared VM-delegated persistence and restart machinery.
2. Mutable relationships, scheduled events, parser context, and execution frames are important parts of saved state, beyond immediate actor inventory or position.
3. The shared random-control and input-recording facilities provide ingredients for repeatable testing, but do not establish comprehensive historical reproducibility.
4. Administrative operations and logical time must be modeled separately; zero-turn does not imply no mutation.
5. Checkpointed state and controlled stochastic continuation are separate requirements.
6. Versioned immutable snapshots, stable entity identities, explicit continuation boundaries, and independent experimental branches warrant evaluation for a general-purpose research framework.
7. Git, record-and-replay testing, and event sourcing provide useful complementary analogies, but none alone establishes a complete persistence architecture.

## Source references

All repository links point to the pinned historical baselines in PROVENANCE.md.

- Persistence and replay handlers: [Zork I gverbs.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gverbs.zil#L33-L147), [Zork II gverbs.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gverbs.zil#L33-L147), [Zork III gverbs.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gverbs.zil#L33-L147).
- Command declarations: [Zork I gsyntax.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gsyntax.zil#L52-L77), [Zork II gsyntax.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/gsyntax.zil#L52-L77), [Zork III gsyntax.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gsyntax.zil#L52-L77).
- Main-loop clock gate: [Zork III gmain.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/gmain.zil#L151-L172) (identical blob in all three repositories).
- Scheduler representation: [Zork I gclock.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/gclock.zil) (identical blob in all three repositories).
- Specialized administrative paths: [Zork I 1actions.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1actions.zil#L1689-L1710), [dead-actor handling](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1actions.zil#L3113-L3127).
- Initialization: [Zork I 1dungeon.zil](https://github.com/historicalsource/zork1/blob/97b7b3d68c075dd9af7da499c3e9690ada3471fd/1dungeon.zil#L2637-L2661), [Zork II 2dungeon.zil](https://github.com/historicalsource/zork2/blob/3da9661098809788a99cef00f00c865c6c204f96/2dungeon.zil#L7-L31), [Zork III 3dungeon.zil](https://github.com/historicalsource/zork3/blob/3ec9ed412b5f3cafe65d83c727d07db1fe4a86a8/3dungeon.zil#L921-L960).
- Z-Machine Standard: [section 2 — numbers and random generators](https://www.inform-fiction.org/zmachine/standards/z1point1/sect02.html), [section 6 — game state](https://inform-fiction.ifarchive.org/zmachine/standards/z1point0/sect06.html), [section 7 — output streams](https://www.inform-fiction.org/zmachine/standards/z1point1/sect07.html), [section 10 — input streams](https://www.inform-fiction.org/zmachine/standards/current/sect10.html), [section 15 — operation semantics](https://www.inform-fiction.org/zmachine/standards/current/sect15.html).

**Qualification:** This is a static source comparison interpreted using the published VM specification. No historical story binaries were executed, save files decoded, interpreter-specific behavior verified, or replay experiments performed. The suggested snapshot architecture, graph analogies, Java design considerations, and verification goals are provisional research recommendations, not finalized implementation decisions.
