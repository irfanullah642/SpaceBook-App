# Spaco, the SpaceBook mascot

Spaco is a vector cartoon (Canvas, no image files). Approved designs: `docs/design/mascot-onboarding.html` (the first look) and
**`docs/design/spaco-life-mock.html`** (the motion, the speech bubble and the floating guide, approved by Irfan; it is the source of truth for how
every move looks). The app icon is built from the same Spaco: master `docs/design/spacebook-icon.svg`, Play Store picture `docs/design/spacebook-play-512.png`.

## Where things are
| What | File |
|---|---|
| Faces, screens, events, the facts the mascot knows | `domain/mascot/MascotModel.kt` |
| **What Spaco says** (pure, tested; at most 8 words a line) | `domain/mascot/MascotLines.kt` |
| How often it may talk (45 s gap, 30 per hour, off switch) | `domain/mascot/MascotPacing.kt` |
| The 21 faces as data (eyes, mouth, brows, arms, extras) | `domain/mascot/SpacoFaces.kt` |
| **The animation engine** (springs, clips, jump / squash, blink, gaze, mouth, particles, power) | `domain/mascot/SpacoAnimator.kt`, `SpacoPhysics.kt` |
| **The choreography**: one clip per move (hop, walk, fly, dance, celebrate, lesson, node, right, wrong, tap x6, hug, wave, worried, determined, confused, stretch, ring spin, look around, sleep, wake) | `domain/mascot/SpacoClips.kt` |
| When he acts on his own (idle director) and what a tap does (tap rules) | `domain/mascot/SpacoIdleDirector.kt` |
| Mood from the learner's progress (energy and resting face) | `domain/mascot/SpacoMood.kt` |
| Speech: typewriter timing and the mouth opening per letter | `domain/mascot/MascotSpeech.kt` |
| Where the speech bubble goes, where the guide hovers | `domain/mascot/BubbleLayout.kt` |
| The guide: which step explains which control | `domain/mascot/MascotGuide.kt` |
| Play-state change -> events (right answer, streak, goal, level up) | `domain/mascot/MascotEvents.kt` |
| The drawing of one pose | `ui/mascot/Spaco.kt` (`drawSpacoPose`, and the still `Spaco(...)` composable) |
| State, clock, history, "Spaco talks" setting, guide-seen list, daily moments | `ui/mascot/MascotHub.kt` |
| The stage: slot, targets, bubble, taps, frame step | `ui/mascot/MascotStage.kt` |
| **The overlay** (one Canvas over the whole app; frame loop; hit box; guide buttons) | `ui/mascot/MascotOverlay.kt` |
| The guide runner (fly, outline, say, wait, fly home) | `ui/mascot/MascotGuideRunner.kt` |
| Walker slot, Corner, Toast, Message, Binder, bubble with tail | `ui/mascot/MascotUi.kt` |
| Route -> mascot screen | `ui/mascot/MascotRoutes.kt` |
| First-run tour | `ui/onboarding/` (pages in `OnboardingPages.kt`) |
| Tests | `MascotRulesTest.kt` (rules, tour, routes), `SpacoLifeTest.kt` (animation, idle rules, taps, bubble layout, speech, guide) |

## How he lives
* **One Spaco, one Canvas.** `MascotOverlay()` is placed once in `AppNav` above the Scaffold. It draws Spaco, his speech bubble, sparkles / confetti / floating
  letters and the guide outline. Only Spaco (a 48 dp box) and the guide's two buttons take touches; everything else passes through.
* **In the top bar.** `AppTopBar` has `MascotWalker`, a slot that draws nothing and only reports where the bar is. Spaco walks and rests inside that slot.
  Where a screen has no top bar (quiz, reader, sign in ...) the overlay draws nothing and costs nothing; `MascotToast` / `MascotCorner` speak there.
* **Taps.** One tap = a small reaction (a bag of six, shuffled: never the same twice in a row; more than 3 taps in 4 s = only a calm squish, he never
  gets annoying). **Double tap = ask Spaco (opens the assistant).** Long press = a hug. TalkBack: a normal "activate" opens the assistant.
