package com.enmedia.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enmedia.app.ui.theme.ENColors

enum class PlatformItem(
    val id: String,
    val label: String,
    val placeholder: String
) {
    YOUTUBE("youtube", "YouTube", "https://youtube.com/..."),
    TIKTOK("tiktok", "TikTok", "https://tiktok.com/..."),
    INSTAGRAM("instagram", "Instagram", "https://instagram.com/..."),
    FACEBOOK("facebook", "Facebook", "https://facebook.com/..."),
    PINTEREST("pinterest", "Pinterest", "https://pinterest.com/..."),
    VK("vk", "VK Видео", "https://vk.com/video..."),
    X("x", "X", "https://x.com/..."),
    REDDIT("reddit", "Reddit", "https://reddit.com/..."),
    TWITCH("twitch", "Twitch", "https://twitch.tv/..."),
    SOUNDCLOUD("soundcloud", "SoundCloud", "https://soundcloud.com/..."),
    BANDCAMP("bandcamp", "Bandcamp", "https://bandcamp.com/..."),
    RUTUBE("rutube", "Rutube", "https://rutube.ru/..."),
    DZEN("dzen", "Дзен", "https://dzen.ru/..."),
    VIMEO("vimeo", "Vimeo", "https://vimeo.com/..."),
    ARCHIVE("archive", "Archive", "https://archive.org/...")
}

fun detectPlatformFromUrl(url: String): PlatformItem {
    val u = url.lowercase()
    return when {
        "tiktok" in u -> PlatformItem.TIKTOK
        "insta" in u -> PlatformItem.INSTAGRAM
        "facebook.com" in u || "fb.watch" in u || "fb.com" in u -> PlatformItem.FACEBOOK
        "pin" in u -> PlatformItem.PINTEREST
        "vk.com" in u || "vkvideo" in u -> PlatformItem.VK
        "x.com" in u || "twitter" in u -> PlatformItem.X
        "reddit" in u || "redd.it" in u -> PlatformItem.REDDIT
        "twitch" in u -> PlatformItem.TWITCH
        "soundcloud" in u -> PlatformItem.SOUNDCLOUD
        "bandcamp" in u -> PlatformItem.BANDCAMP
        "rutube" in u -> PlatformItem.RUTUBE
        "dzen.ru" in u -> PlatformItem.DZEN
        "vimeo" in u -> PlatformItem.VIMEO
        "archive.org" in u -> PlatformItem.ARCHIVE
        else -> PlatformItem.YOUTUBE
    }
}

