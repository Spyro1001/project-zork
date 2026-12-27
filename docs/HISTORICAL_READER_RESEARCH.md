# Historical ZIL/MDL reader research

**F-012 / S-012 / Task 4f.4a — 2026-12-26**

Research record, not an approved parser design. The goal is to establish historical
reader syntax for a non-executing, source-preserving structural importer. No
historical toolchain was built or executed for this investigation.

## 1. Historical toolchain and evidence trail

- [The Obsessively Complete Infocom Catalog — ZIL section](https://eblong.com/infocom/#zil):
  Andrew Plotkin's catalog identifies surviving early ZILCH compiler and ZAP
  assembler sources, predominantly from 1979–1980 and no later than early 1981.
- [PDP-10/zil archive](https://github.com/PDP-10/zil/tree/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593):
  inspected at commit `140c1a6901b166e5e2cd066c30b7d4e6e7cfa593`.
  The original archival collection is [PDP-10/its-vault](https://github.com/PDP-10/its-vault),
  in the `twenex/zork` directory.
- [ZILCH source, zork.z/zilch.mud.188, lines 1298–1335](https://github.com/PDP-10/zil/blob/140c1a6901b166e5e2cd066c30b7d4e6e7cfa593/zork.z/zilch.mud.188#L1298-L1335)
  (blob `0be0b2a13e5dcd33da67cce280fcc6e94531f4b1`):
  identifies itself as ZIL Debugging Compiler 4.5. The entry point opens a
  ZIL input channel and invokes MDL `LOAD` on that channel. This is direct
  implementation evidence of delegation to the host MDL reader rather than
  a separate ZIL tokenizer at that entry point.
- [Roman Bartke's ZILCH How-to](https://github.com/ZoBoRf/ZILCH-How-to):
  a reconstruction using Muddle and an emulated ITS environment. Useful as
  evidence that the archival compiler can be investigated in a restored
  environment, but not proof of the original production build configuration.
- [PDP-10/muddle archive](https://github.com/PDP-10/muddle/tree/5d58427873da17c3301aa8a96cc379195455be5d):
  the archive's README describes its `<mdl.int>` directory as TOPS-20 Muddle
  from around 1981. It also includes older ITS material, other variants, and
  a separate compiler archive. The inspected interpreter revision is pinned
  here; it is not an asserted historical dependency of our specific source corpus.

The recovery of the early compiler and native reader is distinct from recovery
of the precise release-era Infocom production toolchain. Neither the compiler
revision nor the active reader configuration for the pinned game source
revisions has been established.

## 2. Native MDL reader: direct implementation evidence

Primary source:
[reader.mid.357](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357) (archive commit above;
blob `b813edbf695efe79a4ebf653b800c13e9d7dc923`). Its header credits C. Reeve
and December 1970, which is an authorship reference, not the date of this
specific archived revision. The inspected `.353`, `.355`, `.356` and
`.357` versions have identical hash-handling blocks.

| Source location | Finding |
| --- | --- |
| [LOAD, lines 69–126](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L69-L126) | The load loop invokes `READ`, checks its EOF sentinel, evaluates the resulting object, and repeats. Our importer deliberately does not evaluate. |
| [Reader dispatch, lines 535–590](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L535-L590) | Characters are dispatched by class; whitespace returns to scanning; the special hash class dispatches to `SPECTY`. |
| [Character table, lines 1840–1868](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L1840-L1868) | The default reader treats hash as a distinct structural delimiter, not as an ordinary atom character. |
| [Atom assembly, lines 678–711](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L678-L711) | Atom scanning stops on a structural delimiter, allowing the next object's opening delimiter to immediately follow the type name. |
| [SPECTY, lines 964–989](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L964-L989) | Reads the type designator using `NIREAD`, distinguishes a numeric (`FIX`) result, then checks for template syntax. On the ordinary path it reads a complete operand with `IREAD1` and invokes `CHTYPE` with the operand and type. |
| [RDTMPL, lines 993–1003](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L993-L1003) | A brace-delimited template takes a separate path that obtains the constructor and applies it. |
| [BYTIN, lines 1005–1017](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L1005-L1017) | A numeric type designator takes another path: it expects a brace-delimited byte string and constructs it through `CBYTES`. This is not ordinary atom-based typing or numeric radix syntax. |
| [CHTYPE, main.mid.352, lines 1378–1407](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/main.mid.352#L1378-L1407) | The type argument must be an atom on the ordinary path; the runtime resolves the type and checks storage compatibility. |
| [CHTYPE errors and NEWTYPE, lines 1446–1507](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/main.mid.352#L1446-L1507) | Invalid type names and incompatible storage types are runtime errors; new type names may be registered by MDL. |

The reader is not simply a pure syntactic parser: it supports reader
configuration and executable reader macros (see
[READ-TABLE](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L1286-L1320) and
[MACCAL](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/%3Cmdl.int%3E/reader.mid.357#L940-L960)). These are historical contextual variations,
not features required by the structural importer.

A different platform artifact,
[sumex/reader.mcr264, lines 717–753](https://github.com/PDP-10/muddle/blob/5d58427873da17c3301aa8a96cc379195455be5d/sumex/reader.mcr264#L717-L753),
also has the ordinary type-change and template paths, but its inspected
hash-dispatch block does not have the numeric branch seen in `.357`.
Do not treat all MDL versions as having an identical reader grammar.

## 3. Ordinary typed-object syntax

The following pseudocode describes the ordinary branch of the historical
reader; it is not an implementation proposal or an executable MDL example.

```text
on HASH:
    designator = read one object
    if designator is FIX:
        dispatch to numeric byte-string branch
    if next significant character opens a template:
        dispatch to template branch
    operand = read one complete object
    return CHTYPE(operand, designator)
```

The reader consumes the hash plus the type designator plus the operand,
producing one object. It is neither a generic unary prefix of the type name
alone nor two unrelated sibling expressions. The designator is initially read
as an object; the ordinary runtime type-change path requires an atom. Reading
another complete object for the operand permits recursive reader constructs;
that does not imply every combination is semantically valid.

The default dispatch skips whitespace after the hash; the atom scanner
recognizes structural separators and can stop before the opening delimiter of
an operand. Thus, ordinary spaces, tabs and line breaks between the hash and
the type name are supported by the dispatch path. Whitespace between type and
operand is also supported. No whitespace is necessary where a structural
delimiter already establishes the boundary. This is a static source finding,
not a result of an emulator experiment. Reader comments, escapes, alternative
read tables and exceptional termination need separate analysis.

Independently authored examples for structural investigation:

| Example | Expected structural interpretation |
| --- | --- |
| `#BYTE 42` | One typed object: atom designator BYTE, integer operand 42. |
| `# BYTE 42` | Same structure with a separator after the hash. |
| `#DECL ((N) FIX)` | One typed object: DECL designator and a complete list operand. |
| `#DECL((N) FIX)` | Same structural boundary, no space before the opening parenthesis. |
| `#BYTE42` | One atom designator BYTE42; the digits are not a separate operand. A complete typed object still needs an operand. |
| `#OUTER #INNER 42` | A candidate nested typed-object structure; actual runtime validity depends on the type definitions. |

These are synthetic syntax illustrations only; no source-corpus literals
or game content have been reproduced.

## 4. Documentation corroboration and dialect limits

- [The MDL Programming Language, chapter 6, Data Types](https://mdl-language.readthedocs.io/en/latest/06-data-types/):
  section 6.3.4 explains hash notation in terms of READ and CHTYPE, and
  identifies the distinct template behavior.
- [Chapter 11, Input/Output](https://mdl-language.readthedocs.io/en/latest/11-input-output/):
  documents READ and LOAD. LOAD reads and evaluates, unlike the importer.
- [Chapter 14, Data-type Declarations](https://mdl-language.readthedocs.io/en/latest/14-data-type-declarations/):
  defines DECL as a type with LIST primitive representation; historical
  declaration syntax is consistent with the ordinary typed-object path.
- [ZILF Reference Guide, BYTE, PDF pages 32–33](https://intfiction.org/uploads/short-url/2u4wDLwDeoTipwcxo31XQdtxdLn.pdf#page=32):
  documents BYTE as a ZIL type and describes hash-typed numeric values
  equivalently to a CHTYPE operation. This is modern corroboration, not proof
  of precisely which runtime definitions Infocom used for the pinned revisions.

The reader evidence establishes typing, not that BYTE is equivalent to Java's
signed eight-bit Byte, nor that its underlying values use BCD. Do not infer
storage width, signedness, range, packed representation or compiler output
from a type spelling. The numeric-designator byte-string branch is separate
from the atom designator BYTE.

## 5. Historical occurrence reconciliation

**2026-12-26 — Task 4f.4a occurrence review.** The 18 ordered diagnostics in
the [4f.3 preserved baseline](SOURCE_VERIFICATION.md#task-4f3--initial-corpus-characterization-2026-12-26)
were independently matched to their corresponding source locations in the
pinned historical revision `97b7b3d68c075dd9af7da499c3e9690ada3471fd`.

### Evidence and method

- Re-read the committed version-1 [reviewed manifest](../src/test/resources/zil/manifest/zork1-r119-880429.json)
  and independently calculated its SHA-256:
  `63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33`, matching the original 4f.3 report.
- Retrieved only the five affected files from that exact historical Git
  revision. Independently checked US-ASCII encoding, byte lengths and SHA-256
  for all five against the reviewed manifest (total 244,692 bytes).
- Matched the baseline zero-based diagnostic offsets and one-based line/column
  coordinates to the hash markers and checked both type-designator and operand
  boundaries against the verified source text. Used a small read-only
  independent structural scan, not the importer under investigation: for
  lists, walk matching list/form delimiters with a stack and account for
  quoted strings, escapes and character literals; for integers, verify a
  complete decimal token followed by a recognized boundary. No source snippets
  or literal values are retained in this record.
- This is occurrence-level static evidence, not another complete historical
  harness run. It verifies the five affected files, not a new verification
  run over the full ten-file inventory. Original report identity is unchanged.

| Affected file | Verified bytes | Historical Git blob |
| --- | ---: | --- |
| `1actions.zil` | 131,099 | `9c0f3fc86f736f479e089d2f06747189c284eab2` |
| `gclock.zil` | 1,596 | `3bc1f0d6f339be6d5d6bf8d1341131dc32f5b2d8` |
| `gmain.zil` | 8,401 | `965fe1dce3699488ac6f6a1dde37a5082bbfaf9a` |
| `gparser.zil` | 42,915 | `65180d3784c31d9d2555553f52c385dec4d1ffe2` |
| `gverbs.zil` | 60,681 | `309103ac9f351b4d0e3abdd3ad4b24bd8a470ada` |

### Ordered occurrence disposition

All 18 hashes are immediately followed by a four-character atom designator,
and exactly one whitespace code unit separates the designator and the operand.
For each row, the hash is at the given offset; its one-code-unit span is
followed by the designator interval `[offset+1, offset+5)`. Intervals below
are zero-based UTF-16 half-open ranges. Since the verified inputs are US-ASCII,
these also coincide with byte offsets. The next significant boundary is the
first non-whitespace character after the complete operand, classified without
reproducing its contents.

| File | Hash line:column | Hash offset | Type | Operand kind | Operand interval | Next boundary |
| --- | --- | ---: | --- | --- | --- | --- |
| `1actions.zil` | 3995:3 | 125498 | `DECL` | List | `[125504, 125520)` | Form opener |
| `1actions.zil` | 4027:3 | 126570 | `DECL` | List | `[126576, 126600)` | Form opener |
| `gclock.zil` | 22:3 | 329 | `DECL` | List | `[335, 383)` | Form opener |
| `gclock.zil` | 27:3 | 489 | `DECL` | List | `[495, 572)` | Form opener |
| `gclock.zil` | 44:3 | 1013 | `DECL` | List | `[1019, 1077)` | Form opener |
| `gmain.zil` | 236:2 | 6146 | `DECL` | List | `[6152, 6217)` | Form opener |
| `gparser.zil` | 35:22 | 702 | `BYTE` | Decimal integer | `[708, 709)` | Next diagnosed hash |
| `gparser.zil` | 35:30 | 710 | `BYTE` | Decimal integer | `[716, 717)` | Form closer |
| `gparser.zil` | 37:22 | 779 | `BYTE` | Decimal integer | `[785, 786)` | Next diagnosed hash |
| `gparser.zil` | 37:30 | 787 | `BYTE` | Decimal integer | `[793, 794)` | Form closer |
| `gparser.zil` | 39:22 | 858 | `BYTE` | Decimal integer | `[864, 865)` | Next diagnosed hash |
| `gparser.zil` | 39:30 | 866 | `BYTE` | Decimal integer | `[872, 873)` | Form closer |
| `gparser.zil` | 86:26 | 2195 | `BYTE` | Decimal integer | `[2201, 2202)` | Next diagnosed hash |
| `gparser.zil` | 86:34 | 2203 | `BYTE` | Decimal integer | `[2209, 2210)` | Form closer |
| `gparser.zil` | 1249:3 | 38381 | `DECL` | List | `[38387, 38459)` | Form opener |
| `gverbs.zil` | 527:3 | 14259 | `DECL` | List | `[14265, 14308)` | Other non-whitespace |
| `gverbs.zil` | 1405:2 | 38612 | `DECL` | List | `[38618, 38665)` | Form opener |
| `gverbs.zil` | 1901:3 | 52383 | `DECL` | List | `[52389, 52434)` | Form opener |

**Finding:** All 18 diagnosed occurrences have the ordinary hash-typed-object
structural shape supported by the historical reader evidence. Specifically:

- All ten DECL operands are balanced lists containing nested compounds with
  maximum relative compound nesting of two (outer list counted as one).
  Two span physical line breaks. No nested hash, quoted string, escape or
  character literal occurred within these ten operands.
- All eight BYTE operands are single, nonnegative decimal digits. They occur
  as four consecutive pairs of typed expressions, each pair followed
  immediately by a form closer after the second integer. The type spelling
  and operand boundary must be preserved; the second hash belongs to a new
  expression, not to the first operand. No numeric literal values are recorded.
- None of the 18 occurrences uses a numeric type designator, brace template,
  interposed comment, separated hash/type designator, or nested typed
  operand. Those possibilities are not disproved by their absence here.
- This establishes one ordinary structural syntax family with two observed
  type names and two operand shapes. It does not establish the historical
  BYTE type's storage representation, range or meaning, nor semantic
  runtime validity or compilation success.

The evidence therefore supports consideration of a single general typed-object
syntax representation rather than a type-name-specific patch. The exact model,
supported grammar, error recovery, depth accounting and compatibility impact
remain subject to the 4f.4b contract review and 4f.4c design approval.

## 6. Implications and remaining work for Task 4f

The [4f.3 characterization](SOURCE_VERIFICATION.md#task-4f3--initial-corpus-characterization-2026-12-26)
recorded 18 syntax errors (DECL x10, BYTE x8) and five accepted files of ten,
with no lexical errors. The occurrence reconciliation above establishes the same ordinary typed-object
shape at all 18 reported diagnostic locations.

For subsequent review:

- Review the present lexer/token, syntax-node, parser, recovery and
  conservation contracts before approving changes.
- Consider a common source-preserving representation for hash, atom type
  designator and one recursively parsed operand. Treat any restriction to
  symbol designators as an explicit structural subset, not a complete
  reimplementation of native READ.
- Keep the exact spelling and spans of the type and payload. Retain the current
  nesting limit, deterministic diagnostics and progress/conservation guarantees.
- Preserve unknown type designators structurally where justified; do not
  implement type lookup, CHTYPE, reader macro execution, or evaluation.
  Do not assume semantic compatibility simply because syntax is accepted.
- Numeric byte-string and template variants require separate evidence of need
  and review. No commitment to support them, radix extensions or alternate
  read tables is made here.
- Cover separated and adjacent delimiters, nested operands, missing type and
  missing operand, unsupported forms, and recovery with independent synthetic
  fixtures as part of 4f.4c/4f.4d. Confirm unchanged corpus-report invariants
  during 4f.4e and 4f.5.

**Status:** Historical source inspection and documentation corroboration
recorded; occurrence-level structural reconciliation completed for all 18
baseline diagnostics. Task 4f.4a developer review is complete. The developer
subsequently approved the ordinary typed-expression subset and design in
4f.4b/4f.4c; see the [implementation and focused regression record](requirements/F-012.md#4f4d--ordinary-hash-typed-structural-expressions).
This document remains the historical evidence record; no historical compiler
execution, new corpus characterization or semantic acceptance is claimed.
