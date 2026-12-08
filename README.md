# 💖 Project Cecily — Open Source LDR Utility Hub

**Project Cecily** is an Android-native utility platform engineered to streamline logistics, travel telemetry, and emotional connection for long-distance relationship (LDR) couples.

---

## 🛠️ Developer Setup & API Key Instructions

If you are cloning or downloading this repository to explore or contribute, follow these quick steps to set up your environment:

### 1. Prerequisites
- **Android Studio** (Jellyfish / Ladybug / 2025.3+)
- **JDK 17** (Temurin / JetBrains Runtime)
- **Android SDK** API Level 35 (Min SDK: 26)

---

### 2. Configure API Keys (`local.properties`)
The source code contains **zero hardcoded API keys**. To run the application on your device or emulator:

1. Copy `local.properties.example` to `local.properties` in the root folder:
   ```bash
   cp local.properties.example local.properties
   ```
2. Open `local.properties` and supply your API keys:
   ```properties
   sdk.dir=C\:\\Users\\YOUR_NAME\\AppData\\Local\\Android\\Sdk

   # AviationStack Telemetry (Get free key at https://aviationstack.com/)
   aviationstack.key1=YOUR_AVIATIONSTACK_KEY_1
   aviationstack.key2=YOUR_AVIATIONSTACK_KEY_2

   # Stripe Test Keys (Get free test keys at https://stripe.com/)
   stripe.publishable.key=YOUR_STRIPE_PUBLISHABLE_KEY
   stripe.secret.key=YOUR_STRIPE_SECRET_KEY
   ```

---

### 3. Configure Firebase (`google-services.json`)
1. Create a free project in the [Firebase Console](https://console.firebase.google.com/).
2. Enable **Firebase Authentication** (Anonymous / Phone Auth) and **Firebase Realtime Database**.
3. Download your project's `google-services.json` file.
4. Place `google-services.json` in the `app/` directory (refer to `app/google-services.json.example`).

---

### 4. Build & Run
Open the project in **Android Studio**, synchronize Gradle, and run on a connected physical device or Android Emulator (`Shift + F10`).

```bash
# Command line build
./gradlew assembleDebug
```

---

## 🌟 Key Features Built-In
- **Real-Time Flight Telemetry**: Flight number tracking, AviationStack API integration, and OSMDroid curved map trajectory simulation.
- **Global Airport Resolver**: 1,250+ airport database parsed directly from IATA specifications (`AirportResolver.java`).
- **Surprise-Preserving Wishlist**: Post-purchase privacy shielding for secret gift coordination.
- **Consensus Swiper**: Tinder-style 2-column decision engine for date ideas, food choices, and activities.
- **Native AppWidgets**: 3 home-screen desktop widgets for quick haptic pokes, distance/time indicators, and 24-hour photo cycling.
- **18-Color Dynamic Theme Engine**: Dynamic per-user account theme synchronization with custom rainbow hue selector.

---

## 📄 License
This project is open-source under the MIT License. Feel free to explore, learn, and build upon it!
