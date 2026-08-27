package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeHubScreen(
    viewModel: MainViewModel,
    onNavigateTab: (String) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onSelectMovie: (Movie) -> Unit,
    onSelectSeries: (Series) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val homeConfig by viewModel.homeConfig.collectAsState()
    val heroBanners by viewModel.homeHeroBanners.collectAsState()
    val promoAds by viewModel.promoAds.collectAsState()
    val channels by viewModel.channels.collectAsState()
    val mainChannels by viewModel.mainChannels.collectAsState()
    val movies by viewModel.movies.collectAsState()
    val series by viewModel.series.collectAsState()
    val isGlobalAdsEnabled by viewModel.isGlobalAdsEnabled.collectAsState()
    
    val activeAccount by viewModel.activeAccount.collectAsState()
    val showChatTabOnline by viewModel.showChatTab.collectAsState()
    val showPackagesSectionOnline by viewModel.showPackagesSection.collectAsState()

    val allowedTypes = activeAccount?.allowedTypes ?: listOf("live", "movies", "series")
    val showLive = allowedTypes.contains("live")
    val showMovies = allowedTypes.contains("movies")
    val showSeries = allowedTypes.contains("series")
    val showPackages = showPackagesSectionOnline
    val showChat = showChatTabOnline

    val allChannels = remember(channels, mainChannels) {
        (mainChannels + channels).distinctBy { it.id.ifEmpty { it.name } }
    }

    val activeAds = remember(promoAds) { promoAds.filter { it.isEnabled } }
    val activeBanners = remember(heroBanners) { heroBanners.filter { it.isEnabled } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Announcements Bar (Online count removed as requested)
        if (homeConfig.showAnnouncements && homeConfig.announcementText.isNotBlank()) {
            item {
                HomeAnnouncementBar(
                    text = homeConfig.announcementText
                )
            }
        }

        // 2. Cinematic Hero Carousel
        if (homeConfig.showHeroCarousel && activeBanners.isNotEmpty()) {
            item {
                HomeHeroCarousel(
                    banners = activeBanners,
                    onBannerClick = { banner ->
                        when (banner.targetType) {
                            "tab" -> onNavigateTab(banner.targetValue.ifEmpty { "channels" })
                            "url" -> {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(banner.targetValue))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show()
                                }
                            }
                            else -> onNavigateTab("channels")
                        }
                    }
                )
            }
        }

        // 3. Quick Navigation Hub (بوابة الأقسام الفخمة المتزامنة تماماً مع الشريط السفلي)
        if (homeConfig.showQuickNav && (showLive || showMovies || showSeries || showPackages || showChat)) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeaderTitle(
                        title = "بوابة الأقسام والتنقل السريع",
                        subtitle = "اختر وجهتك المفضلة واستمتع بتجربة سينمائية متكاملة",
                        icon = Icons.Default.Explore
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HomeNavigationGrid(
                        showLive = showLive,
                        showMovies = showMovies,
                        showSeries = showSeries,
                        showPackages = showPackages,
                        showChat = showChat,
                        channelCount = allChannels.size,
                        movieCount = movies.size,
                        seriesCount = series.size,
                        onNavigate = onNavigateTab
                    )
                }
            }
        }

        // 4. Promotional Ads & Announcements Showcase (قسم الإعلانات والترويج)
        if (isGlobalAdsEnabled && homeConfig.showPromoAds && activeAds.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeaderTitle(
                        title = "عروض وإعلانات مميزة",
                        subtitle = "تابع قنواتنا الرسمية وعروض الاشتراكات الحصرية والتحديثات",
                        icon = Icons.Default.Campaign
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        activeAds.forEach { ad ->
                            PromoAdCard(ad = ad)
                        }
                    }
                }
            }
        }

        // 5. Featured Live Channels Shelf (يختفي إذا تم إخفاء البث المباشر)
        if (homeConfig.showTrendingChannels && showLive && allChannels.isNotEmpty()) {
            item {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderTitle(
                            title = "أبرز القنوات المباشرة",
                            subtitle = "قنوات رياضية وترفيهية تبث الآن بأعلى جودة",
                            icon = Icons.Default.LiveTv
                        )
                        TextButton(onClick = { onNavigateTab("channels") }) {
                            Text("عرض الكل", color = Color(0xFFE50914), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color(0xFFE50914), modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(allChannels.take(15)) { channel ->
                            HomeChannelQuickCard(
                                channel = channel,
                                onClick = { onPlayChannel(channel) }
                            )
                        }
                    }
                }
            }
        }

        // 6. Latest 4K Movies Shelf (يختفي إذا تم إخفاء الأفلام)
        if (homeConfig.showLatestMovies && showMovies && movies.isNotEmpty()) {
            item {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderTitle(
                            title = "أحدث الأفلام المضافة",
                            subtitle = "مكتبة سينمائية عالمية بجودة 4K فائقة الوضوح",
                            icon = Icons.Default.Movie
                        )
                        TextButton(onClick = { onNavigateTab("movies") }) {
                            Text("عرض الكل", color = Color(0xFFE50914), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color(0xFFE50914), modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(movies.take(15)) { movie ->
                            HomeMediaPosterCard(
                                title = movie.title,
                                posterUrl = movie.posterUrl,
                                rating = movie.rating,
                                year = movie.year,
                                badge = movie.quality.ifEmpty { "4K UHD" },
                                onClick = { onSelectMovie(movie) }
                            )
                        }
                    }
                }
            }
        }

        // 7. Popular Series Shelf (يختفي إذا تم إخفاء المسلسلات من الشريط السفلي)
        if (homeConfig.showPopularSeries && showSeries && series.isNotEmpty()) {
            item {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderTitle(
                            title = "أشهر المسلسلات الحصرية",
                            subtitle = "مواسم كاملة وحلقات متجددة بأعلى دقة",
                            icon = Icons.Default.Tv
                        )
                        TextButton(onClick = { onNavigateTab("series") }) {
                            Text("عرض الكل", color = Color(0xFFE50914), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color(0xFFE50914), modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(series.take(15)) { s ->
                            HomeMediaPosterCard(
                                title = s.title,
                                posterUrl = s.posterUrl,
                                rating = s.rating,
                                year = s.year,
                                badge = s.quality.ifEmpty { "FHD 1080p" },
                                onClick = { onSelectSeries(s) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeAnnouncementBar(
    text: String
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_dot")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live Status indicator
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF00E676).copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer { alpha = dotAlpha }
                            .clip(CircleShape)
                            .background(Color(0xFF00E676))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "مباشر",
                        color = Color(0xFF00E676),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Announcement text
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun HomeHeroCarousel(
    banners: List<HomeHeroBanner>,
    onBannerClick: (HomeHeroBanner) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })
    val coroutineScope = rememberCoroutineScope()

    // Auto scroll every 5 seconds
    LaunchedEffect(banners.size) {
        if (banners.size > 1) {
            while (true) {
                delay(5000)
                val nextPage = (pagerState.currentPage + 1) % banners.size
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
        ) { page ->
            val banner = banners[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .tvFocusable(shape = RoundedCornerShape(16.dp), onClick = { onBannerClick(banner) })
            ) {
                // Background image
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(banner.imageUrl.ifEmpty { "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?w=1000&auto=format&fit=crop&q=80" })
                        .crossfade(true)
                        .build(),
                    contentDescription = banner.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Dark Cinema Gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF070913).copy(alpha = 0.5f),
                                    Color(0xFF070913).copy(alpha = 0.95f)
                                )
                            )
                        )
                )

                // Banner Details
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    // Tag Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFE50914))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = banner.tag,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = banner.title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (banner.subtitle.isNotBlank()) {
                        Text(
                            text = banner.subtitle,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onBannerClick(banner) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("مشاهدة الآن", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                                .tvFocusable(shape = RoundedCornerShape(16.dp), onClick = { onBannerClick(banner) })
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("استكشاف المزيد", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Pager indicators
        if (banners.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(banners.size) { iteration ->
                    val color = if (pagerState.currentPage == iteration) Color(0xFFE50914) else Color.White.copy(alpha = 0.25f)
                    val width = if (pagerState.currentPage == iteration) 18.dp else 6.dp
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(color)
                            .size(width = width, height = 6.dp)
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(iteration) }
                            }
                    )
                }
            }
        }
    }
}

private data class HomeNavDestinationItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val gradient: List<Color>,
    val targetTab: String
)

@Composable
fun HomeNavigationGrid(
    showLive: Boolean = true,
    showMovies: Boolean = true,
    showSeries: Boolean = true,
    showPackages: Boolean = true,
    showChat: Boolean = true,
    channelCount: Int,
    movieCount: Int,
    seriesCount: Int,
    onNavigate: (String) -> Unit
) {
    val items = remember(showLive, showMovies, showSeries, showPackages, showChat, channelCount, movieCount, seriesCount) {
        buildList {
            if (showLive) {
                add(
                    HomeNavDestinationItem(
                        id = "channels",
                        title = "بث مباشر",
                        subtitle = "قنوات فضائية ورياضية",
                        badge = if (channelCount > 0) "$channelCount قناة" else "مباشر 24/7",
                        icon = Icons.Default.LiveTv,
                        gradient = listOf(Color(0xFFE50914), Color(0xFFFF5252)),
                        targetTab = "channels"
                    )
                )
            }
            if (showMovies) {
                add(
                    HomeNavDestinationItem(
                        id = "movies",
                        title = "أفلام 4K",
                        subtitle = "مكتبة سينمائية ضخمة",
                        badge = if (movieCount > 0) "$movieCount فيلم" else "VIP 4K",
                        icon = Icons.Default.Movie,
                        gradient = listOf(Color(0xFF7B1FA2), Color(0xFFBA68C8)),
                        targetTab = "movies"
                    )
                )
            }
            if (showSeries) {
                add(
                    HomeNavDestinationItem(
                        id = "series",
                        title = "المسلسلات",
                        subtitle = "مواسم كاملة متجددة",
                        badge = if (seriesCount > 0) "$seriesCount مسلسل" else "Full HD",
                        icon = Icons.Default.Tv,
                        gradient = listOf(Color(0xFFE65100), Color(0xFFFFB74D)),
                        targetTab = "series"
                    )
                )
            }
            if (showPackages) {
                add(
                    HomeNavDestinationItem(
                        id = "packages",
                        title = "الباقات الحصرية",
                        subtitle = "باقات الدول والمفضلة",
                        badge = "باقات VIP",
                        icon = Icons.Default.Dashboard,
                        gradient = listOf(Color(0xFF00796B), Color(0xFF4DB6AC)),
                        targetTab = "packages"
                    )
                )
            }
            if (showChat) {
                add(
                    HomeNavDestinationItem(
                        id = "chat",
                        title = "غرفة الدردشة",
                        subtitle = "تفاعل وشارك الآراء",
                        badge = "مجتمع المشاهدين",
                        icon = Icons.Default.Forum,
                        gradient = listOf(Color(0xFFC2185B), Color(0xFFF06292)),
                        targetTab = "chat"
                    )
                )
            }
        }
    }

    if (items.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val rows = items.chunked(2)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    HomeNavCard(
                        modifier = Modifier.weight(1f),
                        title = item.title,
                        subtitle = item.subtitle,
                        badge = item.badge,
                        icon = item.icon,
                        gradient = item.gradient,
                        onClick = { onNavigate(item.targetTab) }
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun HomeNavCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(100.dp)
            .tvFocusable(shape = RoundedCornerShape(16.dp), onClick = { onClick() }),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11162A)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, gradient.first().copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle glowing gradient background in top right
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .align(Alignment.TopEnd)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(gradient.first().copy(alpha = 0.25f), Color.Transparent)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(gradient))
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(gradient.first().copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            color = gradient.last(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun PromoAdCard(ad: PromoAd) {
    val context = LocalContext.current

    val isTelegram = ad.type.equals("telegram", ignoreCase = true) || ad.targetUrl.contains("t.me")
    val isVip = ad.type.equals("vip", ignoreCase = true)

    val primaryColor = when {
        isTelegram -> Color(0xFF229ED9)
        isVip -> Color(0xFFFFD700)
        else -> Color(0xFFE50914)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(shape = RoundedCornerShape(18.dp), onClick = {
                if (ad.targetUrl.isNotBlank()) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ad.targetUrl))
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show()
                    }
                }
            }),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101528)),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (ad.imageUrl.isNotBlank()) {
                // Background subtle banner image
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(ad.imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                )

                // Dark gradient overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF101528).copy(alpha = 0.4f),
                                    Color(0xFF101528).copy(alpha = 0.95f)
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(primaryColor.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isTelegram) Icons.Default.Send else if (isVip) Icons.Default.Stars else Icons.Default.Campaign,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = ad.badge.ifEmpty { "إعلان مميز" },
                                color = primaryColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isTelegram) {
                        Text(
                            text = "@Telegram",
                            color = Color(0xFF229ED9),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = ad.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                if (ad.description.isNotBlank()) {
                    Text(
                        text = ad.description,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 16.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            if (ad.targetUrl.isNotBlank()) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ad.targetUrl))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = ad.buttonText.ifEmpty { "انضم الآن" },
                            color = if (isVip) Color.Black else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Default.ArrowOutward,
                            contentDescription = null,
                            tint = if (isVip) Color.Black else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeChannelQuickCard(
    channel: Channel,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(130.dp)
            .tvFocusable(shape = RoundedCornerShape(16.dp), onClick = { onClick() }),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111526)),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0D18)),
                contentAlignment = Alignment.Center
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(channel.logoUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(44.dp)
                    )
                } else {
                    Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(24.dp))
                }

                // Live red dot
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE50914))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = channel.name,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Text(
                text = channel.category.ifEmpty { "بث مباشر" },
                color = Color(0xFF00E676),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun HomeMediaPosterCard(
    title: String,
    posterUrl: String,
    rating: Double,
    year: Int,
    badge: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(115.dp)
            .tvFocusable(shape = RoundedCornerShape(16.dp), onClick = { onClick() }),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111526)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(posterUrl.ifEmpty { "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=400&auto=format&fit=crop&q=80" })
                        .crossfade(true)
                        .build(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Top Quality Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(text = badge, color = Color(0xFFFFD700), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }

                // Rating Badge
                if (rating > 0.0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(10.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(text = String.format("%.1f", rating), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(6.dp)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (year > 0) {
                    Text(
                        text = "$year",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeaderTitle(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFE50914).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFFE50914), modifier = Modifier.size(16.dp))
        }

        Column {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
