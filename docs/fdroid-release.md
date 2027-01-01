# F-Droid版の公開

F-Droid版(`foss`)は、開発者自身の鍵で署名したAPKをGitHub Releasesに置き、F-Droidが同じソースからビルドしたものと中身が一致することを確かめたうえで配布する方式にします。

## リリースごとの手順

1. `app/build.gradle`の`versionCode`と`versionName`を上げ、`metadata/en-US/changelogs/<versionCode>.txt`と`metadata/ja-JP/changelogs/<versionCode>.txt`を書きます。F-Droidにも同じリリースノートが載ります。
2. mainにマージし、両方の版の受け入れ試験が合格したことを確かめます。
3. Google Playの内部テストで問題がなければ、F-Droid版を公開します。`foss-1.3.0`の形のタグとリリースを作り、`overlay-battery-bar-foss-1.3.0.apk`を添付します。

F-Droidは`foss-`で始まるタグだけを見て、新しい版を見つけます。Google Play用の`1.3.0`の形のタグは見ません。

## F-Droidへの申請(最初の1回だけ)

最初の`foss-`タグを公開した後に、[fdroiddata](https://gitlab.com/fdroid/fdroiddata)をフォークし、次の内容を`metadata/com.nagopy.android.overlaybatterybar.foss.yml`として追加して、マージリクエストを出します。`<...>`の2か所を置き換えます。

```yaml
Categories:
  - System
License: Apache-2.0
AuthorName: 75py
SourceCode: https://github.com/75py/Android-OverlayBatteryBar
IssueTracker: https://github.com/75py/Android-OverlayBatteryBar/issues

AutoName: Overlay Battery Bar

RepoType: git
Repo: https://github.com/75py/Android-OverlayBatteryBar.git
Binaries: https://github.com/75py/Android-OverlayBatteryBar/releases/download/foss-%v/overlay-battery-bar-foss-%v.apk

Builds:
  - versionName: 1.3.0
    versionCode: 6
    commit: <タグfoss-1.3.0のコミットの完全なハッシュ>
    subdir: app
    gradle:
      - foss

AllowedAPKSigningKeys: <証明書のSHA-256。小文字、コロンなし>

AutoUpdateMode: Version
UpdateCheckMode: Tags ^foss-
CurrentVersion: 1.3.0
CurrentVersionCode: 6
```

証明書のSHA-256は、公開したAPKから`apksigner verify --print-certs overlay-battery-bar-foss-1.3.0.apk`で読めます。
