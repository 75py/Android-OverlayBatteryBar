package com.nagopy.android.overlaybatterybar

import android.content.Intent
import android.os.Bundle
import android.os.Parcel
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onChildAt
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.SpanStyle
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
class LicensesActivityTest {

    @get:Rule
    val screen = createEmptyComposeRule()

    private val licenses = Licenses(RuntimeEnvironment.getApplication().assets)

    @Test
    fun everyLibraryHasALicenseWithAText() {
        val libraries = licenses.libraries()
        assertTrue("Only ${libraries.size} libraries", libraries.size > 50)
        for (library in libraries) {
            val text = licenses.text(library).joinToString("\n")
            // The libraries of Google have no standard license, so the screen links to their terms.
            val expected = if (library.group.startsWith("com.google.android.")) {
                "https://developer.android.com/"
            } else {
                "License"
            }
            assertTrue("${library.coordinate}: ${text.take(100)}", expected in text && text.length > 1_000)
        }
    }

    @Test
    fun onlyKodeinHasTheMitLicense() {
        // MIT.txt holds the copyright of Kodein. Another library would need its own.
        val groups = licenses.libraries().filter { "MIT" in it.licenses }.map(Library::group).toSet()
        assertEquals(setOf("org.kodein.di", "org.kodein.type"), groups)
    }

    @Test
    fun aTapOpensTheLicense() {
        val activity = Robolectric.buildActivity(LicensesActivity::class.java).setup()
        screen.onNodeWithTag("licenses").performScrollToNode(hasText("Timber"))
        screen.onNodeWithText("Timber").performClick()
        val next = shadowOf(activity.get()).nextStartedActivity
        activity.pause().stop().destroy()

        val license = Robolectric.buildActivity(LicensesActivity::class.java, next).setup().get()
        assertEquals("Timber", license.title)
        screen.onNodeWithText("Timber").assertExists()
        screen.onNodeWithTag("license").onChildAt(0).assertTextContains("Apache License", substring = true)
    }

    @Test
    fun anUnknownLibraryShowsTheList() {
        val intent = Intent().putExtra("library", "a:b:1")
        Robolectric.buildActivity(LicensesActivity::class.java, intent).setup()
        val libraries = licenses.libraries()
        val list = screen.onNodeWithTag("licenses")
        list.assert(SemanticsMatcher("has ${libraries.size} rows") {
            it.config[SemanticsProperties.CollectionInfo].rowCount == libraries.size
        })
        for (library in libraries) list.performScrollToNode(hasText(library.coordinate, substring = true))
    }

    @Test
    fun turning_keepsThePlaceInTheListAndInTheLicense() = keepsThePlace { activity ->
        RuntimeEnvironment.setQualifiers("+land")
        activity.recreate()
    }

    /** Android closes an app in the background to free memory, and gives it what it saved when the person comes back. */
    @Test
    fun restartingTheApp_keepsThePlaceInTheListAndInTheLicense() = keepsThePlace { activity ->
        val saved = Bundle()
        activity.pause().stop().saveInstanceState(saved).destroy()
        val parcel = Parcel.obtain()
        parcel.writeBundle(saved)
        parcel.setDataPosition(0)
        Robolectric.buildActivity(LicensesActivity::class.java, activity.get().intent)
            .setup(parcel.readBundle(javaClass.classLoader)!!)
    }

    private fun keepsThePlace(change: (ActivityController<LicensesActivity>) -> ActivityController<LicensesActivity>) {
        // Like after a touch. With a keyboard, the focus would scroll the screen.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        val timber = licenses.libraries().single { it.name == "Timber" }.coordinate
        for ((tag, intent) in listOf("licenses" to Intent(), "license" to Intent().putExtra("library", timber))) {
            RuntimeEnvironment.setQualifiers("+port")
            val activity = Robolectric.buildActivity(LicensesActivity::class.java, intent).setup()
            screen.onNodeWithTag(tag).performScrollToIndex(8)
            val place = placeIn(tag)
            assertTrue("$tag did not scroll", place > 0)

            val changed = change(activity)

            assertEquals(tag, place, placeIn(tag))
            changed.pause().stop().destroy()
        }
    }

    private fun placeIn(tag: String) =
        screen.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    @Test
    fun addressesInALicenseCanBeOpened() {
        val opened = mutableListOf<String>()
        val text = "See https://www.apache.org/licenses/LICENSE-2.0. Not e.g. this.".withLinks(SpanStyle(), opened::add)
        val link = text.getLinkAnnotations(0, text.length).single()
        link.item.linkInteractionListener!!.onClick(link.item)
        assertEquals(listOf("https://www.apache.org/licenses/LICENSE-2.0"), opened)
    }
}