* **Eyes.** They follow the finger anywhere (`Modifier.mascotGaze()` on the root, it only watches and never consumes a touch).
* **Idle.** Looks around often; hops / waves / spins his ring / stretches / dances now and then, all under ONE hard cap: at most one every 20 s (up to 40 s when
  he is tired), at most 12 in ten minutes, never in the first 6 s of a screen, never while he talks. Walks sometimes. Falls asleep after 45 s without a touch
  (yawn, Zzz) and wakes with a stretch on any touch.
* **Mood.** From the facts (streak, today's answers, goal, exam, offline, hour) `SpacoMoodRules` sets his energy (how high he jumps, how fast he breathes) and resting face.
* **Events.** Right / wrong answer, streak kept, goal reached, level up, lesson done, path node done, download done, comeback, streak waiting, exam near,
  offline / online each have a clip. Every 5th right answer in a row is a COMBO dance. Comeback (3+ days away), streak waiting (after 18:00) and exam near (1-7 days) fire once a day.
* **Speech.** The bubble comes out of his mouth: the tail points at the mouth, the words appear one by one and the mouth opens and closes with the letters, a spring pops
  it in and it fades out. Beside him first (so it never covers his face), then below, then above; it flips when there is no room, stays on screen, mirrors in
  right-to-left languages and never covers a control marked with `mascotKeepClear()` or the control the guide explains. The 45 s gap / hourly cap and "no same line twice" still hold.
* **Reduced motion** (phone setting "remove animations"): faces, gaze and tiny blinks only; no jumps, walking, flying, confetti or typing animation; the line appears at once; frame tick 400 ms.
* **Power.** No frame is drawn in the background or when no bar is on screen. While he moves: every frame. While he rests: about 12 per second. Asleep: 6. Hovering for the guide: 30.
  Particles are a fixed pool of 36, nothing is allocated per frame, the animator steps in 1/120 s springs but never catches up after a pause (at most 50 ms).

## The floating guide
When a screen with an unseen step opens (after about a second) Spaco wakes if needed, flies to a free spot beside the control, outlines it with a soft pulse, explains it in one
short sentence from his mouth and waits for **Next / Got it** or **Skip** (or 14 s, then he goes on). At most 3 steps a visit, each step is remembered after it was shown
(`MascotHub.guideSeen`, SharedPreferences `sb_mascot`) so a learner never sees one twice; **Skip** marks the rest of the visit as seen. Then he flies home.
He stops at once and flies home when the screen changes, the keyboard comes up, the assistant sheet opens, "Spaco talks" is off or "remove animations" is on.
**Never over inputs, answer options or the system bars** (`BubbleLayout.guideSpot` and `place` avoid the control itself and everything marked keep-clear).
Wording: kind, no prices, at most 8 words (the test checks it).

**Add a guide step:** 1. put `Modifier.mascotTarget("my.id")` on the control (the 5 tabs are `tab.home`, `tab.learn`, `tab.prep`, `tab.league`, `tab.ask`; the menu button is `menu`).
2. Add `GuideStep("screen.thing", MascotScreen.X, "my.id", "One short sentence.")` to `MascotGuide.steps`. Steps that exist now: Home (menu, Prep, Ask), Learn (Prep), Prep (League), League (Ask).

## Add a line
Open `MascotLines.kt`, add `l("Your line.", MascotFace.HAPPY)` to the pool of the screen (`screenPool`) or event (`eventPool`).
Rules (the test checks them): at most 8 words, kind tone, never blame a low score, none of the words in `MascotLines.BANNED`
(official, board, price, pay ... : no money, no board claims). The same line is never said twice in a row.

## Add a face (expression)
1. Add a name to `MascotFace` (MascotModel.kt). 2. Add a row to `SpacoFaces.table` (eyes, brows, mouth, arms, extras). The test fails until every face has a row.
3. Use it in a line, a clip or `MascotHub.event`. Existing: HAPPY CHEER SLEEPY THINKING SURPRISED SAD WINK TALK LOOK_LEFT LOOK_RIGHT LOOK_USER BLINK WAVE WORRIED
   DETERMINED CONFUSED GIGGLE LOVE YAWN THUMBS DROWSY.

## Add a move (clip)
Write a function in `SpacoClips.kt` with `clip(name, priority, reducedFace) { act { ... }; wait(ms); tween(ms) { u -> ... }; land() }`. Priorities: idle 1 < walk and sleep 2 < the
learner's tap 3 < a reaction to progress 4 < a big celebration 5 (a clip never interrupts a higher one). Add it to `forEvent` or `forIdle` and a test in `SpacoLifeTest`
(every clip must end back at his resting pose). Heights are fractions of his own size; `maxLift` keeps jumps inside the bar.

## Add a screen
1. Add it to `MascotScreen` and give it a pool in `screenPool` (the test fails until every screen has lines).
2. For a navigation route add it to `mascotScreenFor` (MascotRoutes.kt): `AppNav` calls it for every route, so most screens need nothing else.
3. Screens inside a route that change the "kind" of screen (a quiz result, an empty list, an error) call `MascotScreenHint(MascotScreen.QUIZ_RESULT, scorePercent = 70)`.
   Opening `QUIZ_RESULT` also fires LESSON_DONE (a face and a short line over the bar-less screen).

## What the mascot does automatically
* Top-bar screens: the overlay draws him in the slot of `AppTopBar` (see "How he lives").
* Every answer anywhere (quiz, reels, past papers, Prep ...) changes `PlayState`; `MascotBinder` (in `AppNav`) compares old and new and reacts. No call needed from those screens.
* Offline / back online (network callback in `MascotBinder`).
* Screens without the top bar (quiz, reader, downloads, ...): `MascotToast` in `AppNav` shows a small bubble (with the mouth and typewriter) for a few seconds; it lets every tap through.
* Sign in / Sign up: `MascotCorner`. Onboarding: Spaco on each page.

## Helpers other screens can call
* `MascotHub.event(MascotEvent.DOWNLOAD_DONE)` (also NODE_DONE, LESSON_DONE, COMBO, WENT_OFFLINE ...) after something happened that the play state does not show.
  **Path node finished / lesson finished:** call `MascotHub.event(MascotEvent.NODE_DONE)` / `LESSON_DONE` (the learning path screen does not do it yet).
* `MascotMessage("Nothing here yet. Let us start!", face = MascotFace.HAPPY)` for an empty or error state.
* `MascotScreenHint(screen)` as above. `MascotCorner(screen, ...)` for a screen that has no top bar and wants Spaco in a fixed place.
* `Modifier.mascotTarget("id")` (the guide can point at it), `Modifier.mascotKeepClear()` (his bubble and the guide never cover it: put it on answer options,
  text fields and buttons a learner must reach).

## Note for the main session (Prep tab, `ui/prep/*`, quiz result in `ui/play/Quiz*`; not edited by this work)
Prep already gets Spaco from the top bar and lines for `MascotScreen.PREP` (route `prep`). To use the learner's exam date add, where the date is known:
```kotlin
LaunchedEffect(daysLeft, testName) { MascotHub.update { it.copy(examDaysLeft = daysLeft, examName = testName) } }
```
(`daysLeft` = `ExamCountdown.daysLeft(examDay, today)`; the line only appears for 0..365 days, and the "exam near" determined look for 1..7). On the quiz result page call
`MascotScreenHint(MascotScreen.QUIZ_RESULT, scorePercent = percent)`; the lines for it are kind at every score.
For a past-paper / own-set label use `LABEL_PAST_PAPER` and `LABEL_MADE_BY_SPACEBOOK` from `ui/onboarding/OnboardingPages.kt`.

## App icon
Master `docs/design/spacebook-icon.svg` (108 x 108): purple space with stars, Spaco with his orange ring and gold star antenna inside the 66 dp safe zone.
Android: `res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml` (one colour, for themed icons, Android 13+), used by
`res/mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`. Android 7 uses `res/mipmap-*/ic_launcher.png` and `ic_launcher_round.png`. The small notification icon is
`res/drawable/ic_stat_spaco.xml` (white shape, used by both study notifications). Android 12+ shows Spaco on the icon purple at start (`res/values-v31` and `values-night-v31`).
Play Store: `docs/design/spacebook-play-512.png` (512 x 512, no transparency).

## Settings
"Spaco talks" switch: Settings and the drawer (`MascotHub.turnChatter`, SharedPreferences `sb_mascot`). Off = no bubbles and no guide; faces and movement stay.
The theme switch, Search and the profile card are in the drawer (`ui/AppDrawer.kt`), no longer in the top bar.
`domain/mascot/MascotMotion.kt` (the old walker's rules) is no longer used by the UI; it stays only because `MascotRulesTest` still tests it.
