package com.nagopy.android.overlaybatterybar.acceptance

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

/** For the people who look at the screenshots of the rotation test. */
internal const val ROTATION_NOTE =
    "画面回転の確認用\n\n見るのは、上端の白いバーだけです。\n残量50%なので、画面の幅のほぼ半分までが正しい長さです。"

/**
 * The browser during the tests. It shows the address that the app opened, so a wrong address
 * fails the test, and the network does not matter. It is dark, so that the white bar can be measured over it.
 */
class LinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            TextView(this).apply {
                // Without an address, it is the background of the rotation test. Say so in the screenshots.
                text = intent.dataString ?: ROTATION_NOTE
                setPadding(64, 0, 64, 0)
                gravity = Gravity.CENTER
                textSize = 20f
            },
        )
    }
}
