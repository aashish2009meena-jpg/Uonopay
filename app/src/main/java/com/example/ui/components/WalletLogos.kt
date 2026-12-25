package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R

/**
 * Renders the authentic PhonePe, MobiKwik, and Paytm UPI logo drawables
 * extracted from the user's reference screenshot.
 */
@Composable
fun WalletProviderLogo(
    provider: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val key = provider.trim().lowercase()
    val corner = (size.value * 0.24f).dp
    val resId = when {
        key.contains("phonepe") -> R.drawable.img_logo_phonepe
        key.contains("mobikwik") -> R.drawable.img_logo_mobikwik
        key.contains("paytm") -> R.drawable.img_logo_paytm
        else -> null
    }

    if (resId != null) {
        val isPaytm = key.contains("paytm")
        val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(corner))
                .background(Color.White)
                .then(
                    if (isPaytm) Modifier.border(1.dp, Color(0xFFDCE4EC), RoundedCornerShape(corner))
                    else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = resId,
                contentDescription = "$provider logo",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isPaytm) Modifier.padding(2.dp) else Modifier),
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(corner))
                .background(Color(0xFF069C5E)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = provider.take(1).uppercase(),
                fontSize = (size.value * 0.48f).sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
        }
    }
}
