# SpendPop

After you pay with Google Pay, a popup asks "Add this to your tracker?" with a category picker. Saved payments show up in the app's dashboard (monthly total, category bars, full list).

## Build and install
1. Install Android Studio and open the `SpendPop` folder.
2. Let Gradle sync, plug in your Android phone (USB debugging on), press Run.
3. (Or Build > Build APK, copy the APK to your phone and install it.)

## First-time setup on the phone
1. Open SpendPop and tap **Open settings** on the yellow card, then turn on SpendPop under Notification access.
   If Android blocks it ("Restricted setting"): phone Settings > Apps > SpendPop > ⋮ menu > Allow restricted settings, then retry.
2. Back in the app, tap **Allow** on the second card and enable "Display over other apps". This makes the popup appear instantly. Without it you get a heads-up notification you tap instead.
3. Make a Google Pay payment to test.

## How it works
- `GPayListener.kt` reads Google Pay's notification ("Paid ₹250 to Swiggy"), pulls out the amount and payee.
- `PopupActivity.kt` is the bottom popup with categories.
- `Db.kt` stores payments locally on your phone (SQLite). Nothing leaves the device.
- `MainActivity.kt` is the dashboard, plus a "+" button to add one by hand.

## Notes
- Edit the category list at the top of `Db.kt`.
- If GPay changes its notification wording and a payment isn't detected, adjust the checks and regexes in `GPayListener.kt`.
- Android only. iPhones don't allow apps to read other apps' notifications.
