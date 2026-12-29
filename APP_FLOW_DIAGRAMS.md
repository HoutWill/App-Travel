# Cambodia Travel App — How the App Works (Visual Diagrams)

Complete visual blueprints of the app's screens, MVVM data flow, offline Room v5 database, and smart engines.

---

## 1. User Journey & Navigation Map

```mermaid
flowchart TD
    Launch["App Launch (MainActivity)"] --> CheckIntro{"First time opening?"}
    CheckIntro -- Yes --> Intro["IntroScreen (3 Full-Bleed Slides)"]
    Intro --> NavHost["TravelNavHost (4 Bottom Tabs)"]
    CheckIntro -- No --> NavHost

    NavHost --> Home["Home Tab"]
    NavHost --> Search["Search Tab (ExploreScreen)"]
    NavHost --> Map["Map Tab (Cambodia Topo Map)"]
    NavHost --> Saved["Saved Tab (Favorites + Settings)"]

    Home -. "Top Bar Profile" .-> Profile["ProfileScreen (Offline Login / Account)"]
    Search -. "Top Bar Profile" .-> Profile
    Saved -. "Top Bar Profile" .-> Profile

    Home --> Trips["TripsScreen (Looping Hero + 8 Starter Trips)"]
    Home --> Routes["RoutesScreen (Bus / Van / Motorbike / Taxi)"]
    Home --> Expense["ExpenseHubScreen (Tracker-App USD/KHR + Estimator)"]
    Home --> Rent["RentScreen (Motorbike & Ride Rentals)"]
    Home --> Sos["SosScreen (117/119/118 + Khmer Emergency Cards)"]
    Home --> Calendar["CalendarScreen (Trip Grid + Cambodia Seasons)"]
    Home --> Social["SocialScreen (Cambodia Travel Creators)"]

    Expense -- "Plan trip with budget" --> Wizard["PlanTripWizardScreen (1 Where -> 2 How many -> 3 From when -> 4 Budget)"]
    Calendar -- "Plan trip from date" --> Wizard
    Trips -- "Plan a trip" --> Wizard
    Wizard --> TripHub["TripDetailScreen (3-Tab Hub)"]
    Trips --> TripHub

    TripHub --> TabPlan["Plan Tab (Calendar Days + TripSuggestionEngine)"]
    TripHub --> TabExp["Expenses Tab (USD/KHR + Solo/Group Split)"]
    TripHub --> TabArea["Area Tab (Hotels + Local Food + Bikes)"]
    TripHub --> TripMap["TripMapScreen (Numbered Day Route)"]
    TripHub -- "How to get there" --> Routes

    Home --> Detail["PlaceDetailScreen"]
    Search --> Detail
    Map --> Detail
    Saved --> Detail
    Detail --> Driver["Show Driver in Khmer Card"]
    Detail --> Social["TikTok / YouTube / Facebook Search"]
    Detail --> Reviews["Add / Edit / Delete Review"]
    Detail --> Directions["Google Maps Directions"]

    Saved -. "Admin Role Only" .-> AdminCrud["AddPlaceScreen / EditPlaceScreen"]
    Map -. "Admin Long-Press" .-> AdminCrud
```

---

## 2. MVVM & Clean Architecture Data Flow

```mermaid
flowchart LR
    subgraph UI["UI Layer (Jetpack Compose)"]
        Screens["Feature Screens (Home, Search, Map, TripDetail...)"]
        Theme["Central Design System (Color, Type, PlaceCard, BrandTopBar)"]
    end

    subgraph VM["Presentation Layer"]
        ViewModels["Hilt ViewModels (StateFlow of UiState)"]
    end

    subgraph Domain["Domain Layer (Pure Kotlin)"]
        UseCases["One-File-Per-CRUD Use Cases (Place, Review, Trip, Expense, Auth)"]
        E1["SearchFilterEngine"]
        E2["RecommendationEngine"]
        E3["TripSuggestionEngine"]
        E4["TripSplitCalculator"]
    end

    subgraph Data["Data Layer (100% Offline-First)"]
        Repos["Repository Implementations"]
        Room["Room SQLite v5 (7 Tables)"]
        Prefs["DataStore (Theme, Role, Currency, Session)"]
        Static["Offline Assets (26 Photos, 25 ADM1 Borders, Routes, Stays, SOS)"]
    end

    Screens --> ViewModels
    Theme -. styles .-> Screens
    ViewModels --> UseCases
    ViewModels --> E1
    ViewModels --> E2
    ViewModels --> E3
    ViewModels --> E4
    UseCases --> Repos
    Repos --> Room
    Repos --> Prefs
    Screens --> Static
```

---

## 3. Room v5 Offline Database Schema

```mermaid
erDiagram
    PROVINCES ||--o{ PLACES : contains
    PLACES ||--o{ REVIEWS : has
    TRIPS ||--o{ TRIP_STOPS : schedules
    PLACES ||--o{ TRIP_STOPS : referenced_by
    TRIPS ||--o{ TRIP_EXPENSES : tracks

    PROVINCES {
        long id PK
        string name
        string name_km
        string region
        double center_lat
        double center_lng
        string best_time_to_visit
    }

    PLACES {
        long id PK
        long province_id FK
        string name
        string name_km
        string category
        double visitor_price_usd
        double local_price_usd
        boolean is_favorite
    }

    REVIEWS {
        long id PK
        long place_id FK
        string author_name
        int rating
        string comment
    }

    TRIPS {
        long id PK
        string title
        int days
        long province_id
        long start_date_epoch_day
        int people_count
        int rooms_count
        double budget_usd
        string members_csv
        string settled_members_csv
    }

    TRIP_STOPS {
        long id PK
        long trip_id FK
        long place_id FK
        int day_number
        int stop_order
        string note
    }

    TRIP_EXPENSES {
        long id PK
        long trip_id FK
        string title
        double amount_usd
        double original_amount
        string currency_code
        string category
        string payment_method
        string paid_by
        long expense_date_epoch_day
    }

    USERS {
        long id PK
        string name
        string email
        string password_salt
        string password_hash
    }
```

---

## 4. End-to-End Trip & Expense Split Sequence

```mermaid
sequenceDiagram
    actor User
    participant Wizard as PlanTripWizard
    participant Hub as TripDetailViewModel
    participant DB as Room Database (v5)
    participant Engines as TripSuggestionEngine + TripSplitCalculator

    User->>Wizard: Pick Province, Calendar Dates, People/Group, Budget
    Wizard->>DB: Insert Trip + seed top stops
    DB-->>Hub: Reactive Flow emits Trip, Stops, Expenses, Places
    Hub->>Engines: Compute "Where to go next" + Budget/Split summary
    Engines-->>Hub: Ranked next stops + Who-owes-whom transfers
    Hub-->>User: Render Plan, Expenses, and Area tabs live

    User->>Hub: Log expense (USD or KHR, Paid by Friend)
    Hub->>DB: AddTripExpenseUseCase inserts into trip_expenses
    DB-->>Hub: Emits updated expenses list
    Hub->>Engines: Recalculate remaining budget & fair split
    Engines-->>User: Live progress bar + updated settlement list
```
