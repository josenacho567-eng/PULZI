package com.example.pulzy.ui.calendar

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.example.pulzy.ui.theme.Ink
import com.example.pulzy.ui.theme.Line
import com.example.pulzy.ui.theme.Muted
import com.example.pulzy.ui.theme.Paper
import com.example.pulzy.ui.theme.Red
import com.example.pulzy.ui.theme.RedSoft
import com.example.pulzy.ui.theme.Violet
import com.example.pulzy.ui.theme.VioletSoft
import com.example.pulzy.ui.theme.Yellow

/**
 * Paleta de colores para el calendario PULZI basada en Material 3 y la guía de diseño del proyecto.
 */
object PulziCalendarColors {

    val holidayBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = RedSoft

    val holidayContent: Color
        @Composable
        @ReadOnlyComposable
        get() = Red

    val weekendBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = VioletSoft

    val weekendContent: Color
        @Composable
        @ReadOnlyComposable
        get() = Violet

    val normalBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = Paper

    val normalContent: Color
        @Composable
        @ReadOnlyComposable
        get() = Ink

    val outOfMonthContent: Color
        @Composable
        @ReadOnlyComposable
        get() = Muted.copy(alpha = 0.35f)

    val todayIndicator: Color
        @Composable
        @ReadOnlyComposable
        get() = Yellow

    val selectedBorder: Color
        @Composable
        @ReadOnlyComposable
        get() = Ink

    val gridLine: Color
        @Composable
        @ReadOnlyComposable
        get() = Line
}
