# Overlay Battery Barの動作一覧

このアプリがどう動くべきかをまとめた表です。画面や機能を変えるときは、この表と試験も同じPRで直します。

- **自動**: GitHub Actionsの受け入れ試験で毎回確かめます。結果と画面は[最新の結果](https://github.com/75py/Android-OverlayBatteryBar/tree/acceptance-results)で見られます。
- **実機**: エミュレーターでは確かめられないため、人が実機で確かめます。

「試験と画面」の数字は、その試験で撮った画面の番号です。

## 最初の準備

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 1 | 初めてアプリを開く | 「他のアプリの上に重ねて表示」の許可が必要なことが説明される | 自動 | `firstLaunchLeadsToTheOverlayPermission` 01 |
| 2 | 「Grant permission」をタップし、設定で許可する | 許可するまでは案内のカードが出て、ほかの項目は操作できない。許可すると、カードが消えて使えるようになる | 自動 | `firstLaunchLeadsToTheOverlayPermission` 02 03 04 |
| 3 | 通知の許可を断る | 通知がなくても、バーは表示される | 自動 | `barWorksWithoutNotifications` 01 |

## 電池のバー

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 4 | 「Show battery bar」をオンにする | 画面の上端に、電池の残量に合った長さのバーが表示される | 自動 | `barShowsTheBatteryLevelOverOtherApps` 01 |
| 5 | ホーム画面やほかのアプリに移る | バーが表示されたままになる | 自動 | `barShowsTheBatteryLevelOverOtherApps` 02 |
| 6 | 電池の残量が変わる | バーの長さも変わる | 自動 | `barFollowsTheBatteryAndComesBackAfterARestart` 01 02 03 |
| 7 | 「Show battery bar」をオフにする | バーが消え、ほかの設定とプレビューは操作できなくなる | 自動 | `barShowsTheBatteryLevelOverOtherApps` 04 |
| 8 | 通知パネルを開く | 動作中であることと、タップするとアプリが開くことを示す通知がある | 自動 | `barShowsTheBatteryLevelOverOtherApps` 03 |
| 9 | その通知をタップする | アプリが開く | 自動 | `notificationOpensTheApp` 01 |

## バーの設定

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 10 | 「Show as full」を50%にする | 残量50%で、バーが画面の幅いっぱいになる | 自動 | `chargeLimitThicknessAndPositionCanBeChanged` 01 |
| 11 | 「Bar thickness」のスライダーを動かす | バーの太さが変わる | 自動 | `chargeLimitThicknessAndPositionCanBeChanged` 02 |
| 12 | 「Overlap the status bar」をオフにする | バーがステータスバーの下に移る。プレビューのバーも同じように移る | 自動 | `chargeLimitThicknessAndPositionCanBeChanged` 03 |
| 13 | 「Turn red when low」を40%にする | 残量50%で、40%から100%までのどこにあるかに合わせてバーが短くなる(画面の幅のほぼ6分の1)。色は白のまま | 自動 | `barTurnsRedAtTheLowBatteryLimit` 01 |
| 14 | 残量が「Turn red when low」の値以下になる | 幅いっぱいの赤いバーになる。明るい赤が残りを、暗い赤が減った分を示す | 自動 | `barTurnsRedAtTheLowBatteryLimit` 02 03 04 |
| 15 | 「Turn red when low」を0にする | 「Off」と表示され、赤くならない元の表示に戻る | 自動 | `barTurnsRedAtTheLowBatteryLimit` 05 |
| 16 | プレビューのスライダーを動かす | 今の設定で、その残量のときの長さと色になる。本物のバーは変わらない | 自動 | `previewShowsTheBarAtOtherLevels` 01 02 03 |
| 17 | アプリを終了して、もう一度開く | 変えた設定が残っている | 自動 | `chargeLimitThicknessAndPositionCanBeChanged` 04 |

## メニュー

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 18 | 「Privacy policy」をタップする | プライバシーポリシーのページが開く | 自動 | `privacyPolicyAndLicensesOpen` 03 |
| 19 | 「Open Source License」をタップする | 使っているライブラリの一覧が開く。1つタップすると、そのライセンスの文が開く | 自動 | `privacyPolicyAndLicensesOpen` 01 02 |

## 端末の状態が変わったとき

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 20 | バッテリーセーバーをオンにする | バーがステータスバーの下に移り、見えたままになる。オフにすると上端に戻る | 自動 | `barMovesBelowTheStatusBarInBatterySaver` 01 02 |
| 21 | 端末を再起動する | アプリを開かなくても、バーが表示される | 自動 | `barFollowsTheBatteryAndComesBackAfterARestart` 04 |
<<<<<<< HEAD
| 22 | 画面の向きを変える | 新しい向きの幅に合わせて、バーの長さが変わる(残量50%で確認。画面の幅のほぼ半分までが正しい) | 自動 | `barFollowsTheRotation` 01 02 |
| 23 | 画面を横向きにして、設定を下までスクロールする | 一番下の項目まで見え、残量の数字を1%単位で選べる。プレビューは隣に残る。右上のメニューは「⋮」だけで、文字は付かない | 自動 | `settingsCanBeChangedInLandscape` 01 02 03 |
| 24 | 小さい画面で、設定を下までスクロールして残量の数字を変える | プレビューが画面に残り、変えた結果がすぐに出る | 自動 | `previewStaysOnASmallScreen` 01 02 03 |
| 25 | 折りたたみ端末を開閉する | 開いた画面と閉じた画面の幅に合わせて、バーの長さが変わる(残量50%で確認。画面の幅のほぼ半分までが正しい) | 自動 | `barStaysWhenTheDeviceChanges` 01 02 |
| 26 | 使っている途中で、端末の言語を日本語に変える | アプリが日本語になり、バーは表示されたままになる | 自動 | `barStaysWhenTheDeviceChanges` 03 |
| 27 | 日本語の設定でアプリを開く | 通知も含めて日本語で表示される | 自動 | `japaneseIsShown` 01 02 03 |
| 28 | 画面の角が丸い端末や、カメラの切り欠きがある端末で使う | 角や切り欠きを避けて、バーが表示される | 実機 | なし |
=======
| 22 | 裏で動いているときに、Androidがアプリを終了して起動し直す(電池の使用を一度制限したあと) | アプリを開かなくても、バーと通知が戻る | 自動 | `barComesBackWhenAndroidRestartsTheApp` 01 02 |
| 23 | 画面の向きを変える | 新しい向きの幅に合わせて、バーの長さが変わる(残量50%で確認。画面の幅のほぼ半分までが正しい) | 自動 | `barFollowsTheRotation` 01 02 |
| 24 | 画面を横向きにして、設定を下までスクロールする | 一番下の項目まで見え、残量の数字を1%単位で選べる。プレビューは隣に残る | 自動 | `settingsCanBeChangedInLandscape` 01 02 03 |
| 25 | 小さい画面で、設定を下までスクロールして残量の数字を変える | プレビューが画面に残り、変えた結果がすぐに出る | 自動 | `previewStaysOnASmallScreen` 01 02 03 |
| 26 | 折りたたみ端末を開閉する | 開いた画面と閉じた画面の幅に合わせて、バーの長さが変わる(残量50%で確認。画面の幅のほぼ半分までが正しい) | 自動 | `barStaysWhenTheDeviceChanges` 01 02 |
| 27 | 使っている途中で、端末の言語を日本語に変える | アプリが日本語になり、バーは表示されたままになる | 自動 | `barStaysWhenTheDeviceChanges` 03 |
| 28 | 日本語の設定でアプリを開く | 通知も含めて日本語で表示される | 自動 | `japaneseIsShown` 01 02 03 |
| 29 | 画面の角が丸い端末や、カメラの切り欠きがある端末で使う | 角や切り欠きを避けて、バーが表示される | 実機 | なし |
>>>>>>> origin/main
