package com.jaywaa.simplebrowser

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.jaywaa.simplebrowser.ui.BrowserScreen
import com.jaywaa.simplebrowser.ui.HOME_URL
import com.jaywaa.simplebrowser.ui.clearSession
import com.jaywaa.simplebrowser.ui.theme.SimpleBrowserTheme

class MainActivity : ComponentActivity() {

    companion object {
        private var dataDirConfigured = false
    }

    private var webView: WebView? = null
    private var needsSessionRestart = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!dataDirConfigured && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WebView.setDataDirectorySuffix("ephemeral")
            dataDirConfigured = true
        }

        clearStaleData()

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
        )

        enableEdgeToEdge()

        val startUrl = extractUrl(intent) ?: HOME_URL

        setContent {
            SimpleBrowserTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    BrowserScreen(
                        onWebViewCreated = { webView = it },
                        initialUrl = startUrl,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractUrl(intent)?.let { url ->
            webView?.loadUrl(url)
        }
    }

    override fun onStart() {
        super.onStart()
        if (needsSessionRestart) {
            needsSessionRestart = false
            webView?.clearHistory()
            webView?.loadUrl(HOME_URL)
        }
    }

    override fun onStop() {
        super.onStop()
        clearSession(webView)
        needsSessionRestart = true
    }

    override fun onDestroy() {
        clearSession(webView)
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    private fun clearStaleData() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        cacheDir.resolve("WebView").deleteRecursively()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dataDir.resolve("app_webview_ephemeral").deleteRecursively()
        }
    }

    private fun extractUrl(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        val url = uri.toString()
        if (url.startsWith("https://")) return url
        if (url.startsWith("http://")) return url.replaceFirst("http://", "https://")
        return null
    }
}
