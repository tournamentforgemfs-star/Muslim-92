package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.AppConfig
import com.example.R
import com.example.ui.theme.IslamicGreen
import com.example.ui.theme.IslamicGreenTint
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FullScreenWebViewScreen(
  targetUrl: String = AppConfig.TARGET_WEBSITE_URL,
  isActive: Boolean = true,
  onExitApp: () -> Unit,
) {
  val context = LocalContext.current
  val mainHandler = remember { Handler(Looper.getMainLooper()) }
  var isLoading by remember { mutableStateOf(true) }
  var hasError by remember { mutableStateOf(!isNetworkAvailable(context)) }
  var showExitDialog by remember { mutableStateOf(false) }
  var fullscreenView by remember { mutableStateOf<View?>(null) }
  var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
  var fileUploadCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
  var pendingWebPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
  var pendingGeoOrigin by remember { mutableStateOf<String?>(null) }
  var pendingGeoCallback by remember { mutableStateOf<GeolocationPermissions.Callback?>(null) }

  val filePickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
      fileUploadCallback?.onReceiveValue(uris.toTypedArray())
      fileUploadCallback = null
    }

  val audioPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      val req = pendingWebPermissionRequest
      pendingWebPermissionRequest = null
      if (req != null) {
        if (granted) {
          val grantedResources =
            req.resources.filter { it == PermissionRequest.RESOURCE_AUDIO_CAPTURE }.toTypedArray()
          if (grantedResources.isNotEmpty()) {
            req.grant(grantedResources)
          } else {
            req.deny()
          }
        } else {
          req.deny()
        }
      }
    }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      val origin = pendingGeoOrigin
      val callback = pendingGeoCallback
      pendingGeoOrigin = null
      pendingGeoCallback = null
      if (origin != null && callback != null) {
        callback.invoke(origin, granted, false)
      }
    }

  val webView =
    remember(context) {
      WebView(context).apply {
        layoutParams =
          ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
        isFocusable = true
        isFocusableInTouchMode = true

        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          databaseEnabled = true
          setGeolocationEnabled(true)
          loadsImagesAutomatically = true
          useWideViewPort = true
          loadWithOverviewMode = true
          setSupportZoom(true)
          builtInZoomControls = true
          displayZoomControls = false
          setSupportMultipleWindows(true)
          javaScriptCanOpenWindowsAutomatically = true
          mediaPlaybackRequiresUserGesture = false
          allowFileAccess = false
          allowContentAccess = false
          mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
          cacheMode = WebSettings.LOAD_DEFAULT
          userAgentString = userAgentString.replace("; wv", "")
        }

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

        setDownloadListener(
          DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            enqueueSystemDownload(context, url, userAgent, contentDisposition, mimeType)
          }
        )

        webViewClient =
          object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val uri = request?.url ?: return false
              val scheme = uri.scheme?.lowercase() ?: return false
              if (scheme == "http" || scheme == "https" || scheme == "about") {
                return false
              }
              if (scheme == "intent") {
                runCatching {
                  val intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                  val fallbackUrl = intent.getStringExtra("browser_fallback_url")
                  if (!fallbackUrl.isNullOrBlank()) {
                    view?.loadUrl(fallbackUrl)
                  } else {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                  }
                }
                return true
              }
              runCatching {
                val intent =
                  Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  }
                context.startActivity(intent)
              }
              return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
              isLoading = true
              hasError = false
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
              isLoading = false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              isLoading = false
              CookieManager.getInstance().flush()
            }

            override fun onReceivedError(
              view: WebView?,
              request: WebResourceRequest?,
              error: WebResourceError?,
            ) {
              if (request?.isForMainFrame == true) {
                val code = error?.errorCode ?: 0
                val isRealNetworkFailure =
                  !isNetworkAvailable(context) ||
                    code == ERROR_HOST_LOOKUP ||
                    code == ERROR_CONNECT ||
                    code == ERROR_TIMEOUT ||
                    code == ERROR_IO ||
                    code == ERROR_FAILED_SSL_HANDSHAKE ||
                    code == ERROR_PROXY_AUTHENTICATION
                if (isRealNetworkFailure) {
                  isLoading = false
                  hasError = true
                }
              }
            }

            override fun onRenderProcessGone(
              view: WebView?,
              detail: RenderProcessGoneDetail?,
            ): Boolean {
              isLoading = false
              hasError = true
              return true
            }
          }

        webChromeClient =
          object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
              if (request == null) return
              mainHandler.post {
                val wantsAudio =
                  request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                if (!wantsAudio) {
                  request.deny()
                  return@post
                }
                val hasRecordAudio =
                  ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                  ) == PackageManager.PERMISSION_GRANTED
                if (hasRecordAudio) {
                  request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                } else {
                  pendingWebPermissionRequest?.deny()
                  pendingWebPermissionRequest = request
                  audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              }
            }

            override fun onPermissionRequestCanceled(request: PermissionRequest?) {
              mainHandler.post {
                if (pendingWebPermissionRequest == request) {
                  pendingWebPermissionRequest = null
                }
              }
            }

            override fun onGeolocationPermissionsShowPrompt(
              origin: String?,
              callback: GeolocationPermissions.Callback?,
            ) {
              if (origin == null || callback == null) return
              mainHandler.post {
                val hasCoarse =
                  ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                  ) == PackageManager.PERMISSION_GRANTED
                if (hasCoarse) {
                  callback.invoke(origin, true, false)
                } else {
                  pendingGeoOrigin = origin
                  pendingGeoCallback = callback
                  locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
              }
            }

            override fun onCreateWindow(
              view: WebView?,
              isDialog: Boolean,
              isUserGesture: Boolean,
              resultMsg: android.os.Message?,
            ): Boolean {
              val result = view?.hitTestResult
              val data = result?.extra
              if (!data.isNullOrBlank()) {
                view.loadUrl(data)
                return false
              }
              val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
              val tempWebView = WebView(context)
              tempWebView.webViewClient =
                object : WebViewClient() {
                  override fun shouldOverrideUrlLoading(
                    v: WebView?,
                    req: WebResourceRequest?,
                  ): Boolean {
                    val target = req?.url?.toString()
                    if (!target.isNullOrBlank()) {
                      view?.loadUrl(target)
                    }
                    tempWebView.destroy()
                    return true
                  }
                }
              transport.webView = tempWebView
              resultMsg.sendToTarget()
              return true
            }

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
              if (newProgress >= 35) {
                isLoading = false
              }
            }

            override fun onShowFileChooser(
              webView: WebView?,
              filePathCallback: ValueCallback<Array<Uri>>?,
              fileChooserParams: FileChooserParams?,
            ): Boolean {
              if (filePathCallback == null) return false
              fileUploadCallback?.onReceiveValue(null)
              fileUploadCallback = filePathCallback
              val mimeTypes =
                fileChooserParams?.acceptTypes?.filter { it.isNotBlank() }?.ifEmpty {
                  listOf("*/*")
                } ?: listOf("*/*")
              filePickerLauncher.launch(mimeTypes.toTypedArray())
              return true
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
              if (view != null && callback != null) {
                fullscreenCallback = callback
                fullscreenView = view
              }
            }

            override fun onHideCustomView() {
              fullscreenCallback = null
              fullscreenView = null
            }
          }

        if (isNetworkAvailable(context)) {
          loadUrl(targetUrl)
        } else {
          isLoading = false
          hasError = true
        }
      }
    }

  DisposableEffect(webView) {
    onDispose {
      (webView.parent as? ViewGroup)?.removeView(webView)
      webView.stopLoading()
      webView.destroy()
    }
  }

  LaunchedEffect(isLoading) {
    if (isLoading) {
      delay(3500L)
      isLoading = false
    }
  }

  BackHandler(enabled = isActive) {
    when {
      fullscreenView != null -> {
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        fullscreenView = null
      }
      !hasError && webView.canGoBack() -> {
        webView.goBack()
      }
      else -> {
        showExitDialog = true
      }
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(PureWhite)
        .safeDrawingPadding()
        .testTag("fullscreen_webview_container")
  ) {
    if (!hasError) {
      AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = {
          (webView.parent as? ViewGroup)?.removeView(webView)
          webView
        },
      )
    }

    // Offline / Connection Error Screen
    AnimatedVisibility(
      visible = hasError,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      OfflineErrorScreen(
        onRetry = {
          if (isNetworkAvailable(context)) {
            hasError = false
            isLoading = true
            val current = webView.url
            if (current.isNullOrBlank()) webView.loadUrl(targetUrl) else webView.reload()
          } else {
            hasError = true
            isLoading = false
          }
        }
      )
    }

    // Minimal initial loader until website's own green loading banner starts painting
    AnimatedVisibility(
      visible = isLoading && !hasError,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center),
    ) {
      CircularProgressIndicator(
        color = IslamicGreen,
        strokeWidth = 3.dp,
        modifier = Modifier.size(34.dp).testTag("webview_loading_indicator"),
      )
    }

    // Fullscreen Video Overlay
    fullscreenView?.let { customView ->
      Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
          modifier = Modifier.fillMaxSize(),
          factory = { ctx ->
            FrameLayout(ctx).apply {
              (customView.parent as? ViewGroup)?.removeView(customView)
              addView(
                customView,
                FrameLayout.LayoutParams(
                  FrameLayout.LayoutParams.MATCH_PARENT,
                  FrameLayout.LayoutParams.MATCH_PARENT,
                ),
              )
            }
          },
        )
      }
    }
  }

  if (showExitDialog) {
    AlertDialog(
      onDismissRequest = { showExitDialog = false },
      containerColor = PureWhite,
      title = { Text(stringResource(R.string.exit_dialog_title)) },
      text = { Text(stringResource(R.string.exit_dialog_message)) },
      confirmButton = {
        Button(
          onClick = {
            showExitDialog = false
            onExitApp()
          },
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
          modifier = Modifier.testTag("confirm_exit_button"),
        ) {
          Text(stringResource(R.string.exit_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showExitDialog = false }) {
          Text(stringResource(R.string.cancel), color = IslamicGreen)
        }
      },
    )
  }
}

@Composable
private fun OfflineErrorScreen(onRetry: () -> Unit) {
  Box(
    modifier = Modifier.fillMaxSize().background(PureWhite).padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = PureWhite,
      tonalElevation = 1.dp,
      modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
    ) {
      Column(
        modifier = Modifier.padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier.size(68.dp).clip(CircleShape).background(IslamicGreenTint),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = stringResource(R.string.offline_title),
            tint = IslamicGreen,
            modifier = Modifier.size(32.dp),
          )
        }
        Text(
          text = stringResource(R.string.offline_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.offline_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Button(
          onClick = onRetry,
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreen),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("retry_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(stringResource(R.string.retry))
        }
      }
    }
  }
}

private fun isNetworkAvailable(context: Context): Boolean {
  val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
  val network = cm?.activeNetwork ?: return false
  val caps = cm.getNetworkCapabilities(network) ?: return false
  return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private fun enqueueSystemDownload(
  context: Context,
  url: String,
  userAgent: String?,
  contentDisposition: String?,
  mimeType: String?,
) {
  runCatching {
    val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
    val request =
      DownloadManager.Request(Uri.parse(url)).apply {
        setTitle(fileName)
        if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
        if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
      }
    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    dm.enqueue(request)
  }
}
