# 更新しても残るべきもの

公開中の版を使っている人が、新しい版に更新したときに、どうなるべきかをまとめた表です。新規インストールからの動きは、[acceptance/CHECKLIST.md](../acceptance/CHECKLIST.md)にあります。保存する設定や権限を増やすときは、この表と試験も同じPRで直します。

- **自動**: GitHub Actionsの「Update tests」で毎回確かめます。結果と画面は[最新の結果](https://github.com/75py/Android-OverlayBatteryBar/tree/acceptance-results-update)で見られます。
- 公開中の版も新しい版も、ソースからビルドして**試験用の鍵で署名したもの**です。Google Playが配るファイルと、本物の鍵での更新は、ここでは確かめていません。

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 1 | 満タンの値、赤くする値、太さ、ステータスバーに重ねるかを変えてから更新し、アプリを開く | 4つとも変えた値のまま。バーの長さ、太さ、位置も同じ | 自動 | `settingsAndPermissionsStay` 01 02 |
| 2 | 「他のアプリの上に重ねて表示」を許可してから更新する | 許可したまま。案内は出ない | 自動 | `settingsAndPermissionsStay` 02 |
| 3 | 更新したあとで設定を変える | 変えたとおりになる | 自動 | `settingsAndPermissionsStay` 03 |
| 4 | バーを表示したまま更新する | アプリを開かなくても、同じバーと通知が戻る | 自動 | `barComesBackByItself` 01 02 03 |
| 5 | バーをオフにしてから更新する | オフのまま。バーは出ない | 自動 | `barThatIsOffStaysOff` 01 02 |
| 6 | F-Droid版を更新する(まだ公開していないので、前の版がない。公開したら試験を足す) | 1から5と同じ | 実機 | なし |
| 7 | 製品版を、Google Playから更新する | 1から5と同じ | 実機 | なし |
