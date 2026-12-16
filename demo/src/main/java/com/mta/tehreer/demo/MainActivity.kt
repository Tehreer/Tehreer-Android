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

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.mta.tehreer.demo.screens.BidiScreen
import com.mta.tehreer.demo.screens.GlyphInfoScreen
import com.mta.tehreer.demo.screens.GlyphsScreen
import com.mta.tehreer.demo.screens.HomeScreen
import com.mta.tehreer.demo.screens.StyledTextScreen
import com.mta.tehreer.demo.screens.LicensesScreen
import com.mta.tehreer.demo.screens.ShapingScreen
import com.mta.tehreer.demo.screens.ScrollableTextScreen
import com.mta.tehreer.demo.screens.TypefaceInfoScreen
import com.mta.tehreer.demo.screens.VariableFontsScreen
import com.mta.tehreer.demo.ui.DemoTheme

/** The screens of the demo that the home screen lists. */
enum class Destination(val title: String, val summary: String) {
    Home("Tehreer Demo", ""),
    Bidi("Bidirectional Algorithm", "Resolve embedding levels and visual runs"),
    TypefaceInfo("Typeface Information", "Names and metrics of a loaded typeface"),
    Glyphs("Typeface Glyphs", "Browse every glyph by its glyph ID"),
    Shaping("OpenType Shaping", "Inspect glyph IDs, offsets and advances"),
    StyledText("Styled Text", "Mixed-script text with tappable links"),
    ScrollableText("Scrollable Text", "Long, colour-annotated text that scrolls"),
    VariableFonts("Variable Fonts", "Axes, instances and colour palettes"),
    Licenses("Open Source Licenses", "The libraries that Tehreer is built from")
}

/** The screen of one glyph of a font, which the glyph grid opens. */
data class GlyphInfo(val fontId: String, val glyphId: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DemoTheme {
                DemoApp()
            }
        }
    }
}

@Composable
private fun DemoApp() {
    val backStack = remember { mutableStateListOf<Any>(Destination.Home) }
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    NavDisplay(
        backStack = backStack,
        onBack = goBack,
        entryProvider = { key ->
            NavEntry(key) {
                when (key) {
                    is GlyphInfo -> GlyphInfoScreen(
                        key,
                        onGlyph = { backStack[backStack.lastIndex] = key.copy(glyphId = it) },
                        onBack = goBack
                    )
                    is Destination -> when (key) {
                    Destination.Home -> HomeScreen(onOpen = { backStack.add(it) })
                    Destination.Bidi -> BidiScreen(onBack = goBack)
                    Destination.TypefaceInfo -> TypefaceInfoScreen(onBack = goBack)
                    Destination.Glyphs -> GlyphsScreen(
                        onOpenGlyph = { font, glyphId -> backStack.add(GlyphInfo(font.id, glyphId)) },
                        onBack = goBack
                    )
                    Destination.Shaping -> ShapingScreen(onBack = goBack)
                    Destination.StyledText -> StyledTextScreen(onBack = goBack)
                    Destination.ScrollableText -> ScrollableTextScreen(onBack = goBack)
                    Destination.VariableFonts -> VariableFontsScreen(onBack = goBack)
                    Destination.Licenses -> LicensesScreen(onBack = goBack)
                    }
                    else -> Unit
                }
            }
        }
    )
}
