# Release process

Synop is released from `master` by a manually dispatched GitHub Actions workflow. The version lives in the `VERSION` file at the repository root; CI builds the APK, creates the `vX.Y.Z` tag and publishes the GitHub Release.

## Versioning

- `VERSION` holds the release version in `X.Y.Z` form. Releases stay in `0.x` until 1.0 is explicitly planned.
- `just bump [patch|minor|major]` (default `minor`) raises `VERSION`, moves the `[Unreleased]` changelog entries under the new version with today's date, and commits `chore: release vX.Y.Z`. A `major` bump is refused while the project is `0.x`.
- Local builds use `<VERSION>-dev` as `versionName` and `versionCode` 1000.
- Release builds use `versionName` from `VERSION` and `versionCode = 1000 + GitHub Actions run number`, so every release installs over local builds and increases monotonically.
- Tags are `vX.Y.Z` and are created by CI together with the GitHub Release.

## Local builds

```bash
just build      # ./gradlew assembleDebug
just check      # ./gradlew spotlessCheck testDebugUnitTest lintDebug
just fmt        # ./gradlew spotlessApply
just install    # build and adb install on a connected device
just version    # print VERSION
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

When all four are present, CI signs the release APK with that key. Otherwise CI falls back to the debug key and the build is test-only. Never commit a keystore or its passwords.

## Release steps

1. Make sure `master` is green in CI.
2. Bump the version and commit: `just bump` for a minor release, `just bump patch` for a fix release.
3. Push `master`: `git push origin master`.
4. Trigger the workflow on `master`: GitHub → Actions → **Release** → Run workflow, or `just release` (pushes `master`, dispatches the workflow).
5. The workflow checks formatting, tests and lint, builds the release APK, extracts the changelog section for the version, creates the tag `vX.Y.Z` and publishes the GitHub Release with `synop-<version>.apk` and `synop-<version>.apk.sha256`.
6. Install from the GitHub Release and verify the update over the previous version.

The workflow refuses to run on a branch other than `master`, refuses a `VERSION` that is not `0.x.y`, and refuses a version whose GitHub Release already exists — bump the version instead of re-running the same one.

## Update rules

- Sign every release with the same key; otherwise Android refuses to update the app.
- Keep the application ID `dev.sapphiron.weather` stable so updates install over previous versions.
- Release notes come from the matching `CHANGELOG.md` section, so keep entries user-facing.
