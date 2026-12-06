# Set up ÉireTogether

These instructions cover a fresh checkout on Windows. If you already built the app with your Firebase project, keep your current configuration and go straight to **4. Set up two test accounts**.

## 1. Open the Android project

1. In PowerShell, clone the repository.

   ```powershell
   git clone https://github.com/BernardUzo0/EireTogether.git
   cd EireTogether
   ```

2. In Android Studio, choose **Open** and select the folder containing `settings.gradle.kts` and `gradlew.bat`.
3. Let Gradle sync. The repository requests **Android SDK Platform 37** and **Java 25 for the Gradle daemon**. If prompted for the SDK, install Android SDK Platform 37 in **SDK Manager**. If Java provisioning fails, install JDK 25 and make it available to Gradle. The minimum device version is **Android 8.0 (API 26)**.

## 2. Connect your Firebase project

1. In the [Firebase console](https://console.firebase.google.com/), create or select the project you intend to use. Under **Project settings → General → Your apps**, register an Android app with the package name `com.example.eiretogether`. If it is already registered, select that app.
2. Download its `google-services.json` and place it at `app/google-services.json`, beside `app/build.gradle.kts`. The app module’s Git ignore file excludes this local configuration. The required plugins and dependencies are already declared.
3. In **Authentication → Sign-in method**, enable **Email/Password** and save.
4. In **Realtime Database**, create a database if needed. For a new project, start in **Locked mode**. Copy the full database URL shown on the **Data** tab.
5. In `app/src/main/res/values/strings.xml`, change the value of `database_url` to the URL you just copied. The repository ships with the original project’s URL. Your URL and Android configuration file must refer to the same Firebase project.
6. In **Realtime Database → Rules**, paste the contents of the repository’s [database.rules.json](database.rules.json) and click **Publish** in your project. This defines access to accounts, listings, subscriptions, surveys and responses. You will create a listing through the app in step 5.

Firebase documentation: [Register an Android app](https://firebase.google.com/docs/android/setup), [enable email/password accounts](https://firebase.google.com/docs/auth/android/password-auth), and [create a Realtime Database](https://firebase.google.com/docs/database/android/start).

## 3. Build and launch

1. In the Android Studio terminal, run the following command from the project root.

   ```powershell
   .\gradlew.bat assembleDebug
   ```

   A successful build writes `app/build/outputs/apk/debug/app-debug.apk`.

2. Connect an Android phone with **Developer options → USB debugging** enabled. Unlock it and accept the debugging prompt. An emulator running API 26 or higher is also suitable.
3. Select the device and the **app** configuration in Android Studio, then click **Run**. Use an internet connection for Firebase and map tiles. [Android device setup](https://developer.android.com/studio/run/device)

## 4. Set up two test accounts

1. Register a resident account in the app and reach the home screen. Log out.
2. Register a second account for the administrator and reach the home screen once. This creates its profile under `users/{uid}`. Log out of the app.
3. In **Firebase Console → Authentication → Users**, find the second account by email and copy its UID.
4. In **Realtime Database → Data → users**, find that exact UID. Change only its `role` value from the string `user` to the string `admin` and save.
5. Sign back in with that second account. The administrator dashboard should open. Keep the resident account as `user` for the subscriber tests.

## 5. Try one complete example

1. **Publish.** As the administrator, open **Add Event or Service**. For a Dublin 8 example, enter *Demo Repair Café*, select **Event** and **Sustainability & Makers**, and add a short description. Use a future date with start and end times in 24-hour Dublin local time, in the format `yyyy-MM-dd HH:mm`. Set the end later than the start and choose **none** for recurrence.
2. **Locate it.** For the sample venue, use *Richmond Barracks Community Hall*, *Off Bulfin Road, Inchicore*, *Dublin 8*, latitude `53.3396` and longitude `-6.3168`. Enter a test organisation ID, name and contact email, a positive capacity and the free/paid status. Tap **Publish Event**.
3. **Compose the survey.** Go back to **Manage Surveys**, select the listing, enter three questions and tap **Publish Survey**. For example, ask about the venue, the activity and one suggested improvement.
4. **Discover.** Log in as the resident. Find the listing in search, on the calendar’s chosen date, and on the map by tapping its marker and information window. Under **Near me**, allow location access and choose a radius that includes the venue. If the phone is outside 50 km, use a test listing near the phone or set the emulator’s location near the sample venue.
5. **Subscribe and set a reminder.** Subscribe from the listing details, verify it in **My Subscriptions**, and choose **Remind me 30 minutes before** from the reminder options. On Android 13 or later, grant notification permission when prompted, then set the reminder again. For a short test, choose a start time within the next 30 minutes when creating the listing. The app requests delivery as soon as possible in that case, and Android controls the actual delivery time.
6. **Complete the feedback loop.** Open the listing’s feedback survey as the subscriber, answer all three questions and submit. Log back in as the administrator, open **Manage Surveys**, select that listing and check the responses. Use **Refresh** if the screen was already open.
7. **Check the layout.** Select the listing from the home screen in portrait, then rotate to landscape. Check that the selected details appear beside the list.

## Common setup problems

| Symptom | What to check |
|---|---|
| Build reports a missing Google services file | Confirm the filename is exactly `google-services.json` and its path is `app/google-services.json`. |
| Registration or sign-in fails | Check that Email/Password is enabled in the Firebase project associated with the Android configuration file. |
| A signed-in user receives “permission denied” | Check the database URL, the published Realtime Database rules, the account UID and the role or subscription needed for that action. |
| The list or calendar is empty | Publish a listing in your configured database, clear any search filters, and select the listing’s original start date on the calendar. |