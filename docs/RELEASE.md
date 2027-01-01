# Release process

Synop releases are built from signed tags on `main` and published to GitHub Releases.

## Versioning

- Public releases stay in `0.x` until the core loop has been stable across several releases.
- Tags use `v0.<minor>.<patch>`, optionally with a pre-release suffix: `v0.5.0`, `v0.6.0-rc1`.
- `versionName` comes from the tag without `v`; local builds default to `0.5.0-dev`.
- `versionCode` is `1000 + GitHub Actions run number` for tagged builds and `5` locally, so releases always install over local builds and increase monotonically.
- Keep `CHANGELOG.md` current under `Unreleased` and move entries under the release version before tagging.

## Local builds

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
./gradlew assembleRelease
```

APKs are written under `app/build/outputs/apk/`. Without release keystore variables, local release builds are signed with the debug key and are for testing only.

## Signing

Create a release keystore outside the repository and add four GitHub repository secrets:

| Secret | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | `base64 -w0 release.jks` |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias |
| `RELEASE_KEY_PASSWORD` | Key password |

When all four are present, CI signs the release APK with that key. Otherwise CI falls back to the debug key and marks the build as test-only. Never commit a keystore or its passwords.

## Tag a release

1. Ensure `main` is green in CI.
2. Update `CHANGELOG.md` and commit.
3. Tag and push:

   ```bash
   git tag -s v0.6.0 -m "Synop 0.6.0"
   git push origin v0.6.0
   ```

4. The `Release` workflow checks formatting, tests and lint, builds the release APK, and attaches `synop-<version>.apk` with its `.sha256` to the GitHub Release.
5. Install from the GitHub Release and verify the update over the previous version.

## Update rules

- Sign every release with the same key; otherwise Android refuses to update the app.
- Keep the application ID `dev.sapphiron.weather` stable so updates install over previous versions.
- Release notes come from Git history (`--generate-notes`); the changelog is the curated human summary.
