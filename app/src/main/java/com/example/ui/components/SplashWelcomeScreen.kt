package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AurumTokens
import com.example.ui.theme.VazirFontFamily
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun SplashWelcomeScreen(
    preferPersian: Boolean,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val fade = remember { Animatable(0f) }
    val pulse = remember { Animatable(0.4f) }

    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        pulse.animateTo(
            1f,
            infiniteRepeatable(tween(1600), RepeatMode.Reverse)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF03050A), Color(0xFF0B1220), Color(0xFF121A2B))
                )
            )
    ) {
        // Ambient gold orbs
        Canvas(Modifier.fillMaxSize().alpha(0.55f)) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x55F2C14E), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.18f),
                    radius = size.minDimension * 0.45f
                ),
                radius = size.minDimension * 0.45f,
                center = Offset(size.width * 0.2f, size.height * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x3322D3EE), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.35f),
                    radius = size.minDimension * 0.4f
                ),
                radius = size.minDimension * 0.4f,
                center = Offset(size.width * 0.85f, size.height * 0.35f)
            )
        }

        // Stylized gold path chart
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.Center)
                .alpha(0.35f + pulse.value * 0.25f)
                .padding(horizontal = 24.dp)
        ) {
            val path = Path()
            val n = 48
            for (i in 0..n) {
                val x = size.width * i / n
                val wave = sin(i * 0.35f) * size.height * 0.18f
                val trend = -size.height * 0.15f * i / n
                val y = size.height * 0.62f + wave + trend
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path,
                color = Color(0xFFF2C14E),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 40.dp)
                .alpha(fade.value),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "AURUM",
                    fontFamily = VazirFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    color = colors.goldBright,
                    letterSpacing = 6.sp
                )
                Text(
                    text = if (preferPersian) "میز کار طلا · هوش مصنوعی" else "Gold workstation · AI",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (preferPersian)
                        "چارت زنده، تحلیل SP2L، اخبار ماکرو و ربات مجازی — یک میز حرفه‌ای در جیب شما."
                    else
                        "Live chart, SP2L analysis, macro news & paper robot — a pro desk in your pocket.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onEnter,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.gold,
                        contentColor = Color(0xFF110D03)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = if (preferPersian) "ورود به میز کار" else "Enter workstation",
                        fontFamily = VazirFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (preferPersian) "حساب مجازی · بدون اتصال بروکر" else "Paper account · no broker login",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }
        }
    }
}
