# BazaarBuzz — System Architecture & Technical Design

**Author & Technical Owner:** Nabeela Nizam  
**Target Platform:** Android 16 (API Level 36 / targetSdk 36, minSdk 24)  
**Language & Framework:** Kotlin 2.2.10, Jetpack Compose (Compose BOM 2024.09.00), Material 3  
**Architecture Pattern:** Clean Architecture with Model-View-ViewModel (MVVM) and Unidirectional Data Flow (UDF)

---

## 1. Architectural Overview

BazaarBuzz is an autonomous, AI-assisted social media marketing companion engineered specifically for hyper-local micro, small, and medium enterprises (MSMEs). The application eliminates marketing friction for non-technical merchants through automated promotional content generation, dynamic marketing calendar scheduling, deterministic online presence scoring, and native on-device promotional poster rendering.

The codebase strictly adheres to Clean Architecture separation of concerns:

```text
┌────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION LAYER (UI)                         │
│  Jetpack Compose Screens  •  Theme Tokens  •  Reusable Components      │
│  (DashboardScreen, ContentStudioScreen, PosterStudioScreen, etc.)      │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ StateFlow (UI State) / Events
┌───────────────────────────────────▼────────────────────────────────────┐
│                         VIEWMODEL / STATE LAYER                        │
│  BazaarBuzzViewModel  •  Coroutines (viewModelScope)  •  Job Tracking   │
│  Non-cancelling Debouncing  •  Cancellation Recovery Handling         │
└───────────────────┬────────────────────────────────┬───────────────────┘
                    │                                │
┌───────────────────▼──────────────┐   ┌─────────────▼──────────────────┐
│          DOMAIN LAYER            │   │           DATA LAYER           │
│  GeminiContentService            │   │  BazaarRepository (Interface)  │
│  PosterRenderer (Native Canvas)  │   │  FirebaseBazaarRepository      │
│  PosterContentHelper             │   │  (FirebaseAuth + Firestore)    │
└───────────────────┬──────────────┘   └─────────────┬──────────────────┘
                    │                                │
┌───────────────────▼────────────────────────────────▼──────────────────┐
│                    SECURITY & CORE MODEL LAYER                         │
│  BazaarModels (Domain Entities)  •  AppCheckInstaller (Multi-variant) │
│  Play Integrity / Debug Provider Split                                │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Layer Decomposition

### 2.1 Model Layer (`com.example.model`)
Contains immutable data contracts, domain entities, and type-safe enums representing core business concepts:
- **`BusinessProfile`**: Merchant identification, business category, location, phone, social handles, and operating hours.
- **`MarketingPost`**: Scheduled and generated marketing items, tracking content, hashtags, target platform, schedule date/time, and lifecycle status (`DRAFT`, `SCHEDULED`, `PUBLISHED`, `FAILED`).
- **`PosterDesignConfig`**: Configuration payload for the native Canvas rendering engine, encapsulating headline, supporting text, contact info, call-to-action, layout engine, aspect ratio, color hex codes, offer badge text, and fallback transparency flags (`isAiGeneratedColors`, `isTemplateFallback`).
- **`PosterFormat`**: Exactly 4 aspect ratios with pixel bounds:
  - `INSTAGRAM_SQUARE` (1:1, 1080×1080 px, aspect 1.0)
  - `INSTAGRAM_PORTRAIT` (4:5, 1080×1350 px, aspect 0.8)
  - `INSTAGRAM_STORY` (9:16, 1080×1920 px, aspect 0.5625)
  - `PROMO_BANNER` (3:4, 1080×1440 px, aspect 0.75)
- **`PosterLayoutEngine`**: Exactly 3 rendering layout engines (`HERO_OFFER`, `EDITORIAL_MINIMALIST`, `BADGE_SHOWCASE`).
- **`PosterTemplate`**: Exactly 7 contextual visual templates (`MINIMAL_MODERN`, `BOLD_PROMOTIONAL`, `ELEGANT_SALON`, `CAFE_FOOD`, `RETAIL_SPOTLIGHT`, `FESTIVAL_OFFER`, `SERVICE_EXPERT`).
- **`UserAccount`**: Authentication state, active user ID, email, display name, and session flags.

### 2.2 Data Layer (`com.example.data`)
Defines and implements cloud and local persistence abstraction:
- **`BazaarRepository`**: Common interface exposing reactive `StateFlow` streams (`userAccount`, `businessProfile`, `posts`, `preferences`) and suspend methods for authentication, profile management, and post persistence.
- **`FirebaseBazaarRepository`**: Production Firebase integration:
  - Authenticates via `FirebaseAuth` (Email/Password).
  - Scopes all cloud documents under `users/{userId}` in Cloud Firestore.
  - Manages nested subcollections: `users/{userId}/posts/{postId}` and `users/{userId}/metadata/{docId}`.
  - Implements **Preview Guest Mode** via `continueAsPreviewGuest()`: operates entirely in-memory with pre-seeded demo state (Deccan Chai), bypassing network writes to maintain cloud database hygiene.

### 2.3 Domain Services Layer (`com.example.domain`)
Executes business logic, AI orchestration, and native rendering:
- **`GeminiContentService`**: Cloud AI orchestration using the official Firebase AI Logic SDK (`firebase-ai`). Implements a dual-model fallback strategy (`gemini-3.8-flash` primary with 6s fail-fast timeout &rarr; `gemini-3.5-flash-lite` fallback with 15s timeout), error taxonomy categorization, and honest tag parsing (`parsePosterConceptOutput()`).
- **`PosterRenderer`**: High-performance, device-local Android `Canvas` and `Bitmap` rendering engine. Translates `PosterDesignConfig` into high-resolution PNG posters with zero cloud rendering dependency.
- **`PosterContentHelper`**: Pure helper logic for promotional offer derivation, layout text allocation, and whitespace preservation without hardcoded marketing strings.

### 2.4 Presentation Layer (`com.example.ui`)
Constructed entirely using Jetpack Compose and Material 3 design tokens:
- **`BazaarBuzzViewModel`**: Central state coordinator and coroutine host. Exposes immutable `StateFlow` properties (`uiState`, `posterStudioState`, `studioStatus`) to composables.
- **Compose Screens**:
  - `AuthScreen`: Firebase Email/Password login, registration, and guest mode entry.
  - `DashboardScreen`: Real-time Online Presence Score (0–100), quick-action cards, and recent marketing activity.
  - `ContentStudioScreen`: Topic-driven AI post generation, tone selection, platform targets, draft editing, and clipboard visual prompt export.
  - `PosterStudioScreen`: Native visual poster customization, aspect ratio selector, layout engine picker, color palette editor, and floating AI Poster Director review card.
  - `CalendarScreen`: Month/week calendar view with scheduled post slot allocation and draft-to-schedule conversion.
  - `AnalyticsScreen`: Deterministic merchant presence health diagnostics, weekly breakdown, and simulated activity metrics.
  - `ProfileScreen`: Business profile editing, category assignment, and session management.

### 2.5 Security Layer (`com.example.security`)
Provides compile-time multi-variant Firebase App Check provider injection:
- **`AppCheckInstaller`**: Common interface for initializing App Check.
- **Multi-variant Implementations**:
  - `DebugAppCheckInstaller` (`debug` variant): Injects `DebugAppCheckProviderFactory`.
  - `ReleaseDemoAppCheckInstaller` (`releaseDemo` variant): Injects `DebugAppCheckProviderFactory` into signed release builds for physical device sideloading.
  - `PlayIntegrityAppCheckInstaller` (`release` variant): Injects `PlayIntegrityAppCheckProviderFactory` for Google Play distribution.

---

## 3. Concurrency, Debouncing & Lifecycle Strategy

### 3.1 Active Coroutine Job Tracking
To eliminate duplicate network requests and prevent race conditions when users tap action buttons repeatedly, `BazaarBuzzViewModel` manages active coroutines through reference tracking:

```kotlin
private var contentGenerationJob: Job? = null
private var posterConceptJob: Job? = null
```

### 3.2 Non-Cancelling Debouncing
Unlike standard debounce implementations that cancel ongoing requests, BazaarBuzz ensures that once an expensive Gemini AI generation has started, subsequent taps do not interrupt the active request. Duplicate clicks log a warning and return early:

```kotlin
if (contentGenerationJob?.isActive == true || studioStatusFlow.value is StudioGenerationStatus.Generating) {
    Log.w("BazaarBuzzViewModel", "Content generation already in progress. Ignoring duplicate call.")
    showMessage("Content generation in progress. Please wait...")
    return
}
```

### 3.3 Safe Cancellation Recovery
When the user explicitly navigates away or requests cancellation, the coroutine handles `CancellationException` without swallowing it, resetting UI indicators to a safe resting state (`Ready` or `Idle`) via `invokeOnCompletion`:

```kotlin
job.invokeOnCompletion { cause ->
    if (cause is CancellationException) {
        studioStatusFlow.value = StudioGenerationStatus.Idle
        posterStudioStateFlow.update { it.copy(isGeneratingConcept = false) }
    }
}
```

---

## 4. Navigation & State Preservation

Navigation is managed via Jetpack Navigation Compose (`NavHost`). A major architectural challenge in Compose navigation is preserving user edits when transitioning between screens.

In `PosterStudioScreen`, user edits (custom headline, template selection, aspect ratio, and color palette) are safeguarded against unintended resets:
- **`initPosterStudioDefaults()`**: Checks whether a rendered poster file or custom draft already exists in `posterStudioStateFlow`.
- If an imported draft from Content Studio is already loaded, re-entering the screen does not wipe the draft or re-execute default template initialization.
- Changes made to the poster text or color palette update the in-memory state immediately, allowing instant Canvas re-rendering (<100ms) with zero network calls.

---

## 5. Architectural Boundaries & Cross-References

For detailed technical specifications of specific sub-systems, refer to:
- [Poster Studio Canvas Engine](file:///C:/Users/Asus/Desktop/bazaarbuzz-dup-antigravity/Documentation/Architecture/Poster_Studio_Canvas_Engine.md) — Mathematical layout specifications, dynamic text fitting, and Canvas drawing algorithms.
- [Firebase & Security Integration](file:///C:/Users/Asus/Desktop/bazaarbuzz-dup-antigravity/Documentation/Architecture/Firebase_and_Security_Integration.md) — Authentication lifecycle, Firestore schema, App Check provider split, and Gemini failover.
- [Known Limitations & System Boundaries](file:///C:/Users/Asus/Desktop/bazaarbuzz-dup-antigravity/Documentation/Architecture/Known_Limitations_and_System_Boundaries.md) — Explicit delineation of implemented local features vs simulated metrics and planned integrations.
