package pk.wantuch.spdfreader

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Home screen: a big "Open SPDF file" button (the system file picker) and the recently opened files. No internet, no permissions. */
class MainActivity : Activity() {
    private lateinit var recentBox: LinearLayout
    private lateinit var lockBox: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(28), dp(24), dp(24)) }

        root.addView(ImageView(this).apply { setImageResource(R.mipmap.ic_launcher) }, LinearLayout.LayoutParams(dp(88), dp(88)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        root.addView(text(getString(R.string.app_name), 28f, bold = true, color = 0xFF0F172A.toInt()).apply { gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(6)) })
        root.addView(text(getString(R.string.tagline_en), 16f, color = 0xFF475569.toInt()).apply { gravity = Gravity.CENTER })
        root.addView(text(getString(R.string.tagline_ur), 17f, color = 0xFF475569.toInt()).apply { gravity = Gravity.CENTER; textDirection = View.TEXT_DIRECTION_RTL; setPadding(0, dp(4), 0, 0) })

        val open = Button(this).apply {
            text = getString(R.string.open_file)
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(0xFF2563EB.toInt()) }
            stateListAnimator = null
            setOnClickListener { pickFile() }
        }
        root.addView(open, LinearLayout.LayoutParams(MATCH_PARENT, dp(68)).apply { topMargin = dp(28) })

        // activation: locked SPDF files open only on the downloader's own phone (SpdfLock)
        lockBox = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(14), 0, 0) }
        root.addView(lockBox)

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(32), 0, dp(8)) }
        head.addView(text(getString(R.string.recent), 18f, bold = true, color = 0xFF0F172A.toInt()), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        head.addView(text(getString(R.string.clear_recent), 14f, color = 0xFF2563EB.toInt()).apply {
            setPadding(dp(12), dp(8), 0, dp(8))
            setOnClickListener { Recents.clear(this@MainActivity); showRecents() }
        })
        root.addView(head)
        recentBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(recentBox)

        val scroll = ScrollView(this).apply { addView(root); isFillViewport = true; setBackgroundColor(Color.WHITE) }
        scroll.padForSystemBars()
        setContentView(scroll)
    }

    override fun onResume() { super.onResume(); showRecents(); showLock() }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    /** spdfreader://activate/<payload>: the site hands this phone the account's key after "Activate" */
    private fun handle(intent: Intent?) {
        val u = intent?.data ?: return
        if (u.scheme != "spdfreader" || u.host != "activate") return
        intent.data = null
        when (val r = SpdfLock.acceptLink(this, u)) {
            is SpdfLock.Result.Ok -> {
                Toast.makeText(this, R.string.activated_toast, Toast.LENGTH_LONG).show()
                showLock()
                SpdfLock.last(this)?.let { last ->
                    val ok = runCatching { contentResolver.openInputStream(last)!!.close(); true }.getOrDefault(false)
                    if (ok) openReader(last, picked = false)
                }
            }
            SpdfLock.Result.OtherDevice -> Toast.makeText(this, R.string.other_phone, Toast.LENGTH_LONG).show()
            SpdfLock.Result.Bad -> Toast.makeText(this, R.string.bad_link, Toast.LENGTH_LONG).show()
        }
    }

    private fun showLock() {
        lockBox.removeAllViews()
        if (SpdfLock.activated(this)) {
            val by = SpdfLock.by(this)
            lockBox.addView(text("\u2705 " + (if (by.isBlank()) getString(R.string.activated) else getString(R.string.activated_for, by)), 15f, color = 0xFF166534.toInt()),
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        } else {
            lockBox.addView(text(getString(R.string.not_activated), 15f, color = 0xFF475569.toInt()), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            lockBox.addView(Button(this).apply {
                text = getString(R.string.activate)
                isAllCaps = false
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(0xFF014CE9.toInt()) }
                stateListAnimator = null
                setPadding(dp(16), 0, dp(16), 0)
                setOnClickListener {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SpdfLock.actUrl(this@MainActivity))).addCategory(Intent.CATEGORY_BROWSABLE)) }
                        .onFailure { Toast.makeText(this@MainActivity, R.string.no_browser, Toast.LENGTH_LONG).show() }
                }
            }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(44)))
        }
    }

    private fun pickFile() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        runCatching { startActivityForResult(i, PICK) }.onFailure { Toast.makeText(this, R.string.cannot_read, Toast.LENGTH_LONG).show() }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode == PICK && resultCode == RESULT_OK && uri != null) openReader(uri, picked = true)
    }

    private fun openReader(uri: Uri, picked: Boolean) {
        startActivity(Intent(this, ReaderActivity::class.java).setAction(Intent.ACTION_VIEW).setData(uri)
            .putExtra(ReaderActivity.EXTRA_FROM_APP, true).putExtra(ReaderActivity.EXTRA_PICKED, picked)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    private fun showRecents() {
        recentBox.removeAllViews()
        val items = Recents.list(this)
        if (items.isEmpty()) {
            recentBox.addView(text(getString(R.string.no_recent), 15f, color = 0xFF94A3B8.toInt()).apply { setPadding(0, dp(8), 0, 0) })
            return
        }
        items.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(0xFFF1F5F9.toInt()) }
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    val ok = runCatching { contentResolver.openInputStream(item.uri)!!.close(); true }.getOrDefault(false)
                    if (ok) openReader(item.uri, picked = false)
                    else { Toast.makeText(this@MainActivity, R.string.gone, Toast.LENGTH_LONG).show(); Recents.remove(this@MainActivity, item.uri); showRecents() }
                }
                setOnLongClickListener { Recents.remove(this@MainActivity, item.uri); showRecents(); true }
            }
            row.addView(text(item.name, 16f, bold = true, color = 0xFF0F172A.toInt()).apply { maxLines = 2 })
            row.addView(text(DateUtils.getRelativeTimeSpanString(item.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(), 13f, color = 0xFF64748B.toInt()))
            recentBox.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(8) })
        }
    }

    private fun text(s: String, sp: Float, bold: Boolean = false, color: Int = Color.BLACK) = TextView(this).apply {
        text = s
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object { private const val PICK = 1 }
}
