package pk.wantuch.spacebook.domain.mascot

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The choreography of Spaco, as data (see docs/design/spaco-life-mock.html, which is the approved design, for what each one looks like).
 * Heights are fractions of his own size. A clip never interrupts one of higher priority:
 * idle 1 < walk and sleep 2 < the learner's tap 3 < a reaction to progress 4 < a big celebration 5.
 */
object SpacoClips {
    const val P_IDLE = 1
    const val P_WALK = 2
    const val P_TAP = 3
    const val P_REACT = 4
    const val P_BIG = 5

    private const val RED = 0xFFE53935.toInt()
    private const val PINK = 0xFFFF5C7A.toInt()
    private const val GOLD = 0xFFFFC53D.toInt()
    private const val PURPLE = 0xFFB45CFF.toInt()
    private const val GREY = 0xFF7C8DB5.toInt()
    private const val PI_F = PI.toFloat()

    // ------------------------------------------------------------------------------------------ building blocks

    /** squat (anticipation), spring up, wait for the landing (the landing squash is in the animator), settle */
    private fun ClipBuilder.jumpSteps(fraction: Float, armL: Float? = null, armR: Float? = null) {
        act { tSquash = 0.72f }
        pause(150)
        act {
            tSquash = 1f; kick(squashV = 7f, antV = -40f)
            if (armL != null) tArmL = armL
            if (armR != null) tArmR = armR
            launch(fraction)
        }
        land()
        act { tSquash = 1f }
        pause(220)
    }

    private fun ClipBuilder.danceSteps(beats: Int) {
        act { face = MascotFace.CHEER }
        repeat(beats) { i ->
            val s = if (i % 2 == 1) 1f else -1f
            act { tLean = s * 7f; tArmL = if (s > 0) 150f else 30f; tArmR = if (s > 0) 30f else 150f; tSquash = 0.88f; kick(antV = s * 70f, ringV = s * 60f) }
            pause(120)
            act { tSquash = 1.08f; kick(squashV = 4f); launch(0.12f) }
            pause(300)
        }
        act { tLean = 0f }
        pause(80)
    }

    private fun ClipBuilder.yawnSteps(mouth: Float, ms: Long) {
        act { face = MascotFace.YAWN; setMouth(mouth) }
        tween(ms) { u -> tArmL = 12f + u * 140f; tArmR = 12f + u * 140f; tSquash = 1f + u * 0.06f }
        act { setMouth(0f) }
    }

    private fun ClipBuilder.waveSteps(ms: Long, cycles: Float) {
        tween(ms) { u -> tArmR = 145f + sin(u * PI_F * cycles) * 24f }
    }

    // ------------------------------------------------------------------------------------------ moving

    fun hop(fraction: Float = 0.28f, priority: Int = P_IDLE, name: String = "hop"): SpacoClip =
        clip(name, priority, MascotFace.HAPPY, 600) { act { face = MascotFace.HAPPY }; jumpSteps(fraction) }

    /** a walk along the floor: a short lean back, then a bobbing walk that eases in and out, then a small settle */
    fun walk(fromX: Float, toX: Float, sizeDp: Float): SpacoClip {
        val dir = if (toX >= fromX) 1f else -1f
        val ms = (abs(toX - fromX) / (3.2f * sizeDp) * 1000f).toLong().coerceIn(650L, 2300L)
        return clip("walk", P_WALK) {
            act { flip = dir; walking = true; tSquash = 0.9f; tLean = -dir * 4f }
            pause(130)
            act { tSquash = 1f }
            tween(ms, Ease.inOut) { u -> moveBodyTo(fromX + (toX - fromX) * u) }
            act { walking = false; stopMoving(); squashNow(0.93f) }
            pause(250)
        }
    }

