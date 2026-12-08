# Project Cecily — Open Source LDR Utility Hub

Project Cecily is an Android-native utility platform engineered to streamline logistics, travel telemetry, and emotional connection for long-distance relationship (LDR) couples.

---

## Developer Setup & API Key Configuration

Follow these steps to configure your local development environment:

### 1. Prerequisites
- Android Studio (Jellyfish / Ladybug / 2025.3+)
- JDK 17 (Temurin / JetBrains Runtime)
- Android SDK API Level 35 (Min SDK: 26)

---

### 2. Configure API Keys (`local.properties`)
The source code contains zero hardcoded API keys. To run the application on your device or emulator:

1. Copy `local.properties.example` to `local.properties` in the project root directory:
   ```bash
   cp local.properties.example local.properties
   ```
2. Open `local.properties` and supply your API keys:
   ```properties
   sdk.dir=C\:\\Users\\YOUR_NAME\\AppData\\Local\\Android\\Sdk

   # AviationStack Telemetry (Obtain free key at https://aviationstack.com/)
   aviationstack.key1=YOUR_AVIATIONSTACK_KEY_1
   aviationstack.key2=YOUR_AVIATIONSTACK_KEY_2

   # Stripe Test Keys (Obtain free test keys at https://stripe.com/)
   stripe.publishable.key=YOUR_STRIPE_PUBLISHABLE_KEY
   stripe.secret.key=YOUR_STRIPE_SECRET_KEY
   ```

---

### 3. Configure Firebase (`google-services.json`)
Firebase configuration keys are not stored in Java source code or version control.

1. Create a project in the Firebase Console (https://console.firebase.google.com/).
2. Enable Firebase Authentication (Phone / Anonymous) and Firebase Realtime Database.
3. Download your project's `google-services.json` file.
4. Place `google-services.json` in the `app/` directory (refer to `app/google-services.json.example`).

---

### 4. Build & Run
Open the project in Android Studio, synchronize Gradle, and execute:

```bash
# Command line build
./gradlew assembleDebug
```

---

## License
This project is open-source under the MIT License.
