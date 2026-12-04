package pk.wantuch.spacebook.ui.streak

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import pk.wantuch.spacebook.domain.model.PlayState
import java.io.File

/** A picture of the learner's progress to post (WhatsApp status, Instagram ...): streak, level, XP and crowns. It names the site only; no payment, no store. */
object ShareCard {
    fun render(play: PlayState, today: Int): Bitmap {
        val size = 1080
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply { shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFF3B2A8C.toInt(), 0xFF0F0D1E.toInt(), Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bg)
        fun text(t: String, y: Float, px: Float, color: Int, bold: Boolean = true) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = px; textAlign = Paint.Align.CENTER; typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
            c.drawText(t, size / 2f, y, p)
        }
        val streak = play.streakAt(today)
        text("SpaceBook", 130f, 70f, 0xFFF5C542.toInt())
        text("🔥", 420f, 260f, Color.WHITE)
        text("$streak", 640f, 220f, 0xFFFF9F1A.toInt())
        text(if (streak == 1) "day streak" else "days streak", 720f, 64f, Color.WHITE, bold = false)
        val crowns = play.bestCrowns()
        text("Level ${play.level}  ·  ${play.xp} XP", 840f, 58f, Color.WHITE)
        text("👑".repeat(crowns.coerceAtLeast(0)).ifEmpty { "${play.badges.size} badges" } + if (crowns > 0) "  ·  ${play.badges.size} badges" else "", 920f, 50f, 0xFFF5C542.toInt())
        text("Learn with me · spacebook.pk", 1010f, 44f, 0xCCFFFFFF.toInt(), bold = false)
        return bmp
    }

    /** saves the picture in the cache (share/) and opens the phone's share sheet */
    fun share(context: Context, play: PlayState, today: Int) {
        runCatching {
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            val file = File(dir, "spacebook-progress.png")
            file.outputStream().use { render(play, today).compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_TEXT, "My progress on SpaceBook. Learn with me: https://spacebook.pk")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, "Share my progress").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
