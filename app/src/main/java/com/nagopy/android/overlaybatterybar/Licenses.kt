package com.nagopy.android.overlaybatterybar

import android.content.res.AssetManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.FileNotFoundException

/** A library in the app, from the list that the build writes. */
data class Library(
    val group: String,
    val artifact: String,
    val version: String,
    val name: String,
    /** Names, or addresses of licenses without a standard name. */
    val licenses: List<String>,
) {
    val coordinate get() = "$group:$artifact:$version"
}

class Licenses(private val assets: AssetManager) {

    fun libraries(): List<Library> {
        val artifacts = JSONArray(read("app/cash/licensee/artifacts.json"))
        return artifacts.objects().map {
            val artifact = it.getString("artifactId")
            Library(
                it.getString("groupId"),
                artifact,
                it.getString("version"),
                it.optString("name").ifEmpty { artifact },
                it.optJSONArray("spdxLicenses").objects().map { license -> license.getString("identifier") } +
                    it.optJSONArray("unknownLicenses").objects().map(::unknownLicense),
            )
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, Library::name))
    }

    private fun unknownLicense(license: JSONObject): String {
        val name = license.optString("name")
        return if (name.startsWith("Apache") && name.endsWith("2.0")) "Apache-2.0" else license.optString("url").ifEmpty { name }
    }

    /** The license texts of a library, in paragraphs. They can be too long for one view. */
    fun text(library: Library): List<String> {
        val own = library.licenses.flatMap { find("licenses/$it.txt") ?: listOf(it) }
        // What Google's libraries are made of. Only the version for Google Play has these.
        return own + find("licenses/libraries/${library.artifact}-${library.version}.txt").orEmpty()
    }

    private fun find(path: String): List<String>? = try {
        read(path).split(PARAGRAPH).filter(String::isNotBlank).map(::unwrap)
    } catch (e: FileNotFoundException) {
        null
    }

    /** The texts have line breaks for a wide screen. Only the breaks after short lines mean something. */
    private fun unwrap(paragraph: String) = paragraph.trim().lines().map(String::trim).reduce { text, line ->
        text + (if (text.substringAfterLast('\n').length >= WRAPPED_LENGTH) " " else "\n") + line
    }

    private fun read(path: String) = assets.open(path).bufferedReader().use { it.readText() }

    private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else List(length(), ::getJSONObject)

    private companion object {
        const val WRAPPED_LENGTH = 50
        val PARAGRAPH = Regex("\n\\s*\n")
    }
}
