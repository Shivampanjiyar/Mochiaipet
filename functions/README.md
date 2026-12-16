# Mochi AI chat setup

1. Create a Firebase project and register an Android app with package name `com.mochi.pet`.
2. Download its `google-services.json` into `app/`. The Android build enables the Google Services plugin when this file is present.
3. In Firebase Console, register the Android app with App Check and configure the Play Integrity provider. Deploy the app with its registered signing certificate.
4. Install the Firebase CLI, sign in, and select your Firebase project with `firebase use --add`.
5. From the repository root, set the Gemini API key as a server-side secret and deploy the callable function:

   ```sh
   firebase functions:secrets:set GEMINI_API_KEY
   firebase deploy --only functions:mochiChat
   ```

The app calls `mochiChat` in `us-central1`. App Check is enforced by the function, and the Gemini key is read only by the server; never put it in the Android app or commit it to the repository.
