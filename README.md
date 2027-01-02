# 更新の試験の結果(1.3.0から)

✅ 合格: 3件の試験のうち3件が成功しました。👤の2項目は自動では試せません。

公開中の1.3.0を入れて設定し、そこへ新しい版を上書きで入れて、残るべきものが残るかを試しました。どちらもソースからビルドし、**試験用の鍵で署名したもの**です。Google Playが配るファイルそのものではありません。

`claude/project-thread-jddq9v`, [run](https://github.com/75py/Android-OverlayBatteryBar/actions/runs/53293233003)

## 「こう動くべき」の一覧
| 番号 | 操作 | こうなるべき | 結果 | 画面 |
| --- | --- | --- | --- | --- |
| 1 | 満タンの値、赤くする値、太さ、ステータスバーに重ねるかを変えてから更新し、アプリを開く | 4つとも変えた値のまま。バーの長さ、太さ、位置も同じ | ✅ | <a href="settingsAndPermissionsStay-01-before.png"><img src="settingsAndPermissionsStay-01-before.png" width="130"></a> <a href="settingsAndPermissionsStay-02-after.png"><img src="settingsAndPermissionsStay-02-after.png" width="130"></a> |
| 2 | 「他のアプリの上に重ねて表示」を許可してから更新する | 許可したまま。案内は出ない | ✅ | <a href="settingsAndPermissionsStay-02-after.png"><img src="settingsAndPermissionsStay-02-after.png" width="130"></a> |
| 3 | 更新したあとで設定を変える | 変えたとおりになる | ✅ | <a href="settingsAndPermissionsStay-03-changed-again.png"><img src="settingsAndPermissionsStay-03-changed-again.png" width="130"></a> |
| 4 | バーを表示したまま更新する | アプリを開かなくても、同じバーと通知が戻る | ✅ | <a href="barComesBackByItself-01-before.png"><img src="barComesBackByItself-01-before.png" width="130"></a> <a href="barComesBackByItself-02-after.png"><img src="barComesBackByItself-02-after.png" width="130"></a> <a href="barComesBackByItself-03-notification.png"><img src="barComesBackByItself-03-notification.png" width="130"></a> |
| 5 | バーをオフにしてから更新する | オフのまま。バーは出ない | ✅ | <a href="barThatIsOffStaysOff-01-before.png"><img src="barThatIsOffStaysOff-01-before.png" width="130"></a> <a href="barThatIsOffStaysOff-02-after.png"><img src="barThatIsOffStaysOff-02-after.png" width="130"></a> |
| 6 | F-Droid版を更新する(まだ公開していないので、前の版がない。公開したら試験を足す) | 1から5と同じ | 👤 人が確認 |  |
| 7 | 製品版を、Google Playから更新する | 1から5と同じ | 👤 人が確認 |  |

## 試験ごとの画面

### ✅ barComesBackByItself

<img src="barComesBackByItself-01-before.png" width="260" title="barComesBackByItself-01-before">
<img src="barComesBackByItself-02-after.png" width="260" title="barComesBackByItself-02-after">
<img src="barComesBackByItself-03-notification.png" width="260" title="barComesBackByItself-03-notification">

### ✅ barThatIsOffStaysOff

<img src="barThatIsOffStaysOff-01-before.png" width="260" title="barThatIsOffStaysOff-01-before">
<img src="barThatIsOffStaysOff-02-after.png" width="260" title="barThatIsOffStaysOff-02-after">

### ✅ settingsAndPermissionsStay

<img src="settingsAndPermissionsStay-01-before.png" width="260" title="settingsAndPermissionsStay-01-before">
<img src="settingsAndPermissionsStay-02-after.png" width="260" title="settingsAndPermissionsStay-02-after">
<img src="settingsAndPermissionsStay-03-changed-again.png" width="260" title="settingsAndPermissionsStay-03-changed-again">
