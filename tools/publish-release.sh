#!/usr/bin/env bash
# Called only after the official Morphe signature and catalogue checks pass.
set -euo pipefail
root="$(cd -- "$(dirname -- "$0")/.." && pwd)"
fail() { printf 'Release publication failed: %s\n' "$*" >&2; exit 1; }
: "${RUNNER_TEMP:?}" "${GITHUB_REPOSITORY:?}" "${GITHUB_REF:?}" "${TAG:?}" "${VERSION:?}" "${ASSET:?}" "${DOWNLOAD_URL:?}"
receipt="$RUNNER_TEMP/morphe-release.json"
rm -f -- "$receipt" "$RUNNER_TEMP/morphe-published.mpp"
[[ "$TAG" == "v$VERSION" && "$GITHUB_REF" == "refs/tags/$TAG" ]] || fail 'Tag mismatch'

# Check fresh main and remote tag immediately before any publication.
git fetch origin refs/heads/main:refs/remotes/origin/main
git merge-base --is-ancestor HEAD origin/main || fail 'Tagged commit is no longer on main'
git show origin/main:morphe-signing.pub > "$RUNNER_TEMP/morphe-main.pub"
cmp morphe-signing.pub "$RUNNER_TEMP/morphe-main.pub" || fail 'Signing key on main changed'
remote_refs="$(git ls-remote --exit-code origin "$GITHUB_REF" "$GITHUB_REF^{}")"
remote_commit="$(printf '%s\n' "$remote_refs" | awk '$2 ~ /\^\{\}$/ { print $1; found=1 } END { if (!found) exit 1 }')" ||
    remote_commit="$(printf '%s\n' "$remote_refs" | awk -v ref="$GITHUB_REF" '$2 == ref {print $1}')"
[[ "$remote_commit" == "$(git rev-parse HEAD)" ]] || fail 'Release tag moved'
previous="$(git show origin/main:patches-bundle.json | jq -ers 'if length == 1 then .[0].version else error("invalid metadata") end')"
gh api --paginate "repos/$GITHUB_REPOSITORY/releases?per_page=100" --jq '.[].tag_name' > "$RUNNER_TEMP/morphe-release-tags"
python3 "$root/tools/release-security.py" versions "$VERSION" "$previous" "$RUNNER_TEMP/morphe-release-tags"

title="Albert Heijn Privacy Patches $TAG"
asset_name="$(basename -- "$ASSET")"
# Never upload to an existing release, overwrite or delete an asset.
gh release create "$TAG" "$ASSET" --draft --verify-tag --title "$title" \
    --notes 'Version-locked experimental Albert Heijn privacy patches. Selected telemetry suppression, not complete tracker or Google SDK removal.'
draft="$(mktemp -d "$RUNNER_TEMP/morphe-draft.XXXXXX")"
trap 'rm -rf -- "$draft"; rm -f -- "$receipt.tmp"' EXIT
gh release download "$TAG" --pattern "$asset_name" --dir "$draft"
cmp "$ASSET" "$draft/$asset_name"
# An external publisher can bypass Actions concurrency. Recheck before promoting
# the draft, and require exactly one release with our tag.
gh api --paginate "repos/$GITHUB_REPOSITORY/releases?per_page=100" --jq '.[].tag_name' > "$RUNNER_TEMP/morphe-release-tags"
awk -v tag="$TAG" '$0 == tag {count++; next} {print} END {if (count != 1) exit 1}' \
    "$RUNNER_TEMP/morphe-release-tags" > "$RUNNER_TEMP/morphe-other-tags"
python3 "$root/tools/release-security.py" versions "$VERSION" "$previous" "$RUNNER_TEMP/morphe-other-tags"
gh release edit "$TAG" --draft=false --latest
curl --fail --silent --show-error --location --retry 5 --retry-all-errors \
    --connect-timeout 15 --max-time 120 \
    --output "$RUNNER_TEMP/morphe-published.mpp" "$DOWNLOAD_URL"
cmp "$ASSET" "$RUNNER_TEMP/morphe-published.mpp"
gh release view "$TAG" --json tagName,name,isDraft,isPrerelease,publishedAt,assets > "$receipt.tmp"
size="$(wc -c < "$ASSET" | tr -d '[:space:]')"
jq -es --arg tag "$TAG" --arg title "$title" --arg asset "$asset_name" \
    --arg url "$DOWNLOAD_URL" --argjson size "$size" '
      length == 1 and (.[0] |
      .tagName == $tag and .name == $title and .isDraft == false and .isPrerelease == false
      and (.publishedAt | type == "string" and test("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$"))
      and ([.assets[] | select(.name == $asset)] | length == 1)
      and ([.assets[] | select(.name == $asset and .url == $url and .size == $size)] | length == 1))
    ' "$receipt.tmp" >/dev/null
# Only a fully verified publication creates a receipt for the metadata step.
mv -- "$receipt.tmp" "$receipt"
