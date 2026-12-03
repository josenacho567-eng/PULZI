package com.example.pulzy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.ui.theme.*

@Preview(
    name = "PULZI · Carga",
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun SplashScreenPreview() {
    PulzyTheme {
        SplashScreen()
    }
}

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .safeDrawingPadding()
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PulziStatusPill(
                text = "LA PAZ · ESTUDIANTE",
                tone = StatusTone.Purple
            )

            PulziBrandMark(fontSize = 52.sp)

            Text(
                text = "Planes reales.\nGente de tu universidad.",
                color = Ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 25.sp,
                letterSpacing = (-0.4).sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Tu ciudad, tu gente, tu plan.",
                color = Muted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            CircularProgressIndicator(
                color = Violet,
                trackColor = VioletSoft,
                strokeWidth = 3.dp,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = "Diseñado para estudiantes de La Paz",
            color = Muted,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}
