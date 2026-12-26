# ZIL source manifest — version 1

The source manifest identifies the original byte inventory associated with a Task 2a
`ZilParseRequest`. It is a **claim** about source evidence until verified (Tasks 2c–2d).
The [offline source verifier](SOURCE_VERIFICATION.md) checks agreement with
these claims and supplies immutable decoded text; independent historical
evidence must establish that the claims themselves are correct.
It is not a copy of source content, an importer identity, a Git checkout attestation,
or an instruction to concatenate or execute files. A change to the importer alone
does not change the manifest. `ImportIdentity` separately associates the source request
with the importer implementation and contract version.

The authoritative reader/writer is
`com.acf.zork.parser.source.zil.manifest.SourceManifestCodec`. The
[supplementary JSON Schema](schemas/source-manifest-v1.schema.json) documents the
version-1 structure for interoperable tooling; it is not used as a runtime validator.
The [synthetic golden fixture](../src/test/resources/zil/manifest/synthetic-v1.json)
contains invented paths/metadata and illustrates exact bytes. It is not historical
evidence or an actual Zork source manifest.

## Fields

Every listed field is required, non-null and has its indicated JSON token type.
Fixed objects reject unknown and duplicate property names (including escaped aliases).

| Field | JSON token / constraints |
| --- | --- |
| `schemaVersion` | Integer, exactly 1; independent of importer SemVer, project version and historical release. |
| `source` | Object with the seven fields below, mapping to the existing `ZilParseRequest`. |
| `source.repository` | String; the Task 2a canonical absolute HTTPS repository URL. |
| `source.revision` | String; full, nonzero 40- or 64-character lowercase hexadecimal Git object ID. |
| `source.release` | Integer, 1 through 2,147,483,647. |
| `source.serial` | String of exactly six ASCII digits; preserve leading zeros. |
| `source.entryPoint` | String; exact repository-relative `SourcePath`. |
| `source.encoding` | String; one of `US-ASCII`, `ISO-8859-1`, `UTF-8`, `UTF-16`, `UTF-16BE`, `UTF-16LE` (exact canonical name; not the JSON document encoding). |
| `source.buildOptions` | Object mapping unique nonblank definition names to string values, preserving spelling/case and empty values; an empty object is valid. Arbitrary valid definition names are allowed; there is no fixed key set. |
| `files` | Array of 1–10,000 file objects. The entry point must occur exactly once, and every path must be unique. |
| `files[].path` | String; exact canonical repository-relative `SourcePath`. |
| `files[].byteLength` | Integer, 0 through 9,223,372,036,854,775,807 (signed Java `long`); original raw bytes, not characters or decoded text. |
| `files[].sha256` | String, exactly 64 lowercase ASCII hexadecimal characters, including leading zeros. All-zero digest text is structurally valid. |

`SourcePath` uses the Task 2a rules: forward slashes, no absolute paths,
backslashes, colons, NUL, empty or blank components, dot or traversal components.
Case and other valid spelling are preserved. Distinct case-sensitive paths and
duplicate digests under distinct paths are allowed. Directory existence, symlinks,
platform representability, exact case on disk, containment and digest truth are
checked by the [Task 2c verifier](SOURCE_VERIFICATION.md). No normalization or
filesystem calls occur in the manifest model or codec.
An empty file is permitted; the claimed length and digest are verified during
acquisition. The verifier has independent operational ceilings of 16 MiB per
file and 128 MiB for eligible aggregate source bytes, plus a one-byte extension
probe per eligible entry. These are not schema limits.

## Canonical bytes (project-specific profile, not RFC 8785)

* UTF-8 without BOM, valid Unicode (no unpaired UTF-16 surrogates), LF line endings,
  two spaces per indentation level, no trailing whitespace, exactly one final LF.
* Root property order: `schemaVersion`, `source`, `files`.
* Source and file-object property order: as listed above; build options are an object
  with keys ordered by Java natural string order (UTF-16 code units, case-sensitive,
  locale-independent). Empty build options are written as `{}`.
* Inventory is sorted by full path using the same natural order and defensively copied.
  This is **inventory order**, not historical compilation or include order.
* One space after each colon; commas followed by LF for nonempty objects and arrays;
  each property/element starts on its own indented line.
