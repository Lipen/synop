# Synop — Android weather app. `just` covers the everyday commands; Gradle covers the rest.
set positional-arguments

[private]
default:
    @just --list

gradle := "./gradlew"

# Debug APK.
[group('build')]
build *args:
    {{ gradle }} assembleDebug {{ args }}

# Install the debug APK on a connected device (`ADB_SERIAL=… just install`).
[group('build')]
install:
    {{ gradle }} -q assembleDebug
    adb ${ADB_SERIAL:+-s "$ADB_SERIAL"} install -r app/build/outputs/apk/debug/app-debug.apk

# Apply Spotless formatting.
[group('check')]
fmt:
    {{ gradle }} -q spotlessApply

# The gate: formatting, unit tests and lint.
[group('check')]
check:
    {{ gradle }} spotlessCheck testDebugUnitTest lintDebug

# Current version from the VERSION file.
[group('release')]
version:
    @cat VERSION

# Bump VERSION (patch, minor or major; default minor), move the Unreleased
# changelog entries under the new version and commit `chore: release vX.Y.Z`.
# Push master afterwards, then trigger the Release workflow: `just release`.
[group('release')]
bump part="minor":
    #!/bin/sh
    set -eu
    [ -z "$(git status --porcelain)" ] || { echo "bump: working tree is dirty" >&2; exit 1; }
    next="$(python3 - "{{ part }}" <<'PY'
    import datetime
    import pathlib
    import re
    import sys

    part = sys.argv[1]
    if part not in {"patch", "minor", "major"}:
        sys.exit(f"bump: expected patch, minor or major, got '{part}'")

    version_file = pathlib.Path("VERSION")
    current = version_file.read_text(encoding="utf-8").strip()
    if not re.fullmatch(r"\d+\.\d+\.\d+", current):
        sys.exit(f"bump: VERSION must be X.Y.Z, got '{current}'")

    major, minor, patch = (int(x) for x in current.split("."))
    if part == "patch":
        patch += 1
    elif part == "minor":
        minor, patch = minor + 1, 0
    else:
        major, minor, patch = major + 1, 0, 0
    if major > 0:
        sys.exit(f"bump: {major}.0.0 leaves 0.x; 1.0 stays blocked until explicitly planned")
    next_version = f"{major}.{minor}.{patch}"

    changelog = pathlib.Path("CHANGELOG.md")
    text = changelog.read_text(encoding="utf-8")
    match = re.search(r"^## \[Unreleased\][^\n]*\n(.*?)(?=^## \[|\Z)", text, re.M | re.S)
    if match is None:
        sys.exit("bump: CHANGELOG.md has no ## [Unreleased] section")
    body = match.group(1)
    if "- " in body:
        date = datetime.date.today().isoformat()
        replacement = f"## [Unreleased]\n\n## [{next_version}] - {date}\n{body}"
        changelog.write_text(text[: match.start()] + replacement + text[match.end() :], encoding="utf-8")

    version_file.write_text(next_version + "\n", encoding="utf-8")
    print(next_version)
    PY
    )"
    git add VERSION CHANGELOG.md
    git commit -S -m "chore: release v$next"
    echo "bumped to $next"
    echo "next: push master, then trigger the Release workflow (just release)"

# Push master and dispatch the Release workflow on GitHub. CI runs the checks,
# builds the release APK, creates the vX.Y.Z tag and publishes the GitHub
# Release with the APK and its SHA-256 checksum.
[group('release')]
release:
    #!/bin/sh
    set -eu
    branch="$(git rev-parse --abbrev-ref HEAD)"
    [ "$branch" = "master" ] || { echo "release: run from master, got '$branch'" >&2; exit 1; }
    [ -z "$(git status --porcelain)" ] || { echo "release: working tree is dirty" >&2; exit 1; }
    git push origin master
    gh workflow run release.yml --ref master
    echo "dispatched Release workflow for v$(tr -d '[:space:]' < VERSION)"
