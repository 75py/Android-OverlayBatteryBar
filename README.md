# Android-OverlayBatteryBar [![codebeat badge](https://codebeat.co/badges/085e14f4-4187-4497-ae2b-3ed67c42e41d)](https://codebeat.co/projects/github-com-75py-android-overlaybatterybar-main)

**Android-OverlayBatteryBar** is an Android application that displays a battery level bar at the top of the screen, overlaying other applications.

<img src="screenshot-1.png" alt="The settings and the preview at 50% battery" width="270"> <img src="screenshot-2.png" alt="The preview at 10% battery, with a red bar" width="270">

## Key Features
* **Displays a battery level bar at the top of the screen:** Allows you to visually check the battery level at all times by displaying a bar at the top of the screen.
* **Customizable bar thickness:** You can adjust the thickness of the bar according to your preference.
* **Option to show the bar on the status bar:**  You can choose to display the bar overlaid on the status bar.
* **Adjustable full level:** If you stop charging at 80%, the bar can be full at 80%.
* **Red when low:** At a level you choose or below, the bar turns red across the full width, and the brighter part shows how much is left. This is off by default.
* **Preview:** You can see how the bar looks at any battery level.
* **Automatically starts on boot:** The app automatically starts and displays the bar when the device boots.
* **Uses a foreground service:** Ensures the app continues to run even in the background by utilizing a foreground service.
* **Notification for status:** A notification is displayed while the app is running, and a tap on it opens the app, where you can turn the bar off.
* **Adapts to screen size, rounded corners, and display cutouts:** Automatically adjusts the bar's display position to fit various device screen shapes.
* **Supports Android 7.0 (API level 24) and above:** Compatible with a wide range of Android devices.

## Usage

1.  Install and launch the app.
2.  Grant the "Display over other apps" permission.
3.  Turn on "Show battery bar". On Android 13 and above, allow notifications when asked.
4.  Change the settings if you like. The preview shows how the bar looks with them, and its slider tries other battery levels.

The bar stays at the top of the screen over other apps, and comes back after a restart.

### Settings

* **Show as full:** the battery level at which the bar reaches the full width. The default is 100%.
* **Turn red when low:** at this level or below, the bar is red. Bright red is what is left, dark red is what is used. Off by default.
* **Bar thickness:** how thick the bar is.
* **Overlap the status bar:** turn this off to show the bar below the status bar.

The sliders of the two battery levels move in steps of 5%. Tap the number next to them to choose any level.

This is the bar with 80% for "Show as full" and 20% for "Turn red when low":

![The bar at different battery levels when it is full at 80% and red at 20%](limits.svg)

## Download

https://play.google.com/store/apps/details?id=com.nagopy.android.overlaybatterybar

The code builds two versions. They can be installed side by side, and each has its own settings.