* Integers use ordinary base-10 integer notation without quotes, plus signs, leading
  zeros, fractional parts or exponents. Required fields are never omitted.
* Strings preserve all content; quote/backslash and the standard short JSON control
  escapes are used; other U+0000–U+001F characters use uppercase four-digit
  `\uXXXX` escapes. Other Unicode scalar values and forward slashes are written
  literally in UTF-8. No Unicode normalization.
* Exclude timestamps, local checkout paths, host, usernames, JVM/timing information,
  importer identity and self-referential manifest digests. A manifest fingerprint
  is derived from canonical bytes, separately from the manifest itself.

The reader accepts arbitrary property, build-option and file order, valid alternate
JSON escaping and insignificant JSON whitespace. It canonicalizes on write; a
committed canonical artifact can be checked by comparing its original bytes to
`write(read(bytes))`. Integer tokens are required, so `1.0` and `1e0` are not accepted
as integers even if another JSON Schema validator regards their mathematical values
as integral. JSON's valid `-0` token represents zero and is emitted as `0`.

## Validation and resource limits

`read(byte[])` requires strict UTF-8 (malformed byte sequences and BOM rejected),
one complete JSON object and no comments, trailing commas, nonstandard numbers,
unquoted keys, or coercions. Required null/missing fields, unknown fixed-object
fields, duplicate JSON keys, type mismatches, overflowing integers, unsupported
schema versions and domain invariant violations fail closed. Errors at the codec
boundary use `SourceManifestException` with a property path or JSON parser context,
preserving the cause when present. Direct record construction uses the existing
null-reference / malformed-value conventions. The codec does not recover or return
partial manifests.

| Limit | Value |
| --- | ---: |
| Input and canonical UTF-8 output | 16 MiB (16,777,216 bytes) each |
| JSON nesting | 16 levels |
| String values and property names | 65,536 UTF-16 code units |
| Numeric token | 20 characters (valid schema integers fit) |
| File inventory | 10,000 entries |

The file limit is also a model invariant. The other ceilings apply at the codec
boundary; direct domain records are independent of JSON representation. The writer
checks text validity/length and bounds encoded output before exceeding the document
ceiling. The reader additionally confirms the canonical form fits the same budget,
so no accepted input can fail to serialize solely due to expansion into canonical
format. No host-dependent limits, feature flags or Spring configuration.

The supplementary schema cannot enforce exact UTF-8 bytes, duplicate JSON keys,
numeric token spelling, UTF-16 code-unit length, Java `SourcePath` / repository
semantics, nonblank definition keys, exact entry-point membership or uniqueness by
path independent of other fields. Treat it as a structural aid, not a substitute for
the codec or the filesystem verifier. No runtime JSON Schema dependency.

## Dependency and testing

Jackson 3 is already supplied through Spring Boot's Web MVC → Jackson starter →
Spring Boot Jackson module. Declare `tools.jackson.core:jackson-databind` and
`tools.jackson.core:jackson-core` directly with Boot-managed versions because
the codec imports both API families. Core was already transitive through Databind;
this adds no new resolved runtime library. Domain records have no Jackson
annotations or dependency. The private mapper has strict
configuration, and parser/generator/pretty-printer state is invocation-local.

Task 2b unit fixtures are synthetic, including its golden bytes, and ordinary
tests do not require a checkout of historical sources or network access. Test strict reader
mutations, record invariants, exact JSON bytes, escaping, resource ceilings,
round trips, all 120 permutations of a five-file inventory, property/whitespace
metamorphic changes and concurrent isolation. Actual source hashing and decoding are implemented by Task 2c, with a separate
synthetic verification suite. Task 2d established independent historical
evidence. Task 2e adds a
[metadata-only historical golden](../src/test/resources/zil/manifest/zork1-r119-880429.json)
using this exact schema and canonical codec. See the
[explicit offline integration checks](SOURCE_VERIFICATION.md#task-2e--reproducible-external-source-baseline)
for the fingerprint, acquisition, review policy and completed acceptance evidence.
No historical source is a unit fixture. Task 2 is complete. The unchanged
reviewed manifest gated the [initial Task 4f.3 characterization](SOURCE_VERIFICATION.md#task-4f3--initial-corpus-characterization-2026-12-26);
Task 4f.4 reconciliation and Task 4f.5 final structural acceptance remain pending.
