# BazaarBuzz — AI-Powered Social Media Marketing Assistant for Local MSMEs

[![Kotlin Version](https://img.shields.io/badge/Kotlin-2.2.10-blue.svg)](https://kotlinlang.org)
[![Android Target](https://img.shields.io/badge/Target%20SDK-36%20(Android%2016)-green.svg)](https://developer.android.com)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.09.00-purple.svg)](https://developer.android.com/jetpack/compose)
[![Firebase](https://img.shields.io/badge/Firebase-BoM%2034.17.0-orange.svg)](https://firebase.google.com)
[![Gemini AI](https://img.shields.io/badge/AI%20Logic-gemini--3.8--flash-red.svg)](https://ai.google.dev)
[![Unit Tests](https://img.shields.io/badge/Unit%20Tests-92%20Passing-brightgreen.svg)](app/src/test)

---

## 1. Project Overview

**BazaarBuzz** is a native Android application designed to assist hyper-local micro, small, and medium enterprises (MSMEs)—such as neighborhood bakeries, cafés, artisan boutiques, dry cleaners, and local services—with promotional copywriting and poster creation.

Small business owners frequently face challenges with copywriting fatigue, lack of graphic design expertise, and inconsistent promotional schedules. BazaarBuzz addresses these needs through:
- **AI Content Studio:** Generates structured promotional marketing concepts (titles, multiline captions, promotional offers, and relevant hashtags) using Google's Gemini models via Firebase AI Logic.
- **Native Canvas Poster Studio:** An on-device Android 2D `Canvas` rendering engine that generates promotional poster bitmaps across 3 layout engines, 4 aspect ratios, and 7 contextual templates without relying on server-side image rendering.
- **Content Planner & Marketing Calendar:** An interactive calendar interface to draft, organize, and manage promotional campaigns locally.
- **Deterministic Online Presence Score (0–100):** Evaluates marketing consistency based on profile completeness, posting frequency, and promotional diversity.
- **Cloud Account Synchronization:** User-isolated data storage under `users/{userId}` paths in Cloud Firestore, protected by Firebase Authentication and Firebase App Check.

---

## 2. Problem Statement & System Objectives

### The Problem
- **Copywriting Fatigue:** Non-technical merchants spend considerable time creating promotional copy or struggle with marketing language.
- **Design Complexity & Costs:** Commercial design suites often require high-speed internet connectivity, subscription retainers, and complex manual editing tools.
- **Inconsistent Posting Schedules:** Hyper-local businesses often struggle to maintain regular promotional activity across social channels.

### System Objectives
1. **Context-Aware Content Generation:** Synthesize marketing copy customized to specific business categories and promotional goals.
2. **Device-Local Graphic Rendering:** Render promotional posters directly on the client device using Android's native 2D graphics pipeline, avoiding remote image generation latency and recurring image API costs.
3. **Structured Marketing Planning:** Provide an intuitive calendar view for drafting, organizing, and executing promotional campaigns.
4. **Transparent Presence Analytics:** Deterministically evaluate merchant marketing readiness through an actionable, honest 0–100 Online Presence Score.

---

## 3. Technology Stack & Key Dependencies

| Component | Technology | Version | Architectural Purpose |
| :--- | :--- | :---: | :--- |
| **Language** | Kotlin | `2.2.10` | Coroutine-based, type-safe Android development |
| **UI Framework** | Jetpack Compose (BOM) | `2024.09.00` | Declarative UI, reactive StateFlow binding, Material 3 design tokens |
| **Build System** | Android Gradle Plugin (AGP) | `9.1.1` | Modern compilation pipeline and configuration cache support |
| **Gradle Wrapper** | Gradle | `9.3.1` | Standardized wrapper distribution |
| **Target SDKs** | compileSdk / targetSdk / minSdk | `36` / `36` / `24` | Modern Android 16 targeting with backward compatibility to Android 7.0 (Nougat) |
| **Generative AI** | Firebase AI Logic (`firebase-ai`) | `17.15.0` | Client-side SDK integration with `gemini-3.8-flash` & `gemini-3.5-flash-lite` |
| **Cloud Database** | Cloud Firestore | BoM `34.17.0` | Cloud document persistence scoped to `users/{userId}` |
| **Authentication** | Firebase Authentication | BoM `34.17.0` | Email/Password provider with session persistence & guest preview mode |
| **Integrity & Security** | Firebase App Check | BoM `34.17.0` | Play Integrity for release; isolated Debug Provider for testing |
| **Image Loading** | Coil Compose | `2.7.0` | Asynchronous local bitmap and cache rendering |
| **Unit Testing** | JUnit 4 + Robolectric | `4.13.2` / `4.16.1` | JVM unit testing & Android framework shadow testing (92 automated tests) |

---

## 4. Key Subsystems & Implementation Architecture

### 4.1 Native Canvas Poster Studio
BazaarBuzz does **not** rely on server-side image generation (such as Imagen or DALL-E) or third-party web renderers. Instead, it features an on-device **Android Canvas Rendering Engine** (`PosterRenderer.kt`):

- **3 Underlying Layout Engines (`PosterLayoutEngine`):**
  1. `HERO_OFFER`: Emphasizes bold promotional typography and high-visibility offer framing.
  2. `EDITORIAL_MINIMALIST`: Sophisticated, clean editorial layout emphasizing white space and balanced typography.
  3. `BADGE_SHOWCASE`: Focuses on visual product showcase cards with prominent promotional badges.

- **7 Contextual Templates (`PosterTemplate`):**
  1. `MINIMAL_MODERN` (Editorial Minimalist engine)
  2. `BOLD_PROMOTIONAL` (Hero Offer engine)
  3. `ELEGANT_SALON` (Editorial Minimalist engine)
  4. `CAFE_FOOD` (Badge Showcase engine)
  5. `RETAIL_SPOTLIGHT` (Hero Offer engine)
  6. `FESTIVAL_OFFER` (Badge Showcase engine)
  7. `SERVICE_EXPERT` (Editorial Minimalist engine)
  *Design Note on Visual Structure:* Because the 7 templates map to the 3 underlying layout engines, templates sharing the same layout engine share geometrical structure, differing primarily in color palette, font styles, and badge styling.

- **4 Supported Aspect Ratios & Formats (`PosterFormat`):**
  1. `INSTAGRAM_SQUARE`: `1:1` (1080 × 1080 px) — Standard feed format.
  2. `INSTAGRAM_PORTRAIT`: `4:5` (1080 × 1350 px) — Mobile-optimized feed format.
  3. `INSTAGRAM_STORY`: `9:16` (1080 × 1920 px) — Vertical story/status format.
  4. `PROMO_BANNER`: `3:4` (1080 × 1440 px) — Promotional poster format.
  *Platform Note:* Implemented preset formats are specifically tailored to Instagram specifications (`1:1`, `4:5`, `9:16`) and general poster dimensions (`3:4`). Formats for Twitter/X, Facebook, or LinkedIn are not implemented as dedicated canvas presets.

- **Text Fitting and Truncation Behavior:**
  - Font scaling algorithms dynamically reduce font size down to a defined minimum threshold (`minFontSize`) to fit headline and CTA bounds.
  - When text still exceeds available bounds at minimum size, supporting text, offer details, and long action labels are **truncated with ellipses (`...`)** to prevent canvas boundary overflow. Absolute elimination of truncation is not guaranteed.

- **Device-Local Execution:**
  - Gemini generates structured text copy, headlines, and hexadecimal color palettes.
  - All visual poster rendering is drawn synchronously on-device into Android `Bitmap` objects, saving directly to local cache and shared via `FileProvider`.

### 4.2 Dual-Model Resilient AI Failover Pipeline
The generative AI pipeline in `GeminiContentService.kt` incorporates strict fail-fast guards:
1. **Primary Model (`gemini-3.8-flash`):** Enforces a strict **6-second fail-fast timeout** (`PRIMARY_TIMEOUT_MS = 6_000L`).
2. **Fallback Model (`gemini-3.5-flash-lite`):** If the primary model times out or encounters network congestion, execution transitions to the fallback model with a **15-second timeout** (`FALLBACK_TIMEOUT_MS = 15_000L`).
3. **Deterministic Local Fallback:** If both models fail, the network is unavailable, or App Check attestation is not completed, local pre-compiled templates supply structured defaults. The UI transparently labels offline suggestions as `"Template Suggestion (Offline)"` (`isTemplateFallback = true`).
4. **Coroutine Debounce & Safety:** Repeated button taps do not cancel active network jobs; ongoing coroutines are tracked via job references and reset cleanly upon completion or failure.

### 4.3 Firebase Security & Variant-Isolated App Check
- **User Scoping:** Firestore security rules enforce `request.auth.uid == userId` for all private business profiles and nested posts.
- **Multi-Variant App Check Isolation:**
  - `releaseDemo` and `debug` variants bind `DebugAppCheckProviderFactory`, allowing registered physical testing devices (e.g., Samsung Galaxy S24 Ultra) to access live backend services during evaluation.
  - `release` variant enforces production `PlayIntegrityAppCheckProviderFactory`.

---

## 5. Application Screenshots

| AI Content Studio | Poster Studio Overview | Hero Offer Layout |
| :---: | :---: | :---: |
| ![AI Content Studio](Documentation/Application_Screenshots/01_content_studio_ai_generation.png) | ![Poster Studio Overview](Documentation/Application_Screenshots/02_poster_studio_overview.png) | ![Hero Offer Layout](Documentation/Application_Screenshots/03_poster_hero_offer_layout.png) |

| Editorial Minimalist Layout | Badge Showcase Layout | AI Concept Review Card |
| :---: | :---: | :---: |
| ![Editorial Layout](Documentation/Application_Screenshots/04_poster_editorial_minimalist_layout.png) | ![Badge Showcase](Documentation/Application_Screenshots/05_poster_badge_showcase_applied.png) | ![Review Card](Documentation/Application_Screenshots/06_ai_poster_director_review_card.png) |

| Aspect Ratio Selection (4:5) | Clean Layout (No Badge) | Online Presence Score |
| :---: | :---: | :---: |
| ![Portrait Ratio](Documentation/Application_Screenshots/08_poster_aspect_ratio_portrait.png) | ![Clean Poster](Documentation/Application_Screenshots/09_poster_no_badge_clean.png) | ![Presence Score](Documentation/Application_Screenshots/10_analytics_presence_score.png) |

---

## 6. System Boundaries & Operational Reality

To maintain strict engineering and academic transparency, the table below outlines the operational reality of all major features:

| Feature / Subsystem | Implemented Reality | System Boundary / Architectural Clarification |
| :--- | :--- | :--- |
| **Social Media Publishing** | **Android Share Sheet (`Intent.ACTION_SEND`)** | Direct automated publishing via Instagram/Meta Graph APIs is **not implemented**. Content is handed off to user-installed social apps via the standard Android system share sheet. |
| **Platform Analytics** | **Demonstration Previews** | Social reach and engagement charts in `AnalyticsScreen.kt` are simulated UI previews demonstrating how external metrics will display once third-party platform APIs are connected. |
| **Push Notifications** | **Planned Future Feature** | Background promotional reminder notifications are not implemented in this release; marketing cadences are managed through the on-device Content Planner calendar. |
| **Online Presence Score** | **Deterministic Local Engine (0–100)** | Calculated mathematically on-device (`PresenceScoringEngine.kt`) from 4 workspace categories (25 pts each): Profile Completeness, Content Consistency, Channel Readiness, and Local Visibility. Zero third-party network API calls. |
| **Poster Graphics** | **100% Client-Side Canvas Engine** | Gemini generates structured copy, hashtags, and palette metadata; all visual rendering is executed locally by Android's native 2D graphics pipeline. |
| **AI Request Reliability** | **Graceful Offline Fallback** | Not every Gemini request reaches or succeeds against the remote backend (due to network latency, timeouts, or App Check validation). The app falls back gracefully to local templates. |
| **Offer Fidelity** | **Known Limitation** | The AI Poster Director concept prompt may occasionally oversimplify or alter nuanced promotional offers (e.g., changing a "50% off second item" promotion into a "BUY 1 GET 1" badge). Users should review and edit generated badge text prior to export. |
| **Backend Verification** | **Configured & Unit-Tested** | Firebase Authentication, Firestore rules, and App Check configurations have been verified. Module-level runtime physical device verification of Content Studio remains a documented next step. |

---

## 7. Deterministic Online Presence Scoring Details

The Online Presence Score is calculated locally in `PresenceScoringEngine.kt` across 4 categories (max 25 points each, totaling 100 points):

1. **Profile Completeness (25 pts):** Business name (+6), description ≥ 15 characters (+6), target audience (+5), operating hours (+4), contact phone (+4).
2. **Content Consistency (25 pts):** Volume of saved posts and scheduled posts queued in the Content Planner.
3. **Channel Readiness (25 pts):** Website or handle configured (+10), and coverage across distinct marketing channels.
4. **Local Visibility (25 pts):** Neighborhood/city specified (+10), presence of Google Business profile targeting, and local operating details.

**Rating Tiers:**
- `≥ 85`: *"Buzzing Strong"*
- `65–84`: *"Growing Momentum"*
- `40–64`: *"Building Foundation"*
- `< 40`: *"Getting Started"*

---

## 8. Build & Test Instructions

### Prerequisites
1. **Android Studio:** Android Studio Ladybug (2024.2) or later recommended.
2. **JDK:** Java Development Kit 17 (recommended: Android Studio embedded JetBrains Runtime `jbr`).
3. **Android SDK:**
   - `compileSdk`: 36 (Android 16)
   - `targetSdk`: 36
   - `minSdk`: 24 (Android 7.0 Nougat)
   - Android SDK Platform 36 and Android SDK Build-Tools installed.

### Executable Gradle Commands

Execute commands from the project root using the Gradle wrapper (`./gradlew` on Linux/macOS or `gradlew.bat` on Windows):

```bash
# 1. Run complete automated unit test suite (92 tests)
./gradlew testDebugUnitTest --rerun-tasks

# 2. Build signed demo APK for evaluation & physical device sideloading
./gradlew assembleReleaseDemo

# 3. Build production release candidate
./gradlew assembleRelease
```

### Verified Build & Test Evidence
- **Automated Unit Tests:** 31 actionable tasks executed; **92 of 92 tests passing** (0 failures, 0 errors, 0 skipped across 10 test suites).
- **Verified `releaseDemo` APK:**
  - **Output Path:** `app/build/outputs/apk/releaseDemo/app-releaseDemo.apk`
  - **File Size:** `20,089,476 bytes` (~19.16 MB)
  - **SHA-256 Checksum:** `B8ED7406215B83D632EC6DB61E549DDFD2EAD3D31B286AE3428E0B0F48D8CABA`
  - **Signature Verification:** Verified with `apksigner` using official BazaarBuzz RSA-4096 production certificate (`2B9FAF97...`).

---

## 9. Repository Branch Structure

The BazaarBuzz repository maintains a clean, professional three-branch structure:

| Branch Name | Role & Scope | Target Audience |
| :--- | :--- | :--- |
| **`main`** *(Default)* | **Complete Android Application Release:** The primary production branch containing the full, tested application, complete documentation, signed build variants, and all 92 automated unit tests. | Evaluators, Examiners, Production Builds |
| **`frontend`** | **Presentation & Graphics Layer:** Focused on Kotlin & Jetpack Compose UI architecture, custom Material 3 components, and the on-device 2D Canvas Poster Studio rendering engine. | Frontend & UI Reviewers |
| **`backend`** | **Cloud & Generative AI Services:** Focused on Firebase Authentication, Cloud Firestore schemas and security rules, App Check attestation, and Gemini AI Logic prompt engineering with failover timeouts. | Backend & Cloud Architecture Reviewers |

---

## 10. Project Documentation Index

Authoritative technical documentation is maintained under the `Documentation/` directory:

- [System Architecture & Design Guide](Documentation/Architecture/System_Architecture_and_Design.md) — MVVM design, coroutine lifecycle, navigation state preservation, and data flow.
- [Poster Studio Native Canvas Engine](Documentation/Architecture/Poster_Studio_Canvas_Engine.md) — Canvas drawing algorithms, 3 layout engines, 4 aspect ratios, and dynamic text fitting.
- [Firebase & Security Integration Guide](Documentation/Architecture/Firebase_and_Security_Integration.md) — Authentication lifecycle, Firestore schema, App Check provider split, and Gemini failover.
- [Known Limitations & System Boundaries](Documentation/Architecture/Known_Limitations_and_System_Boundaries.md) — Explicit specifications of implemented features vs simulated metrics and planned integrations.

---

## 11. Team & Academic Credits

This project was developed as a Bachelor of Engineering (B.E.) Mini-Project in the **Department of Computer Science & Engineering**, **Methodist College of Engineering and Technology** (Affiliated with **Osmania University**, Hyderabad, Telangana, India).

### Project Contributors & Organization Owners
- **Nabeela Nizam** (`Nabeela2704`)  
   
  Architecture design, Kotlin/Jetpack Compose implementation, native Canvas engine, Firebase & Gemini integration, and unit testing.

- **Kahkashan Fatima (KK)** (`kahkashanfatima49-ui`)  
   
  Academic project documentation, requirement engineering, initial Gemini AI prototyping, and comprehensive Mini-Project dissertation report

---
*© 2026 BazaarBuzz Organization. All rights reserved.*
