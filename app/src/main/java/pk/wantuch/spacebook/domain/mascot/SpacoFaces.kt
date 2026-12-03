package pk.wantuch.spacebook.domain.mascot

enum class EyeKind { OPEN, WIDE, CLOSED, HAPPY, SLEEP, WINK, HALF }
enum class MouthKind { SMILE, BIG, FLAT, O, FROWN, THINK, SMIRK, WAVY, YAWN, TALK }

/**
 * What one face is made of: the eyes, the mouth, the eyebrows (0 none, 1 worried, 2 raised, 3 thinking, 4 determined, 5 puzzled), the resting
 * angle of both arms (0 = hanging down, 90 = sideways, 150 = up), where the pupils look (-1..1) and a few extras.
 * The drawing (ui/mascot/Spaco.kt) reads this table; the animation (SpacoAnimator) reads the arm angles and the eye kind.
 */
data class SpacoFaceSpec(
    val eye: EyeKind,
    val mouth: MouthKind,
    val brow: Int = 0,
    val armL: Float = 12f,
    val armR: Float = 12f,
    val px: Float = 0f,
    val py: Float = 0f,
    val sweat: Boolean = false,
    val question: Boolean = false,
    val bigCheeks: Boolean = false,
    val zz: Boolean = false,
) {
    /** the eyes can blink only when they are open */
    val canBlink: Boolean get() = eye == EyeKind.OPEN || eye == EyeKind.HALF || eye == EyeKind.WIDE
}

object SpacoFaces {
    private val table: Map<MascotFace, SpacoFaceSpec> = mapOf(
        MascotFace.HAPPY to SpacoFaceSpec(EyeKind.OPEN, MouthKind.SMILE),
        MascotFace.CHEER to SpacoFaceSpec(EyeKind.HAPPY, MouthKind.BIG, armL = 150f, armR = 150f),
        MascotFace.SLEEPY to SpacoFaceSpec(EyeKind.SLEEP, MouthKind.FLAT, zz = true),
        MascotFace.DROWSY to SpacoFaceSpec(EyeKind.HALF, MouthKind.FLAT),
        MascotFace.THINKING to SpacoFaceSpec(EyeKind.OPEN, MouthKind.THINK, brow = 3, armR = 70f, px = -1f, py = -1f),
        MascotFace.SURPRISED to SpacoFaceSpec(EyeKind.WIDE, MouthKind.O, brow = 2, armL = 30f, armR = 30f),
        MascotFace.SAD to SpacoFaceSpec(EyeKind.OPEN, MouthKind.FROWN, brow = 1, armL = 6f, armR = 6f, py = 1f),
        MascotFace.WINK to SpacoFaceSpec(EyeKind.WINK, MouthKind.SMILE),
        MascotFace.TALK to SpacoFaceSpec(EyeKind.OPEN, MouthKind.TALK),
        MascotFace.LOOK_LEFT to SpacoFaceSpec(EyeKind.OPEN, MouthKind.SMILE, px = -1f),
        MascotFace.LOOK_RIGHT to SpacoFaceSpec(EyeKind.OPEN, MouthKind.SMILE, px = 1f),
        MascotFace.LOOK_USER to SpacoFaceSpec(EyeKind.OPEN, MouthKind.SMILE),
        MascotFace.BLINK to SpacoFaceSpec(EyeKind.CLOSED, MouthKind.SMILE),
        MascotFace.WAVE to SpacoFaceSpec(EyeKind.HAPPY, MouthKind.BIG, armR = 140f),
        MascotFace.WORRIED to SpacoFaceSpec(EyeKind.OPEN, MouthKind.FLAT, brow = 1, armL = 40f, armR = 40f, sweat = true),
        MascotFace.DETERMINED to SpacoFaceSpec(EyeKind.OPEN, MouthKind.SMIRK, brow = 4, armL = 70f, armR = 70f),
        MascotFace.CONFUSED to SpacoFaceSpec(EyeKind.OPEN, MouthKind.WAVY, brow = 5, armR = 100f, question = true),
        MascotFace.GIGGLE to SpacoFaceSpec(EyeKind.HAPPY, MouthKind.BIG, armL = 20f, armR = 20f),
        MascotFace.LOVE to SpacoFaceSpec(EyeKind.HAPPY, MouthKind.SMILE, armL = 60f, armR = 60f, bigCheeks = true),
        MascotFace.YAWN to SpacoFaceSpec(EyeKind.CLOSED, MouthKind.YAWN, brow = 2, armL = 150f, armR = 150f),
        MascotFace.THUMBS to SpacoFaceSpec(EyeKind.WINK, MouthKind.SMILE, armR = 130f),
    )

    fun of(face: MascotFace): SpacoFaceSpec = table.getValue(face)
}
