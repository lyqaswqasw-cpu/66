package com.example.model

import androidx.compose.runtime.Immutable

@Immutable
data class VideoQuality(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val bitrate: Int,
    val isAuto: Boolean = false,
    val trackGroupIndex: Int = -1,
    val trackIndex: Int = -1
)

data class AccessCode(
    val code: String = "",
    val isActive: Boolean = true,
    val accountId: String = ""
)

data class ActivationCode(
    val code: String = "",
    val host: String = "",
    val username: String = "",
    val password: String = "",
    val forcedFormat: String = "",
    val allowedTypes: List<String> = listOf("live", "movies", "series")
)

data class IPTVAccount(
    val id: String = "",
    val name: String = "",
    val allowedCategories: List<String> = emptyList(),
    val allowedTypes: List<String> = listOf("live", "movies", "series"),
    val expiryDate: String = "",
    val host: String = "",
    val username: String = "",
    val password: String = "",
    val forcedFormat: String = "",
    val allowVpn: Boolean = false
)

data class Channel(
    val id: String = "",
    val name: String = "",
    val logoUrl: String = "",
    val streamUrl: String = "",
    val category: String = "",
    val userAgent: String = "",
    val forcedFormat: String = "m3u8"
)

data class CastMember(
    val name: String = "",
    val role: String = "",
    val photoUrl: String = "",
    val character: String = "",
    val profileUrl: String = ""
) {
    val effectivePhotoUrl: String get() = photoUrl.ifEmpty { profileUrl }
    val hasPhoto: Boolean get() = effectivePhotoUrl.isNotBlank() && (effectivePhotoUrl.startsWith("http://") || effectivePhotoUrl.startsWith("https://"))
}

data class Movie(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val streamUrl: String = "",
    val category: String = "",
    val duration: String = "",
    val rating: Double = 0.0,
    val year: Int = 2026,
    val director: String = "",
    val cast: String = "",
    val castList: List<CastMember> = emptyList(),
    val genre: String = "",
    val backdropUrl: String = "",
    val trailerUrl: String = "",
    val ageRating: String = "+16",
    val quality: String = "4K UHD",
    val country: String = "العالمي"
)

data class Series(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val category: String = "",
    val rating: Double = 0.0,
    val year: Int = 2026,
    val director: String = "",
    val cast: String = "",
    val castList: List<CastMember> = emptyList(),
    val genre: String = "",
    val backdropUrl: String = "",
    val trailerUrl: String = "",
    val ageRating: String = "+16",
    val quality: String = "FHD 1080p",
    val country: String = "العالمي"
)

data class Season(
    val id: String = "",
    val seriesId: String = "",
    val number: Int = 1,
    val title: String = ""
)

data class Episode(
    val id: String = "",
    val seasonId: String = "",
    val seriesId: String = "",
    val title: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val streamUrl: String = "",
    val duration: String = "",
    val number: Int = 1,
    val thumbnailUrl: String = "",
    val plot: String = ""
)

data class IPTVCategory(
    val id: String = "",
    val name: String = "",
    val type: String = "", // "channel", "movie", "series", "exclusive"
    val imageUrl: String = ""
)

data class AppNotification(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val imageUrl: String? = null,
    val linkUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class PublishedPackage(
    val id: String = "",
    val name: String = "",
    val m3uUrl: String = "",
    val imageUrl: String = "",
    val description: String = ""
)

data class M3uChannel(
    val name: String,
    val url: String,
    val logoUrl: String? = null,
    val group: String? = null
)

data class PromoAd(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val targetUrl: String = "",
    val buttonText: String = "انضم الآن",
    val badge: String = "إعلان مميز",
    val isEnabled: Boolean = true,
    val type: String = "telegram", // "telegram", "general", "vip", "link"
    val timestamp: Long = System.currentTimeMillis()
)

data class HomeHeroBanner(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val tag: String = "🔥 حصري 4K",
    val targetType: String = "tab", // "tab", "stream", "url"
    val targetValue: String = "channels", // "channels", "movies", "series", "news", or url
    val order: Int = 0,
    val isEnabled: Boolean = true
)

data class HomeSectionConfig(
    val showHeroCarousel: Boolean = true,
    val showQuickNav: Boolean = true,
    val showPromoAds: Boolean = true,
    val showTrendingChannels: Boolean = true,
    val showLatestMovies: Boolean = true,
    val showPopularSeries: Boolean = true,
    val showAnnouncements: Boolean = true,
    val announcementText: String = "مرحباً بكم في تطبيق +90 - استمتعوا بأقوى البث المباشر وأحدث مكتبة سينمائية بجودة 4K فائقة!",
    val customTitle: String = "الرئيسية"
)

data class VipCode(
    val code: String = "",
    val host: String = "",
    val username: String = "",
    val password: String = "",
    val forcedFormat: String = "",
    val maxUsers: Int = 1,
    val currentUsers: Int = 0,
    val lastActive: Long = 0,
    val lastActiveSessionId: String = "",
    val allowedTypes: List<String> = listOf("live", "movies", "series"),
    val allowVpn: Boolean = false
)



