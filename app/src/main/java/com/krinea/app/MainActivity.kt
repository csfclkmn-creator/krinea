package com.krinea.app

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.webkit.DownloadListener
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var loadingView: LinearLayout
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://127.0.0.1:${PythonServerService.PORT}"

    private val filePickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = filePathCallback ?: return@registerForActivityResult
            val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            callback.onReceiveValue(uris)
            filePathCallback = null
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Start background Python server service
        val serviceIntent = Intent(this, PythonServerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        val root = FrameLayout(this)

        webView = WebView(this).apply {
            visibility = View.GONE
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            webViewClient = WebViewClient()
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = filePathCallback
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    filePickerLauncher.launch(Intent.createChooser(intent, "Select reference file"))
                    return true
                }
            }
            setDownloadListener(DownloadListener { url, _, contentDisposition, _, _ ->
                downloadFromLocalhost(url, contentDisposition)
            })
        }

        loadingView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xFF0F172A.toInt())
            addView(ProgressBar(context))
            addView(TextView(context).apply {
                text = "Starting Krinea Python Engine..."
                setTextColor(0xFFF8FAFC.toInt())
                textSize = 16f
                setPadding(0, 32, 0, 0)
            })
        }

        root.addView(webView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(loadingView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)

        waitForServerReady()
    }

    private fun waitForServerReady() {
        Thread {
            var ready = false
            for (attempt in 1..60) {
                try {
                    val conn = URL("$baseUrl/health").openConnection() as HttpURLConnection
                    conn.connectTimeout = 500
                    conn.readTimeout = 500
                    if (conn.responseCode == 200) {
                        ready = true
                        conn.disconnect()
                        break
                    }
                    conn.disconnect()
                } catch (_: Exception) {
                }
                Thread.sleep(300)
            }
            mainHandler.post {
                if (ready) {
                    loadingView.visibility = View.GONE
                    webView.visibility = View.VISIBLE
                    webView.loadUrl(baseUrl)
                } else {
                    Toast.makeText(this, "Local Python server timed out", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun downloadFromLocalhost(url: String, contentDisposition: String?) {
        Thread {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                val bytes = conn.inputStream.readBytes()
                conn.disconnect()
                val filename = Regex("filename="?([^";]+)"?")
                    .find(contentDisposition ?: "")?.groupValues?.getOrNull(1)
                    ?: "krinea_export.csv"
                val outDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                val outFile = File(outDir, filename)
                outFile.writeBytes(bytes)
                mainHandler.post {
                    Toast.makeText(this, "Saved: ${outFile.absolutePath}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                mainHandler.post {
                    Toast.makeText(this, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (this::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
