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
and all ten mismatched with it enabled. Task 2e supplies the full clean
external-checkout procedure and manifest acceptance/rejection demonstration.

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

All fixtures are synthetic and acquired from JUnit temporary directories or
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
or feature flags. Historical evidence is recorded in Task 2d; the
reproducible baseline and its full clean-checkout demonstration remain
Task 2e. Historical parser reconciliation is still gated.
