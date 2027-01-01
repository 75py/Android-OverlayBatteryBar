# Overlay Battery Bar

An Android app that draws the battery level as a bar over other apps. README.md describes the features, the tests and the store files. This file holds what is easy to get wrong.

## Rules

- **No `INTERNET` permission in the published app.** This matters most, because libraries can add it without anyone noticing. Only the test app in `acceptance/` has it. If a library needs it, do without the library.
- **A change to a screen or a feature includes its acceptance test and its row in `acceptance/CHECKLIST.md`** (in Japanese). CI checks that both name the same tests.
- **A change to logic includes a unit test** that fails without the change. There is no coverage target, so do not add tests that only repeat the code.
- **The age signal changes nothing in the app.** The answer is thrown away. Do not store, send, show or branch on it. README has the reason and the place.
- **Raising `versionCode` includes release notes** in `metadata/ja-JP/changelogs/<versionCode>.txt` and `metadata/en-US/changelogs/<versionCode>.txt`, up to 500 characters each. List only what users notice, compared with the version now on Google Play, as plain `・` (Japanese) and `•` (English) bullets.
- **Screens follow Material Design** and stay simple.
- **Texts that users read are short and plain**, in Japanese and English: name the feature, then stop. No slogans, and no explanation of what the screen already shows.
- **Releases are made outside this repository.** Do not create tags or GitHub Releases, and do not add signing keys or publishing steps.
- **GitHub Actions are pinned to a commit hash**, with the version in a comment. Keep that for new ones.
- **This repository is public.** Call the maintainer 75py. Leave out other personal names, email addresses, and the names and contents of private repositories, also in commits and pull requests.

## Good to know

- The bar is a window of [OverlayViewManager](https://github.com/75py/Android-OverlayViewManager), a library by the same author. Fix window problems there, not with a workaround here.
- The pictures of the store page are drawn from the settings screen by a unit test. After a change to that screen, draw them again as `store-assets/README.md` says.
- The preview and the real bar share the code that decides length and colors. Keep it that way, so that the preview never lies.

## Check your work

JDK 17 and Android SDK 36.

Run the `./gradlew` command at the end of `.github/workflows/test.yml`. It has the unit tests, lint and the release build.

Run what fits the change. A change to documents alone needs no Gradle run. The acceptance tests need an emulator and run in CI for every pull request, so let CI run them, then read its result. When a test fails, fix the cause. Do not skip, loosen or delete the test to get green.

## Commits and pull requests

- Commit subjects are short English imperatives. Titles and bodies of pull requests are in Japanese, and so are replies to 75py.
- In the body, say what changes for users, what you checked and how, and what nobody has checked yet, such as a real device. For a changed screen, add pictures from before and after.
- Finish the work up to a pull request that is ready to read, without asking about steps that can be undone. Merging, releasing and replying to other people's issues are up to 75py.

## Code Review Rules

- **Network access.** Flag a change that can give the published app the `INTERNET` permission: the manifest, a manifest merge rule, a new or updated library, or a weaker permission check in CI. `acceptance/` may have it.
- **Tests that stop testing.** Flag a changed behavior without a change in `acceptance/`, and an assertion or a wait that was loosened so that a broken app would pass. Changes that users cannot notice need no new acceptance test.
