# Cambodia Travel App — Project Presentation & Demo Guide

> **One-sentence pitch:** *An offline-first Cambodia travel journal and smart trip planner built for both foreign visitors and local travelers — combining mountain-first design, real transparent pricing, interactive Cambodia-only province maps, smart trip suggestions, and solo/group expense splitting with zero internet required.*

---

## 1. The Problem We Solve
Travelers in Cambodia face four real pain points that Google Maps or social media alone don't solve cleanly:
1. **Signal drops on mountains & islands** (Khnang Phsa, Phnom Aural, Cardamoms, Koh Rong) — online maps, prices, and emergency info disappear.
2. **Price uncertainty** — visitors and locals often don't know fair ticket, hotel, food, bus, or motorbike rental prices (in USD & Khmer Riel).
3. **Fragmented planning** — travelers jump across 5 apps to pick destinations, check dates, compare routes, book motorbikes, track trip spending, and split group bills.
4. **Language & local context gap** — tuk-tuk drivers often cannot read English destination names, and official Cambodia emergency numbers aren't readily accessible offline.

---

## 2. Core Features Built

### Discovery & Design
- **Mountain-First Editorial UI** ([DESIGN.md](DESIGN.md)): Warm Sunlit Cream (`#F6F3EC` / `#1F452E`) Light Mode & Night Pine (`#0F1512` / `#82C99C`) Dark Mode (default), offline Serif + Sans typography, custom mountain-sunrise vector brand logo (`ic_brand_logo.xml`), and minimal `[Logo] [Title] [Profile]` top bar.
- **26 Curated Cambodia Destinations across 12 Provinces:** Descriptive drawable assets (`mountain_khnang_phsa.jpg`, `beach_koh_rong.jpg`, `temple_angkor_wat.jpg`, etc.) including highland trails (*Khnang Phsa*, *Aural Mountain*, *Khnang Veal*, *Chi Phat*, *Tatai*, *Peam Krasop*).
- **Real-World Place Tools:** Transparent **Visitor vs Local** USD & Riel (`$1 = 4,100៛`) price cards, **Show Driver in Khmer** (`សូមជូនខ្ញុំទៅ...`), 1-tap **TikTok / YouTube / Facebook** latest video links, and **Google Maps Directions**.

### Interactive Cambodia-Only Map
- **Official geoBoundaries ADM0 & ADM1 borders** bundled offline (`res/raw/cambodia_border.json` + `res/raw/cambodia_provinces.json` covering all 25 provinces).
- **Single-Province Spotlight Highlight:** Selecting any province smoothly dims everything outside that province, renders a fine double-stroke luminous border, auto-zooms to frame the province, and filters visible pins.
- **Esri World Topo tiles** with custom warm-charcoal Dark Mode color filter, category-colored markers, and zoom-aware pill labels.

### Multi-Feature Trip Builder & 3-Tab Trip Hub
- **Guided 3-Step Trip Builder (`PlanTripWizardScreen`):**
  1. **Where to go:** Live province search + instant **Booking.com-style Area Preview** (best season, stays Low–High, local food, motorbike rentals).
  2. **Calendar & Travelers:** Native Material 3 **Date Range Calendar**, Booking.com-style **People & Rooms** steppers, and **Solo vs Shared Group** member picker.
  3. **Budget:** Auto-estimated Low/Normal/High budget or custom USD target — automatically carried into the trip's expense tracker.
- **3-Tab Trip Workspace (`TripDetailScreen`):**
  - **Plan Tab:** Real calendar dates (`Day 1  Dec 28`), vertical `64dp` photo timeline, direct **"How to get to `<City>`"** route handoff, Trip Route Map (`TripMapScreen` with numbered pins + dashed path), and **`TripSuggestionEngine` ("Where to go next")** with 1-tap `+ Add`.
  - **Expenses Tab (Tracker-App Inspired):** Live `Budget vs Spent vs Remaining` progress card, dual **USD / KHR** quick-amount expense entry, `Cash / Bank` method, 1-word categories, **Solo or Shared Group equal splitting**, **"Who owes whom"** settlement transfers, `Settled` status toggle, and 1-tap Android Share summary.
  - **Area Tab (Booking.com Style):** Destination **Hotels & Stays** (Budget / Standard / Premium + Agoda links), **Local Food**, **Motorbike Rentals**, and **Routes**.

