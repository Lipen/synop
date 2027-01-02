# Release process

Synop is released from `master` by a manually dispatched GitHub Actions workflow. The version lives in the `VERSION` file at the repository root; CI builds the APK, creates the `vX.Y.Z` tag and publishes the GitHub Release.

## Versioning

- `VERSION` holds the release version in `X.Y.Z` form. Releases stay in `0.x` until 1.0 is explicitly planned.
- `just bump [patch|minor|major]` (default `minor`) raises `VERSION`, moves the `[Unreleased]` changelog entries under the new version with today's date, and commits `chore: release vX.Y.Z`. A `major` bump is refused while the project is `0.x`.
- Pick the bump by the change itself: `patch` for fixes and small polish without new behaviour, `minor` for new features and noticeable interface changes, `major` only when 1.0 is planned.
- `versionCode` is derived from `VERSION`: `major * 1_000_000 + minor * 10_000 + patch * 100`, plus 50 for a release build and 60 for a local `-dev` build. A local build of the same version therefore sorts just above its release, and the next patch or minor release sorts above both.
- Local builds use `<VERSION>-dev` as `versionName`; release builds use `VERSION`. Installing a local build over a release of the same version works when both are signed with the same key (export the keystore variables below so debug builds use the release signing); with the default debug key Android rejects the update with a signature mismatch and the release has to be uninstalled first.
- In-app update checks compare `versionName` with `-dev` stripped, so a local `X.Y.Z-dev` build is not offered the already-released `X.Y.Z` as an update, while a newer release `X.Y.W` (or a newer version) is offered, and its `versionCode` is higher than the local build's.
- Release tags are `vX.Y.Z`, annotated, created by CI together with the GitHub Release; they are not GPG-signed.

## First-time setup

1. Create the repository and push `master`: `gh repo create <owner>/<repo> --source=. --remote=origin --push`, then set `master` as the default branch on GitHub.
2. Create the release keystore once, outside the repository:

   ```bash
   keytool -genkeypair -v -keystore ~/.android/synop-release.jks \
     -alias synop -keyalg RSA -keysize 4096 -validity 10000
   ```

3. Add the four repository secrets listed under [Signing](#signing), for example:

   ```bash
   base64 -w0 ~/.android/synop-release.jks | gh secret set RELEASE_KEYSTORE_BASE64
   gh secret set RELEASE_KEYSTORE_PASSWORD
   gh secret set RELEASE_KEY_ALIAS --body synop
   gh secret set RELEASE_KEY_PASSWORD
   ```

   Keep the keystore and passwords safe: losing the key means future releases cannot update an installed app.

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
