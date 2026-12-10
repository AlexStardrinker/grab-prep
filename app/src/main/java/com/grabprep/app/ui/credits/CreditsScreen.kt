package com.grabprep.app.ui.credits

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.grabprep.app.data.LanguageSetting
import androidx.compose.ui.res.stringResource
import com.grabprep.app.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.grabprep.app.ui.components.BackBar
import com.grabprep.app.ui.theme.GrabPrepTheme

/** "Settings and credits": the privacy policy, the font and icon licences, and who drew the pictures. */
@Composable
fun CreditsScreen(
    onBack: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onShowTutorial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        BackBar(onBack = onBack, title = stringResource(R.string.settings_and_credits))
        CreditsContent(onOpenPrivacyPolicy, onShowTutorial)
    }
}

@Composable
fun CreditsContent(
    onOpenPrivacyPolicy: () -> Unit,
    onShowTutorial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LanguageChoice()

        Text(stringResource(R.string.tutorial_menu_title), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onShowTutorial) { Text(stringResource(R.string.tutorial_menu_button)) }

        Text(stringResource(R.string.credits_privacy), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.credits_privacy_body),
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedButton(onClick = onOpenPrivacyPolicy) { Text(stringResource(R.string.credits_read_policy)) }

        Text(stringResource(R.string.credits_pictures), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.credits_pictures_body),
            style = MaterialTheme.typography.bodyMedium,
        )

        Text(stringResource(R.string.credits_font), style = MaterialTheme.typography.titleMedium)
        Text(
            link(R.string.credits_font_body, "SIL Open Font License 1.1", "https://openfontlicense.org/"),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(stringResource(R.string.credits_icons), style = MaterialTheme.typography.titleMedium)
        Text(
            link(R.string.credits_icons_body, "Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
            style = MaterialTheme.typography.bodyMedium,
        )

        val context = LocalContext.current
        val version = if (LocalInspectionMode.current) "0.0.0" else
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        Text(
            stringResource(R.string.credits_version, version),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LanguageChoice() {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(LanguageSetting.saved(context)) }
    val phone = stringResource(R.string.language_phone)
    Text(stringResource(R.string.language_title), style = MaterialTheme.typography.titleMedium)
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected?.let(LanguageSetting::nativeName) ?: phone, Modifier.weight(1f))
            Text("▾")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (listOf<String?>(null) + LanguageSetting.TAGS).forEach { tag ->
                DropdownMenuItem(
                    text = { Text(tag?.let(LanguageSetting::nativeName) ?: phone) },
                    onClick = {
                        open = false
                        if (tag != selected) {
                            selected = tag
                            LanguageSetting.save(context, tag)
                            // Restarts the screen so every text picks up the new language.
                            context.findActivity()?.recreate()
                        }
                    },
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun link(@StringRes sentence: Int, text: String, url: String) = buildAnnotatedString {
    // The sentence holds the licence name as %1$s; it becomes the link.
    val marker = "\u0000"
    val (before, after) = stringResource(sentence, marker).split(marker).let { it.first() to it.getOrElse(1) { "" } }
    append(before)
    withLink(
        LinkAnnotation.Url(
            url,
            TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)),
        ),
    ) { append(text) }
    append(after)
}

@Preview(showBackground = true)
@Composable
internal fun CreditsPreview() {
    GrabPrepTheme { CreditsContent(onOpenPrivacyPolicy = {}, onShowTutorial = {}) }
}
