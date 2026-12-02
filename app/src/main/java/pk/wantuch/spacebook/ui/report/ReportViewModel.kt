package pk.wantuch.spacebook.ui.report

import pk.wantuch.spacebook.domain.model.ReportOutcome
import pk.wantuch.spacebook.domain.repository.ReportRepository
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject

/** One finger stroke, in 0..1 of the screenshot's width and height (so it survives a different screen size or the keyboard). */
data class Stroke(val points: List<Pair<Float, Float>>)

/** The screenshot taken when Report was tapped, where the student was, and the result of sending. */
@HiltViewModel
class ReportViewModel @Inject constructor(private val repo: ReportRepository) : ViewModel() {
    private val _shot = MutableStateFlow<Bitmap?>(null)
    val shot: StateFlow<Bitmap?> = _shot
    private val _where = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy
    private val _outcome = MutableStateFlow<ReportOutcome?>(null)
    val outcome: StateFlow<ReportOutcome?> = _outcome

    fun open(bitmap: Bitmap, where: Map<String, String>) { _shot.value = bitmap; _where.value = where; _outcome.value = null }
    fun close() { _shot.value = null; _outcome.value = null; _busy.value = false }
    fun canSend() = repo.allowed()

    /** [strokeFraction] = the line's thickness divided by the width the screenshot was shown at, so the line looks the same in the sent picture. */
    fun send(strokes: List<Stroke>, strokeFraction: Float, category: String, message: String) {
        val bmp = _shot.value ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val jpeg = withContext(Dispatchers.Default) { flatten(bmp, strokes, strokeFraction) }
            _outcome.value = repo.submit(jpeg, category, message, _where.value)
            _busy.value = false
        }
    }

    companion object {
        private const val MAX_SIDE = 1600
        private const val AIM_BYTES = 600 * 1024

        /** Draws the red lines onto the screenshot and returns a JPEG (about 80 percent, 1600 px at most, under about 600 KB when the picture allows). */
        fun flatten(src: Bitmap, strokes: List<Stroke>, strokeFraction: Float): ByteArray {
            var side = MAX_SIDE
            var quality = 80
            while (true) {
                val scale = minOf(1f, side.toFloat() / maxOf(src.width, src.height))
                val w = maxOf(1, (src.width * scale).toInt()); val h = maxOf(1, (src.height * scale).toInt())
                val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(out)
                c.drawBitmap(src, null, android.graphics.Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
                val width = maxOf(2f, strokeFraction * w)
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFE53935.toInt(); style = Paint.Style.STROKE; strokeWidth = width; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
                }
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE53935.toInt(); style = Paint.Style.FILL }
                for (s in strokes) {
                    val p = s.points
                    if (p.isEmpty()) continue
                    if (p.size == 1) { c.drawCircle(p[0].first * w, p[0].second * h, width / 2f, dot); continue }
                    val path = Path().apply { moveTo(p[0].first * w, p[0].second * h); for (i in 1 until p.size) lineTo(p[i].first * w, p[i].second * h) }
                    c.drawPath(path, line)
                }
                val bytes = ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
                out.recycle()
                if (bytes.size <= AIM_BYTES) return bytes
                if (quality > 55) quality -= 10
                else if (side > 900) { side = (side * 0.8f).toInt(); quality = 70 }
                else return bytes
            }
        }
    }
}