    /** flying over the screen (the guide, going home): crouch, spring off, an arc with sparkles, a soft landing. [hover] = he stays floating after it */
    fun fly(x0: Float, y0: Float, x1: Float, y1: Float, sizeDp: Float, hover: Boolean, priority: Int = P_REACT): SpacoClip {
        val ms = 900L
        var k = 0
        return clip("fly", priority) {
            act { flip = if (x1 >= x0) 1f else -1f; tArmL = 110f; tArmR = 110f; tSquash = 0.76f }
            pause(150)
            act { tSquash = 1.08f; kick(squashV = 6f); floating = true }
            tween(ms, Ease.inOut) { u ->
                moveBodyTo(x0 + (x1 - x0) * u, y0 + (y1 - y0) * u - sin(u * PI_F) * sizeDp * 0.64f, maxLean = 12f)
                if (++k % 5 == 0) glyph("*", GOLD, dxFrac = -flip * 0.2f, dyFrac = 0.5f, vxFrac = rnd(-0.15f, 0.15f), vyFrac = rnd(0.1f, 0.3f), life = 0.6f, scale = 0.8f)
            }
            act { tSquash = 0.88f; stopMoving(); floating = hover }
            pause(160)
        }
    }

    fun dance(beats: Int = 6, name: String = "dance", priority: Int = P_IDLE): SpacoClip =
        clip(name, priority, MascotFace.CHEER, 1400) { danceSteps(beats) }

    fun celebrate(): SpacoClip = clip("celebrate", P_BIG, MascotFace.CHEER, 1500) {
        act { face = MascotFace.CHEER; glyph("*", GOLD, 0f, -0.15f, 0f, -0.9f, 1.1f, 1.4f) }
        act { tSquash = 0.7f }
        pause(160)
        act { tSquash = 1.2f; tArmL = 160f; tArmR = 160f; kick(squashV = 8f); launch(0.97f) }
        tween(260) { u -> ringSpin = u * 180f }
        act { confetti(28); sparks(10) }
        tween(260) { u -> ringSpin = 180f + u * 180f }
        land()
        pause(180)
        jumpSteps(0.47f, 150f, 150f)
        danceSteps(4)
    }

    fun lessonDone(): SpacoClip = clip("lesson", P_REACT, MascotFace.CHEER, 1300) {
        act { face = MascotFace.CHEER }
        act { tSquash = 0.75f }
        pause(130)
        act { tSquash = 1.16f; tArmL = 150f; tArmR = 150f; kick(squashV = 6f); launch(0.64f) }
        tween(250) { u -> ringSpin = u * 180f }
        act { sparks(14) }
        tween(250) { u -> ringSpin = 180f + u * 180f }
        land()
        pause(250)
        act { face = MascotFace.WAVE }
        waveSteps(1400, 6f)
    }

    fun nodeDone(): SpacoClip = clip("node", P_REACT, MascotFace.CHEER, 1000) {
        act { face = MascotFace.CHEER; sparks(16) }
        jumpSteps(0.36f, 150f, 150f)
        pause(200)
    }

    // ------------------------------------------------------------------------------------------ answers and progress

    fun rightAnswer(): SpacoClip = clip("right", P_REACT, MascotFace.CHEER, 900) {
        act { face = MascotFace.CHEER; tSquash = 0.74f }
        pause(110)
        act { tSquash = 1.16f; tArmL = 140f; tArmR = 140f; kick(squashV = 6f); launch(0.47f) }
        pause(120)
        act { sparks(12); glyph("*", 0xFF22C7A0.toInt(), 0.35f, -0.1f, 0.1f, -0.7f, 1.1f, 1.2f) }
        land()
        act { tSquash = 1f }
        pause(450)
    }

    /** a soft slump, then an encouraging look (a wink and a thumb up): never a scolding */
    fun wrongAnswer(): SpacoClip = clip("wrong", P_REACT, MascotFace.SAD, 1000) {
        act { face = MascotFace.SAD; tSquash = 0.9f; tLean = -3f; tAnt = -38f; tArmL = 0f; tArmR = 0f; kick(antV = -40f) }
        pause(900)
        act { face = MascotFace.THUMBS; tSquash = 1f; tLean = 0f; tAnt = 0f; tArmL = null; tArmR = 130f }
        jumpSteps(0.2f, null, 130f)
        pause(500)
    }

    // ------------------------------------------------------------------------------------------ the learner touches him

