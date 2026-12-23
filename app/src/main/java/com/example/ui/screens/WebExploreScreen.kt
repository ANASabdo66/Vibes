package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.VibesCatalog
import com.example.ui.VibesUiState
import com.example.ui.VibesViewModel
import com.example.ui.WebViewCommand

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

private val ALLOWED_IN_APP_HOSTS = setOf(
    "vibes.ai",
    "meta.ai",
    "meta.com",
    "facebook.com",
    "instagram.com",
)

@Composable
fun WebExploreScreen(
    uiState: VibesUiState,
    viewModel: VibesViewModel,
    onNavigateToBuilder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    // Fullscreen video state
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Media upload callback state for <input type="file"> (Ingredients / Reference Images & Videos)
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val singleMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        pendingFileCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        pendingFileCallback = null
    }

    val multiMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        pendingFileCallback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        pendingFileCallback = null
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        pendingFileCallback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        pendingFileCallback = null
    }

    BackHandler(enabled = fullscreenView != null || uiState.canGoBack) {
        if (fullscreenView != null) {
            fullscreenCallback?.onCustomViewHidden()
            fullscreenView = null
            fullscreenCallback = null
        } else {
            webViewRef?.goBack()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.webCommands.collect { command ->
            val webView = webViewRef ?: return@collect
            when (command) {
                is WebViewCommand.LoadUrl -> {
                    if (webView.url != command.url) {
                        webView.loadUrl(command.url)
                    }
                }
                WebViewCommand.Reload -> webView.reload()
                WebViewCommand.GoBack -> if (webView.canGoBack()) webView.goBack()
                WebViewCommand.GoForward -> if (webView.canGoForward()) webView.goForward()
                is WebViewCommand.ApplyUserAgentAndReload -> {
                    applyUserAgent(webView.settings, command.desktopMode)
                    webView.reload()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            fullscreenCallback?.onCustomViewHidden()
            webViewRef?.let { wv ->
                val bundle = Bundle()
                wv.saveState(bundle)
                viewModel.webViewSavedState = bundle
                wv.stopLoading()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Browser Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                        ) {
                            Text(
                                text = "V",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.pageTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.cd_secure_connection),
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = formatCompactUrl(uiState.currentUrl),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.toggleCurrentBookmark() },
                            modifier = Modifier.testTag("bookmark_toggle_button"),
                        ) {
                            Icon(
                                imageVector = if (uiState.isCurrentPageBookmarked) {
                                    Icons.Filled.Star
                                } else {
                                    Icons.Outlined.StarBorder
                                },
                                contentDescription = stringResource(
                                    if (uiState.isCurrentPageBookmarked) {
                                        R.string.cd_bookmark_remove
                                    } else {
                                        R.string.cd_bookmark_add
                                    },
                                ),
                                tint = if (uiState.isCurrentPageBookmarked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        IconButton(
                            onClick = { shareUrl(context, uiState.currentUrl, uiState.pageTitle) },
                            modifier = Modifier.testTag("share_page_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.cd_share_page),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        IconButton(
                            onClick = { viewModel.reloadPage() },
                            modifier = Modifier.testTag("refresh_page_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_page),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("more_options_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.cd_more_options),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (uiState.desktopMode) {
                                                "${stringResource(R.string.action_desktop_mode)} (On)"
                                            } else {
                                                stringResource(R.string.action_desktop_mode)
                                            },
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DesktopWindows,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.setDesktopMode(!uiState.desktopMode)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_copy_link)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        copyToClipboard(context, uiState.currentUrl)
                                        viewModel.emitSnackbar(context.getString(R.string.msg_link_copied))
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_open_external)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        openExternalUrl(context, uiState.currentUrl) {
                                            viewModel.emitSnackbar(context.getString(R.string.msg_no_external_app))
                                        }
                                    },
                                )
                            }
                        }
                    }

                    // Quick Action Strip tailored for vibes.ai
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        item {
                            FilterChip(
                                selected = uiState.currentUrl.contains("vibes.ai"),
                                onClick = { viewModel.openUrl(VibesCatalog.HOME_URL) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text("vibes.ai") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("quick_chip_vibes_home"),
                            )
                        }
                        item {
                            FilterChip(
                                selected = uiState.desktopMode,
                                onClick = { viewModel.setDesktopMode(!uiState.desktopMode) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (uiState.desktopMode) {
                                            Icons.Rounded.DesktopWindows
                                        } else {
                                            Icons.Rounded.PhoneAndroid
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        if (uiState.desktopMode) {
                                            stringResource(R.string.action_desktop_mode)
                                        } else {
                                            stringResource(R.string.action_mobile_mode)
                                        },
                                    )
                                },
                                modifier = Modifier.testTag("quick_chip_desktop_toggle"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onNavigateToBuilder,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text("Prompt Lab") },
                                modifier = Modifier.testTag("quick_chip_prompt_lab"),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.isLoading,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        LinearProgressIndicator(
                            progress = { (uiState.loadingProgress.coerceIn(5, 100)) / 100f },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // Main WebView + Error Overlay + Bottom Browser Nav Pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                VibesAiWebView(
                    targetUrl = uiState.currentUrl,
                    desktopMode = uiState.desktopMode,
                    savedState = viewModel.webViewSavedState,
                    onWebViewCreated = { webViewRef = it },
                    onPageStarted = viewModel::onPageStarted,
                    onPageFinished = viewModel::onPageFinished,
                    onProgressChanged = viewModel::onProgressChanged,
                    onTitleReceived = viewModel::onTitleReceived,
                    onError = viewModel::onPageError,
                    onExternalLink = { url ->
                        openExternalUrl(context, url) {
                            viewModel.emitSnackbar(context.getString(R.string.msg_no_external_app))
                        }
                    },
                    onShowFileChooser = { callback, params ->
                        pendingFileCallback?.onReceiveValue(null)
                        pendingFileCallback = callback
                        val acceptTypes = params?.acceptTypes?.joinToString(",")?.lowercase().orEmpty()
                        val allowMultiple = params?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE
                        val wantsOnlyDocs = acceptTypes.isNotBlank() &&
                            !acceptTypes.contains("image") &&
                            !acceptTypes.contains("video") &&
                            !acceptTypes.contains("*")
                        when {
                            wantsOnlyDocs -> documentPicker.launch(arrayOf("*/*"))
                            allowMultiple -> multiMediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                            )
                            else -> singleMediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                            )
                        }
                    },
                    onShowCustomView = { view, callback ->
                        fullscreenView = view
                        fullscreenCallback = callback
                    },
                    onHideCustomView = {
                        fullscreenView = null
                        fullscreenCallback = null
                    },
                    onDownloadRequested = { url, userAgent, contentDisposition, mimeType ->
                        enqueueDownload(context, url, userAgent, contentDisposition, mimeType) { msg ->
                            viewModel.emitSnackbar(msg)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                // Native Offline / Error View
                if (uiState.hasError) {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_vibes_hero),
                                contentDescription = stringResource(R.string.cd_vibes_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(20.dp)),
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.WifiOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.offline_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = uiState.errorDescription ?: stringResource(R.string.offline_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = { viewModel.reloadPage() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("retry_connection_button"),
                            ) {
                                Text(stringResource(R.string.action_retry))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onNavigateToBuilder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("offline_open_builder_button"),
                            ) {
                                Text(stringResource(R.string.action_open_builder))
                            }
                        }
                    }
                }

                // Compact Floating Browser Controls
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        IconButton(
                            onClick = { viewModel.goBack() },
                            enabled = uiState.canGoBack,
                            modifier = Modifier.testTag("web_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_nav_back),
                            )
                        }
                        IconButton(
                            onClick = { viewModel.goForward() },
                            enabled = uiState.canGoForward,
                            modifier = Modifier.testTag("web_forward_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.cd_nav_forward),
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openUrl(VibesCatalog.HOME_URL) },
                            modifier = Modifier.testTag("web_home_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = stringResource(R.string.cd_nav_home),
                            )
                        }
                        IconButton(
                            onClick = {
                                openExternalUrl(context, uiState.currentUrl) {
                                    viewModel.emitSnackbar(context.getString(R.string.msg_no_external_app))
                                }
                            },
                            modifier = Modifier.testTag("web_external_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.cd_open_external),
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen Video Playback Overlay
        val activeFullscreenView = fullscreenView
        if (activeFullscreenView != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            (activeFullscreenView.parent as? ViewGroup)?.removeView(activeFullscreenView)
                            addView(activeFullscreenView)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = {
                        fullscreenCallback?.onCustomViewHidden()
                        fullscreenView = null
                        fullscreenCallback = null
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_exit_fullscreen),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun VibesAiWebView(
    targetUrl: String,
    desktopMode: Boolean,
    savedState: Bundle?,
    onWebViewCreated: (WebView) -> Unit,
    onPageStarted: (String) -> Unit,
    onPageFinished: (String, String?, Boolean, Boolean) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onTitleReceived: (String?) -> Unit,
    onError: (String?) -> Unit,
    onExternalLink: (String) -> Unit,
    onShowFileChooser: (ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams?) -> Unit,
    onShowCustomView: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onHideCustomView: () -> Unit,
    onDownloadRequested: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                val webViewInstance = this
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    setSupportZoom(true)
                    applyUserAgent(this, desktopMode)
                }

                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(webViewInstance, true)
                }

                setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                    onDownloadRequested(url, userAgent, contentDisposition, mimeType)
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onProgressChanged(newProgress)
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        onTitleReceived(title)
                    }

                    override fun onShowFileChooser(
                        webView: WebView?,
                        filePathCallback: ValueCallback<Array<Uri>>?,
                        fileChooserParams: FileChooserParams?,
                    ): Boolean {
                        if (filePathCallback == null) return false
                        onShowFileChooser(filePathCallback, fileChooserParams)
                        return true
                    }

                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (view != null && callback != null) {
                            onShowCustomView(view, callback)
                        }
                    }

                    override fun onHideCustomView() {
                        onHideCustomView()
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val uri = request?.url ?: return false
                        val host = uri.host?.lowercase() ?: ""
                        val scheme = uri.scheme?.lowercase() ?: ""

                        val isAllowedInApp = scheme in listOf("http", "https") &&
                            ALLOWED_IN_APP_HOSTS.any { allowed ->
                                host == allowed || host.endsWith(".$allowed")
                            }

                        return if (isAllowedInApp) {
                            false
                        } else {
                            onExternalLink(uri.toString())
                            true
                        }
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        if (!url.isNullOrBlank()) {
                            onPageStarted(url)
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (!url.isNullOrBlank()) {
                            onPageFinished(
                                url,
                                view?.title,
                                view?.canGoBack() == true,
                                view?.canGoForward() == true,
                            )
                        }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true) {
                            onError(error?.description?.toString())
                        }
                    }
                }

                if (savedState != null) {
                    restoreState(savedState)
                    if (url != targetUrl && !url.orEmpty().contains("vibes.ai")) {
                        loadUrl(targetUrl)
                    }
                } else {
                    loadUrl(targetUrl)
                }
                onWebViewCreated(this)
            }
        },
        modifier = modifier.testTag("vibes_webview"),
    )
}

private fun applyUserAgent(settings: WebSettings, desktopMode: Boolean) {
    settings.userAgentString = if (desktopMode) DESKTOP_USER_AGENT else null
}

private fun formatCompactUrl(url: String): String {
    return url
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .trimEnd('/')
        .ifEmpty { "vibes.ai" }
}

private fun shareUrl(context: Context, url: String, title: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title — $url")
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share vibes.ai"))
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Vibes AI URL", text))
}

private fun openExternalUrl(context: Context, url: String, onError: () -> Unit) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onError()
    }
}

private fun enqueueDownload(
    context: Context,
    url: String,
    userAgent: String,
    contentDisposition: String,
    mimeType: String,
    onFeedback: (String) -> Unit,
) {
    if (!url.startsWith("http")) {
        openExternalUrl(context, url) {
            onFeedback(context.getString(R.string.msg_no_external_app))
        }
        return
    }
    runCatching {
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setMimeType(mimeType)
            addRequestHeader("User-Agent", userAgent)
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            setTitle(fileName)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        onFeedback(context.getString(R.string.msg_download_started))
    }.onFailure {
        openExternalUrl(context, url) {
            onFeedback(context.getString(R.string.msg_no_external_app))
        }
    }
}