| Flavor | For | Package | Difference |
| --- | --- | --- | --- |
| `play` | Google Play | `com.nagopy.android.overlaybatterybar` | Has the [age signal](#age-signal-california), which needs libraries of Google that are not open source |
| `foss` | F-Droid and [GitHub Releases](https://github.com/75py/Android-OverlayBatteryBar/releases) | `com.nagopy.android.overlaybatterybar.foss` | Only open source libraries. `scripts/check-foss-apk.sh` checks that |

The `foss` version is not published yet. [docs/fdroid-release.md](docs/fdroid-release.md) (in Japanese) has the steps.

## Acceptance tests

`acceptance/` drives the release builds of both versions on an emulator with Google Play, the way a person does:
the overlay permission, the bar over other
apps, its length at different battery levels, the red bar when the battery is low, the preview of the settings, its thickness and position, the notification, battery saver,
rotation, folding, a restart of the device or of the app, a change of the language, Japanese, the links
and the licenses. [GitHub Actions](.github/workflows/acceptance.yml) runs all of them for every pull
request and for `main`. The latest results, with a screenshot of each step, are in the
[acceptance-results](https://github.com/75py/Android-OverlayBatteryBar/tree/acceptance-results) branch.

The main tests, marked with `@OldestAndroid`, also run on Android 7.0, the oldest one that the app supports (Google Play version), and on Android 8.0 (F-Droid version), for `main` and when the tests
change ([workflow](.github/workflows/acceptance-oldest.yml),
[results](https://github.com/75py/Android-OverlayBatteryBar/tree/acceptance-results-oldest)).

[CHECKLIST.md](acceptance/CHECKLIST.md) (in Japanese) lists what the app should do and which test
checks it. The results page shows it with the results, and which screens changed since the last
passing run on `main`. A change on a screen does not fail the run.

If you change a screen or a feature, change its test and CHECKLIST.md in the same pull request. Not covered: real
devices, rounded corners and cutouts, and a real age signal response.

## Guardrails

[Guardrails](.github/workflows/guardrails.yml) checks every pull request for things that a review can miss.
It runs once a week as well, because vulnerabilities are also found in libraries that did not change.

| It fails when | What to do |
| --- | --- |
| The permissions, or the screens and services of a release build, differ from [play-release-manifest.xml](app/play-release-manifest.xml) or [foss-release-manifest.xml](app/foss-release-manifest.xml) | If that is intended, build with `./gradlew :app:assemblePlayRelease :app:assembleFossRelease`, then run `scripts/check-release-manifest.sh --update` |
| The app contains a library or a version that is not in [gradle.lockfile](app/gradle.lockfile) | If that is intended, run `./gradlew :app:dependencies --configuration playReleaseRuntimeClasspath --write-locks`, and the same with `fossReleaseRuntimeClasspath` |
| A library of the app has a [known vulnerability](https://osv.dev) | Update the library |
| Android lint finds a security problem in the code | Fix the code |
| Gradle itself, or the file that starts it, is not the one that Gradle published | Update Gradle with `./gradlew wrapper --gradle-version <version> --gradle-distribution-sha256-sum <checksum>`, and take the checksum from [the list by Gradle](https://gradle.org/release-checksums/) |
| [zizmor](https://docs.zizmor.sh/audits/) finds a risky setting in GitHub Actions or Dependabot | Fix the setting |
| The name of the branch starts with `claude/break-check-` | Do not merge it. The app is broken on purpose there, to see whether the tests notice |

Commit the updated file with the change that needs it, and say in the pull request why it changed.
The checks do not look at the tools that build the app, such as Gradle plugins.

## Tests of an update

`update/` checks what a fresh install cannot show: that nothing is lost when someone who uses the
published version updates the app. It installs the published version, sets it up the way a person does,
installs the new version over it, and looks at the settings, the overlay permission, and the bar, which
has to come back without opening the app. [GitHub Actions](.github/workflows/update.yml) runs it for
every pull request and for `main`. The results are in the
[acceptance-results-update](https://github.com/75py/Android-OverlayBatteryBar/tree/acceptance-results-update)
branch, and [CHECKLIST.md](update/CHECKLIST.md) (in Japanese) lists what should stay.

Both versions are built from source and signed with **the same test key**. The files that Google Play
delivers, and an update with the real key, are not tested here.

After a new version is published, raise `update-from` in the workflow to its tag. If you save something
new, add it to these tests and to CHECKLIST.md in the same pull request.

## Release notes

Every pull request that raises `versionCode` adds the Google Play release notes for that version,
in Japanese and English, up to 500 characters each. They are sent to Google Play with the release.

```
metadata/ja-JP/changelogs/<versionCode>.txt
metadata/en-US/changelogs/<versionCode>.txt
```

## Store listing

`metadata/<language>/` also holds the title, the descriptions and the phone screenshots of the Google Play
page, in the layout of fastlane. [store-assets/](store-assets/README.md) draws the screenshots from the code.
Change them together with the screen that they show.

## No network access

Overlay Battery Bar must not have the `INTERNET` permission, so it cannot connect to the network by itself.
Libraries can add the permission without anyone noticing, so the acceptance tests look at the permissions
of the release build and fail when it is there (`apk` in `.github/workflows/acceptance.yml`, done by
[android-acceptance](https://github.com/75py/android-acceptance)).
Only the separate test apps in `acceptance/` and `update/` have it, to fold the emulator. They are never published.

## Open source licenses

[Licensee](https://github.com/cashapp/licensee) writes the list of libraries for the license screen during the
build, so the list needs no care when a library changes. The build fails when a library brings a license that
`app/build.gradle` does not allow yet.

## Age signal (California)

The version for Google Play asks Google Play for the user's age range at launch, because California's
[Digital Age Assurance Act](https://california.public.law/codes/civil_code_section_1798.501)
requires every app developer to do so from January 1, 2027. The app behaves the same for all ages:
the answer is discarded, and is never stored or sent. Where Google Play does not report mandatory
sharing, nothing beyond that check is requested, and any failure is ignored.

- **Where:** `app/src/play/.../AgeSignal.kt`, called once from `MainActivity.kt`, and the
  `com.google.android.play:age-signals` dependency. Nothing else depends on them.
  The `foss` version has an empty function in its place.
- **Review:** whenever the target SDK is raised, at least once a year. Check the
  [regions](https://developer.android.com/distribute/age-appropriate-experiences/regional-protections)
  and the [library release notes](https://developer.android.com/google/play/age-signals/release-notes).
  Last reviewed: 2026-12-29 (library 0.0.6).
- **Remove:** if the law no longer applies, delete both files named `AgeSignal.kt`, `AgeSignalTest.kt`, the call, the dependency, and
  this section.

## License

    Copyright 2017 75py

    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

    Unless required by applicable law or agreed to in writing, software
    distributed under the License is distributed on an "AS IS" BASIS,
    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
    See the License for the specific language governing permissions and
    limitations under the License.
