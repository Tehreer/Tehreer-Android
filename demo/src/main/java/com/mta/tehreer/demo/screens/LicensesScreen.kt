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

package com.mta.tehreer.demo.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val background = MaterialTheme.colorScheme.background.toArgb()

    DemoScaffold(title = "Open Source Licenses", onBack = onBack, isScrollable = false) {
        if (LocalInspectionMode.current) {
            Text("The licenses of the libraries are shown here.", modifier = Modifier.padding(16.dp))
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        setBackgroundColor(background)
                        loadUrl("file:///android_asset/OpenSourceLicenses.html")
                    }
                }
            )
        }
    }
}

@Preview
@Composable
private fun LicensesPreview() {
    DemoTheme {
        LicensesScreen(onBack = {})
    }
}
