package pk.wantuch.spacebook.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pk.wantuch.spacebook.domain.mascot.MascotFace
import pk.wantuch.spacebook.ui.mascot.Spaco

/** The three moods Home used before the new mascot; kept so Home keeps working. New code uses [MascotFace] and [Spaco] directly. */
enum class MascotMood { HAPPY, CHEER, SLEEPY }

/** "Spaco", SpaceBook's mascot (ui/mascot/Spaco.kt), in a square of [diameter]. Kept under its old name for Home. */
@Composable
fun Mascot(modifier: Modifier = Modifier, diameter: Dp = 56.dp, mood: MascotMood = MascotMood.HAPPY) {
    Spaco(
        when (mood) { MascotMood.HAPPY -> MascotFace.HAPPY; MascotMood.CHEER -> MascotFace.CHEER; MascotMood.SLEEPY -> MascotFace.SLEEPY },
        modifier, diameter,
    )
}
