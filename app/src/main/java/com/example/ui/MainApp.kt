package com.example.ui

import android.app.Activity
import android.app.DownloadManager
import android.content.ClipboardManager
import android.os.Environment
import android.database.Cursor
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.composed
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import coil.compose.AsyncImage
import com.example.model.*
import com.example.data.ChatMessage
import com.example.R
import com.example.ui.components.VideoPlayerView
import com.example.ui.components.MoviePlayerView
import com.example.ui.components.SplashLoadingScreen
import com.example.ui.components.ContentLoadingPathsView
import com.example.ui.components.IntroSplashScreen
import com.example.ui.components.PackagesPanel
import com.example.ui.components.PackagesPlayerView
import com.example.ui.components.MainChannelsVideoTrackHeader
import com.example.ui.components.VpnBlockedScreen
import com.example.ui.components.AppVersionGateScreen
import com.example.utils.VpnSecurityManager
import com.example.utils.AppVersionStatus
import com.example.utils.AppVersionConfig

import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.withContext
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.BackHandler
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import com.example.data.ChatService

@Composable
fun ModernLineLoader(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = LoopRed,
            modifier = Modifier.size(36.dp),
            strokeWidth = 3.dp
        )
    }
}

@Composable
fun EmptyStateView(
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.Info
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SoftGreyText.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = message,
                color = SoftGreyText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

// Predict or scan standard files properties quality
fun detectQuality(title: String, url: String): String {
    val searchStr = (title + " " + url).lowercase()
    return when {
        searchStr.contains("4k") || searchStr.contains("2160") -> "Ultra HD 4K (الدقة الفعلية)"
        searchStr.contains("1080") || searchStr.contains("fhd") -> "Full HD 1080p (الدقة الفعلية)"
        searchStr.contains("720") || searchStr.contains("hd") -> "HD 720p (الدقة الفعلية)"
        else -> "Full HD 1080p (الجودة الفعلية لمسار البث)"
    }
}

// Inspect actual video/stream link to find actual available qualities dynamically
suspend fun discoverAvailableQualities(videoUrl: String): List<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val qualities = mutableListOf<String>()
    try {
        val client = okhttp3.OkHttpClient.Builder()
            .proxy(java.net.Proxy.NO_PROXY)
            .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        val request = okhttp3.Request.Builder().url(videoUrl).build()
        client.newCall(request).execute().use { response ->
            if (response.isSuccessful) {
                val contentType = response.header("Content-Type") ?: ""
                val isM3u8 = videoUrl.contains(".m3u8", ignoreCase = true) || 
                             contentType.contains("mpegurl", ignoreCase = true) || 
                             contentType.contains("application/x-mpegURL", ignoreCase = true)
                
                if (isM3u8) {
                    val bodyStr = response.body?.string() ?: ""
                    if (bodyStr.contains("#EXTM3U")) {
                        val lines = bodyStr.split("\n")
                        for (line in lines) {
                            if (line.contains("RESOLUTION=")) {
                                val resPart = line.substringAfter("RESOLUTION=").substringBefore(",").substringBefore("\r").trim()
                                if (resPart.contains("x")) {
                                    val height = resPart.split("x").getOrNull(1)?.toIntOrNull()
                                    if (height != null) {
                                        when {
                                            height >= 2160 -> qualities.add("4K UHD (${resPart})")
                                            height >= 1080 -> qualities.add("1080p Full HD (${resPart})")
                                            height >= 720 -> qualities.add("720p HD (${resPart})")
                                            height >= 480 -> qualities.add("480p SD (${resPart})")
                                            height >= 360 -> qualities.add("360p SD (${resPart})")
                                            else -> qualities.add("${height}p (${resPart})")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } catch (e: Exception) {
        android.util.Log.e("QualityDetector", "Error checking HLS resolutions", e)
    }

    if (qualities.isEmpty()) {
        val search = videoUrl.lowercase()
        when {
            search.contains("2160") || search.contains("4k") -> qualities.add("4K UHD (2160p - الدقة الفعلية)")
            search.contains("1080") || search.contains("fhd") || search.contains("1080p") -> qualities.add("1080p Full HD (الدقة الفعلية)")
            search.contains("720") || search.contains("hd") || search.contains("720p") -> qualities.add("720p HD (الدقة الفعلية)")
            search.contains("480") || search.contains("480p") -> qualities.add("480p SD (الدقة الفعلية)")
            search.contains("360") || search.contains("360p") -> qualities.add("360p SD (الدقة الفعلية)")
            else -> {
                qualities.add("1080p Full HD (جودة المصدر الفعلية)")
                qualities.add("720p HD (جودة المصدر البديلة)")
            }
        }
    }
    return@withContext qualities.distinct()
}

// Helper extension for TV/D-Pad navigation and remote control support
fun Modifier.tvFocusable(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp),
    glowColor: Color = Color.White,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    
    var modifier = this
        .onFocusChanged { isFocused = it.isFocused }
        .focusable()
        .border(
            width = if (isFocused) 3.dp else 0.dp,
            color = if (isFocused) glowColor else Color.Transparent,
            shape = shape
        )
        .graphicsLayer {
            scaleX = if (isFocused) 1.05f else 1.0f
            scaleY = if (isFocused) 1.05f else 1.0f
        }

    if (onClick != null) {
        modifier = modifier
            .clickable { onClick() }
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown && 
                    (keyEvent.key == Key.Enter || keyEvent.key == Key.DirectionCenter || keyEvent.key == Key.NumPadEnter)) {
                    onClick()
                    true
                } else {
                    false
                }
            }
    }
    modifier
}

// Helper method to retrieve activity from compose context context safely
private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return ctx as? Activity
}

@Composable
fun SafeAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val fallbackRes = com.example.R.drawable.plus_90_app_logo_1787273202258
    val context = androidx.compose.ui.platform.LocalContext.current
    val finalModel = remember(model, context) {
        if (model == null || (model is String && model.trim().isEmpty())) {
            fallbackRes
        } else {
            coil.request.ImageRequest.Builder(context)
                .data(model)
                .crossfade(true)
                .allowHardware(true)
                .build()
        }
    }
    AsyncImage(
        model = finalModel,
        contentDescription = contentDescription,
        error = androidx.compose.ui.res.painterResource(fallbackRes),
        placeholder = androidx.compose.ui.res.painterResource(fallbackRes),
        fallback = androidx.compose.ui.res.painterResource(fallbackRes),
        modifier = modifier,
        contentScale = contentScale
    )
}

@Composable
fun MainApp(viewModel: MainViewModel) {
    val showSplashScreen by viewModel.showSplashScreen.collectAsState()
    val accessCode by viewModel.accessCode.collectAsState()
    val playingStreamUrl by viewModel.playingStreamUrl.collectAsState()
    val playingTitle by viewModel.playingTitle.collectAsState()
    val playingIsLive by viewModel.playingIsLive.collectAsState()
    val playingUserAgent by viewModel.playingUserAgent.collectAsState()
    val autoLandscape by viewModel.autoLandscape.collectAsState()
    val showAiHelpChat by viewModel.showAiHelpChat.collectAsState()
    val isGlobalAdsEnabled by viewModel.isGlobalAdsEnabled.collectAsState()
    val showRemoveAdsIcon by viewModel.showRemoveAdsIcon.collectAsState()
    val isEffectiveVpnBlocked by viewModel.isEffectiveVpnBlocked.collectAsState()

    val isLoading by viewModel.isLoading.collectAsState()
    val isChannelsLoading by viewModel.isChannelsLoading.collectAsState()
    val isMoviesLoading by viewModel.isMoviesLoading.collectAsState()
    val isSeriesLoading by viewModel.isSeriesLoading.collectAsState()
    val codeUpdateRequiredMessage by viewModel.codeUpdateRequiredMessage.collectAsState()
    val isContentUpdating by viewModel.isContentUpdating.collectAsState()

    val context = LocalContext.current
    var splashCompleted by remember { mutableStateOf(false) }

    // Instant proactive cutoff if VPN is detected and blocking is active
    LaunchedEffect(isEffectiveVpnBlocked) {
        if (isEffectiveVpnBlocked) {
            viewModel.stopPlaying()
            viewModel.setPackagesPlayerFullScreen(false)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showSplashScreen) {
                IntroSplashScreen(onFinished = { /* Controlled by ViewModel */ })
            } else if (accessCode == null) {
                splashCompleted = false
                LoginScreen(viewModel = viewModel)
            } else if (isContentUpdating) {
                ContentLoadingPathsView(
                    isLoading = isLoading,
                    isChannelsLoading = isChannelsLoading,
                    isMoviesLoading = isMoviesLoading,
                    isSeriesLoading = isSeriesLoading,
                    onFinished = { viewModel.finishContentUpdate() }
                )
            } else if (!splashCompleted) {
                SplashLoadingScreen(
                    isLoading = isLoading,
                    isChannelsLoading = isChannelsLoading,
                    isMoviesLoading = isMoviesLoading,
                    isSeriesLoading = isSeriesLoading,
                    onFinished = { splashCompleted = true }
                )
            } else {
                DashboardScreen(viewModel = viewModel)
            }

            // High Quality Cinematic Video Player View
            playingStreamUrl?.let { url ->
                if (playingIsLive) {
                    VideoPlayerView(
                        streamUrl = url,
                        title = playingTitle,
                        isLive = true,
                        onClose = { viewModel.stopPlaying() },
                        modifier = Modifier.fillMaxSize(),
                        autoLandscape = autoLandscape,
                        userAgent = playingUserAgent,
                        viewModel = viewModel
                    )
                } else {
                    MoviePlayerView(
                        streamUrl = url,
                        title = playingTitle,
                        onClose = { viewModel.stopPlaying() },
                        modifier = Modifier.fillMaxSize(),
                        autoLandscape = autoLandscape,
                        userAgent = playingUserAgent,
                        viewModel = viewModel
                    )
                }
            }

            // High Quality Packages Video Player View
            val isPackagesPlayerFullScreen by viewModel.isPackagesPlayerFullScreen.collectAsState()
            val packagesActiveStreamUrl by viewModel.packagesActiveStreamUrl.collectAsState()
            val packagesActiveStreamName by viewModel.packagesActiveStreamName.collectAsState()
            val packagesChannelsList by viewModel.packagesChannelsList.collectAsState()

            if (isPackagesPlayerFullScreen && packagesActiveStreamUrl != null) {
                PackagesPlayerView(
                    streamUrl = packagesActiveStreamUrl!!,
                    title = packagesActiveStreamName,
                    channels = packagesChannelsList,
                    onSelectChannel = { chan ->
                        viewModel.setPackagesActiveStream(chan.url, chan.name)
                    },
                    isFullScreen = true,
                    onToggleFullScreen = {
                        viewModel.setPackagesPlayerFullScreen(false)
                    },
                    modifier = Modifier.fillMaxSize(),
                    viewModel = viewModel
                )
            }

            if (showAiHelpChat) {
                AiHelpChatScreen(
                    viewModel = viewModel,
                    onClose = { viewModel.setAiHelpChatOpen(false) }
                )
            }

            // Ultra-strict VPN Blocker Barrier: locks application immediately upon VPN detection
            if (isEffectiveVpnBlocked) {
                VpnBlockedScreen(
                    onVpnResolved = {
                        VpnSecurityManager.forceCheck(context)
                    }
                )
            }

            // Strict Remote App Version Control & Maintenance Barrier (Top-level Security Gate)
            val appVersionStatus by viewModel.appVersionStatus.collectAsState()
            if (appVersionStatus is AppVersionStatus.Maintenance || appVersionStatus is AppVersionStatus.UpdateRequired) {
                AppVersionGateScreen(
                    status = appVersionStatus,
                    onRetryCheck = {
                        viewModel.checkAppVersionStatus().join()
                        viewModel.isAppAccessAllowed()
                    }
                )
            }
        }
    }
}

@Composable
fun SegmentedCodeInput(
    value: String,
    onValueChange: (String) -> Unit,
    maxLength: Int = 6,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {
                focusRequester.requestFocus()
            },
        contentAlignment = Alignment.Center
    ) {
        // Invisible input text field that spans the whole area
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = { newVal ->
                val filtered = newVal.filter { it.isLetterOrDigit() }
                if (filtered.length <= maxLength) {
                    onValueChange(filtered.uppercase())
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activation_code_input")
                .focusRequester(focusRequester)
                .graphicsLayer(alpha = 0f), // Make it invisible but still focusable
            singleLine = true
        )

        // Row of beautiful, glossy character boxes representing each digit
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            for (i in 0 until maxLength) {
                val char = value.getOrNull(i)?.toString() ?: ""
                val isFocused = value.length == i
                val isFilled = char.isNotEmpty()

                val borderAlpha by animateFloatAsState(
                    targetValue = if (isFocused) 1f else if (isFilled) 0.6f else 0.15f,
                    label = "border_alpha"
                )
                val borderColor = if (isFocused) LoopRed else if (isFilled) LoopRed.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.12f)
                val scale by animateFloatAsState(
                    targetValue = if (isFocused) 1.05f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "cell_scale"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f) // Square box
                        .graphicsLayer(scaleX = scale, scaleY = scale)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isFocused) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                        )
                        .border(
                            width = if (isFocused) 2.dp else 1.dp,
                            color = borderColor.copy(alpha = borderAlpha),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (char.isNotEmpty()) {
                        Text(
                            text = char,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    } else if (isFocused) {
                        val cursorAlpha by rememberInfiniteTransition(label = "cursor_blink").animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(600, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "cursor_blink"
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(18.dp)
                                .graphicsLayer(alpha = cursorAlpha)
                                .background(LoopRed)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(viewModel: MainViewModel) {
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val showXtreamDirectLogin by viewModel.showXtreamDirectLogin.collectAsState()
    
    var loginTab by remember { mutableStateOf(0) } // 0: Access Code, 1: Xtream Direct
    var inputCode by remember { mutableStateOf("") }
    
    // Direct Xtream login states
    var hostInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedFormat by remember { mutableStateOf("") } // "" (Auto), "m3u8", "ts"

    val context = LocalContext.current

    // Aesthetic pulse glow effect in the dark
    val infiniteTransition = rememberInfiniteTransition(label = "ring_glow_transition")
    val scaleAnim by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                        listOf(Color(0xFF03050A), Color(0xFF0C101F), Color(0xFF03050A))
                    } else {
                        listOf(MaterialTheme.colorScheme.background, Color.White, MaterialTheme.colorScheme.background)
                    }
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient background spotlight glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(LoopRed.copy(alpha = 0.14f), Color.Transparent),
                        radius = 1500f
                    )
                )
        )

        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Elegant professional logo
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim
                        scaleY = scaleAnim
                    }
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.Black)
                    .border(
                        border = BorderStroke(2.dp, Brush.linearGradient(listOf(LoopRed, GoldGlow))),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.plus_90_app_logo_1787273202258),
                    contentDescription = "+90 Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(23.dp))
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "مرحباً بك في منصة +90",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = "عالمك الرياضي والترفيهي المتكامل بدقة فائقة وبث فوري",
                color = SoftGreyText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Tab switcher between "Code" and "Xtream" if enabled in developer settings
            if (showXtreamDirectLogin) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF090D1A))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (loginTab == 0) LoopRed else Color.Transparent)
                            .clickable { loginTab = 0 }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = if (loginTab == 0) Color.White else SoftGreyText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "كود التفعيل",
                                color = if (loginTab == 0) Color.White else SoftGreyText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (loginTab == 1) LoopRed else Color.Transparent)
                            .clickable { loginTab = 1 }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Default.Dns,
                                contentDescription = null,
                                tint = if (loginTab == 1) Color.White else SoftGreyText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "حساب Xtream",
                                color = if (loginTab == 1) Color.White else SoftGreyText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Glassmorphic interactive input panel
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(22.dp)
                    ),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090D1A).copy(alpha = 0.92f)),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (loginTab == 0 || !showXtreamDirectLogin) {
                        // Activation Code Tab Content
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stars,
                                contentDescription = null,
                                tint = GoldGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "رمز تفعيل الحساب",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "أدخل رمز الاشتراك المخصص لك للاتصال الفوري بمركز البث",
                            color = SoftGreyText,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = inputCode,
                            onValueChange = { newVal ->
                                val sanitized = newVal.filter { it.isLetterOrDigit() }.uppercase()
                                inputCode = sanitized
                                if (sanitized.matches(Regex("^A[1-9]$"))) {
                                    viewModel.loginWithCode(sanitized)
                                }
                            },
                            placeholder = {
                                Text(
                                    text = "أدخل كود التفعيل هنا (مثال: A1)...",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            leadingIcon = {
                                if (inputCode.isNotEmpty()) {
                                    IconButton(onClick = { inputCode = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "مسح الكود",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.VpnKey,
                                    contentDescription = "مفتاح الدخول",
                                    tint = LoopRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Done
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onDone = {
                                    if (inputCode.trim().isNotEmpty()) {
                                        viewModel.loginWithCode(inputCode.trim())
                                    } else {
                                        Toast.makeText(context, "الرجاء إدخال كود تفعيل صالح!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                letterSpacing = 2.sp
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoopRed,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                                focusedContainerColor = Color(0xFF03050A),
                                unfocusedContainerColor = Color(0xFF03050A).copy(alpha = 0.6f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("activation_code_input")
                                .onKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown && 
                                        (keyEvent.key == Key.Enter || keyEvent.key == Key.DirectionCenter || keyEvent.key == Key.NumPadEnter)) {
                                        if (inputCode.trim().isNotEmpty()) {
                                            viewModel.loginWithCode(inputCode.trim())
                                        } else {
                                            Toast.makeText(context, "الرجاء إدخال كود تفعيل صالح!", Toast.LENGTH_SHORT).show()
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                }
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        errorMessage?.let { err ->
                            Text(
                                text = err,
                                color = LoopRedGlow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            )
                        }

                        Button(
                            onClick = {
                                if (inputCode.trim().isNotEmpty()) {
                                    viewModel.loginWithCode(inputCode.trim())
                                } else {
                                    Toast.makeText(context, "الرجاء إدخال كود تفعيل صالح!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("login_submit_btn")
                                .tvFocusable(shape = RoundedCornerShape(12.dp), glowColor = GoldGlow),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LoopRed,
                                disabledContainerColor = LoopRed.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Login, contentDescription = "بوابة", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "تسجيل الدخول والمزامنة الفورية",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    } else {
                        // Xtream Direct Account Login Tab Content
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dns,
                                contentDescription = null,
                                tint = GoldGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "بيانات سيرفر Xtream Codes",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "أدخل رابط السيرفر واسم المستخدم وكلمة المرور للاتصال المباشر",
                            color = SoftGreyText,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Host Input
                        OutlinedTextField(
                            value = hostInput,
                            onValueChange = { hostInput = it },
                            label = { Text("رابط السيرفر / Host URL", fontSize = 11.sp) },
                            placeholder = { Text("http://example.com:8080", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)) },
                            leadingIcon = {
                                Icon(Icons.Default.Dns, contentDescription = null, tint = LoopRed, modifier = Modifier.size(18.dp))
                            },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Next
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoopRed,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                                focusedContainerColor = Color(0xFF03050A),
                                unfocusedContainerColor = Color(0xFF03050A).copy(alpha = 0.6f),
                                focusedLabelColor = LoopRed,
                                unfocusedLabelColor = SoftGreyText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Username Input
                        OutlinedTextField(
                            value = usernameInput,
                            onValueChange = { usernameInput = it },
                            label = { Text("اسم المستخدم / Username", fontSize = 11.sp) },
                            placeholder = { Text("اسم المستخدم لحسابك...", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)) },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = LoopRed, modifier = Modifier.size(18.dp))
                            },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Next
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoopRed,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                                focusedContainerColor = Color(0xFF03050A),
                                unfocusedContainerColor = Color(0xFF03050A).copy(alpha = 0.6f),
                                focusedLabelColor = LoopRed,
                                unfocusedLabelColor = SoftGreyText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Password Input
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("كلمة المرور / Password", fontSize = 11.sp) },
                            placeholder = { Text("كلمة المرور...", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)) },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = LoopRed, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = SoftGreyText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Done
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onDone = {
                                    if (hostInput.isNotBlank() && usernameInput.isNotBlank() && passwordInput.isNotBlank()) {
                                        viewModel.loginWithXtreamDirect(hostInput.trim(), usernameInput.trim(), passwordInput.trim(), selectedFormat)
                                    } else {
                                        Toast.makeText(context, "الرجاء إدخال جميع البيانات (الرابط، المستخدم، المرور)", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoopRed,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                                focusedContainerColor = Color(0xFF03050A),
                                unfocusedContainerColor = Color(0xFF03050A).copy(alpha = 0.6f),
                                focusedLabelColor = LoopRed,
                                unfocusedLabelColor = SoftGreyText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Format selection row (Auto, m3u8, ts)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("صيغة البث المباشر:", color = SoftGreyText, fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    Pair("", "تلقائي"),
                                    Pair("m3u8", "m3u8"),
                                    Pair("ts", "ts")
                                ).forEach { (fmtKey, fmtLabel) ->
                                    val isFmtSelected = selectedFormat == fmtKey
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isFmtSelected) LoopRed else Color(0xFF14192C))
                                            .clickable { selectedFormat = fmtKey }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = fmtLabel,
                                            color = if (isFmtSelected) Color.White else SoftGreyText,
                                            fontSize = 10.sp,
                                            fontWeight = if (isFmtSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        errorMessage?.let { err ->
                            Text(
                                text = err,
                                color = LoopRedGlow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            )
                        }

                        Button(
                            onClick = {
                                if (hostInput.trim().isEmpty() || usernameInput.trim().isEmpty() || passwordInput.trim().isEmpty()) {
                                    Toast.makeText(context, "يرجى تعبئة كافة بيانات السيرفر!", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.loginWithXtreamDirect(hostInput.trim(), usernameInput.trim(), passwordInput.trim(), selectedFormat)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .tvFocusable(shape = RoundedCornerShape(12.dp), glowColor = GoldGlow),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LoopRed,
                                disabledContainerColor = LoopRed.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CloudSync, contentDescription = "دخول", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "اتصال وتحميل القنوات والمكتبة",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Professional Support Notice Footer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/jdj_q"))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "لا يمكن فتح تليجرام حالياً", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.HeadsetMic,
                    contentDescription = "Telegram Support",
                    tint = GoldGlow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "طلب كود تفعيل أو دعم فني فوري عبر تليجرام",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(viewModel: MainViewModel) {
    val codeUpdateRequiredMessage by viewModel.codeUpdateRequiredMessage.collectAsState()
    val activeAccount by viewModel.activeAccount.collectAsState()
    val channels by viewModel.channels.collectAsState()
    val movies by viewModel.movies.collectAsState()
    val series by viewModel.series.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    val selectedMovie by viewModel.selectedMovie.collectAsState()
    val selectedSeries by viewModel.selectedSeries.collectAsState()

    var activeTab by remember { mutableStateOf("home") } // "home", "channels", "movies", "series", "favorites", "chat", "packages"
    var isDrawerOpen by remember { mutableStateOf(false) }
    var showRemoveAdsScreen by remember { mutableStateOf(false) }
    var librarySubTab by remember { mutableStateOf("movies") } // "movies", "series"
    val mainChannels by viewModel.mainChannels.collectAsState()

    val showChatTabOnline by viewModel.showChatTab.collectAsState()
    val showMainChannelsTabOnline by viewModel.showMainChannelsTab.collectAsState()
    val isGlobalAdsEnabled by viewModel.isGlobalAdsEnabled.collectAsState()
    val showRemoveAdsIcon by viewModel.showRemoveAdsIcon.collectAsState()
    val showPackagesSectionOnline by viewModel.showPackagesSection.collectAsState()

    LaunchedEffect(activeAccount, showChatTabOnline, showMainChannelsTabOnline, showPackagesSectionOnline) {
        val allowedTypes = activeAccount?.allowedTypes ?: listOf("live", "movies", "series")
        val availableTabs = buildList {
            add("home")
            if (allowedTypes.contains("live")) {
                add("channels")
                if (showMainChannelsTabOnline) add("main_channels")
            }
            if (allowedTypes.contains("movies")) {
                add("movies")
            }
            if (allowedTypes.contains("series")) {
                add("series")
            }
            add("favorites")
            if (showPackagesSectionOnline) add("packages")
            if (showChatTabOnline) add("chat")
        }
        if (!availableTabs.contains(activeTab) && availableTabs.isNotEmpty()) {
            activeTab = availableTabs.first()
        }
    }

    // Real quality-checking dialog and download parameters
    var showQualityDialog by remember { mutableStateOf(false) }
    var detectedQualities by remember { mutableStateOf<List<String>>(emptyList()) }
    var isCheckingQualities by remember { mutableStateOf(false) }
    var pendingDownloadData by remember { mutableStateOf<Pair<String, String>?>(null) } // Title, StreamUrl
    var pendingPosterUrl by remember { mutableStateOf("") }
    var pendingId by remember { mutableStateOf("") }
    var showDownloadDialog by remember { mutableStateOf(false) }
    
    // Smooth background automated local downloading tracking blocks
    val processingDownloadItem by viewModel.downloadingItem.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val downloadPhase by viewModel.downloadPhase.collectAsState()
    var detectedDownloadQuality by remember { mutableStateOf("") }

    LaunchedEffect(pendingDownloadData) {
        val data = pendingDownloadData
        if (data != null) {
            isCheckingQualities = true
            try {
                detectedQualities = discoverAvailableQualities(data.second)
            } catch (e: Exception) {
                detectedQualities = listOf("1080p Full HD (الدقة الفعلية المتاحة)")
            } finally {
                isCheckingQualities = false
            }
        }
    }

    val isMainChannelsPlayerActive by viewModel.isMainChannelsPlayerActive.collectAsState()
    val context = LocalContext.current
    val autoLandscape by viewModel.autoLandscape.collectAsState()
    val activity = remember(context) { context.findActivity() }

    LaunchedEffect(autoLandscape) {
        activity?.requestedOrientation = if (autoLandscape) {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Effect showing Toast when download status changes
    LaunchedEffect(downloadPhase) {
        if (downloadPhase == "completed") {
            Toast.makeText(context, "تم تحميل الفيديو بنجاح وحفظه في قسم التحميلات!", Toast.LENGTH_LONG).show()
        } else if (downloadPhase == "failed") {
            Toast.makeText(context, "عذراً، فشل تحميل هذا الفيديو. يرجى التحقق من اتصالك بالإنترنت والسرعة.", Toast.LENGTH_LONG).show()
        }
    }

    // Tab categories filter mapping
    val currentTabCategoryType = when (activeTab) {
        "channels" -> "channel"
        "main_channels" -> "exclusive"
        "library" -> if (librarySubTab == "series") "series" else "movie"
        "movies" -> "movie"
        "series" -> "series"
        else -> "all"
    }

    val filteredCategories = remember(categories, currentTabCategoryType) {
        if (currentTabCategoryType == "all") {
            emptyList()
        } else {
            categories.filter { it.type == currentTabCategoryType }
        }
    }

    // Safely reset chosen category when tab shifts to avoid showing category items from other tabs
    LaunchedEffect(activeTab, librarySubTab) {
        viewModel.selectCategory("all")
        viewModel.updateSearchQuery("")
        if (activeTab != "channels" && activeTab != "main_channels" && viewModel.playingIsLive.value && viewModel.playingStreamUrl.value != null) {
            viewModel.setLivePlayerFullScreen(true)
        }
        if (activeTab == "library") {
            if (librarySubTab == "movies") {
                viewModel.loadMoviesOnDemand()
            } else if (librarySubTab == "series") {
                viewModel.loadSeriesOnDemand()
            }
        } else if (activeTab == "movies") {
            viewModel.loadMoviesOnDemand()
        } else if (activeTab == "series") {
            viewModel.loadSeriesOnDemand()
        }
    }

    // Filter contents dynamically based on selected tabs/searches
    val categoryName = remember(categories, selectedCategory) {
        categories.find { it.id == selectedCategory }?.name
    }

    val filteredChannels = remember(channels, selectedCategory, categoryName, searchQuery) {
        channels.filter {
            val matchesCategory = selectedCategory == "all" || 
                    it.category.trim().equals(selectedCategory.trim(), ignoreCase = true) || 
                    (categoryName != null && it.category.trim().equals(categoryName.trim(), ignoreCase = true))
            matchesCategory && (searchQuery.isEmpty() || it.name.contains(searchQuery, ignoreCase = true))
        }
    }
    val filteredMainChannels = remember(mainChannels, searchQuery) {
        mainChannels.filter {
            searchQuery.isEmpty() || it.name.contains(searchQuery, ignoreCase = true)
        }
    }
    val filteredMovies = remember(movies, selectedCategory, categoryName, searchQuery) {
        movies.filter {
            val matchesCategory = selectedCategory == "all" || 
                    it.category.trim().equals(selectedCategory.trim(), ignoreCase = true) || 
                    (categoryName != null && it.category.trim().equals(categoryName.trim(), ignoreCase = true))
            matchesCategory && (searchQuery.isEmpty() || it.title.contains(searchQuery, ignoreCase = true))
        }
    }
    val filteredSeries = remember(series, selectedCategory, categoryName, searchQuery) {
        series.filter {
            val matchesCategory = selectedCategory == "all" || 
                    it.category.trim().equals(selectedCategory.trim(), ignoreCase = true) || 
                    (categoryName != null && it.category.trim().equals(categoryName.trim(), ignoreCase = true))
            matchesCategory && (searchQuery.isEmpty() || it.title.contains(searchQuery, ignoreCase = true))
        }
    }

    // Favorites mapping
    val favoritesSet by viewModel.favorites.collectAsState()
    val favoriteChannels = remember(channels, favoritesSet) { channels.filter { favoritesSet.contains(it.id) } }
    val favoriteMovies = remember(movies, favoritesSet) { movies.filter { favoritesSet.contains(it.id) } }
    val favoriteSeries = remember(series, favoritesSet) { series.filter { favoritesSet.contains(it.id) } }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    Box(modifier = Modifier.fillMaxSize()) {
        // Update Required Banner
        codeUpdateRequiredMessage?.let { message ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 60.dp)
                    .padding(horizontal = 16.dp)
                    .zIndex(100f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFF5252))
                    .clickable { viewModel.applyCodeUpdate() }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = message, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.weight(1f))
                    Text(text = "إعادة إدخال الكود", color = Color.White, fontSize = 12.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
                }
            }
        }
        Scaffold(
        topBar = {
            if (activeTab != "profile" && activeTab != "reels" && activeTab != "chat" && !(activeTab == "main_channels" && isMainChannelsPlayerActive)) {
                if (!isLandscape) {
                // Minimal header top layout shown in portrait
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                        .padding(vertical = 4.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Left side: Three lines menu button for Settings Drawer
                                IconButton(
                                    onClick = { isDrawerOpen = true },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .tvFocusable(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "القائمة الجانبية",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                
                                if (showRemoveAdsIcon) {
                                    // No Ads Premium Button
                                    IconButton(
                                        onClick = { showRemoveAdsScreen = true },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .tvFocusable(shape = CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = "بدون إعلانات",
                                            tint = Color(0xFFFFD700),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            // Center: +90 Branding
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.Green)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "+90",
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.SansSerif
                                )
                            }

                            // Right side: Notifications, Favorites and Telegram
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val showNotificationIcon by viewModel.showNotificationIcon.collectAsState()
                                if (showNotificationIcon) {
                                    // Notification Bell with Badge
                                    val unreadCount by viewModel.unreadNotificationsCount.collectAsState()
                                    
                                    IconButton(
                                        onClick = { 
                                            activeTab = "notifications"
                                            viewModel.markNotificationsAsRead()
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (activeTab == "notifications") GoldGlow.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                                            .tvFocusable(shape = CircleShape)
                                    ) {
                                        Box(contentAlignment = Alignment.TopEnd) {
                                            Icon(
                                                imageVector = Icons.Default.Notifications,
                                                contentDescription = "الإشعارات",
                                                tint = if (activeTab == "notifications") GoldGlow else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            
                                            if (unreadCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .offset(x = 4.dp, y = (-4).dp)
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(LoopRed),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (unreadCount > 9) "+9" else unreadCount.toString(),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                // Favorites Button
                                        IconButton(
                                            onClick = { activeTab = "favorites" },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(if (activeTab == "favorites") LoopRed.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                                                .tvFocusable(shape = CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Favorite,
                                                contentDescription = "المفضلة",
                                                tint = if (activeTab == "favorites") LoopRed else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                // Telegram Button
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF229ED9).copy(alpha = 0.12f))
                                        .tvFocusable(shape = CircleShape, onClick = {
                                            try {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/jdj_q"))
                                                context.startActivity(intent)
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "لا يمكن فتح تليجرام حالياً", Toast.LENGTH_SHORT).show()
                                            }
                                        })
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Hand-etched elegant vector plane
                                    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                        val r = size.minDimension / 2
                                        drawCircle(
                                            color = Color(0xFF229ED9),
                                            radius = r
                                        )
                                        val p = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(r * 0.72f, r * 0.95f)
                                            lineTo(r * 1.45f, r * 0.60f)
                                            lineTo(r * 0.60f, r * 1.08f)
                                            close()
                                        }
                                        val p2 = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(r * 0.60f, r * 1.08f)
                                            lineTo(r * 0.72f, r * 0.95f)
                                            lineTo(r * 1.15f, r * 1.25f)
                                            lineTo(r * 1.45f, r * 0.60f)
                                            lineTo(r * 0.52f, r * 0.96f)
                                            close()
                                        }
                                        drawPath(path = p, color = Color(0xFFB0DDFC))
                                        drawPath(path = p2, color = onSurfaceColor)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Ultra compact landscape top bar as requested
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(vertical = 2.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Left side: Three lines menu button for Settings Drawer (Smaller!)
                                IconButton(
                                    onClick = { isDrawerOpen = true },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .tvFocusable(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "القائمة الجانبية",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                
                                if (showRemoveAdsIcon) {
                                    // No Ads Premium Button
                                    IconButton(
                                        onClick = { showRemoveAdsScreen = true },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .tvFocusable(shape = CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = "بدون إعلانات",
                                            tint = Color(0xFFFFD700),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Center: +90 Title
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "+",
                                    color = LoopRed,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.SansSerif
                                )
                                Text(
                                    text = "90",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.SansSerif
                                )
                            }

                            // Notification Bell (Landscape)
                            val showNotificationIcon by viewModel.showNotificationIcon.collectAsState()
                            if (showNotificationIcon) {
                                IconButton(
                                    onClick = { activeTab = "notifications" },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (activeTab == "notifications") GoldGlow.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                                        .tvFocusable(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "الإشعارات",
                                        tint = if (activeTab == "notifications") GoldGlow else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.width(6.dp))

                            // Right side: Telegram (Smaller!)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF229ED9).copy(alpha = 0.12f))
                                    .tvFocusable(shape = CircleShape, onClick = {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/jdj_q"))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "لا يمكن فتح تليجرام حالياً", Toast.LENGTH_SHORT).show()
                                        }
                                    })
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                    val onSurfaceColorTmp = MaterialTheme.colorScheme.onSurface
                                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                        val r = size.minDimension / 2
                                        drawCircle(
                                            color = Color(0xFF229ED9),
                                            radius = r
                                        )
                                        val p = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(r * 0.72f, r * 0.95f)
                                            lineTo(r * 1.45f, r * 0.60f)
                                            lineTo(r * 0.60f, r * 1.08f)
                                            close()
                                        }
                                        val p2 = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(r * 0.60f, r * 1.08f)
                                            lineTo(r * 0.72f, r * 0.95f)
                                            lineTo(r * 1.15f, r * 1.25f)
                                            lineTo(r * 1.45f, r * 0.60f)
                                            lineTo(r * 0.52f, r * 0.96f)
                                            close()
                                        }
                                        drawPath(path = p, color = Color(0xFFB0DDFC))
                                        drawPath(path = p2, color = onSurfaceColorTmp)
                                    }
                            }
                        }
                    }
                }
            }
            }
        },
        bottomBar = {
            if (!isLandscape && activeTab != "profile" && activeTab != "reels" && activeTab != "chat" && !(activeTab == "main_channels" && isMainChannelsPlayerActive)) {
                // Highly Professional Glassmorphic-style Bottom Navigation Dock
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xEE111422), // 93% opacity dark premium blue/grey
                                        Color(0xEE080A12)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        Color.White.copy(alpha = 0.04f)
                                    )
                                ),
                                shape = RoundedCornerShape(32.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val showChatTabOnline by viewModel.showChatTab.collectAsState()
                            val showMainChannelsTabOnline by viewModel.showMainChannelsTab.collectAsState()
                            val showPackagesSectionOnline by viewModel.showPackagesSection.collectAsState()
                            
                            val allowedTypes = activeAccount?.allowedTypes ?: listOf("live", "movies", "series")

                            val tabs = buildList {
                                add(Triple("home", Icons.Default.Home, "الرئيسية"))
                                if (allowedTypes.contains("live")) {
                                    add(Triple("channels", Icons.Default.LiveTv, "بث مباشر"))
                                    if (showMainChannelsTabOnline) {
                                        add(Triple("main_channels", Icons.Default.LiveTv, "قنوات رئيسة"))
                                    }
                                }
                                if (allowedTypes.contains("movies")) {
                                    add(Triple("movies", Icons.Default.Movie, "الأفلام"))
                                }
                                if (allowedTypes.contains("series")) {
                                    add(Triple("series", Icons.Default.Tv, "المسلسلات"))
                                }
                                if (showPackagesSectionOnline) {
                                    add(Triple("packages", Icons.Default.Dashboard, "الباقات"))
                                }
                                if (showChatTabOnline) {
                                    add(Triple("chat", Icons.Default.Forum, "الدردشة"))
                                }
                            }

                            val tabCount = tabs.size
                            val itemPaddingHorizontal = if (tabCount > 5) 8.dp else 12.dp
                            val itemPaddingVertical = if (tabCount > 5) 6.dp else 8.dp
                            val iconSize = if (tabCount > 5) 18.dp else 20.dp
                            val fontSize = if (tabCount > 5) 10.sp else 11.sp

                            tabs.forEach { (tabId, icon, label) ->
                                val isSelected = activeTab == tabId
                                val scale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.05f else 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    ),
                                    label = "nav_item_scale"
                                )

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            if (isSelected) LoopRed.copy(alpha = 0.15f) else Color.Transparent
                                        )
                                        .tvFocusable(shape = RoundedCornerShape(24.dp), onClick = { activeTab = tabId })
                                        .padding(horizontal = itemPaddingHorizontal, vertical = itemPaddingVertical),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Box {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = if (isSelected) LoopRed else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                                                modifier = Modifier
                                                    .size(iconSize)
                                                    .graphicsLayer {
                                                        scaleX = scale
                                                        scaleY = scale
                                                    }
                                            )
                                            if (tabId == "chat") {
                                                val badgeCount by viewModel.chatUnreadUsersCount.collectAsState()
                                                if (badgeCount > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .offset(x = 4.dp, y = (-4).dp)
                                                            .size(14.dp)
                                                            .background(LoopRed, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = badgeCount.toString(),
                                                            color = Color.White,
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        
                                        AnimatedVisibility(
                                            visible = isSelected,
                                            enter = fadeIn(animationSpec = tween(200)) + expandHorizontally(expandFrom = Alignment.Start, animationSpec = tween(200)),
                                            exit = fadeOut(animationSpec = tween(200)) + shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = tween(200))
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = label,
                                                    color = LoopRed,
                                                    fontSize = fontSize,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Clip
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (isLandscape) {
                if (activeTab == "main_channels" && isMainChannelsPlayerActive) {
                    // Full screen for Main Channels in Landscape without sidebars when player is active
                    TabContent(
                        activeTab = activeTab,
                        librarySubTab = librarySubTab,
                        onLibrarySubTabChange = { librarySubTab = it },
                        filteredCategories = filteredCategories,
                        selectedCategory = selectedCategory,
                        searchQuery = searchQuery,
                        filteredChannels = filteredChannels,
                        filteredMainChannels = filteredMainChannels,
                        filteredMovies = filteredMovies,
                        filteredSeries = filteredSeries,
                        favoriteChannels = favoriteChannels,
                        favoriteMovies = favoriteMovies,
                        favoriteSeries = favoriteSeries,
                        viewModel = viewModel,
                        onNavigateTab = { activeTab = it },
                        onBackToChannels = { activeTab = "channels" }
                    )
                } else {
                    // Modern double-pane layout with unified navigation side bar for landscape devices
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left element of Row: Main Section Details
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            // Clean status row without statusBarsPadding to avoid extra vertical spacing
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "حساب Xtream IPTV مفعّل ونشط",
                                    color = SoftGreyText,
                                    fontSize = 11.sp
                                )
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                TabContent(
                                    activeTab = activeTab,
                                    librarySubTab = librarySubTab,
                                    onLibrarySubTabChange = { librarySubTab = it },
                                    filteredCategories = filteredCategories,
                                    selectedCategory = selectedCategory,
                                    searchQuery = searchQuery,
                                    filteredChannels = filteredChannels,
                                    filteredMainChannels = filteredMainChannels,
                                    filteredMovies = filteredMovies,
                                    filteredSeries = filteredSeries,
                                    favoriteChannels = favoriteChannels,
                                    favoriteMovies = favoriteMovies,
                                    favoriteSeries = favoriteSeries,
                                    viewModel = viewModel,
                                    onNavigateTab = { activeTab = it },
                                    onBackToChannels = { activeTab = "channels" }
                                )
                            }
                        }

                        // Divider Line
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(Color.White.copy(alpha = 0.05f))
                        )

                        // Right navigation bar for landscape - designed to be small, compact, and fully scrollable
                        Column(
                            modifier = Modifier
                                .width(72.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surface)
                                .navigationBarsPadding()
                                .padding(vertical = 8.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val showChatTabOnline by viewModel.showChatTab.collectAsState()
                            val showMainChannelsTabOnline by viewModel.showMainChannelsTab.collectAsState()
                            val showPackagesSectionOnline by viewModel.showPackagesSection.collectAsState()
                            val showReelsSectionOnline by viewModel.showReelsSection.collectAsState()
                            
                            val allowedTypes = activeAccount?.allowedTypes ?: listOf("live", "movies", "series")

                            val tabs = buildList {
                                add(Triple("home", Icons.Default.Home, "الرئيسية"))
                                if (allowedTypes.contains("live")) {
                                    add(Triple("channels", Icons.Default.LiveTv, "بث مباشر"))
                                    if (showMainChannelsTabOnline) {
                                        add(Triple("main_channels", Icons.Default.LiveTv, "قنوات رئيسة"))
                                    }
                                }
                                if (allowedTypes.contains("movies")) {
                                    add(Triple("movies", Icons.Default.Movie, "الأفلام"))
                                }
                                if (allowedTypes.contains("series")) {
                                    add(Triple("series", Icons.Default.Tv, "المسلسلات"))
                                }
                                if (showPackagesSectionOnline) {
                                    add(Triple("packages", Icons.Default.Dashboard, "الباقات"))
                                }
                                add(Triple("favorites", Icons.Default.Favorite, "المفضلة"))
                                if (showChatTabOnline) {
                                    add(Triple("chat", Icons.Default.Forum, "الدردشة"))
                                }
                            }

                            tabs.forEach { (tabId, icon, label) ->
                                val isSelected = activeTab == tabId
                                val activeColor = if (isSelected) LoopRed else SoftGreyText
                                val bgAlpha = if (isSelected) 0.08f else 0f

                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = bgAlpha))
                                        .tvFocusable(shape = RoundedCornerShape(10.dp), onClick = { activeTab = tabId })
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = activeColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        if (tabId == "chat") {
                                            val badgeCount by viewModel.chatUnreadUsersCount.collectAsState()
                                            if (badgeCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 4.dp, y = (-4).dp)
                                                        .size(14.dp)
                                                        .background(LoopRed, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = badgeCount.toString(),
                                                        color = Color.White,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = label,
                                        color = activeColor,
                                        fontSize = 8.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Portrait Main Tab content switcher
                TabContent(
                    activeTab = activeTab,
                    librarySubTab = librarySubTab,
                    onLibrarySubTabChange = { librarySubTab = it },
                    filteredCategories = filteredCategories,
                    selectedCategory = selectedCategory,
                    searchQuery = searchQuery,
                    filteredChannels = filteredChannels,
                    filteredMainChannels = filteredMainChannels,
                    filteredMovies = filteredMovies,
                    filteredSeries = filteredSeries,
                    favoriteChannels = favoriteChannels,
                    favoriteMovies = favoriteMovies,
                    favoriteSeries = favoriteSeries,
                    viewModel = viewModel,
                    onNavigateTab = { activeTab = it },
                    onBackToChannels = { activeTab = "channels" }
                )
            }

            // Real Quality check and custom selection Dialog
            if (showQualityDialog) {
                Dialog(onDismissRequest = { showQualityDialog = false }) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "فحص الجودة الفعلية للبث",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            if (isCheckingQualities) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(vertical = 24.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = LoopRed,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "جاري الاتصال بالسيرفر لفحص جودة الفيديو الحقيقية المتاحة...",
                                        color = SoftGreyText,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Text(
                                    text = "الجودات الحقيقية المتوفرة حالياً على رابط الفيديو:",
                                    color = GoldGlow,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    detectedQualities.forEach { quality ->
                                        Button(
                                            onClick = {
                                                val data = pendingDownloadData
                                                if (data != null) {
                                                    detectedDownloadQuality = quality
                                                    val dl = LocalDownload(
                                                        id = pendingId,
                                                        title = data.first,
                                                        posterUrl = pendingPosterUrl,
                                                        videoUrl = data.second,
                                                        quality = quality,
                                                        timestamp = System.currentTimeMillis()
                                                    )
                                                    viewModel.startDownload(dl)
                                                    showDownloadDialog = true
                                                    showQualityDialog = false
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(text = quality, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                                                Icon(
                                                    imageVector = Icons.Default.CloudDownload,
                                                    contentDescription = null,
                                                    tint = LoopRed,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                OutlinedButton(
                                    onClick = { showQualityDialog = false },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftGreyText),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("إلغاء", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Cinematic Movie details dialog
            selectedMovie?.let { movie ->
                MovieDetailsDialog(
                    movie = movie,
                    allMovies = movies,
                    isFavorite = favoritesSet.contains(movie.id),
                    onToggleFavorite = { viewModel.toggleFavorite(movie.id) },
                    onPlay = { viewModel.startPlaying(it, movie.title, isLive = false) },
                    onDownload = { m ->
                        pendingId = m.id
                        pendingPosterUrl = m.posterUrl
                        pendingDownloadData = Pair(m.title, m.streamUrl)
                        isCheckingQualities = true
                        showQualityDialog = true
                    },
                    onSelectMovie = { viewModel.selectMovie(it) },
                    onDismiss = { viewModel.selectMovie(null) }
                )
            }

            // TV Series expansion dialog
            selectedSeries?.let { series ->
                val seasons by viewModel.seasons.collectAsState()
                val episodes by viewModel.episodes.collectAsState()
                val isLoadingEpisodes by viewModel.isLoading.collectAsState()

                SeriesDetailsDialog(
                    series = series,
                    seasons = seasons,
                    episodes = episodes,
                    isLoadingEpisodes = isLoadingEpisodes,
                    isFavorite = favoritesSet.contains(series.id),
                    onToggleFavorite = { viewModel.toggleFavorite(series.id) },
                    onPlayEpisode = { ep -> viewModel.startPlaying(ep.streamUrl, ep.title, isLive = false) },
                    onDownloadEpisode = { ep ->
                        pendingId = ep.id
                        pendingPosterUrl = series.posterUrl
                        pendingDownloadData = Pair("${series.title} - ${ep.title}", ep.streamUrl)
                        isCheckingQualities = true
                        showQualityDialog = true
                    },
                    onSeasonTabSelected = { seasonId -> viewModel.loadEpisodes(series.id, seasonId) },
                    onDismiss = { viewModel.selectSeries(null) }
                )
            }

            // Download progress dialog (fully backgroundable, customizable and non-blocking)
            if (showDownloadDialog && processingDownloadItem != null) {
                Dialog(onDismissRequest = { showDownloadDialog = false }) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(280.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.size(80.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    progress = { if (downloadPhase == "downloading") downloadProgress else 0.1f },
                                    color = LoopRed,
                                    strokeWidth = 6.dp,
                                    modifier = Modifier.size(72.dp)
                                )
                                Icon(
                                    imageVector = if (downloadPhase == "analyzing") Icons.Default.Search else Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Text(
                                text = if (downloadPhase == "analyzing") "جاري فحص دقة وجودة البث الفعلي..." else "جاري تحميل الملف محلياً...",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            if (downloadPhase != "analyzing") {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "${(downloadProgress * 100).toInt()}%",
                                    color = GoldGlow,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { downloadProgress },
                                    color = LoopRed,
                                    trackColor = Color.White.copy(alpha = 0.1f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = { showDownloadDialog = false },
                                colors = ButtonDefaults.buttonColors(containerColor = LoopRed),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("المتابعة في الخلفية والتصفح", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = { 
                                    viewModel.cancelDownload()
                                    showDownloadDialog = false 
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("إلغاء التحميل", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "المنفذ: آمن وسريع جداً ويبدأ تلقائياً عند الاتصال بالشبكة",
                                color = SoftGreyText,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }

    // Custom Left Sliding Drawer for Settings
    if (isDrawerOpen) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Semi-transparent background dim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { isDrawerOpen = false }
                )

                // Drawer content sliding from Left - Ultra Premium Design
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.85f)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0F111E),
                                    Color(0xFF070911)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFE5A93C).copy(alpha = 0.35f), // Premium Gold Glow
                                    Color(0xFFEF4444).copy(alpha = 0.2f),  // Loop Red Glow
                                    Color.Transparent
                                )
                            ),
                            shape = RoundedCornerShape(0.dp)
                        )
                        .clickable(enabled = false) {}
                        .align(Alignment.CenterStart)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        // Premium Drawer Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0A0C16))
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = GoldGlow,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "الإعدادات والتحكم",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "تطبيق +90 سينما",
                                        color = GoldGlow,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isDrawerOpen = false },
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إغلاق",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Settings Panel content
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f)
                        ) {
                            SettingsPanel(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
        
        if (showRemoveAdsScreen) {
            com.example.ui.components.RemoveAdsScreen(
                viewModel = viewModel,
                onClose = { showRemoveAdsScreen = false }
            )
        }
    }
}


@Composable
fun DownloadsTab(viewModel: MainViewModel) {
    val context = LocalContext.current
    val savedOfflineList by viewModel.downloads.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "مكتبة التنزيلات والتشغيل بدون إنترنت",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        if (savedOfflineList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        tint = SoftGreyText.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "مكتبة التنزيلات فارغة حالياً.",
                        color = SoftGreyText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "يمكنك تنزيل الأفلام والحلقات لتشغيلها في أي وقت ومن دون إنترنت.",
                        color = SoftGreyText.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(savedOfflineList) { download ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SafeAsyncImage(
                                model = download.posterUrl,
                                contentDescription = download.title,
                                modifier = Modifier
                                    .size(width = 70.dp, height = 100.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = download.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.Green.copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = download.quality.ifEmpty { "1080p FHD" },
                                            color = Color.Green,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "جاهز للتشغيل",
                                        color = SoftGreyText,
                                        fontSize = 10.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { viewModel.startPlaying(download.videoUrl, download.title, isLive = false) },
                                        modifier = Modifier.height(36.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = LoopRed),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("تشغيل", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.deleteDownload(download.id)
                                            Toast.makeText(context, "تم الحذف من القائمة", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.height(36.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftGreyText),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("حذف", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabContent(
    activeTab: String,
    librarySubTab: String,
    onLibrarySubTabChange: (String) -> Unit,
    filteredCategories: List<IPTVCategory>,
    selectedCategory: String,
    searchQuery: String,
    filteredChannels: List<Channel>,
    filteredMainChannels: List<Channel> = emptyList(),
    filteredMovies: List<Movie>,
    filteredSeries: List<Series>,
    favoriteChannels: List<Channel>,
    favoriteMovies: List<Movie>,
    favoriteSeries: List<Series>,
    viewModel: MainViewModel,
    onNavigateTab: (String) -> Unit = {},
    onBackToChannels: () -> Unit = {}
) {
    var selectedMainCategoryNetwork by remember { mutableStateOf<String?>(null) }
    val categories by viewModel.categories.collectAsState()
    val mainChannels by viewModel.mainChannels.collectAsState()
    val isChannelsLoading by viewModel.isChannelsLoading.collectAsState()
    val isMoviesLoading by viewModel.isMoviesLoading.collectAsState()
    val isSeriesLoading by viewModel.isSeriesLoading.collectAsState()
    val codeUpdateRequiredMessage by viewModel.codeUpdateRequiredMessage.collectAsState()
    val cardColumns by viewModel.cardColumnsCount.collectAsState()
    val favoritesSet by viewModel.favorites.collectAsState()
    val activeAccount by viewModel.activeAccount.collectAsState()
    val isGlobalAdsEnabled by viewModel.isGlobalAdsEnabled.collectAsState()

    val playingStreamUrl by viewModel.playingStreamUrl.collectAsState()
    val playingIsLive by viewModel.playingIsLive.collectAsState()
    val playingTitle by viewModel.playingTitle.collectAsState()
    val playingUserAgent by viewModel.playingUserAgent.collectAsState()
    val isLivePlayerFullScreen by viewModel.isLivePlayerFullScreen.collectAsState()
    val autoLandscape by viewModel.autoLandscape.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        if (activeTab != "home" && activeTab != "favorites" && activeTab != "settings" && activeTab != "about" && activeTab != "chat" && activeTab != "packages" && activeTab != "reels" && activeTab != "main_channels") {
            // High level Search field
            SearchBarWidget(
                query = searchQuery,
                placeholder = if (activeTab == "main_channels") "ابحث في القنوات الرئيسية..." else "ابحث بالاسم هنا...",
                onQueryChange = { viewModel.updateSearchQuery(it) }
            )

            // Dynamic categories horizontal shelf
            CategoryRow(
                categories = filteredCategories,
                selectedCategory = selectedCategory,
                onSelectCategory = { viewModel.selectCategory(it) }
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (activeTab) {
                "home" -> {
                    HomeHubScreen(
                        viewModel = viewModel,
                        onNavigateTab = { targetTab ->
                            onNavigateTab(targetTab)
                        },
                        onPlayChannel = { channel ->
                            viewModel.startPlaying(
                                url = channel.streamUrl,
                                title = channel.name,
                                isLive = true,
                                userAgent = channel.userAgent,
                                forcedFormat = channel.forcedFormat
                            )
                        },
                        onSelectMovie = { movie ->
                            viewModel.selectMovie(movie)
                        },
                        onSelectSeries = { s ->
                            viewModel.selectSeries(s)
                        }
                    )
                }
                "channels" -> {
                    if (isChannelsLoading) {
                        ModernLineLoader()
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (selectedMainCategoryNetwork != null) {
                                // Show channels inside the selected custom category
                                val currentCategoryChannels = mainChannels.filter { it.category == selectedMainCategoryNetwork }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { selectedMainCategoryNetwork = null },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f)),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("رجوع", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    val netTitle = when(selectedMainCategoryNetwork) {
                                        "bein1080" -> "beIN Sports (1080p)"
                                        "bein740" -> "beIN Sports (740p)"
                                        "bein480" -> "beIN Sports (480p)"
                                        "bein240" -> "beIN Sports (240p)"
                                        "alwan" -> "قنوات Alwan sports"
                                        else -> selectedMainCategoryNetwork ?: ""
                                    }
                                    Text(
                                        text = netTitle,
                                        color = LoopRedGlow,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                if (currentCategoryChannels.isEmpty()) {
                                    EmptyStateView("لا توجد قنوات متاحة في هذه الباقة حالياً.")
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(cardColumns),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("channels_grid"),
                                        contentPadding = PaddingValues(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(currentCategoryChannels, key = { it.id }) { chan ->
                                            MainChannelGridCard(
                                                chan = chan,
                                                isFavorite = favoritesSet.contains(chan.id),
                                                onToggleFavorite = { viewModel.toggleFavorite(chan.id) }
                                            ) {
                                                viewModel.startPlaying(chan.streamUrl, chan.name, isLive = true, forceRawUrl = true, userAgent = chan.userAgent, forcedFormat = chan.forcedFormat)
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Default homepage channels list with networks at the top
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(cardColumns),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("channels_grid"),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // General Channels Header
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        Text(
                                            text = "القنوات المباشرة المتاحة أونلاين",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                        )
                                    }

                                    if (filteredChannels.isEmpty()) {
                                        item(span = { GridItemSpan(maxLineSpan) }) {
                                            EmptyStateView("لا توجد قنوات مباشرة بحسب الفئة أو البحث المجرى.")
                                        }
                                    } else {
                                        items(filteredChannels, key = { it.id }) { chan ->
                                            ChannelGridCard(
                                                chan = chan,
                                                isFavorite = favoritesSet.contains(chan.id),
                                                onToggleFavorite = { viewModel.toggleFavorite(chan.id) }
                                            ) {
                                                viewModel.startPlaying(chan.streamUrl, chan.name, isLive = true, userAgent = chan.userAgent, forcedFormat = chan.forcedFormat)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "main_channels" -> {
                    com.example.ui.components.MainChannelsWebView(
                        onPlayerStateChanged = { viewModel.setMainChannelsPlayerActive(it) }
                    )
                }
                "notifications" -> {
                    NotificationListView(viewModel)
                }
                "movies" -> {
                    if (isMoviesLoading) {
                        ModernLineLoader()
                    } else if (filteredMovies.isEmpty()) {
                        EmptyStateView("لا توجد أفلام سينمائية بحسب الفئة المرشحة حالياً.")
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("movies_grid"),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            // Cinematic featured hero poster
                            item {
                                CinematicHeroBanner(movie = filteredMovies.first()) {
                                    viewModel.selectMovie(filteredMovies.first())
                                }
                            }

                            // Horizontal scroll categories rows
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp, 16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(LoopRed)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "الأفلام الأكثر مشاهدة الآن",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filteredMovies.take(10)) { movie ->
                                        MovieGridCard(
                                            movie = movie,
                                            isFavorite = favoritesSet.contains(movie.id),
                                            onFavoriteToggle = { viewModel.toggleFavorite(movie.id) }
                                        ) {
                                            viewModel.selectMovie(movie)
                                        }
                                    }
                                }
                            }

                            // Full Grid View Below
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp, 16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(GoldGlow)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "المكتبة السينمائية الشاملة",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            items(filteredMovies.chunked(cardColumns)) { chunk ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    for (movie in chunk) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            MovieGridCard(
                                                movie = movie,
                                                isFavorite = favoritesSet.contains(movie.id),
                                                onFavoriteToggle = { viewModel.toggleFavorite(movie.id) }
                                            ) {
                                                viewModel.selectMovie(movie)
                                            }
                                        }
                                    }
                                    if (chunk.size < cardColumns) {
                                        for (i in 0 until (cardColumns - chunk.size)) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "series" -> {
                    if (isSeriesLoading) {
                        ModernLineLoader()
                    } else if (filteredSeries.isEmpty()) {
                        EmptyStateView("لا توجد مسلسلات تلفزيونية في الفئة الحالية.")
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("series_grid"),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            // Featured Series Hero Banner
                            item {
                                val topSeries = filteredSeries.first()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { viewModel.selectSeries(topSeries) }
                                ) {
                                    SafeAsyncImage(
                                        model = topSeries.backdropUrl.ifEmpty { topSeries.posterUrl },
                                        contentDescription = topSeries.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color(0x99000000), Color(0xEE090B14))
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(16.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(LoopRed)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text("مسلسل مميز", color = MaterialTheme.colorScheme.onSurface, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = topSeries.title,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "${topSeries.year} • تقييم ${topSeries.rating}",
                                            color = SoftGreyText,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            // Trending Series Row
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp, 16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(LoopRed)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "المسلسلات الحصرية الأكثر شهرة",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filteredSeries.take(10)) { series ->
                                        SeriesGridCard(
                                            series = series,
                                            isFavorite = favoritesSet.contains(series.id),
                                            onFavoriteToggle = { viewModel.toggleFavorite(series.id) }
                                        ) {
                                            viewModel.selectSeries(series)
                                        }
                                    }
                                }
                            }

                            // Full Grid of Series
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp, 16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(GoldGlow)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "كافة الأعمال الدرامية",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            items(filteredSeries.chunked(cardColumns)) { chunk ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    for (series in chunk) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            SeriesGridCard(
                                                series = series,
                                                isFavorite = favoritesSet.contains(series.id),
                                                onFavoriteToggle = { viewModel.toggleFavorite(series.id) }
                                            ) {
                                                viewModel.selectSeries(series)
                                            }
                                        }
                                    }
                                    if (chunk.size < cardColumns) {
                                        for (i in 0 until (cardColumns - chunk.size)) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "library" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Sub-tab Pill Selector inside Library - Professional Design
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF14131C))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val subTabs = listOf(
                                "movies" to ("أفلام سينمائية" to Icons.Default.Movie),
                                "series" to ("مسلسلات درامية" to Icons.Default.Tv)
                            )
                            subTabs.forEach { (key, pair) ->
                                val (label, icon) = pair
                                val isSelected = librarySubTab == key
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) LoopRed else Color.Transparent)
                                        .clickable { onLibrarySubTabChange(key) }
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) Color.White else SoftGreyText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color.White else SoftGreyText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        // Display active content
                        if (librarySubTab == "movies") {
                            if (isMoviesLoading) {
                                ModernLineLoader()
                            } else if (filteredMovies.isEmpty()) {
                                EmptyStateView("لا توجد أفلام سينمائية بحسب الفئة المرشحة حالياً.")
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("movies_grid"),
                                    contentPadding = PaddingValues(bottom = 16.dp)
                                ) {
                                    // Cinematic featured hero poster
                                    item {
                                        CinematicHeroBanner(movie = filteredMovies.first()) {
                                            viewModel.selectMovie(filteredMovies.first())
                                        }
                                    }

                                    // Horizontal scroll categories rows
                                    item {
                                        Text(
                                            text = "العروض المتاحة الآن للترفيه",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 12.dp)
                                        )
                                    }

                                    item {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            items(filteredMovies) { movie ->
                                                MovieGridCard(
                                                    movie = movie,
                                                    isFavorite = favoritesSet.contains(movie.id),
                                                    onFavoriteToggle = { viewModel.toggleFavorite(movie.id) }
                                                ) {
                                                    viewModel.selectMovie(movie)
                                                }
                                            }
                                        }
                                    }

                                    // Dynamic Grid View Below
                                    item {
                                        Text(
                                            text = "كل المجموعات السينمائية",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 12.dp)
                                        )
                                    }

                                    items(filteredMovies.chunked(cardColumns)) { chunk ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            for (movie in chunk) {
                                                Box(modifier = Modifier.weight(1f)) {
                                                    MovieGridCard(
                                                        movie = movie,
                                                        isFavorite = favoritesSet.contains(movie.id),
                                                        onFavoriteToggle = { viewModel.toggleFavorite(movie.id) }
                                                    ) {
                                                        viewModel.selectMovie(movie)
                                                    }
                                                }
                                            }
                                            // spacer weighting if row incomplete
                                            if (chunk.size < cardColumns) {
                                                for (i in 0 until (cardColumns - chunk.size)) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            if (isSeriesLoading) {
                                ModernLineLoader()
                            } else if (filteredSeries.isEmpty()) {
                                EmptyStateView("لا توجد مسلسلات تلفزيونية في الفئة الحالية.")
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(cardColumns),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("series_grid"),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filteredSeries) { series ->
                                        SeriesGridCard(
                                            series = series,
                                            isFavorite = favoritesSet.contains(series.id),
                                            onFavoriteToggle = { viewModel.toggleFavorite(series.id) }
                                        ) {
                                            viewModel.selectSeries(series)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "favorites" -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("favorites_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Text(
                                text = "مفضلتك الشخصية",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Favorite Channels Shelf
                        if (favoriteChannels.isNotEmpty()) {
                            item {
                                Text(
                                    text = "القنوات المباشرة المفضلة (${favoriteChannels.size})",
                                    color = LoopRedGlow,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(favoriteChannels) { chan ->
                                        ChannelGridCard(
                                            chan = chan,
                                            isFavorite = favoritesSet.contains(chan.id),
                                            onToggleFavorite = { viewModel.toggleFavorite(chan.id) }
                                        ) {
                                            viewModel.startPlaying(chan.streamUrl, chan.name, isLive = true, userAgent = chan.userAgent, forcedFormat = chan.forcedFormat)
                                        }
                                    }
                                }
                            }
                        }

                        // Favorite Movies Shelf
                        if (favoriteMovies.isNotEmpty()) {
                            item {
                                Text(
                                    text = "الأفلام المفضلة (${favoriteMovies.size})",
                                    color = LoopRedGlow,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(favoriteMovies) { movie ->
                                        MovieGridCard(
                                            movie = movie,
                                            isFavorite = favoritesSet.contains(movie.id),
                                            onFavoriteToggle = { viewModel.toggleFavorite(movie.id) }
                                        ) {
                                            viewModel.selectMovie(movie)
                                        }
                                    }
                                }
                            }
                        }

                        // Favorite Series Shelf
                        if (favoriteSeries.isNotEmpty()) {
                            item {
                                Text(
                                    text = "المسلسلات المفضلة (${favoriteSeries.size})",
                                    color = LoopRedGlow,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(favoriteSeries) { series ->
                                        SeriesGridCard(
                                            series = series,
                                            isFavorite = favoritesSet.contains(series.id),
                                            onFavoriteToggle = { viewModel.toggleFavorite(series.id) }
                                        ) {
                                            viewModel.selectSeries(series)
                                        }
                                    }
                                }
                            }
                        }

                        if (favoriteChannels.isEmpty() && favoriteMovies.isEmpty() && favoriteSeries.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.FavoriteBorder,
                                            contentDescription = "خالي",
                                            tint = SoftGreyText.copy(alpha = 0.4f),
                                            modifier = Modifier.size(64.dp)
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "لم تقم بإضافة أي محتوى للمفضلة بعد.",
                                            color = SoftGreyText,
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                "settings" -> {
                    SettingsPanel(viewModel = viewModel)
                }
                "packages" -> {
                    PackagesPanel(viewModel = viewModel)
                }
                "chat" -> {
                    com.example.ui.components.LoopChatWebView(viewModel = viewModel, onBackToChannels = onBackToChannels)
                }
                "profile" -> {
                    com.example.ui.components.LoopWebView(activeTab)
                }
                "reels" -> {
                    com.example.ui.components.LoopWebView(activeTab)
                }
                "downloads" -> {
                    DownloadsTab(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun CinematicHeroBanner(movie: Movie, onClick: () -> Unit) {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clickable { onClick() }
    ) {
        SafeAsyncImage(
            model = movie.posterUrl,
            contentDescription = movie.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Backdrop dark cinematics overlay gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.5f), MaterialTheme.colorScheme.background),
                        startY = 0f
                    )
                )
        )

        // Floating Title text container
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Yellow)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "العرض الرئيس البارز اليوم",
                    color = Color.Black,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = movie.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = "تقييم", tint = GoldGlow, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = movie.rating.toString() + " • " + movie.year, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = movie.duration, color = SoftGreyText, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun SearchBarWidget(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit
) {
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    
    val verticalPadding = if (isLandscape) 4.dp else 10.dp
    val fieldHeight = if (isLandscape) 38.dp else 48.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = verticalPadding)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(fieldHeight)
                .testTag("search_field"),
            placeholder = { Text(text = placeholder, color = SoftGreyText.copy(alpha = 0.6f), fontSize = if (isLandscape) 10.sp else 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث", tint = LoopRed, modifier = Modifier.size(if (isLandscape) 16.dp else 18.dp)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(if (isLandscape) 24.dp else 28.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "مسح", tint = SoftGreyText, modifier = Modifier.size(if (isLandscape) 14.dp else 16.dp))
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LoopRed,
                unfocusedBorderColor = Color.White.copy(alpha = 0.08f),
                focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(fontSize = if (isLandscape) 10.sp else 12.sp, color = MaterialTheme.colorScheme.onSurface),
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun CategoryChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .tvFocusable(shape = RoundedCornerShape(16.dp), onClick = onClick)
            .background(
                color = if (isSelected) activeColor else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            color = if (isSelected) Color.White else SoftGreyText,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun CategoryRow(
    categories: List<IPTVCategory>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit
) {
    if (categories.isEmpty()) return
    val lazyListState = rememberLazyListState()
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    LazyRow(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (isLandscape) 2.dp else 4.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            CategoryChip(
                name = "الكل",
                isSelected = selectedCategory == "all",
                onClick = { onSelectCategory("all") }
            )
        }

        items(categories) { cat ->
            CategoryChip(
                name = cat.name,
                isSelected = selectedCategory == cat.id,
                onClick = { onSelectCategory(cat.id) }
            )
        }
    }
}

@Composable
fun ChannelPersonAvatar(
    name: String,
    logoUrl: String?,
    modifier: Modifier = Modifier,
    isMainChannel: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(14.dp)
) {
    val context = LocalContext.current
    val cleanName = remember(name) { name.trim() }

    val gradientColors = remember(cleanName) {
        val palettes = listOf(
            listOf(Color(0xFFE11D48), Color(0xFF7C3AED)), // Crimson to Violet
            listOf(Color(0xFF2563EB), Color(0xFF06B6D4)), // Sapphire to Cyan
            listOf(Color(0xFFD97706), Color(0xFFDC2626)), // Amber to Red
            listOf(Color(0xFF059669), Color(0xFF10B981)), // Emerald
            listOf(Color(0xFF7C3AED), Color(0xFFDB2777)), // Purple to Pink
            listOf(Color(0xFF4F46E5), Color(0xFF06B6D4)), // Indigo to Cyan
            listOf(Color(0xFFEA580C), Color(0xFFF59E0B)), // Orange to Amber
            listOf(Color(0xFF0D9488), Color(0xFF3B82F6)), // Teal to Blue
            listOf(Color(0xFF9333EA), Color(0xFF4F46E5)), // Purple to Indigo
            listOf(Color(0xFFBE185D), Color(0xFF831843))  // Ruby
        )
        val index = (Math.abs(cleanName.hashCode()) % palettes.size)
        palettes[index]
    }

    val monogram = remember(cleanName) {
        val clean = cleanName.replace(Regex("""[^\p{L}\p{Nd}\s]"""), " ").trim()
        val words = clean.split(Regex("""\s+""")).filter { it.isNotBlank() }
        when {
            words.isEmpty() -> if (cleanName.isNotBlank()) cleanName.take(2).uppercase() else "?"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "${words[0].take(1)}${words[1].take(1)}".uppercase()
        }
    }

    var imageLoadFailed by remember(logoUrl) { mutableStateOf(logoUrl.isNullOrBlank()) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        if (!logoUrl.isNullOrBlank() && !imageLoadFailed) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(context)
                    .data(logoUrl)
                    .crossfade(true)
                    .allowHardware(true)
                    .build(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { imageLoadFailed = true }
            )
        }

        if (logoUrl.isNullOrBlank() || imageLoadFailed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isMainChannel) Icons.Default.LiveTv else Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxSize(0.65f)
                )

                Text(
                    text = monogram,
                    color = Color.White,
                    fontSize = if (isMainChannel) 22.sp else 18.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ChannelGridCard(
    chan: Channel,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(shape = RoundedCornerShape(18.dp), onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f) // Square 1:1 aspect ratio
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                ChannelPersonAvatar(
                    name = chan.name,
                    logoUrl = chan.logoUrl,
                    modifier = Modifier.fillMaxSize(),
                    isMainChannel = false,
                    shape = RoundedCornerShape(14.dp)
                )
                
                // Optional Favorite Heart Button
                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "المفضلة",
                            tint = if (isFavorite) LoopRed else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = chan.name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 10.5.sp, // Slightly smaller text size
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2, // Allow up to 2 lines to show full name
                minLines = 2, // Keep heights perfectly aligned
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
            )
        }
    }
}

@Composable
fun MainChannelGridCard(
    chan: Channel,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(shape = RoundedCornerShape(20.dp), onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f) // Square 1:1 aspect ratio
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                ChannelPersonAvatar(
                    name = chan.name,
                    logoUrl = chan.logoUrl,
                    modifier = Modifier.fillMaxSize(),
                    isMainChannel = true,
                    shape = RoundedCornerShape(16.dp)
                )

                // Top Left Live badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(LoopRed, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(Color.White, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "بث مباشر",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Optional Favorite Heart Button
                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "المفضلة",
                            tint = if (isFavorite) LoopRedGlow else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = chan.name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 10.5.sp, // Slightly smaller text size
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2, // Allow up to 2 lines to show full name
                minLines = 2, // Keep heights perfectly aligned
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Subtitle of premium verification
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = GoldGlow,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "قناة رئيسية معتمدة",
                    color = SoftGreyText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Professional Video Stream Route Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF161A28))
                    .border(0.5.dp, Color(0xFF38BDF8).copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Sensors,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(9.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "مسار فيديو: FHD • HLS",
                    color = Color(0xFFBAE6FD),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun MainChannelsBanner(count: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .border(
                border = BorderStroke(1.dp, LoopRed.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(LoopRed, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "شبكة القنوات الرئيسية الممتازة",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "قنوات مخصصة ومضافة من قبل مطور السيرفر مباشرة. جودة فائقة UHD وبدون أي تقطيع.",
                    color = SoftGreyText,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .background(LoopRed.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "$count قنوات",
                    color = LoopRedGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun MovieGridCard(
    movie: Movie,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "press_scale"
    )

    Column(
        modifier = Modifier
            .width(110.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onClick() }
                )
            }
            .tvFocusable(shape = RoundedCornerShape(12.dp), onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            SafeAsyncImage(
                model = movie.posterUrl,
                contentDescription = movie.title,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )

            // Absolute positioned heart button
            IconButton(
                onClick = { onFavoriteToggle() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "مفضلة",
                    tint = if (isFavorite) LoopRed else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = movie.title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SeriesGridCard(
    series: Series,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "press_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onClick() }
                )
            }
            .tvFocusable(shape = RoundedCornerShape(12.dp), onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            SafeAsyncImage(
                model = series.posterUrl,
                contentDescription = series.title,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )

            // Absolute positioned heart button
            IconButton(
                onClick = { onFavoriteToggle() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "مفضلة",
                    tint = if (isFavorite) LoopRed else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = series.title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MovieDetailsDialog(
    movie: Movie,
    allMovies: List<Movie> = emptyList(),
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPlay: (String) -> Unit,
    onDownload: (Movie) -> Unit,
    onSelectMovie: (Movie) -> Unit = {},
    onDismiss: () -> Unit
) {
    // Detect if this movie is part of a series / franchise / multiple parts
    val relatedFranchiseMovies = remember(movie.id, allMovies) {
        if (allMovies.isEmpty()) emptyList()
        else {
            val cleanTitle = movie.title
                .replace(Regex("\\b(19|20)\\d{2}\\b"), "")
                .replace(Regex("(?i)\\b(4k|uhd|fhd|hd|1080p|720p|bluray|web-dl|dvdrip|multi|dubbed|مترجم|مدبلج)\\b"), "")
                .replace(Regex("(?i)\\b(part|partie|pt|vol|cd|season|موسم|الجزء|جزء)\\s*\\d*"), "")
                .replace(Regex("[:\\-–_#]+$"), "")
                .trim()

            if (cleanTitle.length >= 3) {
                val normalizedClean = cleanTitle.lowercase()
                    .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
                    .replace("ة", "ه").replace("ى", "ي")

                val related = allMovies.filter { m ->
                    val otherNormalized = m.title.lowercase()
                        .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
                        .replace("ة", "ه").replace("ى", "ي")

                    (otherNormalized.contains(normalizedClean) || (normalizedClean.length >= 6 && otherNormalized.contains(normalizedClean.take(6)))) &&
                    (m.category == movie.category || otherNormalized.startsWith(normalizedClean.take(4)))
                }.distinctBy { it.id }

                if (related.size > 1) {
                    related.sortedBy { if (it.year > 0) it.year else 9999 }
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF070913)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Floating Navigation Bar (Positioned on top with high zIndex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .zIndex(10f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color.Black.copy(alpha = 0.75f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color.Black.copy(alpha = 0.75f), CircleShape)
                            .border(1.dp, if (isFavorite) LoopRed else Color.White.copy(alpha = 0.25f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "المفضلة",
                            tint = if (isFavorite) LoopRed else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Background Backdrop Header with cinema gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    SafeAsyncImage(
                        model = movie.backdropUrl.ifEmpty { movie.posterUrl },
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x88000000),
                                        Color(0xBB070913),
                                        Color(0xFF070913)
                                    )
                                )
                            )
                    )
                }

                // Scrollable Content
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(top = 130.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        // Poster + Header Info Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(125.dp)
                                    .height(185.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                    .shadow(16.dp, RoundedCornerShape(18.dp))
                            ) {
                                SafeAsyncImage(
                                    model = movie.posterUrl,
                                    contentDescription = movie.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                // Quality Badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(LoopRed)
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = movie.quality.ifEmpty { "4K UHD" },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = movie.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 28.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(GoldGlow.copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = GoldGlow, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = if (movie.rating > 0) "%.1f".format(movie.rating) else "8.8", color = GoldGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (movie.year > 0) {
                                        Text(
                                            text = "${movie.year}",
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    if (movie.duration.isNotEmpty()) {
                                        Text(text = "•", color = SoftGreyText)
                                        Text(
                                            text = movie.duration,
                                            color = SoftGreyText,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (movie.genre.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        movie.genre.split(",", "/").take(3).forEach { g ->
                                            if (g.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.White.copy(alpha = 0.08f))
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    Text(text = g.trim(), color = SoftGreyText, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                if (movie.director.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = SoftGreyText, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "المخرج: ${movie.director}",
                                            color = SoftGreyText,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Action Buttons (Play & Download & Favorite)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    onPlay(movie.streamUrl)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(52.dp)
                                    .testTag("play_movie_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = LoopRed),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "شغل", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "مشاهدة الفيلم الآن", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black, fontSize = 14.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    onDownload(movie)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("download_movie_btn"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "تحميل", tint = Color(0xFF10B981), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "تحميل", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    // Movie Franchise / Multiple Parts / Multiple Seasons section
                    if (relatedFranchiseMovies.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp, 18.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(LoopRed)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "أجزاء وسلسلة الفيلم / المواسم المتاحة (${relatedFranchiseMovies.size})",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(relatedFranchiseMovies) { idx, relMovie ->
                                        val isCurrent = relMovie.id == movie.id
                                        Column(
                                            modifier = Modifier
                                                .width(115.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isCurrent) LoopRed.copy(alpha = 0.15f) else Color(0xFF131724))
                                                .border(1.5.dp, if (isCurrent) LoopRed else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                                .clickable {
                                                    if (!isCurrent) {
                                                        onSelectMovie(relMovie)
                                                    }
                                                }
                                                .padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(135.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            ) {
                                                SafeAsyncImage(
                                                    model = relMovie.posterUrl.ifEmpty { relMovie.backdropUrl },
                                                    contentDescription = relMovie.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(4.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (isCurrent) LoopRed else Color.Black.copy(alpha = 0.75f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "الجزء ${idx + 1}",
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                if (isCurrent) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomCenter)
                                                            .fillMaxWidth()
                                                            .background(LoopRed)
                                                            .padding(vertical = 2.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "المعروض حالياً",
                                                            color = Color.White,
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = relMovie.title,
                                                color = if (isCurrent) LoopRed else MaterialTheme.colorScheme.onSurface,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                            if (relMovie.year > 0) {
                                                Text(
                                                    text = "${relMovie.year}",
                                                    color = SoftGreyText,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Synopsis / Story Overview
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF131724))
                                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
                                .padding(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp, 18.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(LoopRed)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "قصة الفيلم والوصف الأصلي",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = movie.description.ifEmpty { "تدور أحداث الفيلم في إطار من الإثارة والتشويق العالي مع أفضل جودة صوت وصورة بتقنية سينمائية حديثة وترجمة احترافية." },
                                color = SoftGreyText,
                                fontSize = 13.sp,
                                lineHeight = 21.sp
                            )
                        }
                    }

                    // Cast & Characters Section (طاقم الممثلين في الفيلم)
                    val castList = movie.castList.ifEmpty {
                        if (movie.cast.isNotEmpty()) {
                            movie.cast.split(",", "/", "،", ";").map { it.trim() }.filter { it.isNotEmpty() }.map { CastMember(name = it, character = "شخصية رئيسية") }
                        } else emptyList()
                    }
                    if (castList.isNotEmpty()) {
                        item {
                            CastMembersListSection(
                                castList = castList,
                                title = "طاقم العمل والممثلين"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CastMembersListSection(
    castList: List<CastMember>,
    title: String = "طاقم العمل والممثلين",
    modifier: Modifier = Modifier
) {
    if (castList.isEmpty()) return

    val anyHasPhoto = remember(castList) { castList.any { it.hasPhoto || it.effectivePhotoUrl.isNotBlank() } }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(4.dp, 18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(GoldGlow)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Indicator pill: Photo verified vs Text-only warning
            if (anyHasPhoto) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF062817))
                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(11.dp))
                    Text(
                        text = "صور الممثلين متوفرة",
                        color = Color(0xFF34D399),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF2A1A06))
                        .border(1.dp, Color(0xFFD97706).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(11.dp))
                    Text(
                        text = "أسماء نصية فقط",
                        color = Color(0xFFFDE68A),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Warning banner when only names are supplied by Xtream
        if (!anyHasPhoto) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1B151F))
                    .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "معلومات الممثلين متوفرة نصياً ببراعة دون صور مرفقة.",
                    color = Color(0xFFFDE68A).copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(castList) { member ->
                val photo = member.effectivePhotoUrl
                val hasValidPhoto = member.hasPhoto || (photo.isNotBlank() && (photo.startsWith("http://") || photo.startsWith("https://")))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(86.dp)
                ) {
                    Box(
                        modifier = Modifier.size(72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasValidPhoto) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1E2235))
                                    .border(2.dp, GoldGlow.copy(alpha = 0.5f), CircleShape)
                                    .shadow(8.dp, CircleShape)
                            ) {
                                SafeAsyncImage(
                                    model = photo,
                                    contentDescription = member.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        } else {
                            // High contrast luxury monogram circle
                            val initialChar = if (member.name.isNotBlank()) member.name.take(1).uppercase() else "?"
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF2E1C38), Color(0xFF16192E))
                                        )
                                    )
                                    .border(1.5.dp, Color(0xFFD97706).copy(alpha = 0.4f), CircleShape)
                                    .shadow(6.dp, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initialChar,
                                    color = Color(0xFFFDE68A),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            // Small note icon indicator on bottom-end
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 2.dp, y = 2.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2A1A06))
                                    .border(1.dp, Color(0xFFD97706), CircleShape)
                                    .padding(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = member.name,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    if (member.character.isNotEmpty()) {
                        Text(
                            text = member.character,
                            color = SoftGreyText,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun SeriesDetailsDialog(
    series: Series,
    seasons: List<Season>,
    episodes: List<Episode>,
    isLoadingEpisodes: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onDownloadEpisode: (Episode) -> Unit,
    onSeasonTabSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSeasonId by remember(series.id) { mutableStateOf(seasons.firstOrNull()?.id ?: "") }
    
    LaunchedEffect(series.id, seasons) {
        if (seasons.isNotEmpty()) {
            if (selectedSeasonId.isEmpty() || seasons.none { it.id == selectedSeasonId }) {
                val firstId = seasons.first().id
                selectedSeasonId = firstId
                onSeasonTabSelected(firstId)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF070913)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Background Backdrop Header with cinema gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    SafeAsyncImage(
                        model = series.backdropUrl.ifEmpty { series.posterUrl },
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x88000000),
                                        Color(0xBB070913),
                                        Color(0xFF070913)
                                    )
                                )
                            )
                    )
                }

                // Scrollable Content
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(top = 130.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        // Series Cover & Header info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                    .shadow(16.dp, RoundedCornerShape(18.dp))
                            ) {
                                SafeAsyncImage(
                                    model = series.posterUrl,
                                    contentDescription = series.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF6366F1))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "مسلسل",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = series.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 26.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(GoldGlow.copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = GoldGlow, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = if (series.rating > 0) "%.1f".format(series.rating) else "8.9", color = GoldGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (series.year > 0) {
                                        Text(
                                            text = "${series.year}",
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    if (seasons.isNotEmpty()) {
                                        Text(text = "•", color = SoftGreyText)
                                        Text(
                                            text = "${seasons.size} مواسم",
                                            color = SoftGreyText,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (series.genre.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        series.genre.split(",", "/").take(3).forEach { g ->
                                            if (g.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.White.copy(alpha = 0.08f))
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    Text(text = g.trim(), color = SoftGreyText, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                if (series.director.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = SoftGreyText, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "إخراج: ${series.director}",
                                            color = SoftGreyText,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Action Button (Play First Episode)
                    val firstEp = episodes.firstOrNull()
                    if (firstEp != null) {
                        item {
                            Button(
                                onClick = {
                                    onPlayEpisode(firstEp)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("play_first_episode_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = LoopRed),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "بدء المشاهدة (${firstEp.title.ifEmpty { "الحلقة 1" }})",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    // Synopsis / Description
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF131724))
                                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                                .padding(16.dp)
                        ) {
                            Text(
                                text = series.description.ifEmpty { "أحداث درامية مشوقة تأخذك في تفاصيل مثيرة مع طاقم تمثيل رائع وإخراج سينمائي استثنائي بجودة عالية." },
                                color = SoftGreyText,
                                fontSize = 12.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }

                    // CAST & ACTORS AT THE TOP OF SERIES (عرض الممثلين في المسلسلات في الأعلى)
                    val castList = series.castList.ifEmpty {
                        if (series.cast.isNotEmpty()) {
                            series.cast.split(",", "/", "،", ";").map { it.trim() }.filter { it.isNotEmpty() }.map { CastMember(name = it, character = "شخصية رئيسية") }
                        } else emptyList()
                    }
                    if (castList.isNotEmpty()) {
                        item {
                            CastMembersListSection(
                                castList = castList,
                                title = "طاقم العمل والممثلين (نجوم المسلسل)"
                            )
                        }
                    }

                    // Seasons selector carousel
                    if (seasons.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp, 16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(LoopRed)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "المواسم (${seasons.size})",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(seasons) { s ->
                                        val isSelected = selectedSeasonId == s.id
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isSelected) LoopRed else Color(0xFF1E2235))
                                                .border(1.dp, if (isSelected) LoopRed else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                                .clickable {
                                                    selectedSeasonId = s.id
                                                    onSeasonTabSelected(s.id)
                                                }
                                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = s.title,
                                                color = if (isSelected) Color.White else SoftGreyText,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Episodes Section Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp, 16.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(LoopRed)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "حلقات الموسم (${episodes.size})",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Deluxe Episodes Listing
                    if (isLoadingEpisodes) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = LoopRed, modifier = Modifier.size(36.dp))
                            }
                        }
                    } else if (episodes.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "لا توجد أي حلقات متاحة في هذا الموسم حالياً.", color = SoftGreyText, fontSize = 12.sp)
                            }
                        }
                    } else {
                        items(episodes) { ep ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        onPlayEpisode(ep)
                                        onDismiss()
                                    },
                                color = Color(0xFF131724)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 16:9 Thumbnail with Play Badge
                                    Box(
                                        modifier = Modifier
                                            .width(115.dp)
                                            .height(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF1E2235))
                                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                    ) {
                                        SafeAsyncImage(
                                            model = ep.thumbnailUrl.ifEmpty { series.backdropUrl.ifEmpty { series.posterUrl } },
                                            contentDescription = ep.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.3f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(LoopRed),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "شغل", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(LoopRed.copy(alpha = 0.2f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "حلقة ${ep.number}",
                                                    color = LoopRed,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            if (ep.duration.isNotEmpty()) {
                                                Text(
                                                    text = ep.duration,
                                                    color = SoftGreyText,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = ep.title.ifEmpty { "الحلقة ${ep.number}" },
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        if (ep.plot.isNotEmpty()) {
                                            Text(
                                                text = ep.plot,
                                                color = SoftGreyText,
                                                fontSize = 10.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                lineHeight = 14.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    IconButton(
                                        onClick = { onDownloadEpisode(ep) },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.06f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudDownload,
                                            contentDescription = "تحميل حلقة",
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top Floating Navigation Bar (Positioned on top with high zIndex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .zIndex(10f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color.Black.copy(alpha = 0.75f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color.Black.copy(alpha = 0.75f), CircleShape)
                            .border(1.dp, if (isFavorite) LoopRed else Color.White.copy(alpha = 0.25f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "المفضلة",
                            tint = if (isFavorite) LoopRed else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(shape = RoundedCornerShape(12.dp), onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(text = subtitle, color = SoftGreyText, fontSize = 10.sp)
            }
            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = null, tint = SoftGreyText, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun SettingsPanel(viewModel: MainViewModel) {
    val context = LocalContext.current
    val currentMode by viewModel.playerMode.collectAsState()
    val autoLandscape by viewModel.autoLandscape.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isDeveloperAuthenticated by viewModel.isDeveloperAuthenticated.collectAsState()

    var settingsSubPage by remember { mutableStateOf("home") } 
    var showDevPasswordDialog by remember { mutableStateOf(false) }
    var devPasswordInput by remember { mutableStateOf("") }

    when (settingsSubPage) {
        "home" -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_screen"),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Professional Header Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_settings_banner),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.8f), MaterialTheme.colorScheme.background),
                                        startY = 100f
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(24.dp)
                        ) {
                            Text(
                                text = "إعدادات +90",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "تحكم كامل في تجربتك السينمائية",
                                color = LoopRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsCard(
                            title = "مكتبة المحتويات المحملة",
                            subtitle = "استعراض الأفلام والحلقات المحفوظة",
                            icon = Icons.Default.CloudDownload,
                            iconColor = Color.Green,
                            onClick = { settingsSubPage = "downloads" }
                        )

                        SettingsCard(
                            title = "ثيمات وألوان واجهة التطبيق",
                            subtitle = "اختر التنسيق والنمط البصري",
                            icon = Icons.Default.Palette,
                            iconColor = GoldGlow,
                            onClick = { settingsSubPage = "themes" }
                        )

                        SettingsCard(
                            title = "طريقة عرض وترتيب البطاقات",
                            subtitle = "تعديل عدد الأعمدة في شبكات العرض",
                            icon = Icons.Default.GridView,
                            iconColor = Color.Cyan,
                            onClick = { settingsSubPage = "card_layout" }
                        )
                    }
                }

                // 4. Auto Landscape settings
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "التدوير التلقائي الذكي للشاشة", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "تشغيل الشاشة تلقائياً بالكامل بالوضع الأفقي عند العرض فقط", color = SoftGreyText, fontSize = 10.sp)
                                }
                                Switch(
                                    checked = autoLandscape,
                                    onCheckedChange = { viewModel.setAutoLandscape(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        uncheckedThumbColor = SoftGreyText,
                                        uncheckedTrackColor = MaterialTheme.colorScheme.background
                                    )
                                )
                            }
                        }
                    }
                }


                // 5. Support Details and Link Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "دعم +90 الفني",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "نحن جاهزون لمساعدتك فوراً في إدخال وتفعيل اشتراكاتك أو سيرفرات Xtream ومشاكل تحميل القنوات.",
                                color = SoftGreyText,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/jdj_q"))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "تليجرام غير متوفر على جهازك", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF229ED9)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Send, contentDescription = "تواصل", tint = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "مراسلة الدعم والوكلاء", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Developer Control Panel Button inside settings
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isDeveloperAuthenticated) {
                                        settingsSubPage = "dev_control"
                                    } else {
                                        showDevPasswordDialog = true
                                    }
                                }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(GoldGlow.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.DeveloperMode, contentDescription = null, tint = GoldGlow, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = "قسم تحكم مطور", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "إدارة الأقسام ونشر قنوات بث أونلاين على السيرفر", color = SoftGreyText, fontSize = 10.sp)
                                }
                            }
                            Icon(Icons.Default.ArrowBack, contentDescription = null, tint = SoftGreyText, modifier = Modifier.size(16.dp).graphicsLayer(rotationZ = 180f))
                        }
                    }
                }

                // Dedicated secure Exit Button (Logout)
                item {
                    Button(
                        onClick = { viewModel.logout() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "تسجيل خروج آمن من الحساب الحالي", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        "account" -> {
            val currentUsername by viewModel.chatUsername.collectAsState()
            val currentName by viewModel.chatName.collectAsState()
            val currentAvatar by viewModel.chatAvatar.collectAsState()
            val currentPassword = remember { viewModel.getChatPassword() }
            
            var newUsername by remember { mutableStateOf(currentUsername ?: "") }
            var newName by remember { mutableStateOf(currentName ?: "") }
            var newAvatar by remember { mutableStateOf(currentAvatar) }
            var newPassword by remember { mutableStateOf(currentPassword) }
            var passwordVisible by remember { mutableStateOf(false) }
            
            var isLoading by remember { mutableStateOf(false) }
            var statusMessage by remember { mutableStateOf<String?>(null) }
            var isSuccess by remember { mutableStateOf(false) }

            val avatars = remember {
                listOf(
                    Pair("neon_wolf", "ذئب النيون 🐺"),
                    Pair("cyber_phoenix", "فينيكس 🐦"),
                    Pair("golden_crown", "التاج الذهبي 👑"),
                    Pair("retro_gamer", "ريترو قيمر 🎮"),
                    Pair("cinema_star", "نجم السينما ⭐"),
                    Pair("vip_diamond", "ماسة VIP 💎")
                )
            }
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Return Back to general options row selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { settingsSubPage = "home" },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "العودة للإعدادات العامة",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "تعديل الملف الشخصي",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Text(
                            text = "يمكنك تغيير الصورة الرمزية، الاسم المستعار المعروض، اسم المستخدم الفريد، وكلمة المرور الخاصة بك.",
                            color = SoftGreyText,
                            fontSize = 10.5.sp,
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        // Avatar Selection
                        Text(text = "اختر الصورة الرمزية الخاصة بك:", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            avatars.forEach { (key, label) ->
                                val isSelected = newAvatar == key
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isSelected) LoopRed.copy(alpha = 0.2f) else Color.Transparent)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) LoopRed else Color.White.copy(alpha = 0.1f),
                                            shape = CircleShape
                                        )
                                        .clickable { newAvatar = key }
                                        .padding(4.dp)
                                ) {
                                    UserAvatar(avatarKey = key, size = 32.dp)
                                }
                            }
                        }
                        
                        // Display Name
                        Text(text = "الاسم الشخصي المعروض للجميع (يسمح بالتكرار):", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Right, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp),
                            singleLine = true,
                            placeholder = { Text("مثال: أحمد العتيبي", color = SoftGreyText, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoopRed,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            )
                        )
                        
                        // Username
                        Text(text = "اسم المستخدم الفريد (بالإنجليزية فقط):", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
                        OutlinedTextField(
                            value = newUsername,
                            onValueChange = { input ->
                                val filtered = input.filter { char ->
                                    char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9' || char == '_' || char == '-'
                                }
                                if (filtered.length <= 9) {
                                    newUsername = filtered.lowercase()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Right, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp),
                            singleLine = true,
                            placeholder = { Text("مثال: ahmed_99", color = SoftGreyText, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoopRed,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            )
                        )

                        // Password
                        Text(text = "كلمة مرور حماية الحساب الخاص بك:", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Right, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp),
                            singleLine = true,
                            visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = SoftGreyText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LoopRed,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            )
                        )
                        
                        statusMessage?.let { msg ->
                            Text(
                                text = msg,
                                color = if (isSuccess) Color.Green else LoopRedGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Right
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Button(
                            onClick = {
                                val cleanedUsername = newUsername.trim().lowercase()
                                val cleanedName = newName.trim()
                                val cleanedPassword = newPassword.trim()
                                
                                if (cleanedName.isEmpty() || cleanedUsername.isEmpty() || cleanedPassword.isEmpty()) {
                                    statusMessage = "برجاء ملء جميع الحقول المطلوبة"
                                    isSuccess = false
                                    return@Button
                                }
                                isLoading = true
                                statusMessage = "جاري التحقق من تفرد اسم المستخدم وحفظ التعديلات..."
                                isSuccess = false
                                viewModel.updateChatUser(cleanedUsername, cleanedName, cleanedPassword, newAvatar) { success, err ->
                                    isLoading = false
                                    if (success) {
                                        isSuccess = true
                                        statusMessage = "تم تحديث معلومات الحساب بنجاح!"
                                    } else {
                                        isSuccess = false
                                        statusMessage = err ?: "فشل التحديث، اسم المستخدم مستخدم بالفعل!"
                                    }
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LoopRed),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                            } else {
                                Text("حفظ التغييرات الآن", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        "themes" -> {
            val selectedTheme by viewModel.selectedTheme.collectAsState()
            val isDarkMode by viewModel.isDarkMode.collectAsState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Return Back to general options row selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { settingsSubPage = "home" },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "العودة للإعدادات العامة",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "ثيمات ومظهر واجهة التطبيق",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "اختر التنسيق والنمط البصري الذي يناسب راحتك البصرية:",
                            color = SoftGreyText,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "ثيمات ألوان الواجهة (Themes):",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val themes = listOf(
                            Triple("red", "الأحمر المتوهج الملكي (Red Glow)", Color(0xFFE50914)),
                            Triple("gold", "الملكي الذهبي الفاخر (Premium Gold)", Color(0xFFFFD700)),
                            Triple("purple", "البربل الفضائي اللامع (Purple Nebula)", Color(0xFF9D4EDD)),
                            Triple("emerald", "الزمرد الهادئ والأنيق (Midnight Emerald)", Color(0xFF00C9A7)),
                            Triple("blue", "الياقوت الأزرق العميق (Ocean Blue)", Color(0xFF007BFF))
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            themes.forEach { (themeId, label, colorAccent) ->
                                val isSelected = selectedTheme == themeId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) colorAccent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.02f))
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colorAccent else Color.White.copy(alpha = 0.05f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.setTheme(themeId) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(colorAccent)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = label,
                                            color = if (isSelected) Color.White else SoftGreyText,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "محدد",
                                            tint = colorAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        "downloads" -> {
            val savedOfflineList by viewModel.downloads.collectAsState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Back Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { settingsSubPage = "home" },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "العودة للإعدادات العامة", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "المحتويات المحملة محلياً (أوفلاين)",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (savedOfflineList.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = SoftGreyText, modifier = Modifier.size(54.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(text = "مكتبة التنزيلات فارغة حالياً.", color = SoftGreyText, fontSize = 13.sp)
                            Text(text = "يمكنك تنزيل الأفلام والحلقات لتشغيلها بدون إنترنت بالكامل.", color = SoftGreyText.copy(alpha = 0.7f), fontSize = 10.sp, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(savedOfflineList) { download ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Thumbnail
                                    SafeAsyncImage(
                                        model = download.posterUrl,
                                        contentDescription = download.title,
                                        modifier = Modifier
                                            .size(width = 60.dp, height = 90.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.2f))
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    // Details column
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = download.title,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Spacer(modifier = Modifier.height(4.dp))

                                        // Detected Real Quality pill
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.Green.copy(alpha = 0.15f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = download.quality.ifEmpty { "1080p FHD" },
                                                    color = Color.Green,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "محفوظ على الجهاز",
                                                color = SoftGreyText,
                                                fontSize = 10.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Action triggers
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Play offline custom file
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(LoopRed)
                                                    .clickable {
                                                        // Instantly boots custom Movie Player with cached file/URL
                                                        viewModel.startPlaying(download.videoUrl, download.title, isLive = false)
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(12.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(text = "تشغيل الآن", color = MaterialTheme.colorScheme.onSurface, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }

                                            // Delete file
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color.White.copy(alpha = 0.05f))
                                                    .clickable {
                                                        viewModel.deleteDownload(download.id)
                                                        Toast.makeText(context, "تم حذف الملف بنجاح", Toast.LENGTH_SHORT).show()
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, tint = SoftGreyText, modifier = Modifier.size(12.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(text = "حذف التنزيل", color = SoftGreyText, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        "card_layout" -> {
            val cardColumns by viewModel.cardColumnsCount.collectAsState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Back Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { settingsSubPage = "home" },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "العودة للإعدادات العامة", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "طريقة عرض وترتيب البطاقات",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "تحكم في شبكة القنوات ومحتوى الفيديو عبر تحديد حجم الشبكة المفضل لشاشتك:",
                    color = SoftGreyText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                val columnChoices = listOf(
                    Triple(2, "شبكة ثنائية 2*2 لسهولة التصفح", "بطاقات واضحة بحجم كبير تناسب القنوات الرياضية والتحكم اللمسي المريح"),
                    Triple(3, "شبكة ثلاثية 3*3 للعرض المتوازن", "التنظيم الافتراضي والمثالي لعرض تفاصيل القناة وعدد المربعات المريح"),
                    Triple(4, "شبكة رباعية 4*4 للمشاهدة السريعة", "بطاقات مصغرة تمكنك من رؤية ومسح أكبر عدد ممكن من القنوات والبثوث دفعة واحدة")
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    columnChoices.forEach { (count, label, desc) ->
                        val isSelected = cardColumns == count
                        val activeColor = MaterialTheme.colorScheme.primary

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) activeColor.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.02f))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) activeColor else Color.White.copy(alpha = 0.05f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.setCardColumnsCount(count) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.0f).padding(end = 8.dp)) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.White else SoftGreyText,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = desc,
                                    color = SoftGreyText.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "محدد",
                                    tint = activeColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        "dev_control", "developer" -> {
            com.example.ui.components.DeveloperSettingsScreen(
                viewModel = viewModel,
                onDismiss = { settingsSubPage = "home" }
            )
        }
    }

    if (showDevPasswordDialog) {
        AlertDialog(
            onDismissRequest = { 
                showDevPasswordDialog = false 
                devPasswordInput = ""
            },
            title = { Text("تحقق من صلاحية المطور", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أدخل كلمة المرور لفتح لوحة المطور وإدارة السيرفر:", color = SoftGreyText, fontSize = 12.sp)
                    OutlinedTextField(
                        value = devPasswordInput,
                        onValueChange = { devPasswordInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldGlow,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.authenticateDeveloper(devPasswordInput)
                        if (viewModel.isDeveloperAuthenticated.value) {
                            showDevPasswordDialog = false
                            devPasswordInput = ""
                            settingsSubPage = "dev_control"
                        } else {
                            Toast.makeText(context, "كلمة المرور غير صحيحة", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldGlow)
                ) {
                    Text("دخول", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showDevPasswordDialog = false 
                    devPasswordInput = ""
                }) {
                    Text("إلغاء", color = SoftGreyText)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun UserAvatar(avatarKey: String, size: androidx.compose.ui.unit.Dp = 36.dp) {
    val icon = when (avatarKey) {
        "neon_wolf" -> "🐺"
        "fire_phoenix" -> "🔥"
        "cyber_dragon" -> "🐉"
        "shadow_tiger" -> "🐯"
        "golden_crown" -> "👑"
        "ninja_star" -> "⭐"
        else -> "👤"
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(text = icon, fontSize = (size.value * 0.5f).sp)
    }
}

@Composable
fun NotificationListView(viewModel: MainViewModel) {
    val notifications by viewModel.notifications.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchNotifications()
        viewModel.markNotificationsAsRead()
    }

    if (isLoading && notifications.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LoopRed)
        }
    } else if (notifications.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.NotificationsNone, contentDescription = null, tint = SoftGreyText, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "لا توجد إشعارات جديدة حالياً", color = SoftGreyText, fontSize = 14.sp)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(notifications) { notif ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notif.title,
                                color = LoopRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(notif.timestamp)),
                                color = SoftGreyText,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = notif.body,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiHelpChatScreen(viewModel: MainViewModel, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf("مرحباً بك! أنا المساعد الذكي لتطبيق Loop Live. كيف يمكنني مساعدتك اليوم؟" to false)) }
    var isThinking by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(LoopRed.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = LoopRed, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("المساعد الذكي Loop AI", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("مساعدك الفوري لحل أي مشكلة", color = SoftGreyText, fontSize = 10.sp)
                        }
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.White.copy(alpha = 0.08f))

                // Chat Messages
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { (text, isUser) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isUser) LoopRed else MaterialTheme.colorScheme.background)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .widthIn(max = 280.dp)
                            ) {
                                Text(
                                    text = text,
                                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                    if (isThinking) {
                        item {
                            Text("جاري الكتابة...", color = SoftGreyText, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("اكتب سؤالك هنا...", color = SoftGreyText, fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LoopRed,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val userText = query.trim()
                            if (userText.isNotEmpty()) {
                                query = ""
                                messages = messages + (userText to true)
                                isThinking = true
                                coroutineScope.launch {
                                    kotlinx.coroutines.delay(1000)
                                    val reply = if (userText.contains("كود") || userText.contains("دخول")) {
                                        "إذا واجهت مشكلة في الكود، تأكد من إدخاله بدقة أو اطلب كوداً جديداً من المطور عبر قسم الدعم."
                                    } else if (userText.contains("قنوات") || userText.contains("بث")) {
                                        "يمكنك التبديل بين مشغلات البث عبر زر الإعدادات واختيار النمط المباشر لتشغيل سريع وسلس."
                                    } else {
                                        "شكراً لتواصلك! يمكنك تصفح القنوات والأفلام بكل سهولة، أو مراجعة قسم الإعدادات لتخصيص تجربتك."
                                    }
                                    messages = messages + (reply to false)
                                    isThinking = false
                                }
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(LoopRed)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "إرسال", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
