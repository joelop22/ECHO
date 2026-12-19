package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** A still, low-contrast gradient; no layout, type, glass or player changes. */
internal val EchoBackground = Brush.linearGradient(listOf(Color(0xFF07090B),Color(0xFF111519),Color(0xFF090C0F)))
internal fun Modifier.echoBackground():Modifier = background(EchoBackground)
