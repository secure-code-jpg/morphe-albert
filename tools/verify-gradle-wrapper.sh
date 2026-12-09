#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")/.."
# Published by Gradle: https://github.com/gradle/gradle-distributions/releases/tag/v9.9.3
printf '%s  %s\n' \
  '621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8' \
  'gradle/wrapper/gradle-wrapper.jar' | sha256sum --check --strict
grep -Fxq 'distributionUrl=https\://services.gradle.org/distributions/gradle-9.9.3-bin.zip' gradle/wrapper/gradle-wrapper.properties
grep -Fxq 'distributionSha256Sum=4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b' gradle/wrapper/gradle-wrapper.properties
# Reject duplicate or alternate properties that could override checked values.
test "$(grep -Ec '^distributionUrl[[:space:]]*[=:]' gradle/wrapper/gradle-wrapper.properties)" -eq 1
test "$(grep -Ec '^distributionSha256Sum[[:space:]]*[=:]' gradle/wrapper/gradle-wrapper.properties)" -eq 1
