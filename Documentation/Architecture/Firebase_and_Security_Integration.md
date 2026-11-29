# BazaarBuzz — Firebase & Security Integration Architecture

**Author & Technical Owner:** Nabeela Nizam  
**Firebase Project ID:** `bazaarbuzz-aff5a` (Project Number: `765327902880`)  
**Android Application ID:** `com.bazaarbuzz.app` (Namespace: `com.example`)  
**Firebase BoM Version:** `34.17.0` (`firebase-ai:17.15.0`)  
**Review Date:** November 2026 (Phase 12 Configuration Review)

---

## 1. Firebase System Architecture

BazaarBuzz integrates four core Firebase services to provide enterprise-grade authentication, reactive cloud storage, generative AI orchestration, and anti-abuse protection:

```text
┌────────────────────────────────────────────────────────────────────────┐
│                        ANDROID APPLICATION CLIENT                      │
│                                                                        │
│   ┌───────────────────┐    ┌───────────────────┐   ┌─────────────────┐ │
│   │   Firebase Auth   │    │  Cloud Firestore  │   │Firebase AI Logic│ │
│   │  (Email/Password) │    │  (Reactive Sync)  │   │  (Dual-Model)   │ │
│   └─────────┬─────────┘    └─────────┬─────────┘   └────────┬────────┘ │
│             │                        │                      │          │
│             └──────────────┬─────────┴──────────────────────┘          │
│                            │ Protected by                              │
│             ┌──────────────▼─────────────────────────┐                 │
│             │           Firebase App Check           │                 │
│             │  (Play Integrity / Debug Provider Split)│                 │
│             └────────────────────────────────────────┘                 │
└────────────────────────────────────┬───────────────────────────────────┘
                                     │ HTTPS / gRPC with App Check Token
                                     ▼
┌────────────────────────────────────────────────────────────────────────┐
│                        FIREBASE BACKEND SERVICES                       │
│                                                                        │
│   • Firebase Authentication: User accounts & credential verification   │
│   • Cloud Firestore: users/{userId} documents & security rules         │
│   • Firebase AI Logic: Gemini Developer API (3.8-flash & 3.5-flash-lite)│
│   • App Check Attestation: Google Play Integrity backend               │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Firebase Authentication & Session Lifecycle

### 2.1 Provider Configuration
- **Sign-in Provider:** Email/Password authentication is active and enabled in the Firebase Console.
- **Physical-Device Verification:** Successfully verified during Phase 8 and Phase 10 testing on a Samsung Galaxy S24 Ultra, confirming correct credentials, invalid credential rejection, session persistence across process death, and clean sign-out.

### 2.2 Preview Guest Mode Isolation
For demonstration purposes and prospective merchants evaluating the app:
- Users can enter via **`continueAsPreviewGuest()`** in `FirebaseBazaarRepository.kt`.
- The session is pre-seeded with in-memory demonstration data (Deccan Chai profile).
- **Strict Network Isolation:** Guest operations do **NOT** write to Cloud Firestore, safeguarding the production database from orphaned or transient demonstration records.

---

## 3. Cloud Firestore & Security Rules

### 3.1 Data Schema
All private merchant data is partitioned strictly by authenticated user ID (`userId`):

```text
users/
└── {userId}/                           <-- Merchant Business Profile & Preferences
    ├── posts/
    │   └── {postId}                    <-- MarketingPost documents
    └── metadata/
        └── {docId}                     <-- Sync timestamps & workspace statistics
