# Google Play launch checklist for SpaceBook 2.0

What the code already does, what was added for 2.0, and what only a person can do in the Play Console. Facts about Google's rules were checked
against Google's own help pages on 2026-12-02; check them again on the day you submit, because policies change.

## 1. Payments (Payments policy)
Rule: an app on Google Play must use Google Play Billing for digital content and features bought inside the app, and must not send people to
another way to pay (no button, link, webview, message or store-listing text). Physical goods and services are different, but lessons and plans are digital.

In the app:
* The only way to buy is `billing/PlayBilling.kt` (one-time products, checked on the server by `play_verify`). `PlansScreen` shows no other method.
* The server sends no Easypaisa or other payment details to the app (`PlayBillingTest::test_app_plans_payload_has_no_other_payment_details`).
  Note: that test needs `SB_PAY_NUMBER` set in the server's `.env`; with it empty the test fails on its own wording, not on the app.
* 2.0 added: the unlock dialog and "Ask a parent" carry no link and no price; payment happens only in the app, behind `ParentalGate` and Google's approval.
* Refunds: `php artisan play:refunds` (hourly) reads Google's voided purchases and takes the plan back (`app/Domain/Billing/PlayRefunds.php`).
  Google needs the service account to have access to "View financial data" and "Manage orders" for the voided purchases API.
* Prices shown must be the ones Google returns for the product (`ProductDetails`), never a typed number.

By hand:
* Create the one-time products with the ids in `PlayBilling.kt` (`spacebook_primary_plan` ... `spacebook_models_plan`) and set their prices.
* In the store listing, the description and the screenshots must not mention Easypaisa, JazzCash, a bank, vouchers or paying on the website.
* The website may keep its own sales. The app must not mention or link to them. A plan bought there works in the app after sign-in; whether
  Google accepts that is its decision, so do not depend on it. Google Play carrier billing in Pakistan was suspended in December 2022 (check today);
  without it a buyer needs a card, which is why "Ask a parent" is part of the app.
* Play promo codes may be used for giveaways. Do not sell them.

## 2. Children (Families policy)
The app's audience includes children, so declare it and follow the Families rules.
* No ad SDK. The advertising-ID permissions are removed in `AndroidManifest.xml`.
* Firebase Analytics is the only analytics SDK; list it in the Data safety form with what it collects.
* In the Console: App content, Target audience: include the age groups the app serves (including under 13) and answer the Families questions.
* Purchases by children: Google asks for a parent's approval when a family has purchase approvals on. `ParentalGate` is the app's own extra step.
* "Earn with SpaceBook" pays real money: 2.0 asks for "18 or older" before it opens (`ui/affiliate/EarnGate.kt`).
* No chat anywhere. The league shows made-up nicknames only (server `App\Domain\League\League`).

## 3. User content (posts and comments)
* Report and block are in the comment menus (`ui/feed/CommentsSheet.kt`, `ComposerSheet.kt`).
* 2.0 added the rules acceptance before the first post or comment (`ui/feed/UgcTerms.kt`).
* Someone has to act on reports in good time; set up who and how (admin pages already list feed reports).

## 4. Account and data
* In-app deletion: Me > Delete account (`ui/me/MeScreens.kt`). The web page for the Console's "delete account URL" is `https://spacebook.pk/delete-account`.
* Privacy policy URL: `https://spacebook.pk/privacy`. Terms: `https://spacebook.pk/terms`.
* Data safety form: account details (name, WhatsApp number or email), study progress, device identifier, analytics. Say what is sent to the server (the learner's
  progress item `play`, saved items, events) and that all of it is deleted with the account.
* **Downloaded papers and books stay inside the app** (Menu > Downloads, `ui/downloads`). A downloaded paper (past paper, model / Paper Studio paper, class or
  subject test paper) or chapter PDF is written ONLY to the app's private storage (`filesDir/private-downloads`), encrypted with the same vault as the offline
  books (`data/downloads/PrivateFileStoreImpl.kt`, `data/offline/Vault.kt`). The app never writes them to shared storage (no MediaStore, no Downloads folder,
  no Files app entry, no gallery), has no storage permission, and has no FileProvider path for them (`res/xml/file_paths.xml` lists only the data export and bug-report
  folders). They open only in the app's own viewer (PdfRenderer) with no Open with / Share / export. Android's print dialog is not used (its built-in
  "Save as PDF" would write a public file), so there is no Print button: "Print" in the paper maker is a private download. `allowBackup` is false, so the files
  are not in cloud backups; deleting the app, or Delete in Menu > Downloads, removes them. Data safety: these files are not collected or shared; they never leave the phone.

## 5. Technical
* `targetSdk` is 36 (the August 2026 rule asks for 36). Check again at release time.
* Notifications: the permission is asked after the first finished quiz (when the learner agrees to a daily reminder), not at launch. Reminders use WorkManager (inexact), no exact alarms.
* No `REQUEST_INSTALL_PACKAGES`, no self-update code. If an APK channel continues, its update prompt must live in a separate build flavor (not in the Play build).
* Sign with Play App Signing. An APK signed with another key cannot update a Play install.

## 6. Release path
* A personal developer account created after 13 November 2023 must run a closed test with at least 12 testers for 14 days in a row before it can ask for
  production access. An organization account is exempt.
* Use the closed test to try 2.0 on real phones, including a low-memory one (the test phone is a Samsung A02, 2 GB).
* Order: internal test, closed test, production access request, staged rollout (10 percent, then 50, then 100).
* Server before app: deploy the server branch first (league table migration, `item` kind `play`, `/api/v2/app-config.php`, `/api/v2/league.php`, `play:refunds` schedule), then publish the app.

## 7. Test content: real past papers and our own questions
Tests Preps hold two kinds of questions, and both must be handled with care:
* **Real past papers** (a board or test body, a date): shown as "Past paper" with the board and date, and downloaded as "<Board> Past Paper".
* **SpaceBook's own questions** (class MCQs, model tests made from the books and written by us): shown as "Class N", never presented as an official paper.

Rules:
* Never write or show "official", and never use a board's or test body's logo, name or picture in a way that suggests it endorses the app (Google Play's impersonation and
  intellectual-property policies). Say "practice based on past papers". Keep a record of the permission or licence for each source (textbook board books, past papers).
* A wrong answer key in a past paper hurts trust. Every question has the app's "Report a problem" route; someone must read those reports and correct the bank.
* Both kinds count the same for XP, the streak, the daily goal and the readiness score (all modes feed the one progress engine). Repeating the same
  question in one run does not pay twice (`PastPrepViewModel.log`), and XP stops after the daily answer limit (`ANSWER_XP_CAP`, tuned on the server).
* Keep past papers, class tests and mock tests separate in the lists and in the plan, so a learner always knows what they are practising.
