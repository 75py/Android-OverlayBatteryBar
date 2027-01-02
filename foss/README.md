# 受け入れ試験の結果: F-Droid版

✅ 合格: 16件の試験のうち16件が成功しました。👤の1項目は自動では試せません。

`main`, [run](https://github.com/75py/Android-OverlayBatteryBar/actions/runs/53285762261)

## 画面の変化

mainで最後に合格したときの画像と比べました。47枚のうち41枚は変化なしです。

### 大きな違い

| 画面 | 変わった割合 | 前 | 後 | 違い(赤) |
| --- | --- | --- | --- | --- |
| settingsCanBeChangedInLandscape-03-bottom | 3.15% | <a href="before-settingsCanBeChangedInLandscape-03-bottom.png"><img src="before-settingsCanBeChangedInLandscape-03-bottom.png" width="200"></a> | <a href="settingsCanBeChangedInLandscape-03-bottom.png"><img src="settingsCanBeChangedInLandscape-03-bottom.png" width="200"></a> | <a href="diff-settingsCanBeChangedInLandscape-03-bottom.png"><img src="diff-settingsCanBeChangedInLandscape-03-bottom.png" width="200"></a> |
| settingsCanBeChangedInLandscape-02-dialog | 0.92% | <a href="before-settingsCanBeChangedInLandscape-02-dialog.png"><img src="before-settingsCanBeChangedInLandscape-02-dialog.png" width="200"></a> | <a href="settingsCanBeChangedInLandscape-02-dialog.png"><img src="settingsCanBeChangedInLandscape-02-dialog.png" width="200"></a> | <a href="diff-settingsCanBeChangedInLandscape-02-dialog.png"><img src="diff-settingsCanBeChangedInLandscape-02-dialog.png" width="200"></a> |
| barComesBackWhenAndroidRestartsTheApp-01-bar | 0.44% | <a href="before-barComesBackWhenAndroidRestartsTheApp-01-bar.png"><img src="before-barComesBackWhenAndroidRestartsTheApp-01-bar.png" width="200"></a> | <a href="barComesBackWhenAndroidRestartsTheApp-01-bar.png"><img src="barComesBackWhenAndroidRestartsTheApp-01-bar.png" width="200"></a> | <a href="diff-barComesBackWhenAndroidRestartsTheApp-01-bar.png"><img src="diff-barComesBackWhenAndroidRestartsTheApp-01-bar.png" width="200"></a> |

### 小さな違い(画面の0.3%未満)

| 画面 | 変わった割合 | 前 | 後 | 違い(赤) |
| --- | --- | --- | --- | --- |
| barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart | 0.05% | <a href="before-barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png"><img src="before-barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png" width="200"></a> | <a href="barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png"><img src="barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png" width="200"></a> | <a href="diff-barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png"><img src="diff-barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png" width="200"></a> |
| firstLaunchLeadsToTheOverlayPermission-01-dialog | 0.01% | <a href="before-firstLaunchLeadsToTheOverlayPermission-01-dialog.png"><img src="before-firstLaunchLeadsToTheOverlayPermission-01-dialog.png" width="200"></a> | <a href="firstLaunchLeadsToTheOverlayPermission-01-dialog.png"><img src="firstLaunchLeadsToTheOverlayPermission-01-dialog.png" width="200"></a> | <a href="diff-firstLaunchLeadsToTheOverlayPermission-01-dialog.png"><img src="diff-firstLaunchLeadsToTheOverlayPermission-01-dialog.png" width="200"></a> |
| barComesBackWhenAndroidRestartsTheApp-02-notification | 0.01% | <a href="before-barComesBackWhenAndroidRestartsTheApp-02-notification.png"><img src="before-barComesBackWhenAndroidRestartsTheApp-02-notification.png" width="200"></a> | <a href="barComesBackWhenAndroidRestartsTheApp-02-notification.png"><img src="barComesBackWhenAndroidRestartsTheApp-02-notification.png" width="200"></a> | <a href="diff-barComesBackWhenAndroidRestartsTheApp-02-notification.png"><img src="diff-barComesBackWhenAndroidRestartsTheApp-02-notification.png" width="200"></a> |

## 「こう動くべき」の一覧

### 最初の準備

| 番号 | 操作 | こうなるべき | 結果 | 画面 |
| --- | --- | --- | --- | --- |
| 1 | 初めてアプリを開く | 「他のアプリの上に重ねて表示」の許可が必要なことが説明される | ✅ | <a href="firstLaunchLeadsToTheOverlayPermission-01-dialog.png"><img src="firstLaunchLeadsToTheOverlayPermission-01-dialog.png" width="130"></a> |
| 2 | 「Grant permission」をタップし、設定で許可する | 許可するまでは案内のカードが出て、ほかの項目は操作できない。許可すると、カードが消えて使えるようになる | ✅ | <a href="firstLaunchLeadsToTheOverlayPermission-02-not-allowed.png"><img src="firstLaunchLeadsToTheOverlayPermission-02-not-allowed.png" width="130"></a> <a href="firstLaunchLeadsToTheOverlayPermission-03-settings.png"><img src="firstLaunchLeadsToTheOverlayPermission-03-settings.png" width="130"></a> <a href="firstLaunchLeadsToTheOverlayPermission-04-allowed.png"><img src="firstLaunchLeadsToTheOverlayPermission-04-allowed.png" width="130"></a> |
| 3 | 通知の許可を断る | 通知がなくても、バーは表示される | ✅ | <a href="barWorksWithoutNotifications-01-bar.png"><img src="barWorksWithoutNotifications-01-bar.png" width="130"></a> |

### 電池のバー

| 番号 | 操作 | こうなるべき | 結果 | 画面 |
| --- | --- | --- | --- | --- |
| 4 | 「Show battery bar」をオンにする | 画面の上端に、電池の残量に合った長さのバーが表示される | ✅ | <a href="barShowsTheBatteryLevelOverOtherApps-01-bar.png"><img src="barShowsTheBatteryLevelOverOtherApps-01-bar.png" width="130"></a> |
| 5 | ホーム画面やほかのアプリに移る | バーが表示されたままになる | ✅ | <a href="barShowsTheBatteryLevelOverOtherApps-02-over-the-home-screen.png"><img src="barShowsTheBatteryLevelOverOtherApps-02-over-the-home-screen.png" width="130"></a> |
| 6 | 電池の残量が変わる | バーの長さも変わる | ✅ | <a href="barFollowsTheBatteryAndComesBackAfterARestart-01-battery-50.png"><img src="barFollowsTheBatteryAndComesBackAfterARestart-01-battery-50.png" width="130"></a> <a href="barFollowsTheBatteryAndComesBackAfterARestart-02-battery-80.png"><img src="barFollowsTheBatteryAndComesBackAfterARestart-02-battery-80.png" width="130"></a> <a href="barFollowsTheBatteryAndComesBackAfterARestart-03-battery-20.png"><img src="barFollowsTheBatteryAndComesBackAfterARestart-03-battery-20.png" width="130"></a> |
| 7 | 「Show battery bar」をオフにする | バーが消え、ほかの設定とプレビューは操作できなくなる | ✅ | <a href="barShowsTheBatteryLevelOverOtherApps-04-stopped.png"><img src="barShowsTheBatteryLevelOverOtherApps-04-stopped.png" width="130"></a> |
| 8 | 通知パネルを開く | 動作中であることと、タップするとアプリが開くことを示す通知がある | ✅ | <a href="barShowsTheBatteryLevelOverOtherApps-03-notification.png"><img src="barShowsTheBatteryLevelOverOtherApps-03-notification.png" width="130"></a> |
| 9 | その通知をタップする | アプリが開く | ✅ | <a href="notificationOpensTheApp-01-app.png"><img src="notificationOpensTheApp-01-app.png" width="130"></a> |

### バーの設定

| 番号 | 操作 | こうなるべき | 結果 | 画面 |
| --- | --- | --- | --- | --- |
| 10 | 「Show as full」を50%にする | 残量50%で、バーが画面の幅いっぱいになる | ✅ | <a href="chargeLimitThicknessAndPositionCanBeChanged-01-limit-50.png"><img src="chargeLimitThicknessAndPositionCanBeChanged-01-limit-50.png" width="130"></a> |
| 11 | 「Bar thickness」のスライダーを動かす | バーの太さが変わる | ✅ | <a href="chargeLimitThicknessAndPositionCanBeChanged-02-thicker.png"><img src="chargeLimitThicknessAndPositionCanBeChanged-02-thicker.png" width="130"></a> |
| 12 | 「Overlap the status bar」をオフにする | バーがステータスバーの下に移る。プレビューのバーも同じように移る | ✅ | <a href="chargeLimitThicknessAndPositionCanBeChanged-03-below-the-status-bar.png"><img src="chargeLimitThicknessAndPositionCanBeChanged-03-below-the-status-bar.png" width="130"></a> |
| 13 | 「Turn red when low」を40%にする | 残量50%で、40%から100%までのどこにあるかに合わせてバーが短くなる(画面の幅のほぼ6分の1)。色は白のまま | ✅ | <a href="barTurnsRedAtTheLowBatteryLimit-01-above-the-limit.png"><img src="barTurnsRedAtTheLowBatteryLimit-01-above-the-limit.png" width="130"></a> |
| 14 | 残量が「Turn red when low」の値以下になる | 幅いっぱいの赤いバーになる。明るい赤が残りを、暗い赤が減った分を示す | ✅ | <a href="barTurnsRedAtTheLowBatteryLimit-02-at-the-limit.png"><img src="barTurnsRedAtTheLowBatteryLimit-02-at-the-limit.png" width="130"></a> <a href="barTurnsRedAtTheLowBatteryLimit-03-below-the-limit.png"><img src="barTurnsRedAtTheLowBatteryLimit-03-below-the-limit.png" width="130"></a> <a href="barTurnsRedAtTheLowBatteryLimit-04-over-the-home-screen.png"><img src="barTurnsRedAtTheLowBatteryLimit-04-over-the-home-screen.png" width="130"></a> |
| 15 | 「Turn red when low」を0にする | 「Off」と表示され、赤くならない元の表示に戻る | ✅ | <a href="barTurnsRedAtTheLowBatteryLimit-05-turned-off.png"><img src="barTurnsRedAtTheLowBatteryLimit-05-turned-off.png" width="130"></a> |
| 16 | プレビューのスライダーを動かす | 今の設定で、その残量のときの長さと色になる。本物のバーは変わらない | ✅ | <a href="previewShowsTheBarAtOtherLevels-01-between-the-limits.png"><img src="previewShowsTheBarAtOtherLevels-01-between-the-limits.png" width="130"></a> <a href="previewShowsTheBarAtOtherLevels-02-low.png"><img src="previewShowsTheBarAtOtherLevels-02-low.png" width="130"></a> <a href="previewShowsTheBarAtOtherLevels-03-full.png"><img src="previewShowsTheBarAtOtherLevels-03-full.png" width="130"></a> |
| 17 | アプリを終了して、もう一度開く | 変えた設定が残っている | ✅ | <a href="chargeLimitThicknessAndPositionCanBeChanged-04-after-a-new-start.png"><img src="chargeLimitThicknessAndPositionCanBeChanged-04-after-a-new-start.png" width="130"></a> |

### メニュー

| 番号 | 操作 | こうなるべき | 結果 | 画面 |
| --- | --- | --- | --- | --- |
| 18 | 「Privacy policy」をタップする | プライバシーポリシーのページが開く | ✅ | <a href="privacyPolicyAndLicensesOpen-03-privacy-policy.png"><img src="privacyPolicyAndLicensesOpen-03-privacy-policy.png" width="130"></a> |
| 19 | 「Open Source License」をタップする | 使っているライブラリの一覧が開く。1つタップすると、そのライセンスの文が開く | ✅ | <a href="privacyPolicyAndLicensesOpen-01-licenses.png"><img src="privacyPolicyAndLicensesOpen-01-licenses.png" width="130"></a> <a href="privacyPolicyAndLicensesOpen-02-license.png"><img src="privacyPolicyAndLicensesOpen-02-license.png" width="130"></a> |

### 端末の状態が変わったとき

| 番号 | 操作 | こうなるべき | 結果 | 画面 |
| --- | --- | --- | --- | --- |
| 20 | バッテリーセーバーをオンにする | バーがステータスバーの下に移り、見えたままになる。オフにすると上端に戻る | ✅ | <a href="barMovesBelowTheStatusBarInBatterySaver-01-battery-saver.png"><img src="barMovesBelowTheStatusBarInBatterySaver-01-battery-saver.png" width="130"></a> <a href="barMovesBelowTheStatusBarInBatterySaver-02-battery-saver-off.png"><img src="barMovesBelowTheStatusBarInBatterySaver-02-battery-saver-off.png" width="130"></a> |
| 21 | 端末を再起動する | アプリを開かなくても、バーが表示される | ✅ | <a href="barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png"><img src="barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png" width="130"></a> |
| 22 | 裏で動いているときに、Androidがアプリを終了して起動し直す(電池の使用を一度制限したあと) | アプリを開かなくても、バーと通知が戻る | ✅ | <a href="barComesBackWhenAndroidRestartsTheApp-01-bar.png"><img src="barComesBackWhenAndroidRestartsTheApp-01-bar.png" width="130"></a> <a href="barComesBackWhenAndroidRestartsTheApp-02-notification.png"><img src="barComesBackWhenAndroidRestartsTheApp-02-notification.png" width="130"></a> |
| 23 | 画面の向きを変える | 新しい向きの幅に合わせて、バーの長さが変わる(残量50%で確認。画面の幅のほぼ半分までが正しい) | ✅ | <a href="barFollowsTheRotation-01-landscape.png"><img src="barFollowsTheRotation-01-landscape.png" width="130"></a> <a href="barFollowsTheRotation-02-portrait.png"><img src="barFollowsTheRotation-02-portrait.png" width="130"></a> |
| 24 | 画面を横向きにして、設定を下までスクロールする | 一番下の項目まで見え、残量の数字を1%単位で選べる。プレビューは隣に残る。右上のメニューは「⋮」だけで、文字は付かない | ✅ | <a href="settingsCanBeChangedInLandscape-01-top.png"><img src="settingsCanBeChangedInLandscape-01-top.png" width="130"></a> <a href="settingsCanBeChangedInLandscape-02-dialog.png"><img src="settingsCanBeChangedInLandscape-02-dialog.png" width="130"></a> <a href="settingsCanBeChangedInLandscape-03-bottom.png"><img src="settingsCanBeChangedInLandscape-03-bottom.png" width="130"></a> |
| 25 | 小さい画面で、設定を下までスクロールして残量の数字を変える | プレビューが画面に残り、変えた結果がすぐに出る | ✅ | <a href="previewStaysOnASmallScreen-01-top.png"><img src="previewStaysOnASmallScreen-01-top.png" width="130"></a> <a href="previewStaysOnASmallScreen-02-dialog.png"><img src="previewStaysOnASmallScreen-02-dialog.png" width="130"></a> <a href="previewStaysOnASmallScreen-03-bottom.png"><img src="previewStaysOnASmallScreen-03-bottom.png" width="130"></a> |
| 26 | 折りたたみ端末を開閉する | 開いた画面と閉じた画面の幅に合わせて、バーの長さが変わる(残量50%で確認。画面の幅のほぼ半分までが正しい) | ✅ | <a href="barStaysWhenTheDeviceChanges-01-unfolded.png"><img src="barStaysWhenTheDeviceChanges-01-unfolded.png" width="130"></a> <a href="barStaysWhenTheDeviceChanges-02-folded.png"><img src="barStaysWhenTheDeviceChanges-02-folded.png" width="130"></a> |
| 27 | 使っている途中で、端末の言語を日本語に変える | アプリが日本語になり、バーは表示されたままになる | ✅ | <a href="barStaysWhenTheDeviceChanges-03-japanese.png"><img src="barStaysWhenTheDeviceChanges-03-japanese.png" width="130"></a> |
| 28 | 日本語の設定でアプリを開く | 通知も含めて日本語で表示される | ✅ | <a href="japaneseIsShown-01-dialog.png"><img src="japaneseIsShown-01-dialog.png" width="130"></a> <a href="japaneseIsShown-02-bar.png"><img src="japaneseIsShown-02-bar.png" width="130"></a> <a href="japaneseIsShown-03-notification.png"><img src="japaneseIsShown-03-notification.png" width="130"></a> |
| 29 | 画面の角が丸い端末や、カメラの切り欠きがある端末で使う | 角や切り欠きを避けて、バーが表示される | 👤 人が確認 |  |

## 試験ごとの画面

### ✅ notificationOpensTheApp

<img src="notificationOpensTheApp-01-app.png" width="260" title="notificationOpensTheApp-01-app">

### ✅ firstLaunchLeadsToTheOverlayPermission

<img src="firstLaunchLeadsToTheOverlayPermission-01-dialog.png" width="260" title="firstLaunchLeadsToTheOverlayPermission-01-dialog">
<img src="firstLaunchLeadsToTheOverlayPermission-02-not-allowed.png" width="260" title="firstLaunchLeadsToTheOverlayPermission-02-not-allowed">
<img src="firstLaunchLeadsToTheOverlayPermission-03-settings.png" width="260" title="firstLaunchLeadsToTheOverlayPermission-03-settings">
<img src="firstLaunchLeadsToTheOverlayPermission-04-allowed.png" width="260" title="firstLaunchLeadsToTheOverlayPermission-04-allowed">

### ✅ chargeLimitThicknessAndPositionCanBeChanged

<img src="chargeLimitThicknessAndPositionCanBeChanged-01-limit-50.png" width="260" title="chargeLimitThicknessAndPositionCanBeChanged-01-limit-50">
<img src="chargeLimitThicknessAndPositionCanBeChanged-02-thicker.png" width="260" title="chargeLimitThicknessAndPositionCanBeChanged-02-thicker">
<img src="chargeLimitThicknessAndPositionCanBeChanged-03-below-the-status-bar.png" width="260" title="chargeLimitThicknessAndPositionCanBeChanged-03-below-the-status-bar">
<img src="chargeLimitThicknessAndPositionCanBeChanged-04-after-a-new-start.png" width="260" title="chargeLimitThicknessAndPositionCanBeChanged-04-after-a-new-start">

### ✅ previewStaysOnASmallScreen

<img src="previewStaysOnASmallScreen-01-top.png" width="260" title="previewStaysOnASmallScreen-01-top">
<img src="previewStaysOnASmallScreen-02-dialog.png" width="260" title="previewStaysOnASmallScreen-02-dialog">
<img src="previewStaysOnASmallScreen-03-bottom.png" width="260" title="previewStaysOnASmallScreen-03-bottom">

### ✅ barFollowsTheRotation

<img src="barFollowsTheRotation-01-landscape.png" width="260" title="barFollowsTheRotation-01-landscape">
<img src="barFollowsTheRotation-02-portrait.png" width="260" title="barFollowsTheRotation-02-portrait">

### ✅ barShowsTheBatteryLevelOverOtherApps

<img src="barShowsTheBatteryLevelOverOtherApps-01-bar.png" width="260" title="barShowsTheBatteryLevelOverOtherApps-01-bar">
<img src="barShowsTheBatteryLevelOverOtherApps-02-over-the-home-screen.png" width="260" title="barShowsTheBatteryLevelOverOtherApps-02-over-the-home-screen">
<img src="barShowsTheBatteryLevelOverOtherApps-03-notification.png" width="260" title="barShowsTheBatteryLevelOverOtherApps-03-notification">
<img src="barShowsTheBatteryLevelOverOtherApps-04-stopped.png" width="260" title="barShowsTheBatteryLevelOverOtherApps-04-stopped">

### ✅ barTurnsRedAtTheLowBatteryLimit

<img src="barTurnsRedAtTheLowBatteryLimit-01-above-the-limit.png" width="260" title="barTurnsRedAtTheLowBatteryLimit-01-above-the-limit">
<img src="barTurnsRedAtTheLowBatteryLimit-02-at-the-limit.png" width="260" title="barTurnsRedAtTheLowBatteryLimit-02-at-the-limit">
<img src="barTurnsRedAtTheLowBatteryLimit-03-below-the-limit.png" width="260" title="barTurnsRedAtTheLowBatteryLimit-03-below-the-limit">
<img src="barTurnsRedAtTheLowBatteryLimit-04-over-the-home-screen.png" width="260" title="barTurnsRedAtTheLowBatteryLimit-04-over-the-home-screen">
<img src="barTurnsRedAtTheLowBatteryLimit-05-turned-off.png" width="260" title="barTurnsRedAtTheLowBatteryLimit-05-turned-off">

### ✅ japaneseIsShown

<img src="japaneseIsShown-01-dialog.png" width="260" title="japaneseIsShown-01-dialog">
<img src="japaneseIsShown-02-bar.png" width="260" title="japaneseIsShown-02-bar">
<img src="japaneseIsShown-03-notification.png" width="260" title="japaneseIsShown-03-notification">

### ✅ barMovesBelowTheStatusBarInBatterySaver

<img src="barMovesBelowTheStatusBarInBatterySaver-01-battery-saver.png" width="260" title="barMovesBelowTheStatusBarInBatterySaver-01-battery-saver">
<img src="barMovesBelowTheStatusBarInBatterySaver-02-battery-saver-off.png" width="260" title="barMovesBelowTheStatusBarInBatterySaver-02-battery-saver-off">

### ✅ barComesBackWhenAndroidRestartsTheApp

<img src="barComesBackWhenAndroidRestartsTheApp-01-bar.png" width="260" title="barComesBackWhenAndroidRestartsTheApp-01-bar">
<img src="barComesBackWhenAndroidRestartsTheApp-02-notification.png" width="260" title="barComesBackWhenAndroidRestartsTheApp-02-notification">

### ✅ barStaysWhenTheDeviceChanges

<img src="barStaysWhenTheDeviceChanges-01-unfolded.png" width="260" title="barStaysWhenTheDeviceChanges-01-unfolded">
<img src="barStaysWhenTheDeviceChanges-02-folded.png" width="260" title="barStaysWhenTheDeviceChanges-02-folded">
<img src="barStaysWhenTheDeviceChanges-03-japanese.png" width="260" title="barStaysWhenTheDeviceChanges-03-japanese">

### ✅ settingsCanBeChangedInLandscape

<img src="settingsCanBeChangedInLandscape-01-top.png" width="260" title="settingsCanBeChangedInLandscape-01-top">
<img src="settingsCanBeChangedInLandscape-02-dialog.png" width="260" title="settingsCanBeChangedInLandscape-02-dialog">
<img src="settingsCanBeChangedInLandscape-03-bottom.png" width="260" title="settingsCanBeChangedInLandscape-03-bottom">

### ✅ privacyPolicyAndLicensesOpen

<img src="privacyPolicyAndLicensesOpen-01-licenses.png" width="260" title="privacyPolicyAndLicensesOpen-01-licenses">
<img src="privacyPolicyAndLicensesOpen-02-license.png" width="260" title="privacyPolicyAndLicensesOpen-02-license">
<img src="privacyPolicyAndLicensesOpen-03-privacy-policy.png" width="260" title="privacyPolicyAndLicensesOpen-03-privacy-policy">

### ✅ previewShowsTheBarAtOtherLevels

<img src="previewShowsTheBarAtOtherLevels-01-between-the-limits.png" width="260" title="previewShowsTheBarAtOtherLevels-01-between-the-limits">
<img src="previewShowsTheBarAtOtherLevels-02-low.png" width="260" title="previewShowsTheBarAtOtherLevels-02-low">
<img src="previewShowsTheBarAtOtherLevels-03-full.png" width="260" title="previewShowsTheBarAtOtherLevels-03-full">

### ✅ barWorksWithoutNotifications

<img src="barWorksWithoutNotifications-01-bar.png" width="260" title="barWorksWithoutNotifications-01-bar">

### ✅ barFollowsTheBatteryAndComesBackAfterARestart

<img src="barFollowsTheBatteryAndComesBackAfterARestart-01-battery-50.png" width="260" title="barFollowsTheBatteryAndComesBackAfterARestart-01-battery-50">
<img src="barFollowsTheBatteryAndComesBackAfterARestart-02-battery-80.png" width="260" title="barFollowsTheBatteryAndComesBackAfterARestart-02-battery-80">
<img src="barFollowsTheBatteryAndComesBackAfterARestart-03-battery-20.png" width="260" title="barFollowsTheBatteryAndComesBackAfterARestart-03-battery-20">
<img src="barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart.png" width="260" title="barFollowsTheBatteryAndComesBackAfterARestart-04-after-the-restart">
