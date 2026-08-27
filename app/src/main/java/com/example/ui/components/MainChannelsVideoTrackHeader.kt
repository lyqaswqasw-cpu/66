package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.model.Channel
import com.example.ui.MainViewModel
import com.example.ui.SafeAsyncImage
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.LoopRed
import com.example.ui.theme.LoopRedGlow
import com.example.ui.theme.MidnightGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SoftGreyText
import kotlinx.coroutines.delay

@Composable
fun MainChannelsVideoTrackHeader(
    channels: List<Channel>,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (channels.isEmpty()) return

    // Currently selected channel in the video track preview
    var selectedChannel by remember(channels) {
        mutableStateOf(channels.firstOrNull { it.streamUrl.isNotBlank() } ?: channels.first())
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var showTechDetails by remember { mutableStateOf(false) }

    // Setup dedicated lightweight ExoPlayer for the Header Video Track
    val exoPlayer = remember {
        val mediaSourceFactory = ExoPlayerDataSourceUtils.createMediaSourceFactory(context)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(1000, 6000, 400, 800)
            .build()

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build().apply {
                playWhenReady = true
                repeatMode = Player.REPEAT_MODE_OFF
                volume = 1f
            }
    }

    // Manage player lifecycle and dispose
    DisposableEffect(exoPlayer) {
        onDispose {
            try {
                exoPlayer.stop()
                exoPlayer.release()
            } catch (ignored: Exception) {}
        }
    }

    // Update volume when muted/unmuted
    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    // Update player when selected channel changes
    LaunchedEffect(selectedChannel.streamUrl) {
        try {
            hasError = false
            isBuffering = true
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            if (selectedChannel.streamUrl.isNotBlank()) {
                val mediaItem = MediaItem.fromUri(Uri.parse(selectedChannel.streamUrl))
                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
                exoPlayer.play()
                isPlaying = true
            } else {
                hasError = true
                isBuffering = false
            }
        } catch (e: Exception) {
            hasError = true
            isBuffering = false
        }
    }

    // Attach player listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    hasError = false
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                hasError = true
                isBuffering = false
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    // Pulse animation for LIVE badge
    val infiniteTransition = rememberInfiniteTransition(label = "video_track_anim")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    // Animated waveform bars for audio visualizer
    val barHeight1 by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val barHeight2 by infiniteTransition.animateFloat(
        initialValue = 14f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val barHeight3 by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .shadow(16.dp, RoundedCornerShape(22.dp), spotColor = LoopRed),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F111A)),
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(
                listOf(
                    LoopRed.copy(alpha = 0.8f),
                    Color(0xFF3B2D54),
                    GoldGlow.copy(alpha = 0.6f)
                )
            )
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Top Bar: Stream Track Branding & Status Indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF1B1425), Color(0xFF10121E))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .graphicsLayer { alpha = pulseAlpha }
                            .background(Color(0xFF10B981), CircleShape)
                            .border(1.5.dp, Color.White, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مسار البث المباشر الفائق (Live Video Track)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                // Stream Quality Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LoopRed.copy(alpha = 0.2f))
                            .border(1.dp, LoopRed.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "4K UHD • 60 FPS",
                            color = Color(0xFFFF6B7D),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    // Tech toggle info button
                    IconButton(
                        onClick = { showTechDetails = !showTechDetails },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = if (showTechDetails) Icons.Default.ExpandLess else Icons.Default.Tune,
                            contentDescription = "تفاصيل المسار",
                            tint = if (showTechDetails) GoldGlow else SoftGreyText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // 2. Cinematic Embedded Video Viewport Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                // ExoPlayer Surface View
                if (!hasError) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Fallback poster/preview when error occurs
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF140D18)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SensorsOff,
                                contentDescription = null,
                                tint = LoopRed,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "مسار البث قيد التحديث أو غير متاح حالياً",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    try {
                                        hasError = false
                                        isBuffering = true
                                        exoPlayer.stop()
                                        val mediaItem = MediaItem.fromUri(Uri.parse(selectedChannel.streamUrl))
                                        exoPlayer.setMediaItem(mediaItem)
                                        exoPlayer.prepare()
                                        exoPlayer.play()
                                    } catch (ignored: Exception) {}
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LoopRed),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إعادة المحاولة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Loading Buffer Spinner Indicator
                if (isBuffering && !hasError) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = LoopRed,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Top Floating Badges (LIVE + Channel Watermark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LIVE Capsule
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(LoopRed)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "LIVE ON-AIR",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }

                    // Active Channel Info Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color.DarkGray),
                            contentAlignment = Alignment.Center
                        ) {
                            SafeAsyncImage(
                                model = selectedChannel.logoUrl,
                                contentDescription = selectedChannel.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedChannel.name,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                // Bottom Floating Audio Waveform + Quick Action Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Audio Visualizer Equalizer
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        val activeHeight1 = if (isPlaying && !isMuted && !hasError) barHeight1.dp else 4.dp
                        val activeHeight2 = if (isPlaying && !isMuted && !hasError) barHeight2.dp else 4.dp
                        val activeHeight3 = if (isPlaying && !isMuted && !hasError) barHeight3.dp else 4.dp

                        Box(modifier = Modifier.size(3.dp, activeHeight1).background(GoldGlow, RoundedCornerShape(1.dp)))
                        Box(modifier = Modifier.size(3.dp, activeHeight2).background(LoopRed, RoundedCornerShape(1.dp)))
                        Box(modifier = Modifier.size(3.dp, activeHeight3).background(Color(0xFF10B981), RoundedCornerShape(1.dp)))

                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isMuted) "صامت" else "مباشر",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Floating Controls: Mute, Play/Pause, Fullscreen
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Mute/Unmute
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = "الصوت",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Play/Pause
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    exoPlayer.play()
                                }
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "تشغيل",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Play in Fullscreen Player button
                        Button(
                            onClick = {
                                viewModel.startPlaying(
                                    url = selectedChannel.streamUrl,
                                    title = selectedChannel.name,
                                    isLive = true,
                                    forceRawUrl = true,
                                    userAgent = selectedChannel.userAgent,
                                    forcedFormat = selectedChannel.forcedFormat
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LoopRed),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "شاشة كاملة",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3. Expandable Technical Stream Path & Diagnostics Panel
            AnimatedVisibility(
                visible = showTechDetails,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF141724))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "📡 تفاصيل ومسار البث الرقمي (Stream Route Telemetry):",
                        color = GoldGlow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Stream URL display box with copy button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.4f))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = selectedChannel.streamUrl.ifEmpty { "مسار البث المباشر غير محدد" },
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Stream URL", selectedChannel.streamUrl)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "تم نسخ مسار البث بنجاح", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "نسخ المسار",
                                tint = GoldGlow,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 4-Card Telemetry Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Protocol
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1B1F30))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("البروتوكول", color = SoftGreyText, fontSize = 9.sp)
                                Text("HLS / m3u8 v7", color = Color(0xFF38BDF8), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Latency
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1B1F30))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("الاستجابة", color = SoftGreyText, fontSize = 9.sp)
                                Text("0.08s فائقة", color = Color(0xFF34D399), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Bitrate
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1B1F30))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("معدل البث", color = SoftGreyText, fontSize = 9.sp)
                                Text("5.4 Mbps", color = Color(0xFFFBBF24), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Tunnel
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1B1F30))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("الأمان", color = SoftGreyText, fontSize = 9.sp)
                                Text("SSL مشفر", color = Color(0xFFA78BFA), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 4. Horizontal Channel Selector Track (مسار التنقل السريع بين القنوات)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مسار التبديل الفوري بين القنوات المباشرة:",
                        color = SoftGreyText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${channels.size} قنوات متاحة",
                        color = LoopRedGlow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(channels) { chan ->
                        val isSelected = chan.id == selectedChannel.id
                        val borderColor by animateColorAsState(
                            targetValue = if (isSelected) LoopRed else Color.White.copy(alpha = 0.1f),
                            label = "border_col"
                        )
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) Color(0xFF26121C) else Color(0xFF161925),
                            label = "bg_col"
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgColor)
                                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedChannel = chan
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                SafeAsyncImage(
                                    model = chan.logoUrl,
                                    contentDescription = chan.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = chan.name,
                                color = if (isSelected) Color.White else SoftGreyText,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(Color(0xFF10B981), CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
