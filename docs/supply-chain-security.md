# Supply-chain security audit

Audit date: 2026-12-09. This covers the build, not the target Android app.

- Pin GitHub actions to upstream full commit SHAs. setup-java v4 is deprecated;
  migrate to v6. Dependabot proposes updates for actions and Gradle.
- Verify Gradle wrapper JAR before executing it. Existing Gradle 9.9.3 distribution
  checksum matches the [official release](https://github.com/gradle/gradle-distributions/releases/tag/v9.9.3).
- Morphe Gradle plugin 2.1.2 adds mavenLocal and broad remote repositories.
  Remove the local override and route Morphe coordinates exclusively to GitHub
  Packages and MorpheApp JitPack coordinates to JitPack. Project-level repositories
  are forbidden. Credentials only go to GitHub Packages.
- Versions in gradle/libs.versions.toml are fixed. Smali a68ae1212f resolves to
  a68ae1212f05b36b47c7dd6c2deac2afe55a0958 in MorpheApp/smali.
  The short JitPack coordinate is retained until full-SHA artifact availability
  can be confirmed; checksum verification must cover the actual artifacts.

## Known vulnerabilities and limitations

The [Morphe plugin 2.1.2 version catalogue](https://github.com/MorpheApp/morphe-patches-gradle-plugin/blob/v2.1.2/gradle/libs.versions.toml)
declares org.bouncycastle:bcprov-jdk18on:1.77, Guava 33.5.0-jre,
Android Gradle plugin 9.1.0 and Kotlin 2.4.21. The Bouncy Castle declaration
falls in affected ranges of CVE-2024-29857 and CVE-2024-30172 (fixed in 1.78),
and CVE-2025-14813. See
[GHSA-8xfc-gm6g-vgpv](https://github.com/advisories/GHSA-8xfc-gm6g-vgpv),
[GHSA-m44j-cfrm-g8qc](https://github.com/advisories/GHSA-m44j-cfrm-g8qc),
[GHSA-574f-3g2m-x479](https://github.com/advisories/GHSA-574f-3g2m-x479).
Newer advisories also exist, including [CVE-2026-8763](https://github.com/advisories/GHSA-9pwp-9qqc-pr26) (fixed in 1.85), so 1.78 is not a general remediation target. Guava 33.5.0-jre is in the affected range of [CVE-2026-102554](https://github.com/advisories/GHSA-xxph-c9ww-hj94) (native deserialization denial of service; fix in the 33.7.2 release).

The runner-generated verification metadata includes Bouncy Castle 1.77
metadata and 1.79 JARs, and Guava 33.5.0-jre JARs. Bouncy Castle 1.79
is outside the affected range of the two 2024 advisories above, but inside
the ranges of CVE-2025-14813 and CVE-2026-8763. Artifact presence does not
establish which version is selected on each classpath or exploitability
in the Ed25519 signing path. Do not blindly override the
cryptographic provider in the settings plugin: its classpath differs from
the patch runtime classpath. Review the latest Morphe plugin/patcher releases
and test signing and verification together before upgrading. No claim that
all dependencies are vulnerability-free. Enable repository Dependabot alerts
and security updates in GitHub settings; private GitHub Packages may require
separate read-only Dependabot registry credentials. Never expose signing
credentials to update jobs.

## Verification baseline

Use a clean trusted environment with Java 21 and package-read credentials:

    bash tools/verify-gradle-wrapper.sh
    ./gradlew :patches:buildAndroid :patches:generatePatchesList --no-daemon --write-verification-metadata sha256

The committed gradle/verification-metadata.xml is the initial candidate
baseline produced by [read-only CI run 31](https://github.com/secure-code-jpg/morphe-albert/actions/runs/48274801401), not independent proof of
publisher authenticity. It contains 215 components and 373 SHA-256 artifact
checksums, including plugin and module metadata. Before merging, review each
entry against independent publisher checksums/signatures where available.
Normal build and release jobs now require this file and explicitly run
strict verification without regeneration. There are no trusted-artifact
exceptions; signature verification is not enabled for dependencies. Never
accept checksums automatically on a failed verification or use lenient/off
mode to publish a release. Update metadata only in reviewed dependency PRs.

See https://docs.gradle.org/current/userguide/dependency_verification.html.
