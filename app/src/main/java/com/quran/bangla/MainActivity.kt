package com.quran.bangla

import android.annotation.SuppressLint
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewAssetLoader
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var webView: WebView
    private lateinit var settingsManager: SettingsManager
    private lateinit var repository: QuranRepository
    private lateinit var assetLoader: WebViewAssetLoader
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isFirstLaunch = true

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        settingsManager = SettingsManager(this)
        repository = QuranRepository(this)
        tts = TextToSpeech(this, this)

        assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView = WebView(this).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                databaseEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mediaPlaybackRequiresUserGesture = false
            }

            addJavascriptInterface(AndroidBridge(), "AndroidBridge")

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    return assetLoader.shouldInterceptRequest(request.url)
                }
            }
        }

        setContentView(webView)
        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun getAllSurahs(): String = repository.getAllSurahsJson()

        @JavascriptInterface
        fun getAyahsForSurah(surahNumber: Int): String = repository.getAyahsForSurahJson(surahNumber)

        @JavascriptInterface
        fun saveWordEdit(
            surahNumber: Int,
            ayahNumber: Int,
            wordPosition: Int,
            newPronunciation: String,
            newMeaning: String,
            researchNote: String
        ): Boolean = repository.saveWordEdit(
            surahNumber, ayahNumber, wordPosition, newPronunciation, newMeaning, researchNote
        )

        @JavascriptInterface
        fun saveAyahEdit(
            surahNumber: Int,
            ayahNumber: Int,
            newTranslation: String,
            researchNote: String
        ): Boolean = repository.saveAyahEdit(
            surahNumber, ayahNumber, newTranslation, researchNote
        )

        @JavascriptInterface
        fun setGreetingEnabled(enabled: Boolean) {
            settingsManager.greetingEnabled = enabled
        }

        @JavascriptInterface
        fun isGreetingEnabled(): Boolean = settingsManager.greetingEnabled

        @JavascriptInterface
        fun setUiLanguage(lang: String) {
            settingsManager.uiLanguage = lang
        }

        @JavascriptInterface
        fun getUiLanguage(): String = settingsManager.uiLanguage
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.ENGLISH
            ttsReady = true
            if (isFirstLaunch) {
                isFirstLaunch = false
                speakGreetingIfAllowed()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isFirstLaunch && ttsReady) {
            speakGreetingIfAllowed()
        }
    }

    private fun speakGreetingIfAllowed() {
        if (!settingsManager.greetingEnabled || !ttsReady) return

        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        if (audioManager.isMusicActive) return

        val selectedVoice = settingsManager.greetingVoiceName
        if (selectedVoice.isNotEmpty()) {
            tts?.voices?.firstOrNull { it.name == selectedVoice }?.let {
                tts?.voice = it
            }
        }

        tts?.speak("Salamun Alaikum", TextToSpeech.QUEUE_FLUSH, null, "greeting_id")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        webView.destroy()
        super.onDestroy()
    }
}
