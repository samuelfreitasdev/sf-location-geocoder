#!/usr/bin/env bash
# Prints the next semantic version (without the "v") derived from the Conventional Commits made since the latest
# v* tag, or nothing when no commit calls for a release.
#   feat           -> minor
#   fix, perf      -> patch
#   BREAKING CHANGE or "type!:" -> major (minor while the version is 0.x)
# A pre-release tag such as v0.1.0-beta counts as the base version: a fix after it gives 0.1.1.
set -euo pipefail

last=$(git describe --tags --abbrev=0 --match 'v[0-9]*' 2>/dev/null || true)
if [ -z "$last" ]; then
	range="HEAD"
	core="0.0.0"
else
	range="$last..HEAD"
	core="${last#v}"
	core="${core%%-*}"
fi

IFS=. read -r major minor patch <<<"$core"

log=$(git log "$range" --format='%s%n%b%n--END--')
if [ -z "$(git log "$range" --format=%H | head -1)" ]; then
	exit 0
fi

bump=""
if grep -qE '^BREAKING[ -]CHANGE' <<<"$log" || grep -qE '^[a-z]+(\([^)]+\))?!:' <<<"$log"; then
	bump=major
elif grep -qE '^feat(\([^)]+\))?:' <<<"$log"; then
	bump=minor
elif grep -qE '^(fix|perf)(\([^)]+\))?:' <<<"$log"; then
	bump=patch
fi
[ -z "$bump" ] && exit 0

# A pre-release tag is the version being built: a plain fix or feat releases it as a patch/minor on top.
if [ "$bump" = major ] && [ "$major" = 0 ]; then bump=minor; fi
case "$bump" in
	major) major=$((major + 1)); minor=0; patch=0 ;;
	minor) minor=$((minor + 1)); patch=0 ;;
	patch) patch=$((patch + 1)) ;;
esac
echo "$major.$minor.$patch"
