<p align="center">
  <img src="docs/tov_na_logo.png" alt="Tov Na Logo" width="112" />
</p>

<h1 align="center">Tov Na</h1>

<p align="center">
  <strong>Offline-first Cambodia travel companion</strong> — explore 30 destinations across 12 provinces, plan trips, split expenses, compare routes, find Khmer food, and stay safe with offline SOS.
</p>

<p align="center">
  <a href="https://github.com/HoutWill/App-Travel/releases/latest/download/TovNa-debug.apk"><strong>Download APK (Latest)</strong></a>
  |
  <a href="https://github.com/HoutWill/App-Travel/releases">All Releases</a>
  |
  <span>English / ខ្មែរ / 中文</span>
  |
  <span>Android 7.0+ (API 24+)</span>
</p>

---

## Install on Android

1. Tap **[Download APK (Latest)](https://github.com/HoutWill/App-Travel/releases/latest/download/TovNa-debug.apk)** (or pick a version from **[Releases](https://github.com/HoutWill/App-Travel/releases)**) on your Android phone.
2. Open the downloaded `TovNa-debug.apk` file.
3. If prompted, allow **Install unknown apps** for your browser / file manager.
4. Tap **Install** and open **Tov Na**.

> **Note:** Signed installable debug APK (~141 MB) bundling offline 3D Phnom Penh, Siem Reap, and Phnom Kulen maps plus HD WebP photos so the app works offline out of the box.

---

## Features

- **Discover Offline** — 30 curated Cambodia destinations across 12 provinces (including Siem Reap, Phnom Penh, Koh Kong, Srae Ambel, Fishing Beach / Nesat, Sdeng Popol, Koh Kong Island, Kampot, Kep, Battambang, Mondulkiri, Ratanakiri & Kratie) with multi-photo galleries, reviews, and local/visitor price comparison.
- **Interactive Cambodia Map** — Google Maps-style floating search, Default / Terrain / Satellite layers, province boundary highlighting, saved-only filter, GPS location, and places list sheet.
- **Smart Destination Finder** — Pick what you're into (*History*, *Adventure*, *Beach*, *Food*, *Culture*, *Nature*, *Hidden gems*) to match the best spots fast.
- **Trip Planner & Calendar** — 4-step trip wizard (*Where → Budget → Guests → Dates*), starter trips, day-by-day itineraries, Cambodia festival calendar, and smart route links.
- **Routes Guide** — Compare intercity normal bus, sleeper bus, express van, motorbike, boat, taxi & flight options separately from local ride apps (*PassApp*, *Grab*, *Tada*).
- **Expense Tracker & Group Split** — Log spending in **USD ($)** or **Khmer Riel (៛)**, Cash vs Bank/QR totals, category breakdown, searchable history, and automatic group split settlements.
- **Khmer Food Guide** — 18 Khmer & local dishes with photos, famous food markets, **Order in Khmer** fullscreen cards, and nearby Maps search.
- **Utility Hubs** — **Rent Motor** directory & rental log, **SOS & Safety** (117 / 118 / 119 + 18 Tourist Police & Hospital contacts + offline Khmer help phrases), **Cambodia History** timeline, **Social Creators** (TikTok, YouTube, Facebook), **Good to know** tips, and **Local platforms**.
- **3 Languages + Display Zoom** — Instant **English / ខ្មែរ / 中文** switching (no restart), Light / Dark / System themes, **85%–125% UI zoom**, large text toggle, and **low-RAM RGB_565** image optimization for smooth performance on budget phones.

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (Ocean & Coral design system)
- **Architecture:** Clean Architecture / MVVM with Hilt DI
- **Offline Storage:** Room Database (`v6`, non-destructive migrations), DataStore Preferences, SharedPreferences
- **Maps & Media:** `osmdroid` with bundled Cambodia GeoJSON province boundaries, Coil 3 (`RGB_565` low-RAM caching), bundled WebP assets
- **Navigation & Tests:** Type-safe Navigation Compose, JUnit unit tests, Compose UI tests

---

## Build from Source

```bash
git clone https://github.com/HoutWill/App-Travel.git
cd App-Travel
```

Open in **Android Studio** or build via Gradle:

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build installable APK
./gradlew :app:assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
