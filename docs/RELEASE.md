# Release process

Synop is a personal, side-loaded Android app. Releases are built from signed tags on `main`; there is no store listing and no backend.

## Versioning

- All public releases stay in `0.x` for now. Do not cut `1.0` until the core loop has been stable for several real weeks.
- Tags use `v0.<minor>.<patch>`, optionally with a pre-release suffix, for example `v0.5.0` or `v0.5.0-rc1`.
- `versionName` is derived from the tag without `v`; local builds default to `0.5.0-dev`.
- `versionCode` is `1000 + GitHub Actions run number` for tagged builds and `5` locally, so tagged releases always install over local test builds and increase monotonically.
- Keep `CHANGELOG.md` updated under `Unreleased`; move entries under the release version before tagging.

## Local builds

```bash
./gradlew assembleDebug
./gradlew spotlessCheck testDebugUnitTest lintDebug
./gradlew assembleRelease
```

APKs appear under `app/build/outputs/apk/`. Without release keystore variables, local release builds are signed with the debug key so they are installable for testing only.

## Signing secrets

Create a release keystore once and store it outside the repository. Add these GitHub repository secrets:

| Secret | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | `base64 -w0 release.jks` |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias |
| `RELEASE_KEY_PASSWORD` | Key password |

When all four are present, CI signs the release APK with that key. If they are absent, CI falls back to the debug key and the release is suitable only for testing. Never commit a keystore or its passwords.

## Tag a release

1. Ensure `main` is green in CI.
2. Update `CHANGELOG.md` and commit.
3. Tag and push:

   ```bash
   git tag -s v0.6.0 -m "Synop 0.6.0"
   git push origin v0.6.0
   ```

4. The `Release` workflow checks formatting, tests, lint and builds the release APK, then attaches `synop-<version>.apk` and its `.sha256` to the GitHub Release.
5. Install from the GitHub Release on a phone, verify the update over the previous version, and check the first launch.

## Update installation

- Every release must be signed with the same key; otherwise Android refuses to update the app.
- Keep the package id `dev.sapphiron.weather` stable; versioning describes product maturity, not the package rename.
- Release notes come from Git history (`--generate-notes`); the changelog is the curated human summary.