@Composable
fun PlatformStrip(
    selected: PlatformItem,
    onSelect: (PlatformItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        PlatformItem.entries.forEach { item ->
            val active = item == selected
            Column(
                modifier = Modifier
                    .width(66.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (active) Color(0xFF17171C) else Color(0xFF08080A))
                    .border(
                        width = 1.dp,
                        color = if (active) Color(0x3DFFFFFF) else ENColors.BorderSubtle,
                        shape = RoundedCornerShape(13.dp)
                    )
                    .clickable { onSelect(item) }
                    .padding(vertical = 6.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlatformLogo(item = item, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.label,
                    color = if (active) ENColors.TextPrimary else ENColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
private fun PlatformLogo(item: PlatformItem, modifier: Modifier = Modifier) {
    when (item) {
        PlatformItem.YOUTUBE -> Canvas(modifier) {
            drawRoundRect(
                color = Color(0xFFFF0000),
                topLeft = Offset(size.width * 0.03f, size.height * 0.17f),
                size = Size(size.width * 0.94f, size.height * 0.66f),
                cornerRadius = CornerRadius(size.width * 0.21f, size.width * 0.21f)
            )
            val p = Path().apply {
                moveTo(size.width * 0.41f, size.height * 0.35f)
                lineTo(size.width * 0.67f, size.height * 0.50f)
                lineTo(size.width * 0.41f, size.height * 0.65f)
                close()
            }
            drawPath(p, Color.White)
        }

        PlatformItem.TIKTOK -> Box(modifier, contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                drawRoundRect(
                    color = Color(0xFF111114),
                    cornerRadius = CornerRadius(size.width * 0.25f)
                )
                drawCircle(
                    color = Color(0xFF25F4EE),
                    radius = size.width * 0.13f,
                    center = Offset(size.width * 0.42f, size.height * 0.64f)
                )
                drawCircle(
                    color = Color(0xFFFE2C55),
                    radius = size.width * 0.13f,
                    center = Offset(size.width * 0.47f, size.height * 0.67f)
                )
            }
            Text("♪", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        }

        PlatformItem.INSTAGRAM -> Canvas(modifier) {
            val brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFDF497),
                    Color(0xFFFD5949),
                    Color(0xFFD6249F),
                    Color(0xFF285AEB)
                ),
                start = Offset(0f, size.height),
                end = Offset(size.width, 0f)
            )
            drawRoundRect(brush = brush, cornerRadius = CornerRadius(size.width * 0.27f))
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(size.width * 0.21f, size.height * 0.21f),
                size = Size(size.width * 0.58f, size.height * 0.58f),
                cornerRadius = CornerRadius(size.width * 0.17f),
                style = Stroke(width = size.width * 0.07f)
            )
            drawCircle(
                color = Color.White,
                radius = size.width * 0.14f,
                style = Stroke(width = size.width * 0.07f)
            )
            drawCircle(
                color = Color.White,
                radius = size.width * 0.045f,
                center = Offset(size.width * 0.67f, size.height * 0.33f)
            )
        }

        PlatformItem.FACEBOOK -> Box(
            modifier
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF1877F2)),
            contentAlignment = Alignment.Center
        ) {
            Text("f", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        PlatformItem.PINTEREST -> Box(
            modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFE60023)),
            contentAlignment = Alignment.Center
        ) {
            Text("P", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        }

        PlatformItem.VK -> Box(
            modifier
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF0077FF)),
            contentAlignment = Alignment.Center
        ) {
            Text("VK", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
        }

        PlatformItem.X -> Box(
            modifier
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF18181C))
                .border(0.8.dp, Color(0x33FFFFFF), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("𝕏", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        PlatformItem.REDDIT -> Canvas(modifier) {
            drawCircle(color = Color(0xFFFF4500), radius = size.width * 0.48f)
            drawCircle(color = Color.White, radius = size.width * 0.27f, center = Offset(size.width * 0.5f, size.height * 0.56f))
            drawCircle(color = Color(0xFFFF4500), radius = size.width * 0.055f, center = Offset(size.width * 0.40f, size.height * 0.53f))
            drawCircle(color = Color(0xFFFF4500), radius = size.width * 0.055f, center = Offset(size.width * 0.60f, size.height * 0.53f))
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.5f, size.height * 0.32f),
                end = Offset(size.width * 0.62f, size.height * 0.20f),
                strokeWidth = size.width * 0.06f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = size.width * 0.06f, center = Offset(size.width * 0.66f, size.height * 0.22f))
        }

        PlatformItem.TWITCH -> Canvas(modifier) {
            drawRoundRect(color = Color(0xFF9146FF), cornerRadius = CornerRadius(size.width * 0.26f))
            val p = Path().apply {
                moveTo(size.width * 0.24f, size.height * 0.22f)
                lineTo(size.width * 0.78f, size.height * 0.22f)
                lineTo(size.width * 0.78f, size.height * 0.60f)
                lineTo(size.width * 0.58f, size.height * 0.78f)
                lineTo(size.width * 0.44f, size.height * 0.78f)
                lineTo(size.width * 0.34f, size.height * 0.87f)
                lineTo(size.width * 0.34f, size.height * 0.78f)
                lineTo(size.width * 0.24f, size.height * 0.78f)
                close()
            }
            drawPath(p, Color.White)
            drawRect(Color(0xFF9146FF), Offset(size.width * 0.46f, size.height * 0.35f), Size(size.width * 0.08f, size.height * 0.20f))
            drawRect(Color(0xFF9146FF), Offset(size.width * 0.61f, size.height * 0.35f), Size(size.width * 0.08f, size.height * 0.20f))
        }

        PlatformItem.SOUNDCLOUD -> Canvas(modifier) {
            drawRoundRect(color = Color(0xFFFF5500), cornerRadius = CornerRadius(size.width * 0.26f))
            drawRect(Color.White, Offset(size.width * 0.17f, size.height * 0.52f), Size(size.width * 0.07f, size.height * 0.18f))
            drawRect(Color.White, Offset(size.width * 0.28f, size.height * 0.45f), Size(size.width * 0.07f, size.height * 0.25f))
            drawRect(Color.White, Offset(size.width * 0.39f, size.height * 0.39f), Size(size.width * 0.07f, size.height * 0.31f))
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(size.width * 0.49f, size.height * 0.38f),
                size = Size(size.width * 0.35f, size.height * 0.32f),
                cornerRadius = CornerRadius(size.width * 0.16f)
            )
        }

        PlatformItem.BANDCAMP -> Canvas(modifier) {
            drawRoundRect(color = Color(0xFF1DA0C3), cornerRadius = CornerRadius(size.width * 0.26f))
            val p = Path().apply {
                moveTo(size.width * 0.17f, size.height * 0.67f)
                lineTo(size.width * 0.35f, size.height * 0.33f)
                lineTo(size.width * 0.83f, size.height * 0.33f)
                lineTo(size.width * 0.65f, size.height * 0.67f)
                close()
            }
            drawPath(p, Color.White)
        }

        PlatformItem.RUTUBE -> Box(
            modifier
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF101A2C)),
            contentAlignment = Alignment.Center
        ) {
            Text("R", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    color = Color(0xFFFF1E2D),
                    radius = size.width * 0.11f,
                    center = Offset(size.width * 0.76f, size.height * 0.26f)
                )
            }
        }

        PlatformItem.DZEN -> Canvas(modifier) {
            drawRoundRect(color = Color(0xFF0B0B0D), cornerRadius = CornerRadius(size.width * 0.26f))
            drawRoundRect(
                color = Color(0x2BFFFFFF),
                cornerRadius = CornerRadius(size.width * 0.26f),
                style = Stroke(width = size.width * 0.04f)
            )
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = size.width * 0.38f
            val inner = size.width * 0.09f
            val p = Path().apply {
                moveTo(cx, cy - r)
                quadraticTo(cx + inner, cy - inner, cx + r, cy)
                quadraticTo(cx + inner, cy + inner, cx, cy + r)
                quadraticTo(cx - inner, cy + inner, cx - r, cy)
                quadraticTo(cx - inner, cy - inner, cx, cy - r)
                close()
            }
            drawPath(p, Color.White)
        }

        PlatformItem.VIMEO -> Box(
            modifier
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF1AB7EA)),
            contentAlignment = Alignment.Center
        ) {
            Text("v", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        PlatformItem.ARCHIVE -> Canvas(modifier) {
            drawRoundRect(color = Color(0xFF1C1A16), cornerRadius = CornerRadius(size.width * 0.26f))
            val gold = Color(0xFFE8B86D)
            val roof = Path().apply {
                moveTo(size.width * 0.50f, size.height * 0.18f)
                lineTo(size.width * 0.19f, size.height * 0.34f)
                lineTo(size.width * 0.81f, size.height * 0.34f)
                close()
            }
            drawPath(roof, gold)
            drawRect(Color.White, Offset(size.width * 0.28f, size.height * 0.42f), Size(size.width * 0.09f, size.height * 0.28f))
            drawRect(Color.White, Offset(size.width * 0.455f, size.height * 0.42f), Size(size.width * 0.09f, size.height * 0.28f))
            drawRect(Color.White, Offset(size.width * 0.63f, size.height * 0.42f), Size(size.width * 0.09f, size.height * 0.28f))
            drawRect(gold, Offset(size.width * 0.20f, size.height * 0.74f), Size(size.width * 0.60f, size.height * 0.08f))
        }
    }
}
