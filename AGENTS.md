# Tov Na (`com.example.travelapp`) — Workspace Rules

Offline-first Cambodia travel companion (Kotlin, Jetpack Compose, Material 3, Hilt, Room, Coil 3, osmdroid).

## 1. Branding & Identity
- App name is always **Tov Na** — never translate it in `values`, `values-km`, or `values-zh`.
- Keep package ID `com.example.travelapp` intact.

## 2. Build, Tests & Auto-Refresh on Phone
After code or resource changes and confirming `:app:assembleDebug` succeeds:
1. Run `adb devices` (prefer USB over Wi-Fi ADB; skip offline devices).
2. If an online device is attached, reinstall and relaunch automatically:
   - `adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`
   - `adb -s <serial> shell am force-stop com.example.travelapp`
   - `adb -s <serial> shell am start -n com.example.travelapp/.MainActivity`
3. If no device is online, note it briefly without failing.
4. Keep `:app:testDebugUnitTest` passing whenever logic, models, or repositories change.

## 3. Design System (Ocean & Coral)
- Follow `DESIGN.md` with centralized tokens in `Color.kt`, `TravelColors.kt`, and `Theme.kt` (Light `#F8FAFC`/`#0E7490`/`#F97316`; Dark `#09111C`/`#2DD4BF`/`#FB923C`).
- Zero paper/cream tints; **zero decorative dot separators (`•` or `·`)** in UI copy.
- Use `heightIn`/`widthIn` + `maxLines` + `TextOverflow.Ellipsis` so text fits cleanly under 85%–125% Display Zoom, Large Text, and Khmer/Chinese labels.

## 4. Localization (EN / KM / ZH)
- Translate user-facing UI naturally via `stringResource(...)` or `tr(en, km, zh)` in `AppI18n.kt`.
- Keep proper brand names (*BookMeBus*, *PassApp*, *Grab*, *Tada*, *TikTok*, *YouTube*, *Facebook*) and untranslatable niche text cleanly in English.

## 5. Performance (Low-End Phones)
- Use Coil `AsyncImage` (never `Image(painterResource(...))`) for all raster photos; reserve `painterResource` strictly for vector XML icons/logos.
- Defer animations to Draw/Layout (`graphicsLayer`, `Modifier.layout`).
- Always supply primitive `key` and `contentType` on `LazyColumn` and `LazyRow`.
- Keep `RGB_565` decoding and RAM-aware cache settings in `TravelApp.kt`.

## 6. Data & Architecture
- Use non-destructive Room migrations: bump `TravelDatabase` version and seed with `INSERT OR IGNORE` in `DatabaseModule.kt`.
- Keep **Routes** (intercity vs local rides) and **Trips** cleanly separated without duplicated logic.
- Keep `CurrencyFormatter.activeKhrRate` and `DistanceFormatter.useMiles` consistent across UI and settings.
- **3D Map Roads & Bridges:** Always render **Google Maps-style layered bridges** (`Layer 0` ground → soft drop shadow → `Layer 1` deck → deeper drop shadow → `Layer 2` deck) using real `lanes` widths (`1 / 2 / 3`-lane), keeping `junction=roundabout` and short connector ways intact; **stop all lane markings (double-yellow, dashed dividers, shoulder edges) cleanly before intersections/merges** via the `lane_lines` layer — never draw markings straight across junctions.

## 7. Communication, Safety & Workflow Hygiene
- **Short, meaningful content only** (chat & UI): no filler, no long recaps, no verbose helper text or extra sentences. Use the fewest clear words needed (e.g., 2–5 short bullets in replies; crisp labels in UI).
- Never commit `local.properties`, keystores, or secrets.
- Avoid >150k/bulk image reads in main context; use ranged `read_file` for >800-line files; use `agy-fast-mcp --cli` if on `PATH` for multi-queries.
