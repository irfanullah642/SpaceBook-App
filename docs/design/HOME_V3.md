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

## Home v4 (simplified, replaces the order above)
Approved by Irfan from `docs/design/home-v4-simple-mock.html` because v3 had too many cards and words. First screen: three numbers (streak, XP,
today's goal ring, 72dp) · one short line + ONE big button · three quests (`10 questions`, `1 lesson`, `Chest`) · a closed "More" row.
- The big button is chosen by `homeCta` (domain/model/HomePlan.kt): chest when the goal is reached and the chest is closed; Prep when the
  learner's test is 30 days away or less; else the book where they stopped ("English · Unit 4", opens the reader at that page); else the class.
- "More" holds the test countdown (or "set exam date"), League (rank, or "Sign in" for a guest), Mistakes, Quick quiz, Words, This week,
  Past papers (chip "Past paper"), Practice papers (chip "Made by SpaceBook"), Saved offline. Closed, it hints the two most useful things.
- No mascot on Home (Spaco lives in the top bar); the Home `HomeMascot` and the week/words/tiles/continue-reading cards are gone. The words
  quest moved into "More". 16dp of space above the numbers so they do not touch the status bar.
