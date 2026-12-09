# Signed Morphe releases

This repository uses stable semantic versions (MAJOR.MINOR.PATCH), with
gradle.properties as the authoritative version. Tags trigger releases; ordinary
main pushes do not. The existing v0.1.0 asset and unsigned source metadata
remain unchanged until the first successful signed release.

## One-time maintainer setup

1. In a trusted local checkout of the merged main branch, configure GitHub
   Packages credentials as described in the official
   [Morphe template](https://github.com/MorpheApp/morphe-patches-template#-getting-development-started).
   Use a least-privilege package-read credential; do not put it in tracked
   gradle.properties.
2. Run the official key generator (with a restrictive umask):

       umask 077
       ./gradlew :patches:generateSigningKey

   This creates morphe-signing.key (private) and morphe-signing.pub (public).
   Never commit, print, paste in a PR, or upload the private key as an artifact.
   Back up the private key securely outside the checkout.
3. In Settings > Secrets and variables > Actions, create a repository secret
   MORPHE_SIGNING_KEY containing the contents of morphe-signing.key.
   Alternatively, with authenticated GitHub CLI, use standard input:

       gh secret set MORPHE_SIGNING_KEY < morphe-signing.key

4. Commit ONLY morphe-signing.pub through normal review and merge it to main.
   This is the real expected public key, not a placeholder. Remove the local
   private key after backup. The release preflight derives the public key from the private seed using
   OpenSSL (stdin only), before Gradle. The Gradle plugin checks correspondence
   too; the workflow also verifies the bundle with Morphe Patcher.
5. Restrict creation, updates and deletion of v* tags to trusted maintainers;
   enable GitHub immutable releases if available. Keep existing branch and
   workflow permissions. The workflow needs contents: write and packages: read
   (already present), and main must allow its non-force metadata commit. If main
   protection rejects that commit, use a reviewed metadata recovery PR rather
   than weakening protection. Keep the signing secret away from untrusted
   workflows; only tag reviewed main commits.

## Publishing

Bump version in gradle.properties through a PR, e.g. from 0.1.0 to 0.1.1.
After the bump and public key are merged, tag the reviewed main commit with the
matching version:

    git switch main
    git pull --ff-only
    version=$(sed -n 's/^version=//p' gradle.properties)
    git tag -a "v$version" -m "Release v$version"
    git push origin "refs/tags/v$version"

The workflow validates the tag and version, builds via Morphe's Gradle plugin,
checks the catalogue and manifest versions, and verifies the embedded
MorpheSig1 signature with the official Morphe Patcher verifier against
morphe-signing.pub. It creates a draft, downloads and byte-compares the uploaded
asset, publishes it, downloads the public asset and checks it again before
committing patches-list.json and patches-bundle.json together on main.
The metadata public_key is the actual verified public key; signature_download_url
stays empty because the signature is embedded in the MPP, not detached.

Source metadata is a generated record of the latest successful publication,
not a build version input. It can remain at the previous version while a new
version is being prepared. Never edit it to advertise an unpublished bundle.

## Failure and recovery

Missing or invalid signing configuration stops the release before publishing.
An existing draft or published release, an older version, or a mismatched tag
is rejected. There is no overwrite, asset deletion, or forced push path.

If the run fails before creating a release, correct the configuration and
rerun the same tag only if its commit is still valid. If the key file or
Gradle version must change, create a new reviewed commit and a new version/tag
rather than moving the tag. If a draft exists, inspect it manually; prefer
abandoning that version and issuing a newer one. Do not replace a published
asset. A failed public download or metadata push leaves the old metadata
untouched. If a published release needs metadata recovery, review the exact
tag, download the asset, verify its signature with the matching public key
and verify the catalogue/manifest version before submitting a metadata-only PR.
Do not roll metadata back over a newer release.

GitHub Actions concurrency serializes running release jobs, but GitHub may
replace a pending job with a newer pending job. Release ordering is rechecked
before draft creation, before promotion, and before metadata commit. Only a
verified public download creates a completion receipt. Both metadata files are
validated and committed together; a non-fast-forward push is rejected.
Publish one tag at a time and confirm completion before tagging another.
External release writers can bypass the Actions concurrency group: restrict
release/tag writes and enable immutable releases where available. GitHub release
publication and Git ref updates are distinct remote transactions, not a single
atomic transaction. A failure can leave an orphan draft or public release with
old metadata. Do not delete or overwrite it automatically.

For rotation, generate a new official keypair, review and merge the new public
key, replace the Actions secret and use a new version/tag. Morphe Manager may
require users to confirm the new key. Never replace a historic signed asset.

## Offline release-security tests

    python3 tools/test-release-security.py
    python3 tools/test-publish-release.py
    bash tools/test-validate-catalogue.sh

The first suite uses disposable Ed25519 keypairs and a real local bare Git
repository; the second injects failures into the real publication script using
local command doubles. No production secrets or live releases are used. These
fixtures are not a substitute for a signed end-to-end release in a disposable
repository with actual GitHub credentials and Morphe dependencies.

## Scope and reproducibility

The Gradle plugin currently includes a build-time manifest Timestamp and the
workflow uses hosted runners. The tag fixes the release source and version;
this is not a claim of byte-for-byte reproducible rebuilds. The published bytes
are verified against the locally signed artifact. build.yml is owned separately
and must use the Gradle version rather than a fixed artifact filename before
the next version bump.
