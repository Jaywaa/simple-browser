package com.jaywaa.simplebrowser.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import java.net.URLEncoder

const val HOME_URL = "https://search.brave.com"

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    onWebViewCreated: (WebView) -> Unit,
    initialUrl: String = HOME_URL,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var urlText by remember { mutableStateOf(initialUrl) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var loadingProgress by remember { mutableIntStateOf(0) }
    var pageTitle by remember { mutableStateOf("") }
    var chromeVisible by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isUrlBarFocused by remember { mutableStateOf(false) }
    var isDesktopMode by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findActiveMatch by remember { mutableIntStateOf(0) }
    var findTotalMatches by remember { mutableIntStateOf(0) }
    var longPressUrl by remember { mutableStateOf<String?>(null) }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var failedUrl by remember { mutableStateOf<String?>(null) }
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    val isFullscreen = customView != null

    val activity = context as? Activity

    var mobileUserAgent by remember { mutableStateOf("") }

    val webView = remember {
        WebView(context).apply {
            configureSettings(settings)
            mobileUserAgent = settings.userAgentString
            configureCookies(this)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    val url = request.url
                    if (url.scheme != "https") return true

                    val targetHost = url.host ?: return true
                    if (isAdDomain(targetHost)) return true

                    return false
                }

                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? {
                    val host = request.url.host ?: return null
                    if (isAdDomain(host)) return createEmptyResponse()
                    return null
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    isLoading = true
                    showError = false
                    url?.let { urlText = it }
                    canGoBack = view.canGoBack()
                    canGoForward = view.canGoForward()
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    isLoading = false
                    isRefreshing = false
                    canGoBack = view.canGoBack()
                    canGoForward = view.canGoForward()
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (!request.isForMainFrame) return
                    failedUrl = request.url.toString()
                    errorMessage = mapErrorCode(error.errorCode)
                    showError = true
                    view.loadUrl("about:blank")
                }

                override fun onReceivedSslError(
                    view: WebView,
                    handler: SslErrorHandler,
                    error: SslError,
                ) {
                    handler.cancel()
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message,
                ): Boolean {
                    if (!isUserGesture) return false

                    val handler = android.os.Handler(android.os.Looper.getMainLooper()) { msg ->
                        val url = msg.data?.getString("url")
                        if (url != null) loadNewWindowUrl(view, url)
                        true
                    }
                    view.requestFocusNodeHref(handler.obtainMessage())
                    return false
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String,
                    callback: GeolocationPermissions.Callback,
                ) {
                    callback.invoke(origin, false, false)
                }

                override fun onPermissionRequest(request: PermissionRequest) {
                    request.deny()
                }

                override fun onShowFileChooser(
                    webView: WebView,
                    filePathCallback: android.webkit.ValueCallback<Array<android.net.Uri>>,
                    fileChooserParams: FileChooserParams,
                ): Boolean {
                    filePathCallback.onReceiveValue(null)
                    return true
                }

                override fun onReceivedTitle(view: WebView, title: String?) {
                    pageTitle = title.orEmpty()
                }

                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    loadingProgress = newProgress
                }

                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    customView = view
                    customViewCallback = callback
                    activity?.let { setImmersiveMode(it, true) }
                }

                override fun onHideCustomView() {
                    customViewCallback?.onCustomViewHidden()
                    customView = null
                    customViewCallback = null
                    activity?.let { setImmersiveMode(it, false) }
                }
            }

            setDownloadListener(DownloadListener { _, _, _, _, _ -> })

            setOnLongClickListener {
                val result = hitTestResult
                val type = result.type
                if (type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                    type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                ) {
                    result.extra?.let { url -> longPressUrl = url }
                    true
                } else {
                    false
                }
            }

            loadUrl(initialUrl)
        }
    }

    DisposableEffect(webView) {
        onWebViewCreated(webView)
        var lastScrollY = 0
        var cumulativeDelta = 0
        val scrollThreshold = 400
        webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            val dy = scrollY - lastScrollY
            if ((dy > 0 && cumulativeDelta < 0) || (dy < 0 && cumulativeDelta > 0)) {
                cumulativeDelta = 0
            }
            cumulativeDelta += dy
            if (cumulativeDelta > scrollThreshold) {
                chromeVisible = false
                cumulativeDelta = 0
            } else if (cumulativeDelta < -scrollThreshold) {
                chromeVisible = true
                cumulativeDelta = 0
            }
            if (scrollY == 0) chromeVisible = true
            lastScrollY = scrollY
        }
        webView.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            findActiveMatch = activeMatchOrdinal
            findTotalMatches = numberOfMatches
        }
        onDispose {
            webView.setOnScrollChangeListener(null)
            webView.setFindListener(null)
        }
    }

    LaunchedEffect(findQuery) {
        if (findQuery.isBlank()) {
            webView.clearMatches()
            findTotalMatches = 0
            return@LaunchedEffect
        }
        delay(300)
        webView.findAllAsync(findQuery)
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isKeyboardOpen = WindowInsets.isImeVisible

    BackHandler(enabled = isFullscreen || isKeyboardOpen || canGoBack) {
        when {
            isFullscreen -> {
                customViewCallback?.onCustomViewHidden()
                customView = null
                customViewCallback = null
                activity?.let { setImmersiveMode(it, false) }
            }
            isKeyboardOpen -> {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
            else -> webView.goBack()
        }
    }

    val shouldShowChrome = chromeVisible || isLoading || isUrlBarFocused || isFullscreen

    val webViewScrollConnection = remember(webView) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0 && webView.scrollY > 0) return Offset(0f, available.y)
                if (available.y < 0) return Offset(0f, available.y)
                return Offset.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = shouldShowChrome) {
                Column {
                    UrlBar(
                        urlText = urlText,
                        pageTitle = pageTitle,
                        onUrlTextChanged = { urlText = it },
                        onGo = { input ->
                            val url = resolveInput(input)
                            urlText = url
                            webView.loadUrl(url)
                        },
                        onFocusChanged = { isUrlBarFocused = it },
                    )

                    if (isLoading) {
                        LinearProgressIndicator(
                            progress = { loadingProgress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.Transparent,
                        )
                    }

                    NavigationBar(
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        onBack = { webView.goBack() },
                        onForward = { webView.goForward() },
                        onRefresh = { webView.reload() },
                        onHome = {
                            webView.loadUrl(HOME_URL)
                            urlText = HOME_URL
                        },
                        overflowMenuContent = { dismiss ->
                            DropdownMenuItem(
                                text = { Text("Find in Page") },
                                onClick = {
                                    dismiss()
                                    showFindBar = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search, contentDescription = null)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Desktop mode") },
                                onClick = {
                                    dismiss()
                                    isDesktopMode = !isDesktopMode
                                    webView.settings.apply {
                                        userAgentString = if (isDesktopMode) DESKTOP_USER_AGENT else mobileUserAgent
                                        useWideViewPort = isDesktopMode
                                        loadWithOverviewMode = isDesktopMode
                                    }
                                    webView.reload()
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Laptop, contentDescription = null)
                                },
                                trailingIcon = {
                                    Checkbox(
                                        checked = isDesktopMode,
                                        onCheckedChange = null,
                                    )
                                },
                            )
                            val currentUrl = webView.url
                            val canShare = currentUrl != null && currentUrl != "about:blank"
                            DropdownMenuItem(
                                text = { Text("Share") },
                                onClick = {
                                    dismiss()
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, currentUrl)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, null))
                                },
                                enabled = canShare,
                                leadingIcon = {
                                    Icon(Icons.Filled.Share, contentDescription = null)
                                },
                            )
                        },
                    )
                }
            }

            if (showFindBar) {
                FindBar(
                    query = findQuery,
                    onQueryChanged = { findQuery = it },
                    activeMatch = findActiveMatch,
                    totalMatches = findTotalMatches,
                    onPrevious = { webView.findNext(false) },
                    onNext = { webView.findNext(true) },
                    onClose = {
                        showFindBar = false
                        findQuery = ""
                        webView.clearMatches()
                    },
                )
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    isRefreshing = true
                    webView.reload()
                },
                modifier = Modifier.weight(1f),
            ) {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(webViewScrollConnection),
                )
            }
        }

        if (showError) {
            ErrorPage(
                message = errorMessage,
                onRetry = {
                    showError = false
                    val url = failedUrl ?: HOME_URL
                    webView.loadUrl(url)
                },
                onGoHome = {
                    showError = false
                    webView.loadUrl(HOME_URL)
                    urlText = HOME_URL
                },
            )
        }

        if (isFullscreen) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        addView(customView)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        longPressUrl?.let { url ->
            AlertDialog(
                onDismissRequest = { longPressUrl = null },
                confirmButton = {
                    TextButton(onClick = { longPressUrl = null }) {
                        Text("Close")
                    }
                },
                title = { Text("Link URL") },
                text = {
                    SelectionContainer {
                        Text(
                            text = url,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun UrlBar(
    urlText: String,
    pageTitle: String,
    onUrlTextChanged: (String) -> Unit,
    onGo: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    var editValue by remember { mutableStateOf(TextFieldValue(urlText)) }
    var isFocused by remember { mutableStateOf(false) }
    var urlOnFocus by remember { mutableStateOf("") }

    val textFieldValue = if (isFocused) {
        editValue
    } else {
        val display = if (pageTitle.isBlank()) urlText else pageTitle
        TextFieldValue(display, TextRange.Zero)
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            delay(100)
            editValue = TextFieldValue(
                text = urlOnFocus,
                selection = TextRange(0, urlOnFocus.length),
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Secure",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        TextField(
            value = textFieldValue,
            onValueChange = {
                editValue = it
                onUrlTextChanged(it.text)
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    val wasFocused = isFocused
                    isFocused = state.isFocused
                    onFocusChanged(state.isFocused)
                    if (state.isFocused && !wasFocused) {
                        urlOnFocus = urlText
                        editValue = TextFieldValue(urlText, TextRange.Zero)
                    }
                },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            placeholder = {
                Text(
                    "Search or enter URL",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(
                onGo = { onGo(textFieldValue.text) },
            ),
            shape = RoundedCornerShape(8.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

@Composable
private fun NavigationBar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onRefresh: () -> Unit,
    onHome: () -> Unit,
    overflowMenuContent: @Composable (dismiss: () -> Unit) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, enabled = canGoBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = if (canGoBack) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onForward, enabled = canGoForward) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Forward",
                tint = if (canGoForward) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Refresh",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        IconButton(onClick = onHome) {
            Icon(
                imageVector = Icons.Filled.Home,
                contentDescription = "Home",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Box {
            var showMenu by remember { mutableStateOf(false) }
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
            ) {
                overflowMenuContent { showMenu = false }
            }
        }
    }
}

@Composable
private fun FindBar(
    query: String,
    onQueryChanged: (String) -> Unit,
    activeMatch: Int,
    totalMatches: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChanged,
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = { Text("Find in page") },
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            shape = RoundedCornerShape(8.dp),
        )
        if (query.isNotBlank()) {
            Text(
                text = "${activeMatch + 1} of $totalMatches",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        IconButton(onClick = onPrevious, enabled = totalMatches > 0) {
            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match")
        }
        IconButton(onClick = onNext, enabled = totalMatches > 0) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match")
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "Close find bar")
        }
    }
}

@Composable
private fun ErrorPage(
    message: String,
    onRetry: () -> Unit,
    onGoHome: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Button(onClick = onRetry) {
                Text("Try again")
            }
            OutlinedButton(onClick = onGoHome) {
                Text("Go home")
            }
        }
    }
}

private fun mapErrorCode(errorCode: Int): String = when (errorCode) {
    WebViewClient.ERROR_HOST_LOOKUP -> "Server not found"
    WebViewClient.ERROR_CONNECT -> "Could not connect to server"
    WebViewClient.ERROR_TIMEOUT -> "Connection timed out"
    WebViewClient.ERROR_IO -> "Failed to read from server"
    WebViewClient.ERROR_BAD_URL -> "Invalid URL"
    else -> "Page could not be loaded"
}

private fun resolveInput(input: String): String {
    val trimmed = input.trim()
    if (trimmed.startsWith("https://")) return trimmed
    if (trimmed.startsWith("http://")) return trimmed.replaceFirst("http://", "https://")
    val looksLikeUrl = trimmed.contains(".") && !trimmed.contains(" ")
    return if (looksLikeUrl) {
        "https://$trimmed"
    } else {
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        "https://search.brave.com/search?q=$encoded"
    }
}

private fun loadNewWindowUrl(view: WebView, url: String) {
    val host = android.net.Uri.parse(url).host ?: return
    if (isAdDomain(host)) return
    val safeUrl = when {
        url.startsWith("https://") -> url
        url.startsWith("http://") -> url.replaceFirst("http://", "https://")
        else -> return
    }
    view.loadUrl(safeUrl)
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureSettings(settings: WebSettings) {
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = false
        allowFileAccess = false
        allowContentAccess = false
        setSupportMultipleWindows(true)
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        cacheMode = WebSettings.LOAD_NO_CACHE
        builtInZoomControls = true
        displayZoomControls = false
        @Suppress("DEPRECATION")
        saveFormData = false
        mediaPlaybackRequiresUserGesture = true
        javaScriptCanOpenWindowsAutomatically = false
        userAgentString = settings.userAgentString
            .replace(Regex("\\bwv\\b"), "")
    }
}

private fun setImmersiveMode(activity: Activity, immersive: Boolean) {
    val window = activity.window
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (immersive) {
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

private fun configureCookies(webView: WebView) {
    CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(webView, false)
    }
}

fun clearSession(webView: WebView?) {
    webView ?: return
    webView.stopLoading()
    webView.clearCache(true)
    webView.clearHistory()
    webView.clearFormData()
    CookieManager.getInstance().removeAllCookies(null)
    CookieManager.getInstance().flush()
    WebStorage.getInstance().deleteAllData()
}
