package com.enmedia.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.enmedia.app.engine.DownloadStatus
import com.enmedia.app.engine.DownloadTask
import com.enmedia.app.engine.MediaMode
import com.enmedia.app.engine.ProbedMedia
import com.enmedia.app.engine.RealFormatOption
import com.enmedia.app.ui.theme.ENColors

@Composable
fun ENmediaRoot(
    state: MainUiState,
    engineReady: Boolean,
    engineError: String?,
    onSelectTab: (AppTab) -> Unit,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onProbe: () -> Unit,
    onSelectMode: (MediaMode) -> Unit,
    onSelectOption: (RealFormatOption) -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: (String) -> Unit,
    onSetHistoryFilter: (MediaMode?) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onToggleSponsor: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onImportCookies: () -> Unit,
    onClearCookies: () -> Unit,
    onUpdateEngine: () -> Unit,
    onDismissToast: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ENColors.BgVoid)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBrandBar(
                engineReady = engineReady,
                engineError = engineError,
                showUpdatePill = state.tab == AppTab.SETTINGS,
                engineStatusText = state.engineStatusText,
                onUpdateClick = onUpdateEngine
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (state.tab) {
                    AppTab.HOME -> HomeScreen(
                        state = state,
                        engineReady = engineReady,
                        onUrlChange = onUrlChange,
                        onClearUrl = onClearUrl,
                        onProbe = onProbe,
                        onSelectMode = onSelectMode,
                        onSelectOption = onSelectOption,
                        onStartDownload = onStartDownload,
                        onToggleSubtitles = onToggleSubtitles
                    )
                    AppTab.QUEUE -> QueueScreen(
                        state = state,
                        onCancelDownload = onCancelDownload,
                        onSetHistoryFilter = onSetHistoryFilter,
                        onDeleteHistory = onDeleteHistory
                    )
                    AppTab.SETTINGS -> SettingsScreen(
                        state = state,
                        onToggleSponsor = onToggleSponsor,
                        onToggleSubtitles = onToggleSubtitles,
                        onImportCookies = onImportCookies,
                        onClearCookies = onClearCookies,
                        onUpdateEngine = onUpdateEngine
                    )
                }
            }
        }

        state.toastMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 74.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ENColors.BgElevated)
                    .border(1.dp, ENColors.BorderStrong, RoundedCornerShape(999.dp))
                    .clickable { onDismissToast() }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = msg,
                    color = ENColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FloatingDock(
            selectedTab = state.tab,
            activeCount = state.activeDownloads.size,
            onSelectTab = onSelectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 10.dp, start = 14.dp, end = 14.dp)
        )
    }
}

