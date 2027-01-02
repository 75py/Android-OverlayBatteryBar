package com.nagopy.android.overlaybatterybar

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/** The libraries in the app. A tap on one opens this screen again, with its license. */
class LicensesActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        useDarkStatusBar()
        super.onCreate(savedInstanceState)
        val licenses = Licenses(assets)
        val libraries = licenses.libraries()
        val library = intent.getStringExtra(LIBRARY)?.let { chosen -> libraries.find { it.coordinate == chosen } }
        if (library != null) title = library.name // Screen readers say it
        // finish() goes from a license back to the list, where the person left it
        setContent {
            AppTheme {
                if (library == null) {
                    LibrariesScreen(libraries, ::openLicense, ::finish)
                } else {
                    val paragraphs = remember { licenses.text(library) }
                    LicenseScreen(library.name, paragraphs, ::openUrl, ::finish)
                }
            }
        }
    }

    private fun openLicense(library: Library) =
        startActivity(Intent(this, javaClass).putExtra(LIBRARY, library.coordinate))

    private companion object {
        const val LIBRARY = "library"
    }
}

@Composable
private fun LibrariesScreen(libraries: List<Library>, onOpen: (Library) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { AppBar(stringResource(R.string.action_license), { BackButton(onBack) }) },
        contentWindowInsets = screenInsets,
    ) { padding ->
        LazyColumn(Modifier.testTag("licenses"), contentPadding = padding) {
            items(libraries) { library ->
                Column(
                    Modifier
                        .clickable { onOpen(library) }
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(library.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        (listOf(library.coordinate) + library.licenses).joinToString("\n"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun LicenseScreen(name: String, paragraphs: List<String>, onOpenUrl: (String) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { AppBar(name, { BackButton(onBack) }) },
        contentWindowInsets = screenInsets,
    ) { padding ->
        LazyColumn(Modifier.testTag("license"), contentPadding = padding) {
            items(paragraphs) { paragraph ->
                val linkColor = MaterialTheme.colorScheme.primary
                Text(
                    remember(paragraph) {
                        paragraph.withLinks(SpanStyle(linkColor, textDecoration = TextDecoration.Underline), onOpenUrl)
                    },
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    IconButton(onBack) { Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back)) }
}

/** Not LinkAnnotation.Url, which crashes without a browser. */
internal fun String.withLinks(style: SpanStyle, onOpen: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    append(this@withLinks)
    val addresses = Patterns.WEB_URL.matcher(this@withLinks)
    while (addresses.find()) {
        val address = addresses.group()
        if (!address.startsWith("http")) continue
        addLink(
            LinkAnnotation.Clickable(address, TextLinkStyles(style)) { onOpen(address) },
            addresses.start(),
            addresses.end(),
        )
    }
}
