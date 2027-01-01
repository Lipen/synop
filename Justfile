# Synop — Android weather app. `just` covers the everyday commands; Gradle covers the rest.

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
bump *args:
    @./scripts/bump.py {{ args }}

# Push master and dispatch the Release workflow on GitHub. CI runs the checks,
# builds the release APK, creates the vX.Y.Z tag and publishes the GitHub
# Release with the APK and its SHA-256 checksum.
[group('release')]
release:
    @./scripts/release.sh
