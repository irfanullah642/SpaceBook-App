package pk.wantuch.spacebook.ui.plans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A chapter the learner tapped that a plan opens: its subject, its index and its title. */
data class UnlockTarget(val subjectId: String, val chapter: Int, val title: String)

/**
 * Shown when a learner taps a chapter their plan does not open (SpaceBook 2.0). It says what is behind the lock and gives two ways on: see the
 * plans (the buying itself happens only in the Plans screen, with Google Play), or ask a parent to do it. It names no price and no other way to
 * pay; the price is the one Google Play shows. The free chapters stay a tap away.
 */
@Composable
fun UnlockDialog(target: UnlockTarget, onPlans: () -> Unit, onParent: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (target.title.isNotBlank()) "🔒 ${target.title}" else "🔒 This chapter is locked", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("You have finished the free chapters. A plan opens:", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("✓ every chapter of your class\n✓ unlimited practice questions\n✓ your streak keeps growing", fontSize = 14.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurface)
                Button(
                    onClick = onPlans, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3FB950), contentColor = Color(0xFF06240F)),
                ) { Text("See the plans", fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = onParent, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) { Text("Ask a parent") }
                Text("Payment is always made inside the app, with Google Play.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep practising free chapters") } },
    )
}
