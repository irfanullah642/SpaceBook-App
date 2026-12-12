package pk.wantuch.spacebook.ui.sbk

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import android.widget.Toast
import java.util.Locale

/**
 * Word and sentence pronunciation for the SPDF reader page (window.SBKHost.speak): Android's WebView has no speechSynthesis, so the page
 * asks here and the phone's own TextToSpeech voices speak (no internet; Irfan, 2026-12-11: "word pronunciation" in SPDF).
 */
class SbkSpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = TextToSpeech(app, this)
    @Volatile private var ready = false
    private var pending: Pair<String, String>? = null

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        pending?.let { (t, l) -> pending = null; if (ready) say(t, l) }
    }

    @JavascriptInterface fun speak(text: String?, lang: String?) {
        val t = (text ?: "").trim().take(1200)
        if (t.isEmpty()) return
        main.post { if (ready) say(t, lang ?: "en") else pending = t to (lang ?: "en") }
    }

    @JavascriptInterface fun stop() { main.post { tts?.stop() } }

    private fun say(text: String, lang: String) {
        val tts = tts ?: return
        val loc = when (lang) { "ur" -> Locale("ur", "PK"); "ar" -> Locale("ar"); "ps" -> Locale("ps", "AF"); else -> Locale.US }
        val ok = tts.isLanguageAvailable(loc) >= TextToSpeech.LANG_AVAILABLE
        if (!ok) {
            if (lang != "en") { Toast.makeText(app, "This voice is not installed on this phone", Toast.LENGTH_SHORT).show(); return }
        } else tts.language = loc
        tts.setSpeechRate(0.9f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sbk")
    }

    fun shutdown() { runCatching { tts?.stop(); tts?.shutdown() }; tts = null }
}
