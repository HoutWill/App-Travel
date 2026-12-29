# Design System: Cambodia Travel App (Ocean & Coral)
**Project ID:** com.example.travelapp (Local Design System)

## 1. Visual Theme & Atmosphere
A **modern, crisp, travel-native mobile interface** built around **Ocean & Coral** — bright clean white surfaces in Light Mode (`#F8FAFC` / `#FFFFFF`) and rich Deep Marine Navy in Dark Mode (`#09111C` / `#111D2E`), paired with **Ocean Teal** (`#0E7490` / `#2DD4BF`) primary actions and **Sunset Coral** (`#F97316` / `#FB923C`) warm travel highlights. Zero paper/parchment tint, zero newspaper serif fonts, zero decorative dots. Full-bleed photography leads every showcase (animated looping Trip Heroes on Home and Trips), while structured utility hubs (`Expense`, `Rent`, `SOS`, `Calendar`, `Social`) use crisp elevated cards, bold modern sans-serif typography, and clean spacing.

- **Anti-patterns:** No paper/cream backgrounds, no decorative dot separators (`•` / `·`), no crowded wireframe borders, no generic AI slop, no tiny cramped tap targets.
- **Dual Mode:** Crisp White & Ocean Teal (Light) and Deep Marine Navy & Electric Teal (Dark), sourced from a single centralized token set in `Color.kt` and `TravelColors.kt`.

---

## 2. Color Palette & Roles

### Light Mode (Ocean & Coral)
* **Ocean Teal (`#0E7490`)** — Primary actions, active tabs, selected chips, budget bars, map highlight borders.
* **Pure White (`#FFFFFF`)** — Text/icons on primary buttons and crisp card surfaces.
* **Ocean Mist (`#E0F2FE`)** — Soft primary container tint for active pills, badges, and subtle highlights.
* **Sunset Coral (`#F97316`)** — Warm travel accents, trip highlights, featured kickers, near-budget warnings.
* **Coral Mist (`#FFEDD5`)** — Soft secondary highlight container.
* **Crisp Canvas (`#F8FAFC`)** — Clean modern app background (cool slate white, never yellow paper).
* **Mist Tonal (`#EEF3F7`)** — Quiet inset surface for chips, inputs, and secondary cards.
* **Deep Slate Ink (`#0F172A`)** — Headlines, titles, and primary copy.
* **Muted Slate (`#475569`)** — Metadata, subtitles, and inactive icons.
* **Cool Hairline (`#E2E8F0`)** — Minimal structural dividers.
* **Emerald Free (`#059669`)** — Free entry badges and under-budget status.
* **Alert Red (`#DC2626`)** — SOS emergency cards, delete confirmations, over-budget alerts.

### Dark Mode (Deep Marine Navy & Electric Teal)
* **Deep Marine Navy (`#09111C`)** — Global dark app canvas.
* **Slate Marine Card (`#111D2E`)** — Elevated sheets, bars, and cards.
* **Marine Tonal (`#19283D`)** — Muted input fills, chips, and inner containers.
* **Electric Teal (`#2DD4BF`)** — Primary dark-mode action accent and active state tint.
* **Deep Teal Ink (`#042F2E`)** — High-contrast text on Electric Teal buttons.
* **Warm Coral (`#FB923C`)** — Secondary warm accent and photo highlight kicker.
* **Snow Slate (`#F1F5F9`)** — Primary dark-mode text.
* **Cool Silver (`#94A3B8`)** — Secondary metadata.
* **Marine Hairline (`#23354D`)** — Minimal structural dividers.

---

## 3. Typography Rules
Modern geometric **Sans-Serif** across the entire scale with tight, confident display tracking and clear weight hierarchy:
* **Display Hero (`34sp`, ExtraBold, `-0.7sp` tracking):** Looping Hero titles, big currency totals.
* **Screen Title (`25sp`, Bold, `-0.4sp` tracking):** Screen headers and featured cards.
* **Section Heading (`20sp`, Bold, `-0.3sp` tracking):** Section titles (`Starter trips`, `Top picks`, `Travel creators`).
* **Card Title (`17sp`, Bold):** Cards, trip items, creator names, rental spots.
* **Body (`15sp` / `14sp`, Normal):** Clean readable descriptions and tips.
* **Labels & Pills (`12sp` / `11sp`, SemiBold):** Chips, badges, kickers, and bottom bar items.

---

## 4. Signature Components & Screens
* **Auto-Looping Hero Carousel (Home & Trips):** Full-bleed edge-to-edge photography with smooth automatic cross-slide cycling (infinite loop every ~4.5s), animated pill progress indicators, coral kicker, bold title, province/budget/duration badges, and 1-tap open.
* **5 Dedicated Utility Hubs:** `Expense` (Tracker-App USD/KHR tracker + split + estimator), `Rent` (Motorbike & transport rental guide by province), `SOS` (High-clarity 1-tap emergency numbers + Khmer emergency phrases), `Calendar` (Interactive month grid with trip ranges, Cambodia seasons & festivals), and `Social` (Curated Cambodia travel creators across TikTok, YouTube & Facebook).
* **Premium 4-Part Plan a Trip Flow:** Clean Booking/Airbnb-style flow: **1. Where to** (Province cards with full province names & live area preview) → **2. How many** (Travelers, rooms, Solo/Group) → **3. From when** (Calendar picker + quick duration/date input) → **4. Budget** (Visual Budget/Normal/Premium tier cards + direct USD input).