    fun tap(kind: SpacoTapRules.Kind): SpacoClip = when (kind) {
        SpacoTapRules.Kind.POKE -> clip("tap-poke", P_TAP, MascotFace.WINK, 700) { act { face = MascotFace.WINK; squashNow(0.8f); kick(antV = 60f, ringV = -40f) }; pause(520) }
        SpacoTapRules.Kind.GIGGLE -> clip("tap-giggle", P_TAP, MascotFace.GIGGLE, 700) {
            act { face = MascotFace.GIGGLE }
            repeat(8) { i -> act { tLean = if (i % 2 == 1) 4f else -4f; kick(antV = 30f) }; pause(70) }
            act { tLean = 0f; glyph("\u266A", PURPLE, 0.45f, -0.05f, 0.1f, -0.5f, 1f, 1f) }
            pause(200)
        }
        SpacoTapRules.Kind.RING -> clip("tap-ring", P_TAP, MascotFace.HAPPY, 700) { act { face = MascotFace.HAPPY }; tween(520) { u -> ringSpin = u * 360f }; pause(100) }
        SpacoTapRules.Kind.HOP -> clip("tap-hop", P_TAP, MascotFace.HAPPY, 600) { act { face = MascotFace.HAPPY }; jumpSteps(0.25f) }
        SpacoTapRules.Kind.WAVE -> clip("tap-wave", P_TAP, MascotFace.WAVE, 900) { act { face = MascotFace.WAVE }; waveSteps(1100, 6f) }
        SpacoTapRules.Kind.SURPRISE -> clip("tap-surprise", P_TAP, MascotFace.SURPRISED, 700) {
            act { face = MascotFace.SURPRISED; squashNow(1.12f); kick(antV = -60f) }
            pause(520)
            act { face = MascotFace.HAPPY; squashNow(0.95f) }
            pause(260)
        }
        SpacoTapRules.Kind.CALM -> clip("tap-calm", P_TAP, MascotFace.HAPPY, 300) { act { face = MascotFace.HAPPY; squashNow(0.97f) }; pause(260) }
    }

    /** a long press: he leans in, hearts rise, and a happy hop when it ends */
    fun hug(): SpacoClip = clip("hug", P_TAP, MascotFace.LOVE, 1200) {
        act { face = MascotFace.LOVE; lookAt(0f, 0.4f); tSquash = 0.93f; tLean = 3f }
        repeat(4) { act { glyph("\u2665", PINK, rnd(-0.3f, 0.3f), -0.05f, rnd(-0.1f, 0.1f), -0.5f, 1.4f, 1.1f) }; pause(300) }
        act { lookAway() }
        jumpSteps(0.22f)
    }

    // ------------------------------------------------------------------------------------------ moods and events

    fun wave(name: String = "wave", priority: Int = P_IDLE): SpacoClip = clip(name, priority, MascotFace.WAVE, 1500) {
        act { face = MascotFace.WAVE }
        jumpSteps(0.17f)
        waveSteps(1800, 8f)
    }

    fun worried(): SpacoClip = clip("worried", P_REACT, MascotFace.WORRIED, 1500) {
        act { face = MascotFace.WORRIED; glyph("!", RED, 0.35f, -0.05f, 0f, -0.2f, 1.6f, 1.3f) }
        repeat(14) { i ->
            act { tLean = if (i % 2 == 1) 1.8f else -1.8f; lookAt(if (i % 6 < 3) -1f else 1f, 0f); val a = if (i % 4 < 2) 40f else 60f; tArmL = a; tArmR = a }
            pause(150)
        }
        act { lookAway() }
    }

    fun determined(): SpacoClip = clip("determined", P_REACT, MascotFace.DETERMINED, 1500) {
        act { face = MascotFace.DETERMINED; tArmL = 75f; tArmR = 75f }
        pause(300)
        repeat(2) { act { tSquash = 0.9f }; pause(160); act { tSquash = 1f; kick(squashV = 3f) }; pause(240) }
        act { sparks(6) }
        pause(600)
    }

    fun confused(): SpacoClip = clip("confused", P_REACT, MascotFace.CONFUSED, 1500) {
        act { face = MascotFace.CONFUSED; tLean = 8f; tAnt = 22f; kick(antV = 40f) }
        tween(2200) { u -> lookAt(cos(u * 4f * PI_F), sin(u * 4f * PI_F) * 0.6f) }
        act { lookAway() }
        pause(200)
    }

    fun stretch(): SpacoClip = clip("stretch", P_IDLE, MascotFace.YAWN, 900) {
        act { face = MascotFace.YAWN; setMouth(0.6f) }
        tween(1300) { u -> val s = sin(u * PI_F); tArmL = 12f + s * 150f; tArmR = 12f + s * 150f; tSquash = 1f + s * 0.1f }
        act { setMouth(0f); face = MascotFace.HAPPY }
        pause(200)
    }

