/*
 * Copyright (C) 2026 Muhammad Tayyab Akram
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.mta.tehreer.demo

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.mta.tehreer.font.FontFile
import com.mta.tehreer.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** A font of the demo, as the pickers show it. */
class FontOption(val id: String, val label: String, val asset: String)

/** The fonts that are bundled with the demo, and the way to load them once. */
object Fonts {
    val text = listOf(
        FontOption("taj", "AlQalam Taj Nastaleeq", "TajNastaleeq.ttf"),
        FontOption("mehr", "Mehr Nastaliq Web", "MehrNastaliq.ttf"),
        FontOption("nafees", "Nafees Web Naskh", "NafeesWeb.ttf")
    )

    /** The font of the Quran screen only; it has no Latin or Urdu letters. */
    val quran = FontOption("noorehuda", "Noorehuda", "Noorehuda.ttf")

    val variable = listOf(
        FontOption("rocher", "RocherColor", "vfonts/RocherColor.ttf"),
        FontOption("decovar", "Decovar Alpha", "vfonts/Decovar Alpha.ttf"),
        FontOption("sudo", "Sudo", "vfonts/Sudo.ttf"),
        FontOption("league", "League Mono", "vfonts/League Mono.ttf")
    )

    val defaultText = text.first()

    // The files stay alive for the whole run, because every screen shares them.
    private val files = HashMap<String, FontFile>()

    @Synchronized
    fun load(context: Context, option: FontOption): FontFile {
        return files.getOrPut(option.id) {
            // It is better to copy the font into the files directory for performance reasons.
            val target = File(context.filesDir, option.asset.substringAfterLast('/'))
            if (!target.exists()) {
                context.assets.open(option.asset).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
            FontFile(target)
        }
    }
}

/** Loads a font in the background, and gives `null` until it arrives. */
@Composable
fun rememberFontFile(option: FontOption): State<FontFile?> {
    val context = LocalContext.current.applicationContext
    return produceState<FontFile?>(null, option) {
        value = null
        value = withContext(Dispatchers.IO) { Fonts.load(context, option) }
    }
}

/** Loads the first typeface of a font in the background, and gives `null` until it arrives. */
@Composable
fun rememberTypeface(option: FontOption): State<Typeface?> {
    val file = rememberFontFile(option)
    return produceState<Typeface?>(null, file.value) {
        value = file.value?.typefaces?.get(0)
    }
}
