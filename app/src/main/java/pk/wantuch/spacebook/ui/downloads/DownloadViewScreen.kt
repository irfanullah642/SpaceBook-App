package pk.wantuch.spacebook.ui.downloads

import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import pk.wantuch.spacebook.ui.components.SbIcons
import pk.wantuch.spacebook.ui.home.rememberHdr

/** the open PDF: the file is the decrypted temporary copy; PdfRenderer draws one page at a time, so every page render takes [lock] */
private class OpenPdf(val pfd: ParcelFileDescriptor, val renderer: PdfRenderer) {
    val lock = Mutex()
    /** closed under [lock]: PdfRenderer refuses to close while a page is still being drawn */
    fun close() { runCatching { kotlinx.coroutines.runBlocking(Dispatchers.IO) { lock.withLock { runCatching { renderer.close() }; runCatching { pfd.close() } } } } }
}

/**
 * The app's own PDF viewer for a private download (a paper or a chapter PDF): the file is decrypted to a temporary copy inside the app's cache,
 * drawn here with PdfRenderer, and the copy is deleted when this screen closes. There is no "Open with", no Share and no export.
 */
@Composable
fun DownloadViewScreen(id: String, onBack: () -> Unit, vm: DownloadsViewModel = hiltViewModel()) {
    val p = rememberHdr()
    var state by remember { mutableStateOf<Any?>(null) }   // null = loading, OpenPdf = ready, false = could not be read
    LaunchedEffect(id) {
        state = withContext(Dispatchers.IO) {
            runCatching {
                val f = vm.openTemp(id) ?: return@runCatching false
                val pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
                OpenPdf(pfd, PdfRenderer(pfd))
            }.getOrDefault(false)
        }
    }
    DisposableEffect(id) { onDispose { (state as? OpenPdf)?.close(); vm.clearTemp() } }

    Column(Modifier.fillMaxSize().background(p.mid).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClickLabel = "Back", onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(SbIcons.Back, "Back", tint = p.title)
            }
            Text("Downloads", color = p.title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        }
        when (val s = state) {
            null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is OpenPdf -> BoxWithConstraints(Modifier.fillMaxSize()) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }.toInt().coerceIn(300, 1400)
                LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(List(s.renderer.pageCount) { it }) { _, i -> PageImage(s, i, widthPx) }
                }
            }
            else -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("This file could not be opened. It may have been removed. Go back and download it again.", color = p.text, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun PageImage(pdf: OpenPdf, index: Int, widthPx: Int) {
    val bmp by produceState<Bitmap?>(null, pdf, index, widthPx) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                pdf.lock.withLock {
                    val page = pdf.renderer.openPage(index)
                    try {
                        val h = (widthPx.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                        Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888).also { b -> b.eraseColor(AColor.WHITE); page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY) }
                    } finally { page.close() }
                }
            }.getOrNull()
        }
    }
    val b = bmp
    if (b == null) Box(Modifier.fillMaxWidth().aspectRatio(0.707f).background(Color.White), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    else Image(b.asImageBitmap(), "Page ${index + 1}", Modifier.fillMaxWidth().aspectRatio(b.width.toFloat() / b.height).background(Color.White), contentScale = ContentScale.FillWidth)
}