    fun ringSpin(): SpacoClip = clip("ring-spin", P_IDLE, MascotFace.HAPPY, 600) {
        act { face = MascotFace.HAPPY }
        tween(700, Ease.inOut) { u -> ringSpin = u * 360f }
        pause(100)
    }

    fun lookAround(): SpacoClip = clip("look-around", P_IDLE, MascotFace.HAPPY, 600) {
        act { face = MascotFace.HAPPY }
        for (x in floatArrayOf(-1f, 0.8f, 0f)) { act { lookAt(x, rnd(-0.3f, 0.3f)) }; pause(650) }
        act { lookAway() }
    }

    /** yawn, eyes close, slow deep breathing and floating Z until something wakes him */
    fun sleep(): SpacoClip = clip("sleep", P_WALK, MascotFace.SLEEPY, 1500, reducedAct = { asleep = true }) {
        yawnSteps(1f, 1100)
        pause(300)
        act { asleep = true; face = MascotFace.DROWSY; tSquash = 0.95f }
        pause(500)
        act { face = MascotFace.SLEEPY; tSquash = 0.92f; tLean = 4f; tAnt = 14f; tArmL = 8f; tArmR = 8f }
        loopHere()
        act { glyph("z", GREY, 0.35f, -0.05f, 0.14f, -0.33f, 2.4f, 1.1f) }
        pause(1300)
        act { glyph("Z", GREY, 0.45f, -0.2f, 0.16f, -0.33f, 2.4f, 1.5f) }
        pause(1500)
    }

    fun wake(): SpacoClip = clip("wake", P_REACT, MascotFace.HAPPY, 700, reducedAct = { asleep = false }) {
        act { asleep = false; face = MascotFace.SURPRISED; tSquash = 1.1f; tLean = 0f; tAnt = 0f; kick(antV = -80f) }
        pause(450)
        act { face = MascotFace.YAWN; setMouth(0.7f) }
        tween(700) { u -> tArmL = 12f + u * 130f; tArmR = 12f + u * 130f; tSquash = 1f + u * 0.05f }
        act { setMouth(0f); face = MascotFace.HAPPY }
        jumpSteps(0.2f)
    }

    // ------------------------------------------------------------------------------------------ routing

    /** the reaction to something that happened in the app */
    fun forEvent(e: MascotEvent): SpacoClip = when (e) {
        MascotEvent.RIGHT_ANSWER -> rightAnswer()
        MascotEvent.WRONG_ANSWER -> wrongAnswer()
        MascotEvent.STREAK_KEPT -> dance(6, "streak", P_REACT)
        MascotEvent.COMBO -> dance(6, "combo", P_REACT)
        MascotEvent.GOAL_REACHED, MascotEvent.LEVEL_UP -> celebrate()
        MascotEvent.WENT_OFFLINE -> confused()
        MascotEvent.BACK_ONLINE -> hop(0.2f, P_REACT, "online")
        MascotEvent.DOWNLOAD_DONE, MascotEvent.NODE_DONE -> nodeDone()
        MascotEvent.LESSON_DONE -> lessonDone()
        MascotEvent.COMEBACK -> wave("comeback", P_REACT)
        MascotEvent.STREAK_RISK -> worried()
        MascotEvent.EXAM_NEAR -> determined()
    }

    /** what he does when nobody asks (walking is made by the animator's host, which knows the room) */
    fun forIdle(a: SpacoIdleDirector.Action): SpacoClip? = when (a) {
        SpacoIdleDirector.Action.LOOK_AROUND -> lookAround()
        SpacoIdleDirector.Action.HOP -> hop()
        SpacoIdleDirector.Action.WAVE -> wave()
        SpacoIdleDirector.Action.RING_SPIN -> ringSpin()
        SpacoIdleDirector.Action.STRETCH -> stretch()
        SpacoIdleDirector.Action.DANCE -> dance(2, "little-dance")
        SpacoIdleDirector.Action.SLEEP -> sleep()
        SpacoIdleDirector.Action.WALK, SpacoIdleDirector.Action.NONE -> null
    }
}
