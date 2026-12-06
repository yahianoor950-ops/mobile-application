package com.example.an00_androidapplication

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MetLogo(width: Dp) {
    val height = width * 0.78f

    Box(Modifier.width(width).height(height)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun x(v: Float) = v * w
            fun y(v: Float) = v * h

            val navyDark = Color(0xFF071A3A)
            val navy = Color(0xFF1B5FA8)
            val navyMid = Color(0xFF123A73)
            val goldDark = Color(0xFFA87008)
            val gold = Color(0xFFF3CC55)

            val swoosh = Path().apply {
                moveTo(x(0.02f), y(0.84f))
                quadraticTo(x(0.45f), y(1.12f), x(0.96f), y(0.66f))
                quadraticTo(x(0.50f), y(0.96f), x(0.02f), y(0.84f))
                close()
            }
            drawPath(
                swoosh,
                Brush.horizontalGradient(listOf(goldDark, gold, goldDark), startX = x(0.02f), endX = x(0.96f))
            )

            val dome = Path().apply {
                moveTo(x(0.10f), y(0.36f))
                quadraticTo(x(0.50f), y(-0.12f), x(0.90f), y(0.36f))
                quadraticTo(x(0.50f), y(0.10f), x(0.10f), y(0.36f))
                close()
            }
            drawPath(
                dome,
                Brush.horizontalGradient(listOf(navyDark, navy, navyDark), startX = x(0.10f), endX = x(0.90f))
            )
            val rib = Path().apply {
                moveTo(x(0.30f), y(0.37f))
                quadraticTo(x(0.50f), y(0.12f), x(0.70f), y(0.37f))
            }
            drawPath(rib, color = navyMid, style = Stroke(width = h * 0.007f))

            drawOval(navyMid, topLeft = Offset(x(0.455f), y(0.06f)), size = Size(x(0.09f), y(0.08f)))
            drawLine(navyMid, Offset(x(0.50f), y(0.06f)), Offset(x(0.50f), y(0.0f)), strokeWidth = h * 0.006f)
            val flag = Path().apply {
                moveTo(x(0.50f), y(0.0f))
                lineTo(x(0.58f), y(0.025f))
                lineTo(x(0.50f), y(0.05f))
                close()
            }
            drawPath(flag, Color(0xFFE5B53D))

            val purple = Color(0xFF6A5ACD)
            drawLine(purple, Offset(x(0.05f), y(0.405f)), Offset(x(0.95f), y(0.405f)), strokeWidth = h * 0.006f)
            drawLine(purple, Offset(x(0.05f), y(0.430f)), Offset(x(0.95f), y(0.430f)), strokeWidth = h * 0.006f)

            val yt = 0.455f
            val yb = 0.72f
            val letters = Brush.verticalGradient(
                0.00f to Color(0xFF7A4E00),
                0.28f to Color(0xFFF5D36B),
                0.50f to Color(0xFFC28A12),
                0.72f to Color(0xFFFFE9A2),
                1.00f to Color(0xFF8A5A06),
                startY = y(yt), endY = y(yb)
            )
            fun piece(vararg p: Pair<Float, Float>) {
                val path = Path()
                path.moveTo(x(p[0].first), y(p[0].second))
                for (i in 1 until p.size) path.lineTo(x(p[i].first), y(p[i].second))
                path.close()
                drawPath(path, letters)
            }
            fun rect(x0: Float, y0: Float, x1: Float, y1: Float) =
                piece(x0 to y0, x1 to y0, x1 to y1, x0 to y1)

            val bar = 0.066f
            val s = 0.075f
            val dd = 0.115f
            val mx0 = 0.07f
            val mx1 = 0.37f
            val mxm = (mx0 + mx1) / 2f
            val yv = yt + 0.175f
            rect(mx0, yt, mx0 + s, yb)
            rect(mx1 - s, yt, mx1, yb)
            piece(mx0 to yt, (mx0 + dd) to yt, (mxm + dd / 2f) to yv, (mxm - dd / 2f) to yv)
            piece((mx1 - dd) to yt, mx1 to yt, (mxm + dd / 2f) to yv, (mxm - dd / 2f) to yv)

            val ex0 = 0.435f
            val ex1 = 0.665f
            val ym = (yt + yb) / 2f
            rect(ex0, yt, ex0 + s, yb)
            rect(ex0, yt, ex1, yt + bar)
            rect(ex0, ym - bar / 2f, ex1 - 0.03f, ym + bar / 2f)
            rect(ex0, yb - bar, ex1, yb)

            val tx0 = 0.725f
            val tx1 = 0.945f
            val txm = (tx0 + tx1) / 2f
            rect(tx0, yt, tx1, yt + bar)
            rect(txm - s / 2f, yt, txm + s / 2f, yb)

            val dot = Color(0xFFD9A62E)
            drawCircle(dot, radius = x(0.017f), center = Offset(x(0.4025f), y(yb - 0.03f)))
            drawCircle(dot, radius = x(0.017f), center = Offset(x(0.695f), y(yb - 0.03f)))

            drawRoundRect(
                Brush.horizontalGradient(
                    listOf(Color(0xFF0A2147), navy, Color(0xFF0A2147)),
                    startX = x(0.03f), endX = x(0.97f)
                ),
                topLeft = Offset(x(0.03f), y(0.745f)),
                size = Size(x(0.94f), y(0.105f)),
                cornerRadius = CornerRadius(h * 0.015f)
            )
        }

        if (width >= 56.dp) {
            Box(
                Modifier
                    .offset(x = width * 0.03f, y = height * 0.745f)
                    .width(width * 0.94f)
                    .height(height * 0.105f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Misr  Engineering &Technology",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (width.value * 0.042f).sp,
                    letterSpacing = (width.value * 0.003f).sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}