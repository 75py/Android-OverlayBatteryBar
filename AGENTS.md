# Overlay Battery Bar

An Android app that draws the battery level as a bar over other apps. README.md describes the features, the tests and the store files. This file holds what is easy to get wrong.

## Rules

- **No `INTERNET` permission in the published app.** This matters most, because libraries can add it without anyone noticing. Only the test apps in `acceptance/` and `update/` have it. If a library needs it, do without the library.
- **The `foss` flavor has no network permission, no ads and nothing proprietary**, such as libraries from Google Play. F-Droid builds it from this source and compares the result with the released APK, so its build must also stay reproducible. Code and libraries for Google Play belong in `app/src/play/` and `play` dependencies only.
- **A change to a screen or a feature includes its acceptance test and its row in `acceptance/CHECKLIST.md`** (in Japanese). CI checks that both name the same tests.
- **A change to the acceptance or update tests is tried on a broken app before the pull request.** Push the branch, start `break-check.yml` on it and read why each test failed. CI fails until then. A new test gets a break of its own in `breaks.json`.
- **A change to what the app keeps (settings, records, permissions, widgets, tiles) includes its test in `update/` and its row in `update/CHECKLIST.md`** (in Japanese).
- **A change to logic includes a unit test** that fails without the change. There is no coverage target, so do not add tests that only repeat the code.
- **The age signal changes nothing in the app.** The answer is thrown away. Do not store, send, show or branch on it. README has the reason and the place.
- **The records of the release builds change only on purpose.** `app/play-release-manifest.xml`, `app/foss-release-manifest.xml` and `app/gradle.lockfile` hold their permissions, components and libraries. When the Guardrails check fails, find the cause first. Update a record only if the change is intended, and name it in the pull request. Do not silence a finding to get green.
- **Raising `versionCode` includes release notes** in `metadata/ja-JP/changelogs/<versionCode>.txt` and `metadata/en-US/changelogs/<versionCode>.txt`, up to 500 characters each. List only what users notice, compared with the version now on Google Play, as plain `・` (Japanese) and `•` (English) bullets.
- **Screens follow Material Design** and stay simple.
- **Texts that users read are short and plain**, in Japanese and English: name the feature, then stop. No slogans, and no explanation of what the screen already shows.
- **Releases are made outside this repository.** Do not create tags or GitHub Releases, and do not add signing keys or publishing steps.
- **GitHub Actions are pinned to a commit hash**, with the version in a comment. Keep that for new ones.
- **The `merge-guard` check decides which pull requests need the owner.** Its rules are in `.github/merge-guard/merge_guard.py`. When it waits for the owner, leave it waiting. Do not split, rename or reshape a change to get around it.

## Good to know

- The bar is a window of [OverlayViewManager](https://github.com/75py/Android-OverlayViewManager), a library by the same author. Fix window problems there, not with a workaround here.
- The pictures of the store page are drawn from the settings screen by a unit test. After a change to that screen, draw them again as `store-assets/README.md` says.
- The preview and the real bar share the code that decides length and colors. Keep it that way, so that the preview never lies.

## Check your work

JDK 17 and Android SDK 37.

Run the `./gradlew` command at the end of `.github/workflows/test.yml`. It has the unit tests, lint and the release build.

Run what fits the change. A change to documents alone needs no Gradle run. The acceptance tests need an emulator and run in CI for every pull request, so let CI run them, then read its result. When a test fails, fix the cause. Do not skip, loosen or delete the test to get green.

## Commits and pull requests

- Commit subjects are short English imperatives. Titles and bodies of pull requests are in English.
- In the body, say what changes for users, what you checked and how, and what nobody has checked yet, such as a real device. For a changed screen, add pictures from before and after.

## Code Review Rules

- **Network access.** Flag a change that can give the published app the `INTERNET` permission: the manifest, a manifest merge rule, a new or updated library, or a weaker permission check in CI. `acceptance/` and `update/` may have it.
- **Tests that stop testing.** Flag a changed behavior without a change in `acceptance/` or `update/`, and an assertion or a wait that was loosened so that a broken app would pass. Changes that users cannot notice need no new acceptance test.
