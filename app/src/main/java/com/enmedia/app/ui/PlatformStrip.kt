package com.enmedia.app.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.enmedia.app.ui.theme.ENColors

enum class PlatformItem(
    val id: String,
    val label: String,
    val domain: String,
    val placeholder: String,
    val hostPatterns: List<String>
) {
    YOUTUBE("youtube", "YouTube", "youtube.com", "https://youtube.com/...", listOf("youtube.com", "youtu.be")),
    TIKTOK("tiktok", "TikTok", "tiktok.com", "https://tiktok.com/...", listOf("tiktok.com")),
    INSTAGRAM("instagram", "Instagram", "instagram.com", "https://instagram.com/...", listOf("instagram.com", "instagr.am")),
    FACEBOOK("facebook", "Facebook", "facebook.com", "https://facebook.com/...", listOf("facebook.com", "fb.watch", "fb.com")),
    PINTEREST("pinterest", "Pinterest", "pinterest.com", "https://pinterest.com/...", listOf("pinterest.", "pin.it")),
    VK("vk", "VK Видео", "vk.com", "https://vk.com/video...", listOf("vk.com", "vkvideo.ru", "vk.ru")),
    X("x", "X", "x.com", "https://x.com/...", listOf("x.com", "twitter.com")),
    REDDIT("reddit", "Reddit", "reddit.com", "https://reddit.com/...", listOf("reddit.com", "redd.it")),
    TWITCH("twitch", "Twitch", "twitch.tv", "https://twitch.tv/...", listOf("twitch.tv")),
    SOUNDCLOUD("soundcloud", "SoundCloud", "soundcloud.com", "https://soundcloud.com/...", listOf("soundcloud.com")),
    BANDCAMP("bandcamp", "Bandcamp", "bandcamp.com", "https://bandcamp.com/...", listOf("bandcamp.com")),
    RUTUBE("rutube", "Rutube", "rutube.ru", "https://rutube.ru/...", listOf("rutube.ru")),
    DZEN("dzen", "Дзен", "dzen.ru", "https://dzen.ru/...", listOf("dzen.ru")),
    VIMEO("vimeo", "Vimeo", "vimeo.com", "https://vimeo.com/...", listOf("vimeo.com")),
    ARCHIVE("archive", "Archive", "archive.org", "https://archive.org/...", listOf("archive.org"));

    val iconUrl: String
        get() = "https://www.google.com/s2/favicons?sz=128&domain=$domain"

    fun matchesUrl(url: String): Boolean {
        val lower = url.lowercase()
        return hostPatterns.any { lower.contains(it) }
    }
}

fun detectPlatformFromUrl(url: String): PlatformItem? {
    return PlatformItem.entries.firstOrNull { it.matchesUrl(url) }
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
                    .width(68.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (active) Color(0xFF17171C) else Color(0xFF08080A))
                    .border(
                        width = 1.dp,
                        color = if (active) Color(0x47FFFFFF) else ENColors.BorderSubtle,
                        shape = RoundedCornerShape(13.dp)
                    )
                    .clickable { onSelect(item) }
                    .padding(vertical = 6.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF141418)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = item.iconUrl,
                        contentDescription = item.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                    )
                }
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
