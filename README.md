# Android-OverlayBatteryBar [![codebeat badge](https://codebeat.co/badges/085e14f4-4187-4497-ae2b-3ed67c42e41d)](https://codebeat.co/projects/github-com-75py-android-overlaybatterybar-main)

**Android-OverlayBatteryBar** is an Android application that displays a battery level bar at the top of the screen, overlaying other applications.

<img src="screenshot-1.png" alt="The settings and the preview at 50% battery" width="270"> <img src="screenshot-2.png" alt="The preview at 10% battery, with a red bar" width="270">

## Key Features
* **Displays a battery level bar at the top of the screen:** Allows you to visually check the battery level at all times by displaying a bar at the top of the screen.
* **Customizable bar width:** You can adjust the thickness of the bar according to your preference.
* **Option to show the bar on the status bar:**  You can choose to display the bar overlaid on the status bar.
* **Adjustable battery charge limit:** You can set the battery charge limit by percentage.
* **Low battery limit:** You can set a low battery limit. The bar gets shorter down to this limit. At the limit or below, it becomes a full-width red bar, where the brighter part shows how much is left. This is off by default.
* **Automatically starts on boot:** The app automatically starts and displays the bar when the device boots.
* **Uses a foreground service:** Ensures the app continues to run even in the background by utilizing a foreground service.
* **Notification for status:** A notification is displayed while the app is running, and a tap on it opens the app, where you can turn the bar off.
* **Adapts to screen size, rounded corners, and display cutouts:** Automatically adjusts the bar's display position to fit various device screen shapes.
* **Supports Android 7.0 (API level 24) and above:** Compatible with a wide range of Android devices.

## Usage

1.  Install and launch the app.
2.  Grant the "Display over other apps" permission.
3.  Enable the battery bar using the toggle switch. On Android 13 and above, allow notifications when asked.
4.  Customize the battery bar width using the seek bar.
5.  Toggle the "Show on the status bar" option if desired.
6.  Set the battery charge limit and, if desired, the low battery limit using the number pickers.

### What the limits do

![The bar at different battery levels with a charge limit of 80% and a low battery limit of 20%](limits.svg)

* **Bar thickness:** how thick the bar is. It does not change what the bar shows.
* **Battery Charge Limit:** the level at which the bar reaches full width. If you stop charging at 80%, set it to 80. The default is 100%.
* **Low Battery Limit:** at this level or below, the whole bar is red. Bright red is what is left, dark red is what is used. The default is 0%, which turns this off.

The preview below the settings shows the bar at any battery level with your own settings.

The battery bar will now be displayed at the top of the screen, overlaying other applications. The app will automatically start on boot and continue running in the background.

## Download

https://play.google.com/store/apps/details?id=com.nagopy.android.overlaybatterybar

## Acceptance tests

`acceptance/` drives the release build on an emulator with Google Play, the way a person does:
the overlay permission, the bar over other
apps, its length at different battery levels, the red bar at the low battery limit, the preview of the settings, its thickness and position, the notification, battery saver,
rotation, folding, a restart of the device, a change of the language, Japanese, the links
and the licenses. [GitHub Actions](.github/workflows/acceptance.yml) runs all of them for every pull
request and for `main`. The latest results, with a screenshot of each step, are in the
[acceptance-results](https://github.com/75py/Android-OverlayBatteryBar/tree/acceptance-results) branch.

The main tests, marked with `@OldestAndroid`, also run on Android 8.0, for `main` and when the tests
change ([workflow](.github/workflows/acceptance-oldest.yml),
[results](https://github.com/75py/Android-OverlayBatteryBar/tree/acceptance-results-oldest)). The app also supports Android 7, but its emulator does not start on GitHub Actions.

[CHECKLIST.md](acceptance/CHECKLIST.md) (in Japanese) lists what the app should do and which test
checks it. The results page shows it with the results, and which screens changed since the last
passing run on `main`. A change on a screen does not fail the run.

If you change a screen or a feature, change its test and CHECKLIST.md in the same pull request. Not covered: real
devices, rounded corners and cutouts, and a real age signal response.

## Release notes

Every pull request that raises `versionCode` adds the Google Play release notes for that version,
in Japanese and English, up to 500 characters each. They are sent to Google Play with the release.

```
metadata/ja-JP/changelogs/<versionCode>.txt
metadata/en-US/changelogs/<versionCode>.txt
```

## No network access

Overlay Battery Bar must not have the `INTERNET` permission, so it cannot connect to the network by itself.
Libraries can add the permission without anyone noticing, so the acceptance tests run
`scripts/check-no-internet.sh` on the release build and fail when it is there.
Only the separate test app in `acceptance/` has it, to fold the emulator. That app is never published.

## Age signal (California)

This app asks Google Play for the user's age range at launch, because California's
[Digital Age Assurance Act](https://california.public.law/codes/civil_code_section_1798.501)
requires every app developer to do so from January 1, 2027. The app behaves the same for all ages:
the answer is discarded, and is never stored or sent. Where Google Play does not report mandatory
sharing, nothing beyond that check is requested, and any failure is ignored.

- **Where:** `AgeSignal.kt`, called once from `MainActivity.kt`, and the
  `com.google.android.play:age-signals` dependency. Nothing else depends on them.
- **Review:** whenever the target SDK is raised, at least once a year. Check the
  [regions](https://developer.android.com/distribute/age-appropriate-experiences/regional-protections)
  and the [library release notes](https://developer.android.com/google/play/age-signals/release-notes).
  Last reviewed: 2026-12-29 (library 0.0.6).
- **Remove:** if the law no longer applies, delete `AgeSignal.kt`, `AgeSignalTest.kt`, the call, the dependency, and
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
