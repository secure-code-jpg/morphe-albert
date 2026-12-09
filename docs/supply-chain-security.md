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
Newer advisories also exist, so 1.78 is not a general remediation target.

This is a declared dependency finding, not proof of resolved version or
exploitability in the Ed25519 signing path. Do not blindly override the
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

The generated gradle/verification-metadata.xml is a candidate baseline, not
independent proof of publisher authenticity. Review each entry against
independent publisher checksums/signatures where available. Commit the reviewed
file. Normal builds must run strict verification without regeneration. Never
accept checksums automatically on a failed verification or use lenient/off
mode to publish a release. Update metadata only in reviewed dependency PRs.

See https://docs.gradle.org/current/userguide/dependency_verification.html.
