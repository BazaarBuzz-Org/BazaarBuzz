# BazaarBuzz — Known Limitations & System Boundaries

**Author & Technical Owner:** Nabeela Nizam  
**Status:** Authoritative Architectural Boundary Reference  
**Submission Milestone:** November 2026

---

## 1. Purpose of this Document

In software development and academic evaluation, transparency regarding project boundaries is as critical as documenting implemented functionality. This document provides an honest, rigorous specification of the operational boundaries of BazaarBuzz, clearly distinguishing between:
1. **Fully Implemented & Verified Local Features**
2. **Simulated Demonstration Capabilities**
3. **Planned Future Enhancements (Out-of-Scope for Mini-Project)**
4. **Current Verification Status**

---

## 2. Feature Status & Boundary Matrix

| System Component | Implemented & Local | Simulated / Demo Mode | Planned / Out-of-Scope | Technical Implementation Reality |
| :--- | :---: | :---: | :---: | :--- |
| **AI Content Studio Generation** | **YES** | No | — | Generates title, multiline caption, hashtags, and visual prompt via Firebase AI Logic (`gemini-3.8-flash` & `gemini-3.5-flash-lite`). |
| **Native Poster Studio Rendering** | **YES** | No | — | 100% on-device rendering using `android.graphics.Canvas` and `android.graphics.Bitmap`. 3 layouts, 4 aspect ratios, 7 templates. |
| **AI Poster Director Concepts** | **YES** | Partial Fallback | — | Gemini generates structured headlines, body copy, and palettes. If offline or malformed, falls back to local templates (`isTemplateFallback = true`). |
| **Promotional Offer Preservation** | **YES** | No | — | User offers preserved verbatim; empty offers omit badges without blank pills. |
| **Marketing Calendar & Scheduler** | **YES** | No | — | Internal calendar UI, draft scheduling, and Firestore persistence. |
| **Online Presence Score (0–100)** | **YES** | No | — | 100% deterministic algorithmic calculation based on profile completeness, posting cadence, and category setup. |
| **Firebase Cloud Persistence** | **YES** | Yes (Guest Mode) | — | Live Cloud Firestore for authenticated users (`users/{userId}`). In-memory isolation for Preview Guest Mode (`continueAsPreviewGuest`). |
| **Direct Social Media Auto-Publishing** | **NO** | No | **YES** | **NOT IMPLEMENTED.** Uses Android System Share Sheet (`Intent.ACTION_SEND`) and internal Saved Posts. |
| **Third-Party Platform Analytics** | **NO** | **YES** | **YES** | **NOT A LIVE API.** Impression graphs, follower counts, and reach metrics are simulated demonstration values. |
| **Image Generation from Scratch by AI** | **NO** | No | **YES** | **GEMINI DOES NOT RENDER IMAGES.** Gemini outputs text copy and visual prompts; native Android Canvas renders the poster. |

---

## 3. Detailed Boundary Specifications

### 3.1 External Social Media Publishing
- **Current Behavior:** Tapping "Publish" or "Share" dispatches an Android system Intent (`Intent.ACTION_SEND` with `image/*` MIME type and post caption). The user selects their target application (Instagram, WhatsApp, Threads, Facebook, LinkedIn) directly from the Android Share Sheet.
- **Why Automated Publishing is Out-of-Scope:** Direct programmatic publishing requires enterprise developer accounts, Meta App Review, Business Verification, and live OAuth2 token exchange with Meta Graph API, LinkedIn Community API, and Google Business Profile API. For the scope of an academic mini-project, reliance on the official Android system Intent framework is the sanctioned, standard mobile workflow.
- **Academic & Documentation Rule:** Never claim that BazaarBuzz automatically publishes or schedules posts directly onto external social networks.

### 3.2 External Social Media Analytics & Metrics
- **Current Behavior:** The Analytics screen visualizes performance trends, post frequency distributions, and engagement metrics.
- **Data Source Reality:**
  - **Presence Health Score:** Authentically computed from local merchant profile completeness, scheduled posts, and marketing activity.
  - **External Metrics (Reach, Impressions, Engagement Rate):** Generated using deterministic heuristic models and local demo state. There is **no live integration** with Meta Insights API, TikTok Analytics, or LinkedIn Page Statistics.
- **Academic & Documentation Rule:** Explicitly describe external analytics as demonstration and workspace activity metrics.

### 3.3 Visual Poster Image Generation
- **Current Behavior:** Merchants receive an instant, high-resolution poster PNG ready to share.
- **Rendering Reality:** 
  - **Gemini AI Role:** Generates structured text copy, layout recommendations (`HERO_OFFER`, etc.), and hexadecimal color palettes.
  - **Android Canvas Role:** `PosterRenderer.kt` draws shapes, measures typography, renders borders, clips viewports, and compiles the final Bitmap.
- **Academic & Documentation Rule:** Avoid phrasing such as "Gemini creates the poster image." State accurately: "Gemini provides creative copy and layout concepts; BazaarBuzz's native Canvas engine renders the final high-resolution poster."

---

## 4. Current Verification Status (Honest Audit)

To prevent misrepresenting automated unit tests as physical device validation:

### 4.1 Unit & Integration Testing (Automated)
- **Status:** **92 / 92 automated tests passing** across 10 test suites (0 failures, 0 errors, 0 skipped).
- **Execution Environment:** Host machine JVM execution using Robolectric and Gradle (`testDebugUnitTest`).
- **Scope:** Verifies coroutine debouncing, cancellation recovery, layout text fitting, offer preservation, presence score calculation, Firebase repository isolation, and Gemini fallback parsing.

### 4.2 Physical Device Verification (Samsung Galaxy S24 Ultra)
- **Completed On-Device Testing:**
  - Firebase Authentication: Email/Password login, registration, persistent session, and sign-out verified.
  - Phase 10 Usability Baseline: Layout rendering, aspect ratio proportioning, and visual prompt copying verified.
- **Pending Physical-Device Testing (For Current Phase 11/12 Build):**
  - Validation of the 6-second fail-fast timeout and 15-second fallback on the physical device network.
  - Verification that the signed `releaseDemo` APK's App Check debug token is accepted by Firebase AI Logic under active enforcement.
  - Verification of live Cloud Firestore writes under production security rules.
  - Investigation of the App Check dashboard's earlier 34% verified / 66% unverified request ratio.
