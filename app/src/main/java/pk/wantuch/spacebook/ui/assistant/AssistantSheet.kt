package pk.wantuch.spacebook.ui.assistant

import pk.wantuch.spacebook.ui.components.SbIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pk.wantuch.spacebook.ui.AppViewModel
import pk.wantuch.spacebook.ui.web.FeatureScreen

/**
 * Ask SpaceBook in the app: "Ask AI" in the bottom bar (AppNav) and in the reader's bar, and a sheet from the bottom (90% of the screen, the page stays
 * behind it) holding the same assistant as the website (js/sb_tutor.js: answers from the books offline, AI answers through the
 * server when online). The AI key and the rules live only on the server (api/ask.php); the app never holds them.
 */
object Assistant {
    /** true while the sheet is open; "assistant" anywhere in the app (header tab, Home shortcut) sets it */
    var open by mutableStateOf(false)
    /** the book open in the reader when Ask AI was pressed there (JSON from SBApp.readingContext), handed to the chat; null elsewhere */
    var reading: String? = null
}

private val Gradient = Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF7C3AED)))

@Composable
fun AssistantFab(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(56.dp)
            .shadow(10.dp, CircleShape, clip = false, ambientColor = Color(0xFF2563EB), spotColor = Color(0xFF2563EB))
            .clip(CircleShape)
            .background(Gradient)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Ask SpaceBook AI" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = Color.White, modifier = Modifier.size(27.dp))
        Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF2563EB), modifier = Modifier.size(11.dp).align(Alignment.Center).padding(bottom = 1.dp))
    }
}

@Composable
fun AssistantSheet(app: AppViewModel, onDismiss: () -> Unit, onSignIn: () -> Unit, onOpenOffline: () -> Unit) {
    val shown = remember { MutableTransitionState(false) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown.targetState = true }
    fun close() { closing = true; shown.targetState = false }
    // the slide-out finished: the dialog goes
    LaunchedEffect(shown.isIdle, shown.currentState) { if (closing && shown.isIdle && !shown.currentState) onDismiss() }

    Dialog(onDismissRequest = ::close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(shown, enter = fadeIn(), exit = fadeOut()) {
                Box(Modifier.fillMaxSize().background(Color(0x73000000)).clickable(MutableInteractionSource(), null, onClick = ::close))
            }
            AnimatedVisibility(
                shown, modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it }, exit = slideOutVertically { it },
            ) {
                Surface(
                    Modifier.fillMaxWidth().fillMaxHeight(0.9f).imePadding(),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 12.dp,
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxWidth().background(Gradient)) {
                            Box(Modifier.fillMaxWidth().padding(top = 7.dp), contentAlignment = Alignment.Center) {
                                Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.7f)))
                            }
                            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                    Text("Ask SpaceBook", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text("AI study assistant · Classes 1 to 12", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                                }
                                IconButton(onClick = ::close) { Icon(SbIcons.Close, "Close the assistant", tint = Color.White) }
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
                            FeatureScreen(app, "assistant", "Ask SpaceBook", onBack = null, embedded = true,
                                onSignIn = { close(); onSignIn() }, onOpenOffline = { close(); onOpenOffline() })
                        }
                    }
                }
            }
        }
    }
}
