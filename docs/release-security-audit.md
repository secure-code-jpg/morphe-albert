# Release security audit

Agent 1 established tag-driven signed releases and verified public bytes before a non-force metadata push. Agent 5's catalogue/bundle validator was already integrated by PR #8: keep the published catalogue check, validator fixtures, generated catalogue/bundle validation, and official Morphe Patcher signature verification. This change closes gaps in preflight key pairing, repeated release ordering, stale completion receipt handling and final metadata validation.

## Results

| Test | Result |
|---|---|
| Valid ephemeral Ed25519 pair | PASS (OpenSSL) |
| Missing/blank/malformed/wrong-length secret; different valid private key | PASS (rejected) |
| Missing/malformed public key | PASS (rejected) |
| Duplicate, newer, stale metadata and invalid version | PASS (rejected) |
| Publication success and failure injection (19 scenarios across local batches) | PASS (mock GitHub/curl/git; real script and jq/cmp) |
| Concurrent newer/duplicate release after draft upload | PASS (mock API; no promotion) |
| Failed draft upload/download, mismatched draft, failed edit, failed public download, mismatched public bytes, wrong asset size, draft state, failed release view | PASS (no completion receipt; local metadata unchanged) |
| Real concurrent non-force push to disposable bare Git repository | PASS (stale push rejected, both newer files preserved) |
| Invalid final metadata version/key/URL/timestamp or multiple JSON documents | PASS (rejected) |
| Official Morphe signing with real project credentials, actual GitHub API concurrency and failed production publication | NOT RUN |
| End-to-end signed release/metadata recovery in disposable GitHub repository | NOT RUN |

The publication tests use command doubles, not GitHub. The local Git race uses actual Git. No production key, tag, release, secret, or metadata was created or altered. No assertion of atomicity across GitHub Releases and Git refs: failures can leave an orphan release while metadata remains old. External writers or release deletion/replacement after verification cannot be fully excluded by a workflow; restrict write/tag permissions and enable immutable releases. Branch protection should prevent history rewrites. A tag on an older commit can select older workflow code, so maintainers must tag reviewed current release-security code. The Gradle build still runs reviewed tagged source with the existing workflow token permissions; a future isolated publish job could further reduce privileges.

Both test suites run before signing, and release metadata must pass both the tagged policy and the current main catalogue validator before the single non-force push. The official Morphe signature verifier remains authoritative; preflight does not implement a substitute bundle signature format.
