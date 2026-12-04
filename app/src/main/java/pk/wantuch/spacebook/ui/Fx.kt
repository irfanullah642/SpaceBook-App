package pk.wantuch.spacebook.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/**
 * Small game sounds, made from a few sine tones (no sound files in the app). Short, soft, and off with one switch (Settings: "Game sounds").
 * A right answer rises, a wrong one drops gently, a badge or a crown plays three notes up. Haptics stay on the buttons themselves.
 */
object Fx {
    private const val PREFS = "spacebook_store"
    private const val KEY = "fx_sound"
    private const val RATE = 22050

    fun enabled(ctx: Context): Boolean = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)
    fun setEnabled(ctx: Context, on: Boolean) { ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply() }

    fun right(ctx: Context) = play(ctx, listOf(660.0 to 90, 880.0 to 140))
    fun wrong(ctx: Context) = play(ctx, listOf(330.0 to 120, 247.0 to 180))
    fun cheer(ctx: Context) = play(ctx, listOf(523.0 to 100, 659.0 to 100, 784.0 to 100, 1047.0 to 220))
    fun tap(ctx: Context) = play(ctx, listOf(520.0 to 40))

    /** the notes (hertz to milliseconds) are played on a background thread; any trouble with the audio device is ignored */
    private fun play(ctx: Context, notes: List<Pair<Double, Int>>) {
        if (!enabled(ctx)) return
        Thread {
            runCatching {
                val pcm = notes.flatMap { (hz, ms) -> tone(hz, ms) }.toShortArray()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(pcm.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
                track.write(pcm, 0, pcm.size)
                track.setNotificationMarkerPosition(pcm.size)
                track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(t: AudioTrack) { runCatching { t.release() } }
                    override fun onPeriodicNotification(t: AudioTrack) {}
                })
                track.play()
            }
        }.start()
    }

    /** one note with a quick fade in and out so it does not click */
    private fun tone(hz: Double, ms: Int): List<Short> {
        val n = RATE * ms / 1000
        val fade = (RATE * 0.012).toInt().coerceAtLeast(1)
        return List(n) { i ->
            val env = minOf(1.0, i / fade.toDouble(), (n - i) / fade.toDouble())
            (sin(2 * PI * hz * i / RATE) * env * 9000).toInt().toShort()
        }
    }
}
