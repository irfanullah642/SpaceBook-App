# SpaceBook 2.0: phone test of 2026-12-02 (Samsung A02, USB) and what was done

Tested by hand on the phone: Home, Learn path, a chapter, the quiz and its result, the streak page, the Tests list, a test's dashboard, Plans, League,
the menu, Ask AI.

## Fixed after this test
* Quiz result "Back to Home" went back to Learn: it now goes Home.
* The menu opened where it was left: it now opens at the top.
* The test clock ran while the questions were loading or failed to load: it now waits.
* The test dashboard's streak and "today" said 0 while Home said 1 and 5/10: it now uses the one progress engine.
* The test path card was far down the dashboard: it is now first, and carries the exam-date countdown (so a date can be set before any test is done).
* "Daily quests": "Answer N questions" and "Finish 1 lesson" are now a tap away.
* A lesson counted at the first tap on a book: it now counts after 20 seconds in the book.
* The unlock dialog said "You have finished the free chapters" to learners who had not: reworded.
* Home's Continue never knew the class of a learner without an account: the Learn tab now remembers the chosen class.
* Made-up "Success stories" (labelled "Sample story", with invented names and places, one mentioning Easypaisa) are no longer shown in the app: Google Play does not
  allow made-up testimonials. They return when real, agreed stories replace the examples (`HubScreen.kt`, `STORIES`).
* "No internet" was shown when SpaceBook's server did not answer: now says SpaceBook cannot be reached.

## Found, not changed (decide)
* **spacebook.pk did not answer at test time** (DNS gave 192.169.89.90, no HTTP reply from the PC or the phone). Plans, Class Wise tests and Ask AI need it. Check the hosting.
* Content: some Class 1 English MCQs have more than one fitting answer ("Saad's ___ tells him a bedtime story": Mother and Granny). Read the bank and fix them.
* Class Wise tests download their file the first time they are opened (not offline from the start).
* A guest sees only "Sign in" on the League tab.
* On a phone whose Android theme is light while the app is dark, a light splash shows for a moment before the first screen.
* The Ask AI sheet's footer line is partly under the system navigation bar.
* The home-screen widget and the exam-date picker were built but not seen on the phone in this pass.