### Offline Essentials, Routes & Accounts
- **Intercity Routes (`RoutesScreen`):** Bus, Minivan, **Motorbike self-ride**, Boat, Taxi, and Flight across 12 Cambodian cities with Low/Normal/High badges + BookMeBus & CamboTicket links.
- **Pre-Trip Expense Estimator (`BudgetScreen`):** Interactive Days × People calculator across Food, Hotel, and Transport with 1-tap **"Plan a trip with this budget"**.
- **Emergency & Motorbike Directory (`EssentialsScreen`):** 1-tap official Cambodia dialer (`117` Police, `119` Ambulance, `118` Fire, `016 654 736` Tourist Police 24/7, Rapid Response) + city-by-city scooter rental prices & riding checklist.
- **Local Offline Accounts (`ProfileScreen`):** Salted SHA-256 Room authentication (Sign Up / Sign In / Guest / Sign Out) + User/Admin role switcher in Settings.

---

## 3. Technical Architecture (Clean MVVM)

```text
com.example.travelapp
├── core/
│   ├── common/          # CurrencyFormatter (4,100៛), TripDateFormatter
│   ├── designsystem/    # Color, TravelColors, Type, Theme, BrandTopBar, PlaceCard, PhotoTileCard
│   ├── navigation/      # Type-safe @Serializable Destinations, TravelNavHost
│   └── util/            # MapIntentHelper, ExternalLinkHelper, PhoneDialHelper, SocialSearchHelper
├── data/
│   ├── di/              # DatabaseModule (Room v5 + Migrations 1→2→3→4→5), RepositoryModule
│   ├── local/
│   │   ├── db/          # TravelDatabase, 7 Entities, 5 DAOs, CambodiaSeedData
│   │   ├── prefs/       # UserPreferencesDataStore
│   │   ├── routes/      # CambodiaRoutesData
│   │   ├── partners/    # CambodiaPartnersData
│   │   ├── travel/      # CambodiaEssentialsData, CambodiaAreaGuideData
│   │   └── security/    # PasswordHasher (Salted SHA-256)
│   └── repository/      # Place, Review, Preferences, Trip, Auth implementations
├── domain/
│   ├── engine/          # SearchFilterEngine, RecommendationEngine, TripSuggestionEngine, TripSplitCalculator
│   ├── model/           # Place, Province, Review, Trip, TripStop, TripExpense, CityRoute, UserAccount
│   ├── repository/      # Interfaces
│   └── usecase/         # Strictly 1 file per CRUD operation (place/, review/, trip/, auth/, preference/)
└── feature/             # intro, home, explore, map, placedetail, addplace, editplace,
                         # saved, trips, tripdetail, tripmap, routes, budget, essentials, auth
```

### Tech Stack
- **UI:** Kotlin 2.2 + Jetpack Compose Material 3 + Edge-to-Edge + Coil 3 + osmdroid
- **Persistence:** Room SQLite (**v5**, exported schemas, 4 clean migrations `1→2→3→4→5`) + Jetpack DataStore
- **DI & Navigation:** Hilt + Type-Safe Navigation Compose (`@Serializable` routes)
- **Testing:** **22 JUnit unit tests** covering Currency Formatting, Search & Filter Engine, Recommendation Engine, Place/Review/Trip/Expense/Auth CRUD Use Cases, Trip Split Settlement Math, and Smart Trip Suggestions.

---

## 4. Five-Minute Live Demo Script

1. **Open Home (30s):** Show the mountain-first **Khnang Phsa** hero, `[Logo] Cambodia [Profile]` bar, straddling search pill, big `Trips` & `Routes` photo cards, and `Expenses / Bikes / SOS` shortcuts.
2. **Explore & Place Detail (45s):** Open a place → show **Visitor vs Local** transparent prices, tap **Show driver in Khmer**, tap **TikTok / YouTube** latest video links, and show **Directions**.
3. **Interactive Province Map (45s):** Open **Map** → tap **Kampong Speu** (or **Siem Reap**) → show the crisp spotlight dim mask, fine double-stroke province border, auto-zoom, and filtered pins.
4. **Guided Trip Builder + 3-Tab Trip Hub (2m):**
   - Open **Trips → Plan trip** → search **Kampong Speu** to show the instant Area Snapshot (stays, food, motorbike rates) → open the **Calendar** to select 3 days → switch to **Shared group** and add 2 friends → confirm **Budget** → tap **Create trip**.
   - In **Plan tab**: show real calendar day chips, photo timeline, and tap `+` on a **"Where to go next"** smart suggestion.
   - In **Expenses tab**: add an expense in **USD** (paid by Me) and one in **Riel (៛)** (paid by friend) → show live Budget bar, **Who owes whom**, and tap **Share**.
   - In **Area tab**: show Booking.com-style **Hotels (Low/Normal/High)**, local food, motorbike rentals, and jump straight to **Routes**.
5. **Offline Safety & Account (45s):** Open **Help & Bikes** (`117/119/118` + scooter rentals) and **Profile** (Sign In / Sign Up offline, plus Light/Dark theme switch in **Saved**).
