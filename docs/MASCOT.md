# Spaco, the SpaceBook mascot

Spaco is a vector cartoon (Canvas, no image files). Approved design: `docs/design/mascot-onboarding.html`.

## Where things are
| What | File |
|---|---|
| Faces, screens, events, the facts the mascot knows | `domain/mascot/MascotModel.kt` |
| **What Spaco says** (pure, tested) | `domain/mascot/MascotLines.kt` |
| How often it may talk (45 s gap, 30 per hour, off switch) | `domain/mascot/MascotPacing.kt` |
| Where it walks and rests, reduced motion | `domain/mascot/MascotMotion.kt` |
| Play-state change -> events (right answer, streak, goal, level up) | `domain/mascot/MascotEvents.kt` |
| The drawing and the face table (`look()`) | `ui/mascot/Spaco.kt` |
| State, clock, history, "chatter" setting | `ui/mascot/MascotHub.kt` |
| Walker (top bar), Corner, Toast, Message, Binder | `ui/mascot/MascotUi.kt` |
| Route -> mascot screen | `ui/mascot/MascotRoutes.kt` |
| First-run tour | `ui/onboarding/` (pages in `OnboardingPages.kt`) |
| Tests | `MascotRulesTest.kt` (rules, tour, routes) |

## Add a line
Open `MascotLines.kt`, add `l("Your line.", MascotFace.HAPPY)` to the pool of the screen (`screenPool`) or event (`eventPool`).
Rules (the test checks them): at most 60 characters, kind tone, never blame a low score, none of the words in `MascotLines.BANNED`
(official, board, price, pay ... : no money, no board claims). The same line is never said twice in a row.

## Add a face (expression)
1. Add a name to `MascotFace` (MascotModel.kt). 2. Add a row to `look()` in `Spaco.kt` (eyes, pupils, brows, mouth, arms).
3. Use it in a line or `MascotHub.event`. Existing: HAPPY CHEER SLEEPY THINKING SURPRISED SAD WINK TALK LOOK_LEFT LOOK_RIGHT LOOK_USER BLINK WAVE WORRIED.

## Add a screen
1. Add it to `MascotScreen` and give it a pool in `screenPool` (the test fails until every screen has lines).
2. For a navigation route add it to `mascotScreenFor` (MascotRoutes.kt): `AppNav` calls it for every route, so most screens need nothing else.
3. Screens inside a route that change the "kind" of screen (a quiz result, an empty list, an error) call `MascotScreenHint(MascotScreen.QUIZ_RESULT, scorePercent = 70)`.

## What the mascot does automatically
* Top-bar screens: `AppTopBar` = menu button + `MascotWalker` (walks, rests, blinks, looks around; stops in the background; never walks with "remove animations"; only Spaco itself takes taps and opens the assistant).
* Every answer anywhere (quiz, reels, past papers, Prep ...) changes `PlayState`; `MascotBinder` (in `AppNav`) compares old and new and reacts: right / wrong answer, streak kept, goal reached, level up. No call needed from those screens.
* Offline / back online (network callback in `MascotBinder`).
* Screens without the top bar (quiz, reader, downloads, ...): `MascotToast` in `AppNav` shows a small bubble at the top for a few seconds; it lets every tap through.
* Sign in / Sign up: `MascotCorner` replaces the old picture. Onboarding: Spaco on each page.

## Helpers other screens can call
* `MascotHub.event(MascotEvent.DOWNLOAD_DONE)` (also WENT_OFFLINE, BACK_ONLINE ...) after something happened that the play state does not show.
* `MascotMessage("Nothing here yet. Let us start!", face = MascotFace.HAPPY)` for an empty or error state.
* `MascotScreenHint(screen)` as above. `MascotCorner(screen, ...)` for a screen that has no top bar and wants Spaco in a fixed place.

## Note for the main session (Prep tab, `ui/prep/*`, quiz result in `ui/play/Quiz*`; not edited by this work)
Prep already gets Spaco from the top bar and lines for `MascotScreen.PREP` (route `prep`). To use the learner's exam date add, where the date is known:
```kotlin
LaunchedEffect(daysLeft, testName) { MascotHub.update { it.copy(examDaysLeft = daysLeft, examName = testName) } }
```
(`daysLeft` = `ExamCountdown.daysLeft(examDay, today)`; the line only appears for 0..365 days). On the quiz result page call
`MascotScreenHint(MascotScreen.QUIZ_RESULT, scorePercent = percent)`; the lines for it are kind at every score.
For a past-paper / own-set label use `LABEL_PAST_PAPER` and `LABEL_MADE_BY_SPACEBOOK` from `ui/onboarding/OnboardingPages.kt`.

## Settings
"Spaco talks" switch: Settings and the drawer (`MascotHub.setChatter`, SharedPreferences `sb_mascot`). Off = no bubbles; faces still move.
The theme switch, Search and the profile card are in the drawer (`ui/AppDrawer.kt`), no longer in the top bar.
