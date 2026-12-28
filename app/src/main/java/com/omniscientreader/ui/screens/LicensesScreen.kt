package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.ui.components.*

/**
 * Credits and licence texts. WordNet's licence requires its copyright notice and full text to accompany every
 * copy of the data, including this app's modified copy, so it is shown here in full.
 */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val wordnet = remember { runCatching { context.assets.open("licenses/wordnet.txt").bufferedReader().use { it.readText() } }.getOrDefault("(licence file missing)") }
    HalftoneBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BackButton(onBack)
            Text("About and licences", fontSize = 30.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reading text in pictures", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("Panel Reader finds the text in your selected box with Google ML Kit text recognition. " +
                        "The model is built into this app and runs on your phone, so the picture is not sent to Google or anyone else. " +
                        "ML Kit is provided under the ML Kit Terms of Service: https://developers.google.com/ml-kit/terms", fontSize = 15.sp)
                }
            }
            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("App libraries", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("Built with AndroidX, Jetpack Compose, Room, DataStore and Navigation, all under the Apache License 2.0 (https://www.apache.org/licenses/LICENSE-2.0).", fontSize = 15.sp)
                }
            }
            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Word meanings", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("Meanings and examples come from WordNet 3.0, a lexical database made by Princeton University. " +
                        "This app uses a modified copy of it (reformatted for fast lookup, one meaning per word and part of speech). " +
                        "Princeton University does not endorse this app.", fontSize = 15.sp)
                    Text(wordnet.trim(), fontSize = 12.sp, fontFamily = FontFamily.Monospace, lineHeight = 16.sp)
                }
            }
        }
    }
}