@Composable
private fun TopBrandBar(
    engineReady: Boolean,
    engineError: String?,
    showUpdatePill: Boolean,
    engineStatusText: String,
    onUpdateClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFF121215))
                    .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = ENColors.TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "ENmedia",
                    color = ENColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        engineError != null -> "Ошибка ядра"
                        !engineReady -> "Запуск yt-dlp..."
                        else -> "Видео · Аудио · Фото"
                    },
                    color = if (engineError != null) ENColors.AccentRed else ENColors.TextMuted,
                    fontSize = 10.5.sp
                )
            }
        }

        if (showUpdatePill) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF121215))
                    .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(999.dp))
                    .clickable { onUpdateClick() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = engineStatusText,
                    color = ENColors.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    state: MainUiState,
    engineReady: Boolean,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onProbe: () -> Unit,
    onSelectMode: (MediaMode) -> Unit,
    onSelectOption: (RealFormatOption) -> Unit,
    onStartDownload: () -> Unit,
    onToggleSubtitles: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val detectedPlatform = detectPlatformFromUrl(state.urlInput)
    var selectedPlatform by remember(state.urlInput) { mutableStateOf(detectedPlatform) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ENColors.BgCard)
                .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(22.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "Ссылка на медиа",
                color = ENColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ENColors.BgInput)
                    .border(1.dp, ENColors.BorderStrong, RoundedCornerShape(14.dp))
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = ENColors.TextMuted,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (state.urlInput.isEmpty()) {
                        Text(
                            text = selectedPlatform.placeholder,
                            color = ENColors.TextMuted,
                            fontSize = 12.5.sp,
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = state.urlInput,
                        onValueChange = onUrlChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = ENColors.TextPrimary,
                            fontSize = 12.5.sp
                        ),
                        cursorBrush = SolidColor(ENColors.TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (state.urlInput.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A1A1F))
                            .clickable { onClearUrl() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Очистить",
                            tint = ENColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1A1A1F))
                        .border(1.dp, ENColors.BorderStrong, RoundedCornerShape(10.dp))
                        .clickable {
                            val clip = clipboard.getText()?.text?.trim()
                            if (!clip.isNullOrBlank()) {
                                onUrlChange(clip)
                            }
                        }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = ENColors.TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Вставить",
                        color = ENColors.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))

            PlatformStrip(
                selected = selectedPlatform,
                onSelect = { selectedPlatform = it }
            )

            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (engineReady && !state.isProbing) ENColors.InkCta else Color(0xFF232329))
                    .clickable(enabled = engineReady && !state.isProbing) { onProbe() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (state.isProbing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = ENColors.TextPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Проверка форматов...",
                        color = ENColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (engineReady) ENColors.InkCtaText else ENColors.TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (engineReady) "Проверить ссылку" else "Загрузка yt-dlp...",
                        color = if (engineReady) ENColors.InkCtaText else ENColors.TextMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        state.probeError?.let { err ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ENColors.AccentRedDim)
                    .border(1.dp, ENColors.AccentRed.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = err,
                    color = ENColors.AccentRed,
                    fontSize = 12.sp
                )
            }
        }

        val media = state.probedMedia
        if (media != null && state.selectedMode != null && state.selectedOption != null) {
            RealPreviewCard(
                media = media,
                selectedMode = state.selectedMode,
                selectedOption = state.selectedOption,
                embedSubtitles = state.embedSubtitles,
                onSelectMode = onSelectMode,
                onSelectOption = onSelectOption,
                onToggleSubtitles = onToggleSubtitles,
                onStartDownload = onStartDownload
            )
        } else if (!state.isProbing && state.probeError == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ENColors.BgCard)
                    .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Вставьте ссылку и нажмите «Проверить ссылку»",
                    color = ENColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Показываются только реально доступные на сервере видео со звуком, нативное аудио (Opus, AAC и др.) и фото.",
                    color = ENColors.TextMuted,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RealPreviewCard(
    media: ProbedMedia,
    selectedMode: MediaMode,
    selectedOption: RealFormatOption,
    embedSubtitles: Boolean,
    onSelectMode: (MediaMode) -> Unit,
    onSelectOption: (RealFormatOption) -> Unit,
    onToggleSubtitles: () -> Unit,
    onStartDownload: () -> Unit
) {
    val options = when (selectedMode) {
        MediaMode.VIDEO -> media.videoOptions
        MediaMode.AUDIO -> media.audioOptions
        MediaMode.PHOTO -> media.photoOptions
    }
    val ctaBg = when (selectedMode) {
        MediaMode.VIDEO -> ENColors.InkCta
        MediaMode.AUDIO -> ENColors.AccentAmber
        MediaMode.PHOTO -> ENColors.AccentMint
    }
    val ctaText = when (selectedMode) {
        MediaMode.VIDEO -> ENColors.InkCtaText
        MediaMode.AUDIO -> Color(0xFF0B0803)
        MediaMode.PHOTO -> Color(0xFF04100B)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ENColors.BgCard)
            .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(22.dp))
    ) {
        if (media.thumbnailUrl != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(Color(0xFF08080A))
            ) {
                AsyncImage(
                    model = media.thumbnailUrl,
                    contentDescription = "Превью",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xB8000000)),
                                startY = 120f
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xE624242A), Color(0xEB0C0C0F))
                                )
                            )
                            .border(1.dp, Color(0x38FFFFFF), RoundedCornerShape(999.dp))
                            .padding(horizontal = 11.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = media.platform,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xC7000000))
                            .border(1.dp, Color(0x29FFFFFF), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = media.durationFormatted,
                            color = ENColors.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = media.title,
                color = ENColors.TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${media.uploader} · ${media.platform}",
                color = ENColors.TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val modes = media.availableModes
            if (modes.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF060607))
                        .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(13.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    modes.forEach { mode ->
                        val active = mode == selectedMode
                        val activeColor = when (mode) {
                            MediaMode.VIDEO -> ENColors.TextPrimary
                            MediaMode.AUDIO -> ENColors.AccentAmber
                            MediaMode.PHOTO -> ENColors.AccentMint
                        }
                        val icon = when (mode) {
                            MediaMode.VIDEO -> Icons.Rounded.Videocam
                            MediaMode.AUDIO -> Icons.Rounded.GraphicEq
                            MediaMode.PHOTO -> Icons.Rounded.Image
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) ENColors.BgTabActive else Color.Transparent)
                                .border(
                                    width = if (active) 1.dp else 0.dp,
                                    color = if (active) Color(0x24FFFFFF) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectMode(mode) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) activeColor else ENColors.TextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = mode.labelRu,
                                color = if (active) activeColor else ENColors.TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { opt ->
                    val active = opt.id == selectedOption.id
                    val activeBg = when (selectedMode) {
                        MediaMode.VIDEO -> ENColors.InkCta
                        MediaMode.AUDIO -> ENColors.AccentAmber
                        MediaMode.PHOTO -> ENColors.AccentMint
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) activeBg else Color(0xFF08080A))
                            .border(
                                width = 1.dp,
                                color = if (active) activeBg else ENColors.BorderSubtle,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectOption(opt) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = opt.label,
                            color = if (active) ctaText else ENColors.TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            if (selectedMode == MediaMode.VIDEO) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ENColors.BorderSubtle)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Встроить субтитры (если есть)",
                        color = ENColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = embedSubtitles,
                        onCheckedChange = { onToggleSubtitles() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF06130B),
                            checkedTrackColor = ENColors.AccentGreen,
                            uncheckedThumbColor = Color(0xFF8E8E98),
                            uncheckedTrackColor = Color(0xFF1C1C21)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ctaBg)
                    .clickable { onStartDownload() }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x24000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = ctaText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = when (selectedMode) {
                        MediaMode.VIDEO -> "Скачать видео"
                        MediaMode.AUDIO -> "Скачать ${selectedOption.codec}"
                        MediaMode.PHOTO -> "Скачать фото"
                    },
                    color = ctaText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0x1A000000))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = selectedOption.sizeFormatted,
                        color = ctaText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueScreen(
    state: MainUiState,
    onCancelDownload: (String) -> Unit,
    onSetHistoryFilter: (MediaMode?) -> Unit,
    onDeleteHistory: (String) -> Unit
) {
    val filteredHistory = if (state.historyFilter == null) {
        state.history
    } else {
        state.history.filter { it.mode == state.historyFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(
            title = "Активные загрузки",
            meta = if (state.activeDownloads.isEmpty()) "Пусто" else "${state.activeDownloads.size} в работе"
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ENColors.BgCard)
                .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(22.dp))
        ) {
            if (state.activeDownloads.isEmpty()) {
                Text(
                    text = "Нет активных загрузок.",
                    color = ENColors.TextMuted,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(20.dp)
                )
            } else {
                state.activeDownloads.forEach { task ->
                    ActiveDownloadRow(task = task, onCancel = { onCancelDownload(task.id) })
                }
            }
        }

        SectionHeader(
            title = "История",
            meta = "${filteredHistory.size} файлов"
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FilterChipItem("Все", state.historyFilter == null) { onSetHistoryFilter(null) }
            FilterChipItem("Видео", state.historyFilter == MediaMode.VIDEO) { onSetHistoryFilter(MediaMode.VIDEO) }
            FilterChipItem("Аудио", state.historyFilter == MediaMode.AUDIO) { onSetHistoryFilter(MediaMode.AUDIO) }
            FilterChipItem("Фото", state.historyFilter == MediaMode.PHOTO) { onSetHistoryFilter(MediaMode.PHOTO) }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ENColors.BgCard)
                .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(22.dp))
        ) {
            if (filteredHistory.isEmpty()) {
                Text(
                    text = "В этой категории пока нет файлов.",
                    color = ENColors.TextMuted,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(20.dp)
                )
            } else {
                filteredHistory.forEach { item ->
                    HistoryRow(task = item, onDelete = { onDeleteHistory(item.id) })
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadRow(task: DownloadTask, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (task.thumbnailUrl != null) {
            AsyncImage(
                model = task.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 66.dp, height = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF08080A))
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                color = ENColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${task.option.label} · ${task.statusText}",
                color = ENColors.TextMuted,
                fontSize = 11.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { task.progress / 100f },
                color = when (task.mode) {
                    MediaMode.VIDEO -> ENColors.TextPrimary
                    MediaMode.AUDIO -> ENColors.AccentAmber
                    MediaMode.PHOTO -> ENColors.AccentMint
                },
                trackColor = Color(0x1AFFFFFF),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141418))
                .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(10.dp))
                .clickable { onCancel() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Отменить",
                tint = ENColors.AccentRed,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun HistoryRow(task: DownloadTask, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (task.thumbnailUrl != null) {
            AsyncImage(
                model = task.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 66.dp, height = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF08080A))
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                color = ENColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (task.status == DownloadStatus.FAILED) {
                    "Ошибка · ${task.statusText}"
                } else {
                    "${task.option.label} · ${task.platform} · ${task.option.sizeFormatted}"
                },
                color = if (task.status == DownloadStatus.FAILED) ENColors.AccentRed else ENColors.TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141418))
                .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(10.dp))
                .clickable { onDelete() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Удалить",
                tint = ENColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SettingsScreen(
    state: MainUiState,
    onToggleSponsor: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onImportCookies: () -> Unit,
    onClearCookies: () -> Unit,
    onUpdateEngine: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(title = "Компоненты (yt-dlp + FFmpeg)", meta = "Локально")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ENColors.BgCard)
                .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(22.dp))
        ) {
            SettingActionRow(
                icon = Icons.Rounded.Refresh,
                tint = ENColors.AccentGreen,
                bg = ENColors.AccentGreenDim,
                title = "Обновление yt-dlp",
                subtitle = state.engineStatusText,
                buttonText = if (state.isUpdatingEngine) "..." else "Обновить",
                onClick = onUpdateEngine
            )
            SettingStaticRow(
                icon = Icons.Rounded.Folder,
                tint = ENColors.AccentAmber,
                bg = ENColors.AccentAmberDim,
                title = "Папка сохранения",
                subtitle = "Download/ENmedia"
            )
        }

        SectionHeader(title = "Обработка видео", meta = "FFmpeg")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ENColors.BgCard)
                .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(22.dp))
        ) {
            SettingToggleRow(
                icon = Icons.Rounded.Shield,
                tint = ENColors.AccentRed,
                bg = ENColors.AccentRedDim,
                title = "SponsorBlock для YouTube",
                subtitle = "Вырезать рекламные вставки при скачивании",
                checked = state.sponsorBlock,
                onToggle = onToggleSponsor
            )
            SettingToggleRow(
                icon = Icons.Rounded.Subtitles,
                tint = ENColors.AccentMint,
                bg = ENColors.AccentMintDim,
                title = "Встраивать субтитры",
                subtitle = "Добавлять субтитры в видео если доступны",
                checked = state.embedSubtitles,
                onToggle = onToggleSubtitles
            )
        }

        SectionHeader(title = "Доступ", meta = "cookies.txt")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ENColors.BgCard)
                .border(1.dp, ENColors.BorderSubtle, RoundedCornerShape(22.dp))
        ) {
            SettingActionRow(
                icon = Icons.Rounded.Cookie,
                tint = ENColors.AccentAmber,
                bg = ENColors.AccentAmberDim,
                title = "Файл cookies.txt",
                subtitle = if (state.cookiesImported) "Импортирован" else "Для закрытых постов и 18+",
                buttonText = if (state.cookiesImported) "Удалить" else "Импорт",
                onClick = if (state.cookiesImported) onClearCookies else onImportCookies
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, meta: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = ENColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = meta,
            color = ENColors.TextMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun FilterChipItem(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) ENColors.InkCta else ENColors.BgCard)
            .border(1.dp, if (active) ENColors.InkCta else ENColors.BorderSubtle, RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (active) ENColors.InkCtaText else ENColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun SettingStaticRow(icon: ImageVector, tint: Color, bg: Color, title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = ENColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = ENColors.TextMuted, fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = ENColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = ENColors.TextMuted, fontSize = 11.5.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ENColors.BgElevated)
                .border(1.dp, ENColors.BorderStrong, RoundedCornerShape(10.dp))
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(text = buttonText, color = ENColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = ENColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = ENColors.TextMuted, fontSize = 11.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF06130B),
                checkedTrackColor = ENColors.AccentGreen,
                uncheckedThumbColor = Color(0xFF8E8E98),
                uncheckedTrackColor = Color(0xFF1C1C21)
            )
        )
    }
}

@Composable
private fun FloatingDock(
    selectedTab: AppTab,
    activeCount: Int,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(ENColors.BgDock)
            .border(1.dp, Color(0x21FFFFFF), RoundedCornerShape(24.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AppTab.entries.forEach { tab ->
            val active = tab == selectedTab
            val icon = when (tab) {
                AppTab.HOME -> Icons.Rounded.Download
                AppTab.QUEUE -> Icons.Rounded.FormatListBulleted
                AppTab.SETTINGS -> Icons.Rounded.Tune
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(19.dp))
                    .background(if (active) ENColors.BgTabActive else Color.Transparent)
                    .clickable { onSelectTab(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.labelRu,
                        tint = if (active) ENColors.TextPrimary else ENColors.TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                    if (tab == AppTab.QUEUE && activeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(ENColors.InkCta),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeCount.toString(),
                                color = ENColors.InkCtaText,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    text = tab.labelRu,
                    color = if (active) ENColors.TextPrimary else ENColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}