```

### 3.2 Production Security Rules (`firestore.rules`)
Cloud Firestore rules enforce strict document ownership checks:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Allow users to access only their own user document and subcollections
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;

      // Match all nested documents within the user's subcollections
      match /{allSubcollections=**} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }

    // Default deny all other reads and writes
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

### 3.3 Rule Security Properties
- **Authentication Required:** Anonymous or unauthenticated requests are unconditionally rejected.
- **Strict User Isolation:** A user authenticated with `UID_A` can neither read nor write documents belonging to `UID_B`.
- **Inherited Subcollection Protection:** Nested `/posts` and `/metadata` collections inherit the same `request.auth.uid == userId` boundary.
- **Catch-All Deny:** Any collections outside `/users/{userId}` are denied by default.

---

## 4. Firebase AI Logic & Dual-Model Gemini Architecture

Generative AI capabilities are accessed directly from Android through the official **Firebase AI Logic SDK** (`libs.firebase.ai` via Firebase BoM 34.17.0):

```kotlin
Firebase.aiLogic(backend = FirebaseAI.googleAI())
```

### 4.1 Model IDs & Timeout Matrix
BazaarBuzz employs an autonomous dual-model failover mechanism:

| Tier | Model ID | Timeout Guard | Purpose |
| :--- | :--- | :---: | :--- |
| **Primary** | `gemini-3.8-flash` | **6 seconds** (`PRIMARY_TIMEOUT_MS = 6_000L`) | High-quality reasoning, creative post generation, and structured concept extraction. |
| **Fallback** | `gemini-3.5-flash-lite` | **15 seconds** (`FALLBACK_TIMEOUT_MS = 15_000L`) | Graceful failover under server congestion, network spikes, or upstream timeouts. |

### 4.2 Fail-Fast Resilience & Fallback Rationale
In earlier testing, server congestion on `gemini-3.8-flash` combined with a generous 25-second timeout caused UI stalls of up to 2 minutes. The primary timeout was tightened to **6 seconds**:
1. If the primary model responds within 6 seconds, the high-quality concept is parsed immediately.
2. If `gemini-3.8-flash` times out or returns `SERVICE_UNAVAILABLE`, the system immediately fails over to `gemini-3.5-flash-lite`.
3. If both models fail or if the device is completely offline, local pre-compiled template defaults are loaded instantly.

### 4.3 Honest Fallback Parsing (`parsePosterConceptOutput`)
To prevent malformed or partial AI text from masquerading as a successful generation:
- `parsePosterConceptOutput()` validates the presence of required structural tags (`HEADLINE:` and `BODY:`).
- If the response is blank, malformed, or unparseable, the system assigns pre-validated local defaults and explicitly sets **`isTemplateFallback = true`**.
- The UI review card informs the merchant: `"Template Suggestion (Offline)"`.

### 4.4 Error Categorization Taxonomy
`GeminiContentService.kt` maps raw exceptions into actionable error categories:
- `[TIMEOUT]`: Client-side coroutine timeout exceeded.
- `[SERVICE_UNAVAILABLE]`: Upstream Google AI servers experiencing temporary load spikes.
- `[QUOTA_EXCEEDED]`: Rate limit or HTTP 429 quota exhaustion.
- `[APP_CHECK_UNVERIFIED]`: Request rejected due to invalid or absent App Check attestation token.
- `[AUTH_ERROR]`: Firebase authentication token failure.
- `[NETWORK_UNAVAILABLE]`: Device lacks active network connectivity.
- `[UNKNOWN]`: Unclassified runtime exceptions.

---

## 5. Firebase App Check Multi-Variant Architecture

Firebase App Check protects backend resources (Firebase AI Logic and Cloud Firestore) from abuse, unauthorized access, and billing attacks.

### 5.1 Multi-Variant Provider Split
Because physical device sideloading (via ADB or direct APK distribution) does not route through the Google Play Store, Play Integrity attestation cannot succeed for sideloaded development or demo builds. BazaarBuzz resolves this through a multi-variant provider architecture using `AppCheckInstaller`:

| Build Variant | Gradle Build Type | App Check Provider Factory | Target Deployment |
| :--- | :--- | :--- | :--- |
| **`debug`** | `debug` | `DebugAppCheckProviderFactory` | Android Studio emulator and local development. |
| **`releaseDemo`** | `releaseDemo` | `DebugAppCheckProviderFactory` | Sideloaded physical devices (e.g., Samsung Galaxy S24 Ultra demo). Signed with production release key and minified. |
| **`release`** | `release` | `PlayIntegrityAppCheckProviderFactory` | Production Google Play Store candidate. Requires genuine Play Store distribution for token attestation. |

### 5.2 Implementation Breakdown
- **Common Interface (`app/src/main/.../AppCheckInstaller.kt`):**
  ```kotlin
  interface AppCheckInstaller { fun install() }
  ```
- **Demo Provider (`app/src/releaseDemo/.../ReleaseDemoAppCheckInstaller.kt`):**
  ```kotlin
  class ReleaseDemoAppCheckInstaller : AppCheckInstaller {
      override fun install() {
          FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
              DebugAppCheckProviderFactory.getInstance()
          )
      }
  }
  ```
- **Production Provider (`app/src/release/.../PlayIntegrityAppCheckInstaller.kt`):**
  ```kotlin
  class PlayIntegrityAppCheckInstaller : AppCheckInstaller {
      override fun install() {
          FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
              PlayIntegrityAppCheckProviderFactory.getInstance()
          )
      }
  }
  ```

### 5.3 Console Registration & Enforcement Status (Phase 12 Audit)
Inspected in Firebase Console on 28 November 2026:
- **Play Integrity Registration:** Android app registered; production SHA-256 certificate registered (`2B:9F:AF:97:40:86:77:40:03:C7:7D:52:F2:4B:64:2C:10:0C:81:AB:07:0F:85:31:4C:A4:8B:C8:39:C3:5D:3B`).
- **Registered Debug Tokens:** Three authorized debug tokens are registered for testing (Samsung S24 Ultra Antigravity Debug, S24 Ultra College Demo, BazaarBuzz Pixel Emulator). *Token values are strictly confidential and never stored in repository files.*
- **Observed Enforcement Modes:**
  - **Firebase AI Logic:** **Basic — Enforced**
  - **Cloud Firestore:** **Monitoring**
  - **Firebase Authentication:** **Monitoring**
- **AI Monitoring:** Enabled with 100% sampling rate.

---

## 6. Pending Runtime Verifications

> [!NOTE]
> While all configuration settings, security rules, and code bindings are verified, live end-to-end runtime request validation is deferred to the physical-device testing stage on the Samsung Galaxy S24 Ultra:
> 1. Confirm that the installed `releaseDemo` APK's App Check debug token is successfully accepted by Firebase AI Logic under enforcement.
> 2. Confirm that live Gemini post generation succeeds on-device with App Check enforcement active.
> 3. Confirm that live Firestore authenticated reads and writes execute successfully under active security rules.
> 4. Investigate the App Check metrics dashboard regarding the earlier 34% verified / 66% unverified ratio observed during initial testing.
