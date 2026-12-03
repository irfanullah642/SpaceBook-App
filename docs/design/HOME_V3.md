# Home v3 (the Home tab, SpaceBook 2.0)

Approved by Irfan from `docs/design/home-v3-mock.html`. Code: `ui/home/HomeV3.kt` (drawing), `domain/model/HomePlan.kt` (rules, tested by
`HomePlanTest`), `HomeViewModel` (league, mistake counts, last read book). `HubScreen` now only calls `HomeV3`; `HubContent` (the old hub) stays
only because `HubScreenshotTest` draws it, remove both together later. Success-story cards are gone for good.

Order: stats strip (streak, XP and level, goal ring, coins) · guide (mascot, greeting, one big button) · quests · this week · exam countdown ·
league · mistakes + quick quiz · words · Prep + class books · continue reading · papers (labels "Past paper" / "Made by SpaceBook" kept apart).

Differences from the mock (the data does not exist, so nothing is made up):
- Words card shows counts (today / week / all), not word chips: the app keeps no local word list, the Word Bank is the website's.
- The chest opens after today's answers goal (its text says "A gift is waiting for you"), not "after 3 quests", so a guest can always open it.
- The week row marks learned days with a flame; no ice-cube for freeze days (the week data has no freeze state).
- Exam card appears only when the learner set a date (Prep tab has the Change / Clear). With a started test and no date, Home shows the
  one-line "Is your PST date fixed? Set exam date".

The character is drawn in one place, `HomeMascot()` in HomeV3.kt (today the old `Mascot`); swap it there when `docs/MASCOT.md` is ready.
AppNav: only `HubActions(...)` got six new lines (openLeague, openSignIn, openPrep, openOffline, openQuiz, openReader).
