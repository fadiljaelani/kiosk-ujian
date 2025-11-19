package id.sch.smkn1kutasari.ujian

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import id.sch.smkn1kutasari.ujian.BuildConfig.VERSION_CODE
import id.sch.smkn1kutasari.ujian.BuildConfig.VERSION_NAME
import id.sch.smkn1kutasari.ujian.databinding.ActivityUjianBinding
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class UjianActivity : AppCompatActivity() {
    private lateinit var binding: ActivityUjianBinding
    private var isFullscreen: Boolean = false
    private var responseLockScreen: Boolean = false
    lateinit var swipe: SwipeRefreshLayout
    private val client = OkHttpClient()
    private var ua: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUjianBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
        )

        binding.btStopLockTask.setOnClickListener {
            run()
        }

        binding.webView.webViewClient = MyWebViewClient(this)

        binding.webView.setBackgroundColor(Color.TRANSPARENT)
        binding.webView.settings.javaScriptEnabled = true
        binding.webView.settings.domStorageEnabled = true
        binding.webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE
        binding.webView.clearHistory()
        binding.webView.clearCache(true)
        binding.webView.loadUrl(getString(R.string.alamat_ujian))

        val webSettings: WebSettings = binding.webView.settings
        ua = webSettings.userAgentString
        binding.webView.settings.userAgentString = "$ua Apk/$VERSION_NAME (SMKKU;$VERSION_CODE;$VERSION_NAME)"
        binding.webView.setDownloadListener { url: String?, _: String?, contentDescription: String?, mimetype: String?, _: Long ->
            val request =
                DownloadManager.Request(Uri.parse(url))
            @Suppress("DEPRECATION")
            request.allowScanningByMediaScanner()
            request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            )
            val guessedFileName = URLUtil.guessFileName(url, contentDescription, mimetype)

            val fileName = if (guessedFileName.endsWith(".bin") && mimetype == "application/vnd.android.package-archive") {
                guessedFileName.replace(".bin", ".apk")
            } else {
                guessedFileName
            }

            request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                fileName
            )
            val dManager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            dManager.enqueue(request)
            Toast.makeText(
                applicationContext, "Downloading File",
                Toast.LENGTH_LONG
            ).show()
        }

        swipe = findViewById(R.id.swipe)
        swipe.isRefreshing = false
        swipe.setOnRefreshListener {
            binding.webView.loadUrl(binding.webView.url ?: getString(R.string.alamat_ujian))
        }
        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (newProgress == 100) {
                    swipe.isRefreshing = false
                }
            }
        }
        binding.webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            swipe.isEnabled = scrollY == 0

            if (scrollY > 0 && swipe.isRefreshing) {
                swipe.isRefreshing = false
            }
        }

        binding.btRefreshWebView.setOnClickListener {
//            binding.webView.loadUrl(binding.webView.url ?: getString(R.string.alamat_ujian))
//            swipe.isRefreshing = true
        }
    }

    class MyWebViewClient internal constructor(private val activity: Activity) : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val url: String = request?.url.toString()
            view?.loadUrl(url)
            return true
        }

        @Deprecated("Deprecated in Java")
        override fun shouldOverrideUrlLoading(webView: WebView, url: String): Boolean {
            webView.loadUrl(url)
            return true
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            Toast.makeText(activity, "Got Error! $error", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        setKioskPolicies(true)
    }

    override fun onPause() {
        super.onPause()
        goToMainActivity()
    }

    private fun run() {
        val request = Request.Builder()
            .url("https://ujian.smkn1kutasari.sch.id/api/lock-screen")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                call.cancel()
                setKioskPolicies(false)
            }

            @Throws(IOException::class)
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!response.isSuccessful) throw IOException("Error $response")
                    try {
                        val jsonArray = JSONArray(response.body?.string())
                        val jsonObject = JSONObject(jsonArray.get(0).toString())
                        responseLockScreen = jsonObject.get("lock_screen") as Boolean

                        println(responseLockScreen)
                        if (responseLockScreen) {
                            setKioskPolicies(false)
                        } else {
                            //
                        }
                    } catch (e: Exception) {
                        Log.d("OKHTTP", e.toString())
                    }
                }
            }
        })
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            setImmersiveMode(true)
        }else{
            setImmersiveMode(false)
        }
    }

    private fun setKioskPolicies(enable: Boolean) {
        setLockTask(enable)
        setImmersiveMode(enable)
    }

    private fun setLockTask(start: Boolean) {
        if (start) {
            startLockTask()
        } else {
            stopLockTask()
            goToMainActivity()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun setImmersiveMode(enable: Boolean) {
        if (enable) {
            isFullscreen = true
            val flags = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
            window.decorView.systemUiVisibility = flags
        } else {
            isFullscreen = false
            val flags = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
            window.decorView.systemUiVisibility = flags
        }
    }

    @Suppress("DEPRECATION")
    private fun goToMainActivity(){
        CookieSyncManager.createInstance(this)
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookie()

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        intent.putExtra(LOCK_ACTIVITY_KEY, false)
        startActivity(intent)
        finish()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Toast.makeText(applicationContext, "Silahkan Akhiri Ujian Terlebih Dahulu.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (keyCode == KeyEvent.KEYCODE_ALL_APPS) {
            // Toast.makeText(applicationContext, "Silahkan Akhiri Ujian Terlebih Dahulu.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (keyCode == KeyEvent.KEYCODE_HOME) {
            // Toast.makeText(applicationContext, "Silahkan Akhiri Ujian Terlebih Dahulu.", Toast.LENGTH_SHORT).show()
            return false
        }
        return super.onKeyDown(keyCode, event)
    }

    companion object {
        const val LOCK_ACTIVITY_KEY = "id.sch.smkn1kutasari.ujian.MainActivity"
    }
}