package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private fun Context.findLocalActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

private fun toggleSystemBars(activity: Activity, isFullscreen: Boolean) {
    val window = activity.window
    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
    if (isFullscreen) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        insetsController.show(WindowInsetsCompat.Type.systemBars())
    }
}

class MainChannelsBridge(
    private val onPlayerStateChange: (Boolean) -> Unit
) {
    @JavascriptInterface
    fun setPlayerState(isPlayer: Boolean) {
        onPlayerStateChange(isPlayer)
    }
}

@Composable
fun MainChannelsWebView(
    isAdminMode: Boolean = false,
    onPlayerStateChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findLocalActivity() }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBackState by remember { mutableStateOf(false) }
    var isPlayerActive by remember { mutableStateOf(false) }

    fun updatePlayerState(active: Boolean) {
        if (isPlayerActive != active) {
            isPlayerActive = active
            onPlayerStateChanged(active)
            activity?.let { act ->
                act.runOnUiThread {
                    toggleSystemBars(act, active)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            updatePlayerState(false)
            activity?.let { act ->
                toggleSystemBars(act, false)
            }
        }
    }

    BackHandler(enabled = canGoBackState || isPlayerActive) {
        webViewRef?.let { wv ->
            if (wv.canGoBack()) {
                wv.goBack()
            } else if (isPlayerActive) {
                wv.loadUrl("file:///android_asset/main_channels.html?page=channels")
            }
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView.setWebContentsDebuggingEnabled(false)
            WebView(ctx).apply {
                setBackgroundColor(0xFF000000.toInt())
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    allowFileAccess = true
                    allowContentAccess = true
                    allowFileAccessFromFileURLs = true
                    allowUniversalAccessFromFileURLs = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }
                addJavascriptInterface(
                    MainChannelsBridge { isPlayer ->
                        updatePlayerState(isPlayer)
                    },
                    "AndroidBridge"
                )
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        val isPlayer = url?.contains("channel=") == true
                        updatePlayerState(isPlayer)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        canGoBackState = view?.canGoBack() == true
                        val isPlayer = url?.contains("channel=") == true
                        updatePlayerState(isPlayer)
                    }

                    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        val isPlayer = url?.contains("channel=") == true
                        updatePlayerState(isPlayer)
                    }

                    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                        view?.let {
                            (it.parent as? ViewGroup)?.removeView(it)
                            it.destroy()
                        }
                        return true
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        return true
                    }
                }
                val url = if (isAdminMode) {
                    "file:///android_asset/main_channels.html?page=admin"
                } else {
                    "file:///android_asset/main_channels.html"
                }
                loadUrl(url)
                webViewRef = this
            }
        },
        update = { webView ->
            val targetUrl = if (isAdminMode) {
                "file:///android_asset/main_channels.html?page=admin"
            } else {
                "file:///android_asset/main_channels.html"
            }
            if (webView.url != targetUrl && !webView.canGoBack() && !isPlayerActive) {
                webView.loadUrl(targetUrl)
            }
        }
    )
}
