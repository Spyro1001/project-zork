# Offline source verification

Task 2c verifies a caller-supplied local directory against a validated
[version-1 source manifest](SOURCE_MANIFEST.md). The verifier tests agreement
with the manifest, not the historical truth of the manifest's claims. It does
not clone a repository, inspect Git metadata, establish release/serial/build
options, infer includes, parse source, or execute anything. Those are separate
responsibilities. In particular, a mutually consistent edited file and edited
manifest can pass verification; independent evidence in Tasks 2d–2e is essential.


The [Task 2d historical evidence](SOURCE_ANALYSIS.md#authoritative-raw-fingerprints)
establishes the authoritative source fingerprints from committed Git blob
bytes. A matching commit ID alone does not guarantee that a working tree
has matching physical bytes: checkout filters or line-ending conversion may
alter file content. For the historical baseline, preserve exact blob bytes
and case during external acquisition; do not normalize or repair them in
the verifier. The independent checkout-index probe documented in Task 2d
found all ten files byte-identical with automatic CRLF conversion disabled,
and all ten mismatched with it enabled. The Task 2e procedure and current
verification evidence are below.

## API and snapshot

All new types reside in `com.acf.zork.parser.source.zil.verification`.
Use the existing `SourceManifestCodec` to read an external manifest, then
supply the resulting immutable `SourceManifest` and a local directory
`Path` to a stateless `SourceVerifier`:

```java
var result = new SourceVerifier().verify(sourceRoot, manifest);
switch (result) {
    case SourceVerificationResult.Success success -> {
        VerifiedSource source = success.source();
        VerifiedSourceFile file = source.entryPoint();
        var lexical = new Lexer().lex(file.path(), file.text());
        var parsed = new Parser().parse(lexical);
        // Interpret lexical and syntax diagnostics separately.
    }
    case SourceVerificationResult.Failure failure ->
        failure.failures().forEach(System.err::println);
}
```

The result is a sealed interface. `Success` requires a complete
`VerifiedSource`; `Failure` contains a nonempty immutable list of findings
and exposes no partial source inventory. `VerifiedSource` and
`VerifiedSourceFile` are immutable final value-equality classes whose constructors
are package-private. The inventory retains the original manifest and a
defensive copy of the complete ordered files; the entries must match the
manifest exactly, with no missing, additional, reordered or duplicate entries.
`files()` follows the manifest's natural path order, **not** compilation order.
`file(SourcePath)` uses exact value identity and returns an optional;
`entryPoint()` returns the declared member. Each file exposes its original
entry, relative path and immutable decoded text. No raw byte arrays, local
paths, timestamps, filesystem handles, host data or mutable collection views
are retained. The values are independent of later changes to the source directory.
String representations of the verified values do not include decoded text.

Downstream consumers must use these in-memory strings rather than reopen
source files. Verification is neither lexical/structural acceptance nor
semantic validation.

## Verification sequence and filesystem policy

1. Require non-null caller inputs; validate and anchor the root directory.
2. Check the aggregate acquisition budget before opening manifest files.
3. For each entry in canonical order, check its declared size limit, resolve
   exact-case components, require physical containment and a regular file,
   acquire one bounded byte snapshot, check length, check SHA-256, check
   initial BOM policy, and strictly decode those same bytes.
4. Report the first meaningful failure at each independently verifiable path.
   Return the complete inventory only if every file passes. After a failure,
   discard any accumulated verified files but continue independent checks.
   Invalid root and aggregate budget failures prevent file acquisition.

The supplied root is converted to an absolute, lexically normalized path,
checked with no-follow attributes, and resolved to its real directory path.
The final root itself may not be a symbolic link or redirect to another
directory; enclosing directories above the supplied root may resolve normally
(e.g., a system temp directory alias). Exact-case enforcement applies to
manifest-relative components, not the caller's absolute directory spelling.

Each component is parsed as a single relative name on the root's filesystem;
unrepresentable names (including directly constructed paths with unpaired
surrogates) are rejected, never repaired. Inspect actual directory entry names
using exact Java string equality, not a case-insensitive existence query. If
no exact match exists, a case-insensitive spelling match is classified as a
case mismatch; otherwise the entry is missing. An exact match wins over any
case variant. Check no-follow attributes and require each intermediate entry to
be a directory and the terminal entry to be a regular file. Compare lexical
containment and the real resolved path against the real root; reject redirected
paths, including internal redirects, rather than following them. Open the
terminal file with `NOFOLLOW_LINKS`. There is no automatic fallback to following
links when a filesystem provider cannot honor this option.

This policy rejects symlinks even when their intended target is inside the
checkout or contains the correct bytes, including dangling links, cycles and
links in intermediate directories. Directory-as-file and non-regular file
entries (e.g., a FIFO) are rejected before byte reads. Ordinary hard links
have no distinct path-redirection semantics; they are treated as regular files
and checked by byte identity. Unrelated files and links are ignored; directory
entries are inspected only to find manifest names. No recursive discovery,
glob expansion, extension filter, host-dependent name repair, or network
client is used. Supply a **local** filesystem directory; the verifier does not
manage the underlying filesystem or its mounts.

**Threat model:** a stationary external checkout that may be incorrect,
corrupted or unexpectedly structured. This is not a security sandbox for a
hostile process changing directories or files concurrently. Portable NIO
directory enumeration, attribute checks, real-path resolution and opening a
file are distinct operations; they cannot supply an atomic cross-platform
filesystem transaction. `NOFOLLOW_LINKS` strengthens the final open but does not
eliminate intermediate path races. Hard links, mounts, and platform-specific
filesystem behavior are likewise not an attestation of physical storage
ownership. Supported paths must be representable as exact observed directory
entry names. Do not mutate the checkout during acquisition; concurrent reuse
means independent calls on stationary inputs, not concurrent modification.
No protection claim is made for arbitrary custom providers or actively hostile
filesystem changes.

## Length, digest and acquisition ceilings

| Limit | Value |
| --- | ---: |
| Individual declared source byte length | 16 MiB (16,777,216) |
| Aggregate eligible declared source byte lengths | 128 MiB (134,217,728) |
| Manifest inventory | Existing 10,000-entry ceiling |

These fixed importer safety limits do not change the manifest format or its
nonnegative signed-long length field. An individually oversized entry is
reported without accessing that path and is excluded from the eligible
aggregate sum. Preflight subtracts eligible lengths from the remaining budget,
so even multiple `Long.MAX_VALUE` claims cannot overflow; if eligible lengths
exceed the aggregate ceiling, reject the whole inventory before file reads.
Exactly-at-limit claims are allowed. This budget limits acquired bytes, not
total JVM heap usage (decoded strings, temporary buffers, metadata and
concurrent invocations have their own memory costs).

Acquire at most expected length plus **one** byte per eligible file, using
one stream, without using filesystem-reported lengths as evidence. For a
short read record the exact acquired count; for an extension report only the
observed lower bound, e.g. `Expected 3 bytes; acquired at least 4`. Do not
read an arbitrarily large extension to compute its total length. Thus the
aggregate bound on acquired bytes is 128 MiB plus at most one probe byte per
eligible entry. Numeric conversion is checked only after the per-file bound.
Read/close failures cannot certify the file.

For exact-length bytes, calculate JDK SHA-256 with a new invocation-local
`MessageDigest`, render lowercase hexadecimal and compare to the existing
`Sha256Digest` value. A digest mismatch reports expected and observed hashes.
Do not decode a length- or digest-mismatched file. Do not reopen files after
hashing. Discard the byte array after verification/decoding; only the immutable
decoded string and the entry survive. SHA-256 is required by Java; failure to
obtain the algorithm is an internal error, not a source finding.

## Encoding and BOM policy

The declared `StandardCharsets` constant in `ZilParseRequest` is authoritative.
Use that charset's decoder with both malformed and unmappable actions set to
`REPORT`. No platform default, fallback, replacement, Unicode normalization,
whitespace trimming, newline conversion, or final newline insertion.

The initial byte signatures are detected **after** length and digest checks.
Recognize UTF-32 signatures before the overlapping UTF-16 signatures.

| Initial signature | Disposition |
| --- | --- |
| UTF-8: EF BB BF | Reject, including when charset is UTF-8. |
| UTF-16: FE FF or FF FE | Accept only for generic `UTF-16`, where the signature chooses byte order and is consumed by the standard decoder; it remains included in the verified byte length/digest. Reject for explicit BE/LE and all other encodings. |
| UTF-32: 00 00 FE FF or FF FE 00 00 | Reject for every allowed charset; UTF-32 is unsupported. The latter overlapping prefix is classified conservatively as UTF-32, even if it could mean UTF-16LE with a leading NUL. |
| No recognized initial signature | Strictly decode with the declared charset; generic UTF-16 uses the JDK's big-endian default. |

There is no silent BOM stripping. Only the generic UTF-16 encoding signature
is intentionally consumed by its decoder; U+FEFF in decoded text away from
the initial signature is preserved. The byte-signature policy applies even
to ISO-8859-1/US-ASCII, where the same initial bytes might otherwise be treated
as ordinary characters. Incomplete signatures are treated according to the
strict decoder, not guessed or repaired. The valid literal U+FFFD (replacement
character) is preserved if actually encoded; the decoder never inserts one.

## Stable failure contract

`SourceVerificationFailure` is an immutable record of a stable enum code,
an optional exact manifest `SourcePath`, and nonblank deterministic detail.
The path is absent for inventory-wide failures and present for file-specific
failures. Inventory-wide failure stands alone; file-specific failures have
unique paths and are sorted by natural Java string order. Never include
absolute checkout paths, raw platform exception text, timestamps, raw source
bytes, or stack traces in verifier-produced findings. Case/missing/parent
findings identify the offending one-based component; length and digest
findings provide comparison evidence (length is exact or an observed lower
bound). Encoding details name the declared charset. A missing directory,
for example, does not also yield cascaded checksum/decoding errors.

| Code | Condition |
| --- | --- |
| `SOURCE_ROOT_NOT_FOUND` | Supplied root is absent. |
| `SOURCE_ROOT_NOT_DIRECTORY` | Root exists but is not a directory. |
| `SOURCE_ROOT_UNREADABLE` | Root attributes, real path or directory access fail. |
| `SOURCE_ROOT_SYMBOLIC_LINK` | Root is a symbolic link or redirects away from its real parent's entry. |
| `SOURCE_INVENTORY_SIZE_LIMIT` | Eligible aggregate exceeds the fixed budget. |
| `SOURCE_FILE_SIZE_LIMIT` | Individual declared length exceeds the fixed budget. |
| `SOURCE_FILE_NOT_FOUND` | Manifest component/file missing. |
| `SOURCE_PATH_CASE_MISMATCH` | Only a nonexact case variant exists. |
| `SOURCE_PATH_UNREPRESENTABLE` | Component is not valid Unicode or not exactly representable by the filesystem. |
| `SOURCE_PATH_ESCAPE` | Lexical or physical path escapes the real root. |
| `SOURCE_SYMBOLIC_LINK` | Manifest component is a symbolic link or redirected internal path. |
| `SOURCE_PARENT_NOT_DIRECTORY` | Intermediate component is not a directory. |
| `SOURCE_NOT_REGULAR_FILE` | Terminal entry is not a regular file. |
| `SOURCE_FILE_UNREADABLE` | File resolution or safe open fails. |
| `SOURCE_READ_FAILURE` | Acquired stream read or close fails. |
| `SOURCE_LENGTH_MISMATCH` | Observed length differs from manifest. |
| `SOURCE_DIGEST_MISMATCH` | Raw SHA-256 differs. |
| `SOURCE_UNEXPECTED_BOM` | Recognized but disallowed initial signature. |
| `SOURCE_DECODING_FAILURE` | Malformed or unmappable declared encoding. |

Expected environmental and integrity failures are returned as findings.
Programmer errors (e.g. null public arguments or invalid domain construction)
retain their existing exception conventions. Unexpected implementation defects
and JVM resource exhaustion are not suppressed by a blanket exception handler.

## Testing and complexity

Task 2c fixtures are synthetic and acquired from JUnit temporary directories or
bounded test-only streams. Known-answer digests were independently calculated
using Python SHA-256, including standard empty/abc/million-a vectors and raw
ASCII/line-ending fixtures. Tests isolate late stages by giving malformed
encoding and BOM fixtures matching byte hashes. Exercise every bit at every
position of a 32-byte fixture, every claimed digest digit, all truncations of
that fixture, oversized streams with exact probe-count assertions, realistic
filesystem entries, strict charset and line-ending matrices, and independent
success/error ordering. Explicit assumptions identify unavailable symlinks,
case-sensitive storage, POSIX permission enforcement, FIFO creation or a
relative root on another volume; report skips rather than silently passing.
The suite also compares relocated roots, timestamp and creation-order changes,
canonical manifest round trips, repeated and concurrent calls, and the existing
lexer/parser consuming a verified snapshot after source deletion.

Byte acquisition plus hashing/decoding is linear in bytes acquired (bounded
as above). Exact-path resolution enumerates directories per component; its
cost depends on directory width and depth, not the content of unrelated files.
Verification processes entries sequentially; immutable result construction
sorts findings and builds an exact-key lookup. No result cache, shared mutable
digest or decoder, Spring context, new third-party dependency, instrumentation
or feature flags. Historical verification is an explicitly requested test-only
integration boundary, not an engine or importer feature flag.

## Task 2e — Reproducible external source baseline

The [committed version-1 manifest](../src/test/resources/zil/manifest/zork1-r119-880429.json)
is a metadata-only golden artifact. Its canonical UTF-8/LF representation is
1,822 bytes, SHA-256
`63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33`.
It pins ten files totaling 345,199 raw bytes. The inventory and metadata were
transcribed from the independent [Task 2d evidence](SOURCE_ANALYSIS.md#authoritative-raw-fingerprints),
then serialized with the existing Java codec, separately compared to the
evidence, and read back with exact canonical byte equality. The SHA-256 of the
manifest is not a digest of the concatenated source and is not stored in the
manifest itself.

The verifier implementation used for the baseline comes from Project Zork
revision `f5dcde4cd3f980260551888dbbf0755ca0cfa1fa`, with the
`project-zork-zil-importer` contract version `1.0.0`. Task 2e changes no
production Java; record the actual Project Zork commit used for each run
separately. Preserve the separation of `ToolIdentity` / `ImportIdentity`
from source manifest identity; there is no self-referential implementation
revision or new manifest schema. Encoding US-ASCII and an empty external
definitions map are static acquisition choices, not claims about the
original compiler invocation. No source-to-story-binary equivalence is
established.

### Acquire a clean byte-preserving checkout (network access allowed)

Choose a new directory **outside** Project Zork, e.g. a sibling of the
project directory. From its parent, using Git (Git Bash on Windows is fine):

```bash
git -c core.autocrlf=false -c core.eol=lf clone --no-checkout https://github.com/historicalsource/zork1.git zork1-baseline
git -C zork1-baseline config --local core.autocrlf false
git -C zork1-baseline config --local core.eol lf
git -C zork1-baseline checkout --detach 97b7b3d68c075dd9af7da499c3e9690ada3471fd
git -C zork1-baseline rev-parse HEAD
git -C zork1-baseline rev-parse HEAD^{tree}
git -C zork1-baseline status --porcelain --untracked-files=all
git -C zork1-baseline ls-tree -r --name-only HEAD -- '*.zil'
```

Stop on any command failure. Require HEAD
`97b7b3d68c075dd9af7da499c3e9690ada3471fd`, tree
`05aa5bb5e917b1c4d38b8dd876957acfe9c9de04`, an empty status, and
the ten exact source paths in the reviewed inventory. The commands work in
PowerShell as well (quote `"HEAD^{tree}"` if needed); check `$LASTEXITCODE`
after each Git command. Prefer a fresh isolated acquisition. Do not change a working tree with
local edits or globally change Git configuration just to make the test pass.
For an otherwise clean disposable reference checkout affected by CRLF
conversion, see the controlled Windows remediation below. Repository, system and
user attributes or filters can affect the checkout even with CRLF conversion
disabled; inspect with `git check-attr -a -- <path>` and use an isolated
byte-preserving configuration if necessary.

Independently compare all ten Git blob IDs, file lengths and SHA-256 hashes
against the [reviewed evidence](SOURCE_ANALYSIS.md#authoritative-raw-fingerprints).
The raw-object procedure in that document avoids accidental text
conversion. For the working-tree comparison on Windows, from the historical
checkout:

```powershell
Get-ChildItem -File -Filter *.zil | Sort-Object Name | ForEach-Object {
    [PSCustomObject]@{
        Name = $_.Name
        Bytes = $_.Length
        SHA256 = (Get-FileHash -Algorithm SHA256 -LiteralPath $_.FullName).Hash.ToLowerInvariant()
    }
} | Format-Table -AutoSize
```

A clean Git status alone is not proof of matching physical bytes. Do not use
a text-reading PowerShell pipeline to hash raw Git objects. Do not edit,
compile, execute or normalize the archived files. The verifier checks the
external directory against the already reviewed manifest; it intentionally
does not inspect Git metadata, so record these acquisition checks separately.

### Windows checkout line-ending remediation

On 2026-12-26 the initial Task 4f.3 run rejected all ten ZIL files with
`SOURCE_LENGTH_MISMATCH`. The pinned external checkout was clean, but
`git ls-files --eol -- "*.zil"` showed `i/lf w/crlf` for all ten files.
System-level `core.autocrlf=true` had converted the working copies.
Git's normalized clean status is not evidence of byte identity.

The developer set repository-local `core.autocrlf=false`. Forcing
`checkout-index` alone did not rewrite the existing files. Removing and
restoring only the ten tracked ZIL working copies from the unchanged index
produced `i/lf w/lf` for all ten and an empty Git status. The next
characterization passed the raw-byte gate without changes to the manifest
or verifier.

Prefer a fresh no-checkout clone as above for new acquisitions, including
future Zork II and III baselines. For an existing, disposable Zork I
reference checkout, use the following PowerShell remediation **only** after
confirming the expected revision and no tracked, staged or untracked changes.
It deletes the tracked ZIL working copies and restores them from the index;
never use it where there is local work.

```powershell
$sourceRoot = "C:\historical\zork1-baseline" # substitute actual checkout
$expected = "97b7b3d68c075dd9af7da499c3e9690ada3471fd"
$head = git -C $sourceRoot rev-parse HEAD
if ($LASTEXITCODE -ne 0 -or $head -ne $expected) { throw "Wrong historical revision" }
$status = git -C $sourceRoot status --porcelain --untracked-files=all
if ($LASTEXITCODE -ne 0 -or $status) { throw "Require a clean historical checkout" }
git -C $sourceRoot config --show-origin --get core.autocrlf
git -C $sourceRoot ls-files --eol -- "*.zil"

git -C $sourceRoot config --local core.autocrlf false
if ($LASTEXITCODE -ne 0) { throw "Cannot set checkout configuration" }
git -C $sourceRoot config --local core.eol lf
if ($LASTEXITCODE -ne 0) { throw "Cannot set checkout line endings" }
$paths = @(git -C $sourceRoot ls-files -- "*.zil")
if ($LASTEXITCODE -ne 0 -or $paths.Count -ne 10) { throw "Unexpected ZIL inventory" }
# Compare listed paths with the reviewed inventory before proceeding.
$paths
```

After confirming the exact reviewed paths and absence of unexpected filters,
run the restore step in the same terminal:

```powershell
foreach ($path in $paths) {
    Remove-Item -LiteralPath (Join-Path $sourceRoot $path) -ErrorAction Stop
}
git -C $sourceRoot restore --worktree -- "*.zil"
if ($LASTEXITCODE -ne 0) { throw "Restore failed" }
git -C $sourceRoot ls-files --eol -- "*.zil"
git -C $sourceRoot rev-parse HEAD
git -C $sourceRoot status --porcelain --untracked-files=all
```

If interrupted, restore the same tracked paths from the unchanged index.
Require all ten paths to show `i/lf w/lf`, the same revision and an empty
status after restoration. Repeat the independent length/SHA-256 comparison
and run the verification gate. Do not normalize source in Java, update
expected fingerprints or globally change Git configuration to accommodate
a bad checkout.

### Run the offline Maven checks

From the Project Zork directory, use Java 25 and a previously populated
Maven dependency/plugin cache; ordinary Maven dependency resolution, if
necessary, is a separate online build preparation step. Do not enable a
network fetch in the verification process itself.

```bash
mvn -o clean verify
mvn -o clean verify -P historical-source -Dzork.source.root=/absolute/path/to/zork1-baseline
```

Windows PowerShell example (replace with the actual external directory):

```powershell
mvn -o clean verify
mvn -o clean verify -P historical-source "-Dzork.source.root=C:\Development\historical\zork1-baseline"
```

The first command runs the ordinary Surefire suite, including 19 new
metadata-only and synthetic prerequisite checks; it neither reads historical
source nor needs the property. Expect 3,208 test invocations total (3,189
previous + 19 new). The second also invokes Surefire's separate
`historical-source-verification` execution in the integration-test phase,
running **142** historical test invocations with reports under
`target/historical-source-reports` (ordinary reports remain
`target/surefire-reports`). No new plugin dependency, runtime configuration,
or feature flag is required. Use the verify lifecycle without test selection
or test-skip flags; `mvn test` alone does not reach integration-test.

The historical profile requires the property and a valid directory.
An explicit request without a root must fail, not skip:

```bash
mvn -o verify -P historical-source
```

This assumes the property is not supplied by a persistent Maven/system
configuration. Missing, blank, invalid and regular-file roots are rejected;
a byte mismatch rejects the entire inventory. Check the historical report
and process exit status, not just the ordinary Surefire total. Historical
checks have no assumption-based skips. Platform-dependent skips in the
ordinary filesystem suite retain the existing Task 2c policy.

The acceptance suite independently remeasures each of the ten raw files,
compares the immutable decoded snapshot, checks relocation/repeat determinism,
and runs all 11 file mutations against each individual file in disposable
JUnit temporary directories (including LF-to-CRLF, BOM, missing/renamed,
same-length substitution, insertion/deletion, truncation, empty, whitespace
and newline changes). It requires the precise first failure code/path and
restoration acceptance. The 20 altered-length/digest claim cases do not
edit any files. The original input is measured again after the suite; test
diagnostics expose metadata, not decoded source. No historical content is
written under main/test resources, packaged, parsed or executed. All mutation
copies are disposable; test-only manifest metadata is not part of the
application JAR. Do not point the test at a checkout that is changing
concurrently. Following a successful build, inspect the packaged artifact
with the JDK's `jar tf` (PowerShell example; expect no matches):

```powershell
jar tf target/project-zork-0.1.0.jar | Select-String '\.zil$|\.z[1-8]$|zork1-r119-880429\.json$'
```

Repeat the historical directory's revision, clean status and independent
raw hash checks after verification. The application JAR must contain no
historical source, binary, temporary mutation data or test-only manifest.

### Interpret failures and review baseline changes

* Missing directory/property: correct the explicit invocation; do not skip.
* Missing file, wrong case, unexpected filesystem entries or links: obtain
  a fresh checkout and confirm revision and exact paths.
* Length or digest mismatch: compare raw Git blobs to working-tree bytes;
  inspect checkout attributes, filters, line endings and encoding. BOM and
  CRLF mutations of the historical files are rejected at the earlier length
  stage as expected. Never automatically rewrite source or expected hashes.
* A canonical manifest or evidence mismatch: review the committed golden,
  independent evidence and codec before doing anything to the checkout.

The reference model in `HistoricalBaseline.reviewedManifest()` is an explicit
regression oracle transcribed from the evidence, not an acquisition tool.
Do not generate expected values from the directory under examination.
Changes to source revision, inventory, length/hash, encoding, build definitions,
manifest bytes or importer contract require design review, independent
evidence update as appropriate, a separately constructed manifest via
`SourceManifestCodec.write`, a new reviewed manifest digest, and the full
offline acceptance suite. Keep prior manifests/evidence traceable in Git.
No automatic baseline regeneration. Importer-only changes do not change the
source manifest; record the new implementation revision separately.

### Verification evidence (2026-12-25)

The assistant compiled the unchanged Java source tooling using Java 25.0.1
and the actual Jackson 3.1.8 libraries from the earlier verified build.
The generated golden passed independent Python JSON/JSON Schema, evidence
and SHA-256 checks. All ten pinned GitHub Contents base64 responses were
materialized in an isolated temporary external directory; independent
`git hash-object`, `sha256sum` and lengths matched Task 2d, 10/10.
Using the actual codec, verifier and shared integration-check methods
(with a temporary direct Java runner, **not** the JUnit engine), two
complete runs of all 142 historical checks passed, including 110
mutation/recovery and 20 edited-claim rejection cases; original source
unchanged, all temporary source bytes removed. Metadata/canonical and
invalid-root checks also passed through the direct runner.

The external Git transport failed TLS certificate validation, so this was a
pinned-byte snapshot, **not** a full Git clone/checkout. Offline Maven 3.9.12
could not resolve the uncached Spring Boot 4.2.0 parent POM; no current Maven
or JUnit-engine run, package or actual profile lifecycle execution is claimed
for that assistant run. The production-code and main-resource boundary was
unchanged by inspection.

### Developer acceptance (2026-12-25)

At Project Zork commit `20bdd0df7de1ad7ac095e54fd2f82e0b918004b2`, the
developer successfully ran the ordinary regression build using the Java 25
Maven setup, observed the expected explicit profile failure without a root,
and ran the historical profile from the Windows command line (Maven version
reported as 3.10.3). The reported actual integration result was **142/142
passed, zero failures, errors or skips; BUILD SUCCESS** (44.214 s,
2026-12-25T23:04:40-07:00). The developer confirmed the external checkout is
at the pinned revision and remains clean following verification, and the
application JAR contains no historical source or story binaries. The profile
itself checks the ten raw lengths/digests and original snapshot preservation.
Ordinary exact invocation/skip counts and separate Git/tree transcripts were
not supplied; the expected ordinary count is 3,208, not a newly observed
count. The independent evidence and manifest golden fingerprint are unchanged.

**Task 2e is accepted and Task 2 is closed.** Task 4f can proceed to separate
design review; a successful verifier run is not historical lexer/parser
acceptance or source-to-binary correspondence.


## Task 4f — Historical corpus characterization (approved design)

**Status:** Task 4f.1 approved following read-only review at Project Zork
revision `0410ef77c8c340b7424e6a29e8b506cb655f11fe`. Task 4f.2 has implemented
the test-only harness and 82 synthetic invocations. Java 25 compilation
against real Jackson and standalone JUnit-compatible regression checks
passed 3,290/3,290 invocations in the standalone runner; the developer
subsequently verified ordinary Java 25 Maven regression and the negative
profile control. Task 4f.3 produced the first reproducible characterization
with 18 syntax diagnostics, documented below. Reconciliation (4f.4) and
final structural acceptance (4f.5) are now independently verified; see the
[final acceptance evidence](#task-4f5--final-structural-acceptance-verified-2026-12-26)
and [F-012 Task 4f](requirements/F-012.md) for the decomposition, twelve
approved design decisions, test matrix and 24 acceptance criteria.

### Execution boundary

Keep the existing Task 2e `historical-source` profile and its 142 historical
verification cases independently executable and unchanged. The separate
opt-in `historical-corpus` profile is implemented using the existing Surefire plugin in
the integration-test phase, including only `HistoricalCorpusIT`, with
`failIfNoTests=true`. Ordinary tests remain synthetic/metadata-only, with
no historical checkout prerequisite or network acquisition.

The historical execution must independently load the reviewed manifest and
verify its known SHA-256 and canonical bytes against Task 2d evidence.
Require `SourceVerifier.verify()` to yield a complete `VerifiedSource`;
reject the inventory otherwise, without invoking the lexer/parser on any
file. The runner processes exactly the ordered manifest entries using their
verified immutable decoded strings. Never reopen files downstream, normalize
source, concatenate documents, interpret includes, execute reader operations,
or extract historical game content. All original bytes remain external.
Independent pre-/post-run byte verification is permitted as an integrity
check, not as a downstream input source.

Reuse the stateless lexer and parser, independent test-only conservation
oracles and existing managed Jackson dependency. Validate full lexical
coverage, within-run token identity/ordered tree conservation on successful
parses, retained lexical evidence on failed parses, diagnostic locations
and ordering, and state isolation. Execute three sequential passes: shared
lexer/parser in canonical order, fresh instances per file in canonical order,
and shared instances in reverse order. Compare complete corresponding
lexical/parse values in memory; normalize per-file report order for the
reverse pass. A failed parse must have no certified document. The report
is characterization evidence, not a semantic or compiler validation.

### Task 4f.2 developer verification (no historical checkout)

First run the ordinary Java 25 Maven regression (expected 3,290 test
invocations, including the 82 new synthetic tests; platform-dependent
filesystem assumptions may result in skips). Then explicitly invoke
the new profile **without** the two historical input properties; this is
an expected build failure, not characterization.

PowerShell:

```powershell
.\mvnw.cmd -o clean verify
.\mvnw.cmd -o clean verify -P historical-corpus
```

Linux/Git Bash:

```bash
./mvnw -o clean verify
./mvnw -o clean verify -P historical-corpus
```

For the second command confirm a nonzero exit code, a failed (not skipped)
`HistoricalCorpusIT` prerequisite check in
`target/historical-corpus-reports/`, and absence of
`target/historical-corpus-results/corpus-report.json`. Do not provide a
historical source root until Task 4f.3. Validate the ordinary application
JAR does not include test harness classes or historical source material.
The existing historical-source profile is independent; its accepted
142-case historical evidence remains unchanged.

### Prerequisites and invocation (Tasks 4f.3–4f.5)

Use the accepted Task 2e procedure above for clean pinned external source
acquisition, independent raw fingerprints and checkout integrity. Use
Java 25, a locally available Maven wrapper distribution and previously
populated dependency/plugin cache. Any wrapper bootstrap or dependency
download must occur separately from offline verification. Confirm that
Project Zork is at the intended full Git HEAD and has a clean working tree,
and that the external checkout remains pinned, clean and byte-correct.
Record the implementation commit separately from the historical source
revision. The harness requires the caller-supplied full revision and
validates it through `GitRevision`; the format check is not an attestation
that the supplied revision matches executing code.

**PowerShell invocation** (self-contained in a new terminal; replace the
example directory with the developer's external checkout):

```powershell
$sourceRoot = "C:\historical\zork1-baseline"
if (-not (Test-Path -LiteralPath $sourceRoot -PathType Container)) { throw "Require a valid source root" }
$sourceHead = git -C $sourceRoot rev-parse HEAD
if ($LASTEXITCODE -ne 0 -or $sourceHead -ne "97b7b3d68c075dd9af7da499c3e9690ada3471fd") { throw "Wrong historical revision" }
$sourceStatus = git -C $sourceRoot status --porcelain --untracked-files=all
if ($LASTEXITCODE -ne 0 -or $sourceStatus) { throw "Require a clean historical checkout" }
$revision = git rev-parse HEAD
if ($LASTEXITCODE -ne 0) { throw "Cannot determine implementation revision" }
$status = git status --porcelain --untracked-files=all
if ($LASTEXITCODE -ne 0 -or $status) { throw "Require a clean implementation checkout" }

.\mvnw.cmd -o clean verify -P historical-corpus `
    "-Dzork.source.root=$sourceRoot" `
    "-Dzork.importer.revision=$revision"
if ($LASTEXITCODE -ne 0) { throw "Historical characterization failed" }
```

A new terminal does not inherit PowerShell variables. A missing
`$sourceRoot` produced the expected fail-closed prerequisite failure
during the attempted repeat in Task 4f.3; reinitializing all variables
corrected it.

The corresponding Linux/Git Bash invocation:

```bash
revision=$(git rev-parse HEAD) || exit 1
status=$(git status --porcelain --untracked-files=all) || exit 1
test -z "$status" || exit 1
./mvnw -o clean verify -P historical-corpus \
  -Dzork.source.root=/absolute/path/to/zork1-baseline \
  -Dzork.importer.revision="$revision"
```

Use the verify lifecycle without selection or skip flags; `mvn test` alone
does not reach integration-test. Missing, blank, invalid roots/revisions,
a missing reviewed manifest or verification failure must fail rather than
skip. `clean verify` is required for authoritative evidence so that a prior
run's artifacts cannot be confused with a current result. Check the actual
process exit status and the separate Surefire reports. After execution,
reconfirm the implementation HEAD/status, external checkout revision/status
and independent raw hashes. Verify the application JAR contains neither
historical source/story binaries nor test-only manifest/report content.

### Results and outcome classification

Surefire report directory: `target/historical-corpus-reports/`.
Corpus evidence directory: `target/historical-corpus-results/`.
Publish the completed report only once all required passes, invariants,
reproducibility checks and post-execution source integrity checks have
succeeded. A previous `corpus-report.json` is removed at the beginning
of the integration test. After all three passes and the repeated source
verification, the writer uses a sibling temporary file and atomically
moves it to `corpus-report.json`; a failed move cleans up the temporary
file and has no non-atomic fallback. Failed or incomplete executions must
not leave a current, apparently completed evidence artifact. The report writer must fail the run
on publication failure. Output a concise console summary rather than dumping
individual findings or source strings to the build log.

| Outcome | Interpretation |
| --- | --- |
| `COMPLETE_WITH_ERRORS` | Harness complete, lexical and/or structural compatibility findings present; Maven success is permitted during characterization. |
| `COMPLETE_WITHOUT_ERRORS` | Harness complete without lexical or syntax errors; still requires independent review before structural compatibility is certified. |
| Missing/invalid prerequisite, verification rejection, invariant violation, nondeterminism, unexpected exception, timeout/stack failure or publication failure | Execution failure: Maven must fail; no completed evidence report. |

The report is deterministic UTF-8/LF JSON, with explicit fields/order,
canonical manifest ordering and diagnostic ordering. Include the reviewed
manifest SHA-256, source identity, importer name/version/full implementation
revision, totals and per-file metadata (byte/decoded lengths, token and
diagnostic counts, document acceptance, EOF accounting), every diagnostic
occurrence with stage/code/severity, primary span and optional related span,
and invariant/reproducibility results. Separate counts by stage and code;
never deduplicate occurrences. Explicitly identify EOF inclusion in counts;
tree-dependent statistics are absent for a failed parse. Keep timestamps,
timings, absolute checkout paths, host/user data, unreviewed diagnostic
messages, raw source, token spellings, ASTs and creative content out of
canonical output. Any optional timing observations are separate from report
equality. Report schema version 1 counts UTF-16 units and tokens including
one EOF per file; top-level expression counts are omitted for rejected
documents. Aggregate and per-file counts are derived by stage, severity
and stage-specific code (including zeros); diagnostic array order is
occurrence order, and the containing file supplies the repository-relative
path for each span. The three-pass check and source re-verification gates
must succeed before publication. Existing diagnostic messages and JUnit
record-equality failure rendering can reveal source spelling, so shared
conservation checks and the historical runner use metadata-safe assertion
messages and do not attach unexpected exception causes. No historical inputs or reports are
committed or packaged.

Task 4f.2 was developer verified by the ordinary Java 25 Maven build and
expected failure of the missing-root profile, with no completion report.
The diagnostic distribution below is evidence for language-level triage
(4f.4), not a count of distinct bugs. A successful characterization does
not establish final corpus acceptance (4f.5).

### Preserve and independently reproduce a completed report

After the first successful run and before another `clean`, preserve the
report outside `target/` (and outside the tracked project). Use a distinct
baseline filename and confirm it does not already contain different evidence.

```powershell
$baseline = Join-Path $env:TEMP "project-zork-4f3-baseline.json"
if (Test-Path -LiteralPath $baseline) { throw "Baseline already exists; preserve it" }
Copy-Item .\target\historical-corpus-results\corpus-report.json $baseline -ErrorAction Stop
Get-FileHash -LiteralPath $baseline -Algorithm SHA256
```

Independently repeat the complete invocation with the same source and
importer identity; after a successful result, compare the raw hashes:

```powershell
$sourceRoot = "C:\historical\zork1-baseline" # substitute actual checkout
$baseline = Join-Path $env:TEMP "project-zork-4f3-baseline.json"
$secondReport = ".\target\historical-corpus-results\corpus-report.json"
$firstHash = (Get-FileHash -LiteralPath $baseline -Algorithm SHA256 -ErrorAction Stop).Hash
$secondHash = (Get-FileHash -LiteralPath $secondReport -Algorithm SHA256 -ErrorAction Stop).Hash
[PSCustomObject]@{
    BaselineSHA256 = $firstHash
    SecondSHA256 = $secondHash
    Identical = ($firstHash -eq $secondHash)
}
git -C $sourceRoot status --porcelain --untracked-files=all
git status --porcelain --untracked-files=all
```

Require exact hash equality for the same identity. Changing the importer
revision changes the report bytes by design, so compare metadata separately
when assessing a new revision. Keep the generated report externally and
record its digest and findings in versioned documentation, in accordance
with the no-generated-reports policy above.

### Task 4f.3 — Initial corpus characterization (2026-12-26)

**Identity and evidence:** The original version-1 report records Zork I
release 119, serial 880429, entry point `zork1.zil`, US-ASCII, empty
external build definitions, historical source revision
`97b7b3d68c075dd9af7da499c3e9690ada3471fd`, reviewed manifest SHA-256
`63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33`,
and importer `project-zork-zil-importer` version 1.0.0, supplied revision
`f2d262ab5eda895273b2f50d14566baafb8c6a57`.

The developer ran two independent Java 25 Maven wrapper `clean verify`
executions with the explicit `historical-corpus` profile after correcting
the checkout. Both reported **BUILD SUCCESS; HistoricalCorpusIT 1/1,
0 failures, 0 errors, 0 skips**. The first completed at
2026-12-26T11:43:32-07:00 (24.234 s); the second at
2026-12-26T11:56:23-07:00 (24.153 s). These are build durations, not
parser timings. Actual ordinary test counts/skips were not separately
supplied. Each run performed three sequential corpus passes and verified
the original source snapshot again before publishing. The developer preserved
the first report outside the build directory and uploaded the file for
review. The independently calculated SHA-256 of the 18,953-byte uploaded
report agrees with both locally reported hashes:

`9e606a1e656dcbd4d419fd262dff9dfecb8767a5c79eff16b3a4a96697ec50d7`

The exact same report bytes were reproduced across the two Maven processes.
No cross-platform corpus equality is claimed. The original JSON remains
external; neither source material nor a generated report is committed.

**Implementation provenance qualification:** The developer subsequently
identified a local POM default-goal edit omitted from the commit at the
time of the original characterization. After committing it as
`f9f8559bb8d5b727af0d657abc8f58dc6c86c580`, both checkouts were reported
clean. Review of that Git diff confirms the only change is
`clean install` to `clean verify` as the default goal; both observed
commands explicitly requested `clean verify`, so there is no intended
execution change. The original report's identity field is retained exactly
as emitted; the clean-implementation preflight was not attested for those
two original runs. The source-byte and repeatability findings remain
observations of those executions.

**Clean-head confirmation:** The developer repeated the explicit
characterization at `f9f8559bb8d5b727af0d657abc8f58dc6c86c580` after
reporting both checkouts clean. The run completed at
2026-12-26T13:03:46-07:00 (28.196 s): ordinary Surefire **3,290 run,
0 failures, 0 errors, 20 skipped** (3,270 passed), JAR packaging and Spring
Boot repackaging succeeded, and the historical profile reported
**1/1 passed, 0 failures/errors/skips; BUILD SUCCESS**. The console
confirms `COMPLETE_WITH_ERRORS`, 10 files, 5 accepted, 5 rejected and
18 diagnostics. The historical test took 1.270 s (whole test, including
verification and report generation). The new report's byte hash and
per-occurrence comparison were not supplied; do not claim exact equality
to the original report across different importer revisions. The historical
integration test passed its pre/post byte-integrity and report-publication
gates. This clean-head run corroborates the original aggregate findings;
the two earlier identical reports establish observed same-identity
reproducibility. No separate postflight Git transcript or JAR content
inspection for this third run was supplied.

**Source integrity discrepancy:** The earlier successful Task 2e Windows
run used a verified checkout, but the record does not establish the same
physical directory or acquisition state as the failing CRLF attempt.
Comparing `20bdd0df` with `f2d262ab`, the production verifier, historical
manifest, `HistoricalSourceIT`, `HistoricalSourceChecks`, and original
Maven `historical-source` profile are unchanged. The only change to
`HistoricalBaseline` is refactoring manifest byte validation into a helper
used by the corpus tests. Both profiles use the same verified-manifest and
raw-source checks; Task 2e itself rejects CRLF mutations. The differing
checkout bytes are confirmed as the 4f.3 failure cause, but the exact
earlier local acquisition history is unresolved. Do not infer that the
earlier verifier accepted CRLF bytes; no changes to the verified historical
identity or hashes are warranted.

**Report status:** `COMPLETE_WITH_ERRORS`. All ten verified files were
processed, totaling 345,199 raw bytes / UTF-16 code units, 68,114 tokens
including ten EOF tokens (68,104 excluding EOF), five accepted and five
rejected documents. There were zero lexical diagnostics, zero warnings and
18 syntax errors, all `UNSUPPORTED_SYNTAX`; all other syntax codes
(including delimiter, missing-prefix-operand and nesting-depth codes) were
zero.

| File | Raw bytes | Tokens incl. EOF | Syntax errors | Document accepted | Top-level expressions |
| --- | ---: | ---: | ---: | --- | ---: |
| `1actions.zil` | 131,099 | 23,806 | 2 | No | — |
| `1dungeon.zil` | 70,045 | 9,395 | 0 | Yes | 289 |
| `gclock.zil` | 1,596 | 477 | 3 | No | — |
| `gglobals.zil` | 7,959 | 1,411 | 0 | Yes | 35 |
| `gmacros.zil` | 3,945 | 1,217 | 0 | Yes | 24 |
| `gmain.zil` | 8,401 | 2,505 | 1 | No | — |
| `gparser.zil` | 42,915 | 11,368 | 9 | No | — |
| `gsyntax.zil` | 17,933 | 3,823 | 0 | Yes | 354 |
| `gverbs.zil` | 60,681 | 14,006 | 3 | No | — |
| `zork1.zil` | 625 | 106 | 0 | Yes | 20 |
| **Total** | **345,199** | **68,114** | **18** | **5/10** | **722 (accepted only)** |

All report checks were true: lexical coverage, token occurrence
conservation, span/diagnostic provenance, document acceptance consistency,
fresh-forward equivalence and shared-reverse equivalence. The three-pass
checks are evidence against observed invocation-state and processing-order
dependence, not a universal proof. The report omits AST-dependent counts
for rejected documents, maximum nesting depth and total node counts. Zero
diagnostics do not prove semantic or compilation correctness. In particular,
`1dungeon.zil` was structurally accepted on the first characterization;
this is not acceptance of extracted game data.

**Ordered diagnostic reconciliation:** All primary spans have length one
UTF-16 code unit and point to the hash character; 10 occurrences are
`#DECL` and 8 are `#BYTE`, classified by inspecting the exact pinned
source locations. All are syntax-stage ERROR / UNSUPPORTED_SYNTAX. The
following table preserves their canonical file and occurrence order;
offsets are zero-based and line/column coordinates are one-based.
End offsets/columns are start + 1 on the same line.

| File | Line | Column | Offset | Reader construct |
| --- | ---: | ---: | ---: | --- |
| `1actions.zil` | 3995 | 3 | 125498 | `#DECL` |
| `1actions.zil` | 4027 | 3 | 126570 | `#DECL` |
| `gclock.zil` | 22 | 3 | 329 | `#DECL` |
| `gclock.zil` | 27 | 3 | 489 | `#DECL` |
| `gclock.zil` | 44 | 3 | 1013 | `#DECL` |
| `gmain.zil` | 236 | 2 | 6146 | `#DECL` |
| `gparser.zil` | 35 | 22 | 702 | `#BYTE` |
| `gparser.zil` | 35 | 30 | 710 | `#BYTE` |
| `gparser.zil` | 37 | 22 | 779 | `#BYTE` |
| `gparser.zil` | 37 | 30 | 787 | `#BYTE` |
| `gparser.zil` | 39 | 22 | 858 | `#BYTE` |
| `gparser.zil` | 39 | 30 | 866 | `#BYTE` |
| `gparser.zil` | 86 | 26 | 2195 | `#BYTE` |
| `gparser.zil` | 86 | 34 | 2203 | `#BYTE` |
| `gparser.zil` | 1249 | 3 | 38381 | `#DECL` |
| `gverbs.zil` | 527 | 3 | 14259 | `#DECL` |
| `gverbs.zil` | 1405 | 2 | 38612 | `#DECL` |
| `gverbs.zil` | 1901 | 3 | 52383 | `#DECL` |

The report indicates one unsupported reader-syntax family rather than 18
established independent defects. Although the two observed constructs appear
to carry declarations and byte-sized data respectively, the exact reader
grammar, contextual applicability and meaning remain for 4f.4 research.
No historical source snippets or creative content are reproduced. No lexer,
parser, harness, manifest or feature-flag changes are part of this
documentation closeout. Zero errors are a target for reconciliation,
not an acceptance criterion for characterization.


### Task 4f.4e — Recharacterization (verified 2026-12-26)

The [approved ordinary typed-expression extension](requirements/F-012.md#4f4d--ordinary-hash-typed-structural-expressions)
is a structural parser change only. Complete developer Java 25 Maven
regression for 4f.4d before another historical characterization.
The source manifest and pinned historical identity, original report and its
SHA-256, tool version 1.0.0, report schema 1, report metadata-only policy,
three-pass comparisons and integrity gates are unchanged. The version-1
diagnostic-code dictionary is extensible; it now includes the two appended
syntax error codes MISSING_TYPE_DESIGNATOR and MISSING_TYPED_OPERAND.

Use the existing clean-head preflight, explicit actual implementation revision,
verified inventory, historical-corpus profile and independent repeat/postflight
procedures. Keep the 4f.3 original report immutable. Different implementation
revision and additional diagnostic dictionary keys mean a new report is not
expected to have the same bytes as the old one; same-identity repetitions
must still be byte-identical.

Compare the new report against the preserved 4f.3 evidence: ten files,
345,199 raw bytes/UTF-16 units, 68,114 tokens including ten EOF tokens,
zero lexical findings, 18 prior syntax-error occurrences across five rejected
files. With no lexer changes, per-file lexical counts and accepted-file
top-level expression counts for the five previously accepted documents should
remain unchanged. Target ten accepted documents, zero syntax/lexical errors,
no warnings, and every invariant/reproducibility gate satisfied, accounting
for all 18 original error locations and investigating any new findings.
Compare actual ordered metadata rather than merely aggregate counts. Do not
infer historical compilation, runtime semantic correctness or structural
certification from report completion.

**Observed results:** The developer verified the ordinary Java 25 Maven
regression (4f.4d) and two independent historical-corpus builds on
2026-12-26. The first historical build completed at 19:33:40-07:00
(24.888 s), with ordinary Surefire 3,542 tests run, 0 failures, 0 errors,
20 established Windows filesystem-capability skips, successful JAR and
Spring Boot packaging, and HistoricalCorpusIT 1/1 passed, 0 failures,
0 errors, 0 skips (1.054 s for the integration test, not parser-only
timing). The console reported COMPLETE_WITHOUT_ERRORS, 10 files, 10
accepted, 0 rejected, 0 diagnostics. The developer confirmed the second
historical build succeeded, both checkouts remained clean, and an ordinary
build also succeeded with the same ordinary test counts. The second
historical build's exact timing and console test counts were not supplied.

Both uploaded canonical reports identify the importer
`project-zork-zil-importer`, version 1.0.0, implementation revision
`31d6f167f6496e2fb266b247099b413b68e74b82`, report schema 1, and the
unchanged historical revision
`97b7b3d68c075dd9af7da499c3e9690ada3471fd` (release 119, serial 880429,
US-ASCII, no external build definitions). The reviewed manifest
SHA-256 remains
`63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33`.
The manifest fingerprint and all ten per-file paths, raw lengths and
SHA-256 values were independently compared against the pinned manifest.
The developer's clean-checkout attestation is not a direct assistant
inspection of the developer's filesystem.

The assistant independently compared the two uploaded metadata-only
reports: each is 12,754 bytes, UTF-8/LF with a terminal newline and no
BOM. They are byte-for-byte identical, with SHA-256:

`99c67952662e50d2351e7f2280bddca800127d0a9a2ebd454814884dfb827526`

The original 4f.3 report remains separately preserved externally, with
its 18,953-byte length, original identity qualification and SHA-256
`9e606a1e656dcbd4d419fd262dff9dfecb8767a5c79eff16b3a4a96697ec50d7`.
Neither source nor generated reports are committed.

**Per-file reconciliation:** All raw lengths, decoded UTF-16 lengths,
token counts and EOF counts match the original characterization. The
five previously accepted files retain their top-level expression counts;
the five previously rejected files now have certified structural documents.

| File | Raw bytes | Tokens incl. EOF | Original → new syntax errors | Original → new top-level expressions |
| --- | ---: | ---: | ---: | ---: |
| `1actions.zil` | 131,099 | 23,806 | 2 → 0 | — → 371 |
| `1dungeon.zil` | 70,045 | 9,395 | 0 → 0 | 289 → 289 |
| `gclock.zil` | 1,596 | 477 | 3 → 0 | — → 13 |
| `gglobals.zil` | 7,959 | 1,411 | 0 → 0 | 35 → 35 |
| `gmacros.zil` | 3,945 | 1,217 | 0 → 0 | 24 → 24 |
| `gmain.zil` | 8,401 | 2,505 | 1 → 0 | — → 20 |
| `gparser.zil` | 42,915 | 11,368 | 9 → 0 | — → 176 |
| `gsyntax.zil` | 17,933 | 3,823 | 0 → 0 | 354 → 354 |
| `gverbs.zil` | 60,681 | 14,006 | 3 → 0 | — → 245 |
| `zork1.zil` | 625 | 106 | 0 → 0 | 20 → 20 |
| **Total** | **345,199** | **68,114** | **18 → 0** | **722 (accepted subset) → 1,547** |

All ten documents are accepted with 68,104 non-EOF tokens, ten EOF
tokens, zero lexical diagnostics, zero syntax diagnostics, zero warnings
and empty diagnostic arrays. The
[historical occurrence reconciliation](HISTORICAL_READER_RESEARCH.md#5-historical-occurrence-reconciliation)
accounts for ten DECL-list and eight BYTE-decimal typed expressions;
the original locations remain traceable in the 4f.3 record. All files
containing these errors now have zero diagnostics, and no new findings
appear elsewhere. Report metadata does not provide direct old/new AST
equality or individual typed-node inspection.

Every report check is true: lexical coverage, token occurrence
conservation, span and diagnostic provenance, document acceptance,
fresh-forward equivalence and shared-reverse equivalence. Each completed
report records three execution passes; two independent runs therefore
supply six passes and exact same-identity report reproducibility.
Completion also requires the harness's repeated source verification
and integrity gates. No cross-platform report comparison is claimed.

**Disposition:** 4f.4e is verified. The subsequent 4f.5 review below records
final structural acceptance and the fresh package-isolation audit;
successful packaging alone did not establish JAR contents. The documentation
closeout records the tested implementation revision without relabeling the
reports to the later documentation revision.

### Task 4f.5 — Final structural acceptance (verified 2026-12-26)

The read-only final acceptance review used Project Zork branch head
`c7ed6ee508357bd8b9c792f06a219290a39bbeac`. The Git comparison against the
actual recharacterization implementation
`31d6f167f6496e2fb266b247099b413b68e74b82` confirmed one subsequent
documentation-only commit changing only this runbook and F-012 requirements.
The importer revision in both reports remains the tested implementation;
this closeout does not relabel the reports or claim a new parser execution.

**Evidence reviewed:** The two independently executed 4f.4e runs supply the
required repeatability evidence. The assistant re-compared the uploaded
reports byte-for-byte, independently rechecked their source identity, ordered
file paths, raw lengths and SHA-256 entries against the reviewed manifest,
and reconciled the aggregate counts against individual file metadata. Both
reports are 12,754 bytes with SHA-256
`99c67952662e50d2351e7f2280bddca800127d0a9a2ebd454814884dfb827526`.
All ten manifest entries are accepted: 345,199 raw bytes/UTF-16 units,
68,114 conserved token occurrences including ten EOF tokens, 1,547 top-level
expressions, and zero lexical/syntax diagnostics or warnings. All
report invariants and internal pass comparisons are true. The original 18
diagnostic locations are individually traceable to the 4f.3 evidence and
their dispositions in [historical reader research](HISTORICAL_READER_RESEARCH.md#5-historical-occurrence-reconciliation).
No original report or external source is changed, and the provenance
qualification for the original characterization is retained.

The developer-verified ordinary Java 25 Maven regression at the actual
implementation ran 3,542 tests: 3,522 passed, 20 established Windows
filesystem-capability skips, zero failures/errors; BUILD SUCCESS. Both
historical corpus builds succeeded, with the first reporting
HistoricalCorpusIT 1/1 passed without skips. The historical-source profile,
HistoricalSourceIT and HistoricalSourceChecks were independently compared
against the accepted Task 2e revision and are unchanged; the test-only
manifest loader refactor retains the original byte-validation path.
The prior 142/142 Task 2e results remain separately recorded, not a new
historical-source suite execution.

**Final package-isolation audit (AC-4f-H20):** The developer executed the
following PowerShell entry-name inspection against the application JAR from
the last successful clean build:

```powershell
$jarEntries = & jar tf target/project-zork-0.1.0.jar
if ($LASTEXITCODE -ne 0) { throw "JAR inspection failed" }
$jarEntries | Select-String -Pattern '\.zil$|\.mud$|\.mdl$|\.z[1-8]$|zork1-r119-880429\.json$|corpus-report\.json$|/zil/baseline/|HistoricalSourceIT|HistoricalCorpusIT|CorpusConservationChecks|BOOT-INF/classes/zil/'
```

The developer confirmed that nothing was returned (no matching entries).
Combined with the previously verified external-source integrity, clean
checkout attestations and the test-only harness configuration, this satisfies
the agreed final package-isolation check. The result is developer-reported
entry-name inspection, not direct assistant access to the local JAR or an
exhaustive byte-content attestation of every archive entry.

**Final disposition:** The [24/24 harness and parent Task 4 acceptance
criteria](requirements/F-012.md#4f5--final-structural-acceptance-developer-verified-2026-12-26)
are satisfied, including AC-4f-H20. Task 4f.5 is verified; Task 4f and Task 4
are accepted and closed. No new tests, code changes, dependencies, Maven
configuration, source acquisition or fresh JAR build are required by this
documentation closeout. Acceptance is limited to the supported syntax
contract and the reviewed pinned ten-file inventory: no general compiler
or semantic/runtime equivalence, include resolution, other release coverage
or cross-platform report equality is claimed. The remaining S-012 work starts
with deterministic supported include resolution.
