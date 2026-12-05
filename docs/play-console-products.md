# Google Play Console: in-app products to create

The SpaceBook app sells every plan with **Google Play Billing only**. Create these **seven one-time in-app products**
(Play Console > Monetize with Play > Products > In-app products > Create product). Package: `pk.wantuch.spacebook`.

Why one-time ("managed") products and not subscriptions: the server (`app/Domain/Billing/PlayBilling.php`) checks the purchase token,
starts the plan for its own period (12 months / the school session, set in the website admin at `/manage/plans`), acknowledges the
purchase, and the app then **consumes** it (`PlayBilling.kt`) so the same plan can be bought again next session or for another child.
Nothing renews by itself. Do NOT create them as subscriptions: the app queries `ProductType.INAPP`.

| # | Product ID (exact) | Name to show | Plan (server) | Price (PKR) | Period / type |
|---|--------------------|--------------|---------------|-------------|---------------|
| 1 | `spacebook_primary_plan`   | Primary Level (Class 1 to 5)              | `primary`   | 500  | one-time, plan lasts 12 months |
| 2 | `spacebook_middle_plan`    | Middle Level (Class 6 to 8)               | `middle`    | 500  | one-time, plan lasts 12 months |
| 3 | `spacebook_high_plan`      | High Level (Class 9 and 10)               | `high`      | 500  | one-time, plan lasts 12 months |
| 4 | `spacebook_secondary_plan` | Secondary Level (1st and 2nd Year)        | `secondary` | 500  | one-time, plan lasts 12 months |
| 5 | `spacebook_tests_plan`     | Test Prep Plan                            | `tests`     | 1000 | one-time, plan lasts 12 months |
| 6 | `spacebook_ultimate_plan`  | Full Prep Plan (Test Prep + Class 1 to 12) | `ultimate`  | 2200 | one-time, plan lasts 12 months |
| 7 | `spacebook_models_plan`    | Board Model Papers                        | `models`    | 200  | one-time, plan lasts 12 months |

Where the numbers come from (not guessed):

* Product ids: `PlayBilling::PRODUCTS` in the web repo, identical to `PlayBilling.PRODUCTS` in the app.
* Prices: `Plans::defaults()` in `app/Domain/Billing/Plans.php` reads `config('spacebook.plan_prices.<id>', default)`; the defaults are
  500 for the four level packs, 1000 for `tests`, 200 for `models`; `config/spacebook.php` sets `ultimate` = 2200.
  `/manage/plans` (website admin) can override them in the database, so **open it once and confirm the live price before you type it in Play Console**.
* Period: `duration_type` / `duration_months` of the plan row (default 12 months). Play Console has no period for one-time products;
  the length is enforced by the server.

## How to create each product

1. Product ID: copy exactly from the table (it cannot be changed later).
2. Name and description: use the name above; description: the plan's tagline from `/manage/plans`.
3. Price: set the base price in **PKR** (Pakistan). Google converts to other currencies. The app shows Google's own local price on the Buy button.
4. Status: **Active**. (Optional: one-time products with "Buy option" > "Buy" and no pre-order.)
5. The app must be uploaded to a Play track (internal testing is enough) and the testers added under *License testing* before products can be bought.

## Server setup needed once (already coded, not yet configured on production)

* `.env`: `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` (path to the service account key) and `GOOGLE_PLAY_PACKAGE_NAME=pk.wantuch.spacebook`.
* In Play Console > Users and permissions, invite that service account with permission to **view financial data and manage orders**.
* Without these, `api/billing.php?action=play_verify` answers 503 and no plan starts.
* Optional: Real-time developer notifications (refund voids) for `PlayRefunds`.

## What the app shows

* Plans screen: every plan has a **Buy** button with Google's price; states **Connecting**, **Working**, **Pending** (slow payment methods),
  **Purchased**, **error**, and **Restore purchases**. A plan not yet created in Play Console shows "Not available in Google Play yet".
* Every Unlock / See plans / locked-content entry opens this screen. "Ask a parent" shares a plain message with no payment details.
