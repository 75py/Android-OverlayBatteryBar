package com.nagopy.android.overlaybatterybar

import android.app.Dialog
import android.os.Bundle
import android.widget.NumberPicker
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Chooses a battery level in steps of 1%. The sliders on the main screen have larger steps. */
class LevelDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = layoutInflater.inflate(R.layout.dialog_level, null)
        val picker = view.findViewById<NumberPicker>(R.id.level_picker).apply {
            minValue = requireArguments().getInt(MIN)
            maxValue = requireArguments().getInt(MAX)
            value = (savedInstanceState ?: requireArguments()).getInt(VALUE)
        }
        levelPicker = picker
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(requireArguments().getInt(TITLE))
            .setView(view)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                picker.clearFocus() // Takes over a number that is still being typed
                parentFragmentManager.setFragmentResult(tag!!, bundleOf(VALUE to picker.value))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }

    private var levelPicker: NumberPicker? = null

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        levelPicker?.let { outState.putInt(VALUE, it.value) }
    }

    companion object {
        const val VALUE = "value"
        private const val TITLE = "title"
        private const val MIN = "min"
        private const val MAX = "max"

        /** The chosen level arrives as a fragment result with the key [tag]. */
        fun show(fragmentManager: FragmentManager, tag: String, @StringRes title: Int, range: IntRange, value: Int) {
            if (fragmentManager.findFragmentByTag(tag) != null) return
            LevelDialogFragment().apply {
                arguments = bundleOf(TITLE to title, MIN to range.first, MAX to range.last, VALUE to value)
            }.show(fragmentManager, tag)
        }
    }
}
