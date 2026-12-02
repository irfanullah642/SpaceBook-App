# SpaceBook 2.0: engagement, paid access and Play Store launch

Status: approved by Irfan (2026-12-02). Designs: the 21 screens shown in the planning session (Home, Learn path, question flow, feedback,
lesson complete, streak and goal, league, readiness, plans, Papers, onboarding, reader, test tracks, word of the day, jobs, ask a parent).
Branch: `app/v2-engagement`. The app is not on Google Play yet, so 2.0 ships as one release.

## What we found in the code (it shapes the work)
* **Three separate progress sources.** XP, level, streak, chest and mission live in `PlayState` (local DataStore, fed only by Quiz, Reels and the
  Reader). The study stats (`todayQuestions`, `streak`, the Home goal ring) come from the website's JS (`tuition_hub_study_stats`, read by
  `prep_summary.js`). Test Prep attempts go to Room (`tp_question_attempts`). Nothing joins them, so a learner has two different streaks.
  Work package 0 makes `PlayState` the one source and feeds it from the other two.
* **Nothing leaves the phone.** `PlayState` is not on the server, so a new phone loses the streak. Sync is part of WP0.
* **Play Billing is already the only in-app payment** (`billing/PlayBilling.kt`, server check `play_verify`, `ParentalGate` before buying).
  Products are one-time and consumed after the server confirms: no auto-renewal. Prices from the server config: class pack 500, Test Prep 1000,
  Full Prep 2200, Model papers 200 (PKR). The UI must show Google's own formatted price.
* **Gap: refunds.** No handling of Google refunds (voided purchases / RTDN) was found on the server, so a refunded plan stays active.
* targetSdk is 36 (meets the Aug 2026 rule). Ad-ID permissions are already removed (children's audience).

## Play Store rules that bind the design
1. No payment method other than Google Play inside the app, its listing, a webview, a button, a link or a message. No JazzCash, Easypaisa,
   bank, voucher or "pay on our website" wording anywhere in the app or the Play listing.
2. "Ask a parent" sends a WhatsApp message with progress and no payment link. The parent buys inside the app, behind `ParentalGate`.
3. Audience includes children: declare it, keep ad SDKs out, disclose SDK data, keep the Ad-ID permissions removed.
4. User content (feed comments, league nicknames): report and block in the app, terms accepted before posting, moderation of nicknames.
5. Account deletion in the app and on the web. Data safety form and privacy policy match the app.
6. A personal developer account needs a closed test (12 testers, 14 days in a row) before production access; an organization account does not.
7. Study reminders use inexact scheduling and ask for the notification permission after the first lesson, not at launch.
8. "Earn with SpaceBook" (affiliate) is for adults only. No chat features (a 2026 Families rule targets anonymous chat for children).

## Decisions taken by default (change them any time)
* Feed stays, as a tab inside Home (less to rebuild); the league is its own tab.
* Card-less students: the plan does not depend on buying outside the app. The website keeps its own sales, with no mention in the Play build.
* Affiliate: 18+ only.

## Work packages (order and rough effort)
Effort is one developer plus Claude, with a phone review after each package. These are first estimates, to be corrected after WP0.

| WP | What | Depends on | Rough effort |
|---|---|---|---|
| 0a | `PlayState` v2: daily goal 5/10/20, streak freeze (done, tested) | none | done |
| 0b | One progress engine: Test Prep attempts and the website study pages feed `PlayState` | 0a | 4 to 6 days |
| 0c | Sync of `PlayState` to the account (server endpoint, offline queue, merge rule) | 0a | 4 to 6 days (server in parallel) |
| 0d | Server-side tuning (goals, XP, notification limits) and an update check | none | 2 to 3 days |
| 1 | New navigation (Home, Learn, Tests, League, Ask AI), Home, Learn path | 0b | 7 to 10 days |
| 2 | Mini lesson, answer feedback, lesson complete, mistakes queue | 1 | 7 to 10 days |
| 3 | Habit: goal chooser, freeze UI, quests, reminders, home widget | 0b, 2 | 6 to 9 days |
| 4 | Mastery per chapter, readiness score, progress report | 2 | 7 to 10 days |
| 5 | Weekly league (server), share cards, parent report | 0c | 8 to 12 days |
| 6 | Reader XP, Test tracks and past papers, word of the day, jobs match | 1, 2 | 8 to 12 days |
| 7 | Plans screen, unlock cards, ask a parent, Papers preview, Google refund handling | 1 | 7 to 10 days |
| 8 | Compliance, QA on low-end phones, store listing, 14-day closed test | all | 5 to 7 days plus 14 days of waiting |

Server work in WP0c, 5 and 7 can run in parallel with the app work. Rough total: 11 to 16 weeks of calendar time.

## Definition of done for every package
Unit tests for the rules, built and installed on the phone and checked in the dark and the light look, no new Play Store rule broken,
committed on the branch.
