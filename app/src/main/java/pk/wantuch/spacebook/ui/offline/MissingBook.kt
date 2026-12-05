package pk.wantuch.spacebook.ui.offline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.wantuch.spacebook.domain.model.DownloadProgress
import pk.wantuch.spacebook.domain.model.ReaderFetch

/**
 * Shown instead of a blank page when the book's files are not on the phone and there is no way to fetch them right now.
 * @param bookName the book being opened (null for the website's own pages such as Tests Preps)
 * @param bytesNeeded size of what is missing, when known
 * @param progress the running download, if it is for this book
 */
@Composable
fun MissingBookPanel(
    bookName: String?,
    bytesNeeded: Long?,
    progress: DownloadProgress?,
    onDownload: (() -> Unit)?,
    onOpenOffline: () -> Unit,
    modifier: Modifier = Modifier,
    chapterBytes: Long? = null,
    onDownloadChapter: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("📚", fontSize = 56.sp)
        Text(
            if (onDownloadChapter != null) "This chapter is not on this phone yet"
            else if (bookName != null) "$bookName is not on this phone yet" else "These books are not on this phone yet",
            style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "Download once, then read with no internet. The books stay on your phone.",
            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
        )
        val running = progress?.takeIf { !it.finished }
        if (running != null) {
            Text(
                if (running.totalBytes > 0) "Downloading… ${(running.doneBytes * 100 / running.totalBytes).coerceIn(0, 100)}%  ·  ${formatBytes(running.doneBytes)} of ${formatBytes(running.totalBytes)}" else "Preparing…",
                style = MaterialTheme.typography.titleSmall,
            )
            if (running.totalBytes > 0) LinearProgressIndicator(progress = { (running.doneBytes.toFloat() / running.totalBytes).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        } else {
            if (progress?.finished == true && progress.failed > 0) {
                Text("Some files could not be downloaded. Check the connection and try again.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 12.dp), textAlign = TextAlign.Center)
            }
            // a book split into chapters: this chapter first (small, quick); the whole book stays one tap away
            if (onDownloadChapter != null) {
                Button(onClick = onDownloadChapter, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    Text(if (chapterBytes != null && chapterBytes > 0) "Download this chapter (${formatBytes(chapterBytes)})" else "Download this chapter")
                }
                if (onDownload != null) {
                    androidx.compose.material3.TextButton(onClick = onDownload, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(if (bytesNeeded != null && bytesNeeded > 0) "Download the whole book (${formatBytes(bytesNeeded)})" else "Download the whole book")
                    }
                }
            } else if (onDownload != null) {
                Button(onClick = onDownload, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    Text(if (bytesNeeded != null && bytesNeeded > 0) "Download this book (${formatBytes(bytesNeeded)})" else "Download this book")
                }
            }
            OutlinedButton(onClick = onOpenOffline, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(50.dp)) { Text("Books on this phone") }
        }
    }
}

/**
 * The chapter is being fetched by itself: a short friendly loading state with progress, in place of the old "download it first" dead end.
 * What it shows comes from domain.model.ChapterFetch (Fetching / Offline / AskMobile / Failed); the files themselves are the same ones as before.
 */
@Composable
fun ChapterFetchPanel(
    state: ReaderFetch,
    bytes: Long,
    progress: DownloadProgress?,
    onTryAgain: () -> Unit,
    onUseMobile: () -> Unit,
    onOpenOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val (icon, title, body) = when (state) {
            ReaderFetch.Offline -> Triple("📡", "You are offline", "This chapter is not saved on your phone yet. Connect to the internet and it opens by itself.")
            ReaderFetch.AskMobile -> Triple("📶", "Use mobile data?", "This chapter needs ${formatBytes(bytes)}. It is saved on your phone, so you read it again with no internet.")
            ReaderFetch.Failed -> Triple("😕", "Could not get this chapter", "The connection dropped. Check your internet and try again.")
            else -> Triple("📖", "Getting your chapter ready…", "Only the first time. It is saved on your phone after this.")
        }
        Text(icon, fontSize = 56.sp)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
        when (state) {
            ReaderFetch.AskMobile -> {
                Button(onClick = onUseMobile, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Download now (${formatBytes(bytes)})") }
                OutlinedButton(onClick = onOpenOffline, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(50.dp)) { Text("Wait for Wi-Fi: books on this phone") }
            }
            ReaderFetch.Failed -> {
                Button(onClick = onTryAgain, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Try again") }
                OutlinedButton(onClick = onOpenOffline, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(50.dp)) { Text("Books on this phone") }
            }
            ReaderFetch.Offline -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp))
                OutlinedButton(onClick = onOpenOffline, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Books on this phone") }
            }
            else -> {
                val p = progress?.takeIf { !it.finished && it.totalBytes > 0 }
                if (p != null) {
                    LinearProgressIndicator(progress = { (p.doneBytes.toFloat() / p.totalBytes).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Text("${(p.doneBytes * 100 / p.totalBytes).coerceIn(0, 100)}%  ·  ${formatBytes(p.doneBytes)} of ${formatBytes(p.totalBytes)}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                } else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
