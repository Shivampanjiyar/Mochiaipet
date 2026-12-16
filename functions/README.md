# Mochi AI chat setup

The Android app calls the `mochiChat` Firebase callable function in `us-central1`. The Gemini API key is stored by Firebase Functions as the `GEMINI_API_KEY` secret; never put it in the Android app, a GitHub Actions secret, or the repository.

## One-time setup from Android

1. In Firebase Console, confirm that the Android app package is `com.mochi.pet` and that the config is at `app/google-services.json`.
2. Before deploying, check the current Firebase Functions pricing and billing requirements. Deployment may require the Blaze plan and can incur charges. Do not enable billing unless you approve the potential cost.
3. Open Google Cloud Console in your browser and start Cloud Shell. From there, clone this repository, install the Firebase CLI, sign in, and select your project:

   ```sh
   git clone https://github.com/Shivampanjiyar/Mochiaipet.git
   cd Mochiaipet
   npm install --global firebase-tools
   firebase login --no-localhost
   firebase use --add
   ```

4. Still in Cloud Shell, create the Firebase-managed secret. Enter your Gemini key only at the CLI prompt:

   ```sh
   firebase functions:secrets:set GEMINI_API_KEY
   ```

   This stores the key in Firebase Secret Manager, not in the repository.
5. In GitHub repository settings, add a dedicated Firebase deployment service-account JSON as an Actions secret named `FIREBASE_SERVICE_ACCOUNT`. Grant that account only the permissions needed to deploy Cloud Functions and access Secret Manager. Never commit the service-account JSON.
6. On GitHub, open **Actions → Deploy Mochi Cloud Function → Run workflow**. Enter the Firebase project ID and run it. The workflow deploys only `mochiChat`.

The manual workflow requires the `FIREBASE_SERVICE_ACCOUNT` Actions secret and an existing `GEMINI_API_KEY` Firebase secret. It does not ask for or handle the Gemini key.

App Check is disabled to keep setup simple, so anyone who discovers the callable endpoint could use your Gemini quota. Keep an eye on usage and billing; enable App Check or authentication before distributing the app broadly.
