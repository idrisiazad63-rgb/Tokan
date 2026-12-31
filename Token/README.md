# SmartToken 360 (Android + Web PWA)

**Book Your Turn. Skip The Line. Save Your Time.**

SmartToken 360 is now structured for **both Android and Web** sharing the exact same **Cloud Firestore** database (`ai-studio-android-smarttok-9409ecd9-aae7-4c16-a7ad-2ae1fd7daf28`) and security rules (`firestore.rules`):

- **Android App (`/app`)**: Native Kotlin + Jetpack Compose + Material 3 app with Google Sign-In via Credential Manager, adaptive Phone/Tablet/ChromeOS layout (`NavigationBar` + `NavigationRail`), real-time queue sync, QR check-in, native PDF receipts (`PrintManager`), bilingual English/Hindi `TextToSpeech`, dark mode, elderly large-text mode, and custom adaptive launcher icon.
- **Web PWA (`/web`)**: React + TypeScript + Vite Progressive Web App (`manifest.json` + `sw.js`) connecting to the same Firestore database with Customer, Business Owner, and Super Admin dashboards, live `onSnapshot` queues, QR check-in SVG, browser PDF printing, Web Speech API announcements, WhatsApp sharing, Hindi/English switch, dark mode, and elderly mode.

## Running the Android App
This AI Studio workspace builds and previews the native Android app directly via the streaming emulator.

## Running the Web Companion (`/web`)
1. Open Firebase Console for project `gen-lang-client-0525468890` → **Project Settings** → **Add Web App** (and ensure Google Sign-In is enabled).
2. Copy `web/.env.example` to `web/.env` and fill in your Firebase Web config values.
3. Run locally:
   ```bash
   cd web
   npm install
   npm run dev
   ```
4. Build for production hosting (Firebase Hosting / Vercel / Netlify):
   ```bash
   cd web
   npm run build
   ```

## Security & Notes
- Super Admin access is enforced by `firestore.rules` for the verified email `abdulraman78dln@gmail.com`.
- Wait times shown in both Android and Web are live **estimates**, not guarantees.
- Payment selection supports **Pay at Counter** and clearly labeled **Demo UPI Mode** (no live payment gateway is charged).
- Firestore rules test suite:
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
