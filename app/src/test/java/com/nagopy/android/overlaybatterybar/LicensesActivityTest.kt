package com.nagopy.android.overlaybatterybar

import android.content.Intent
import android.widget.ListView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class LicensesActivityTest {

    private val licenses = Licenses(RuntimeEnvironment.getApplication().assets)

    @Test
    fun everyLibraryHasALicenseWithAText() {
        val libraries = licenses.libraries()
        assertTrue("Only ${libraries.size} libraries", libraries.size > 50)
        for (library in libraries) {
            val text = licenses.text(library).joinToString("\n")
            // The libraries of Google have no standard license, so the screen links to their terms.
            val expected = if (library.group.startsWith("com.google.android.") && library.group != "com.google.android.material") {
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
        val activity = Robolectric.buildActivity(LicensesActivity::class.java).setup().get()
        val list = activity.findViewById<ListView>(R.id.licenses)
        val position = licenses.libraries().indexOfFirst { it.artifact == "timber" }
        list.performItemClick(list, position, 0)

        val next = Robolectric.buildActivity(LicensesActivity::class.java, shadowOf(activity).nextStartedActivity).setup().get()
        assertEquals("Timber", next.title)
        assertTrue("Apache License" in next.findViewById<ListView>(R.id.licenses).getItemAtPosition(0).toString())
    }

    @Test
    fun anUnknownLibraryShowsTheList() {
        val intent = Intent().putExtra("library", "a:b:1")
        val activity = Robolectric.buildActivity(LicensesActivity::class.java, intent).setup().get()
        assertEquals(licenses.libraries().size, activity.findViewById<ListView>(R.id.licenses).count)
    }
}
