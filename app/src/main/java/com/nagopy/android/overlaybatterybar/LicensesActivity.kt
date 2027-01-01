package com.nagopy.android.overlaybatterybar

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** The libraries in the app. A tap on one opens this screen again, with its license. */
class LicensesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_licenses)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        val list = findViewById<ListView>(R.id.licenses)
        findViewById<View>(R.id.licenses_screen).applySystemBarPadding()
        applyStatusBarBackground(R.color.colorPrimary)

        val licenses = Licenses(assets)
        val libraries = licenses.libraries()
        val library = intent.getStringExtra(LIBRARY)?.let { chosen -> libraries.find { it.coordinate == chosen } }
        if (library == null) {
            list.adapter = LibraryAdapter(this, libraries)
            list.setOnItemClickListener { _, _, position, _ ->
                startActivity(Intent(this, javaClass).putExtra(LIBRARY, libraries[position].coordinate))
            }
        } else {
            title = library.name
            list.divider = null
            list.adapter = ArrayAdapter(this, R.layout.item_license_text, licenses.text(library))
        }
    }

    /** From a license back to the list, where the person left it. */
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private class LibraryAdapter(context: Context, libraries: List<Library>) :
        ArrayAdapter<Library>(context, R.layout.item_library, R.id.library_name, libraries) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = super.getView(position, convertView, parent)
            val library = getItem(position)!!
            view.findViewById<TextView>(R.id.library_name).text = library.name
            view.findViewById<TextView>(R.id.library_details).text =
                (listOf(library.coordinate) + library.licenses).joinToString("\n")
            return view
        }
    }

    private companion object {
        const val LIBRARY = "library"
    }
}
