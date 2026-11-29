# BazaarBuzz — Poster Studio Native Canvas Engine

**Author & Technical Owner:** Nabeela Nizam  
**Source Implementation:** `app/src/main/java/com/example/domain/PosterRenderer.kt`  
**Helper Logic:** `app/src/main/java/com/example/domain/PosterContentHelper.kt`  
**Model Definitions:** `app/src/main/java/com/example/model/BazaarModels.kt`  
**Execution Environment:** On-device Android `android.graphics.Canvas` & `android.graphics.Bitmap`

---

## 1. Engine Purpose & Core Architectural Principle

A central architectural differentiator of BazaarBuzz is its **device-local graphics rendering engine**. 

> [!IMPORTANT]
> **Gemini Does NOT Render Images:**  
> Large Language Models (LLMs) such as Gemini produce structured textual tokens, concepts, marketing copy, and hexadecimal color codes. They do not generate binary image files (JPEG/PNG) in BazaarBuzz. All visual posters are rendered natively on the Android device using `android.graphics.Canvas` and `android.graphics.Paint`. This design delivers:
> 1. **Zero Bandwidth Consumption:** Merchants can modify layouts, headlines, and colors with zero network overhead.
> 2. **Instant Re-rendering:** Edits update the preview canvas in under 100 milliseconds.
> 3. **Deterministic Typography:** Pixel-perfect typography and text boundary enforcement without cloud rendering artifacts.
> 4. **100% Offline Capability:** The engine functions entirely offline without active internet connectivity.

---

## 2. Poster Formats & Aspect Ratios

The engine supports exactly **4 production aspect ratios** defined in `PosterFormat` (`com.example.model`):

| Format Enum | Display Name | Width (px) | Height (px) | Aspect Ratio | Primary Use Case |
| :--- | :--- | :---: | :---: | :---: | :--- |
| `INSTAGRAM_SQUARE` | Instagram Square (1:1) | 1080 | 1080 | 1.0f | Feed posts, WhatsApp profile/catalogs |
| `INSTAGRAM_PORTRAIT` | Instagram Portrait (4:5) | 1080 | 1350 | 0.8f | Instagram feed portrait optimization |
| `INSTAGRAM_STORY` | Instagram Story (9:16) | 1080 | 1920 | 0.5625f | Instagram Stories, WhatsApp Status, Reels covers |
| `PROMO_BANNER` | Promotional Poster (3:4) | 1080 | 1440 | 0.75f | Facebook feed, Google Business Profile updates |

Every rendering operation begins by allocating an in-memory ARGB_8888 bitmap matched to the format:
```kotlin
val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
val canvas = Canvas(bitmap)
```

---

## 3. Layout Engines

BazaarBuzz implements exactly **3 distinct layout engines** defined in `PosterLayoutEngine`:

```text
┌─────────────────────────┐   ┌─────────────────────────┐   ┌─────────────────────────┐
│     HERO_OFFER          │   │  EDITORIAL_MINIMALIST   │   │     BADGE_SHOWCASE      │
├─────────────────────────┤   ├─────────────────────────┤   ├─────────────────────────┤
│ [Header Accent Pill]    │   │ ┌─────────────────────┐ │   │ [Top Category Eyebrow]  │
│                         │   │ │ [Border Inset Frame]│ │   │                         │
│ [BIG PROMINENT HEADLINE]│   │ │                     │ │   │ ┌─────────────────────┐ │
│ (Heavyweight Typeface)  │   │ │ [Elegant Headline]  │ │   │ │   ★ OFFER BADGE ★   │ │
│                         │   │ │ (Serif Typography)  │ │   │ │    (Hero Inset)     │ │
│ ┌─────────────────────┐ │   │ │                     │ │   │ └─────────────────────┘ │
│ │  ★ OFFER BADGE ★    │ │   │ │ [Clean Body Copy]   │ │   │                         │
│ └─────────────────────┘ │   │ │                     │ │   │ [Product/Service Copy]  │
│                         │   │ │ [Minimalist Rule]   │ │   │                         │
│ [Supporting Copy]       │   │ │                     │ │   │ ┌─────────────────────┐ │
│ ┌─────────────────────┐ │   │ │ ┌─────────────────┐ │ │   │ │  [CTA Action Box]   │ │
│ │  [CTA Action Box]   │ │   │ │ │ [CTA Action Box]│ │ │   │ └─────────────────────┘ │
│ └─────────────────────┘ │   │ │ └─────────────────┘ │ │   │                         │
│ [Footer: Biz & Contact] │   │ │ [Footer & Contact]  │ │   │ [Footer: Biz & Contact] │
│                         │   │ └─────────────────────┘ │   │                         │
└─────────────────────────┘   └─────────────────────────┘   └─────────────────────────┘
```

### 3.1 Hero Offer & Big Typography (`HERO_OFFER`)
- **Visual Focus:** High-contrast commercial promotions, seasonal sales, and major announcements.
- **Typographic Hierarchy:** Headline occupies up to 35% of canvas height using bold, heavy sans-serif type.
- **Offer Badge:** Positioned directly below the headline in a prominent rounded rectangular pill with a contrasting background.
- **CTA:** Contained in a solid, high-visibility button container.

### 3.2 Editorial Minimalist (`EDITORIAL_MINIMALIST`)
- **Visual Focus:** Premium branding, artisan goods, wellness salons, and boutique services.
- **Visual Framing:** Draws a double-line or subtle single-line border inset (typically 40–60 px inside the canvas margin).
- **Typographic Hierarchy:** Centered serif or medium sans-serif typography with generous line-spacing and letter-spacing.
- **Offer Badge:** Rendered as an understated decorative ribbon or bracketed text.

### 3.3 Badge & Showcase (`BADGE_SHOWCASE`)
- **Visual Focus:** Food & beverage specials, daily menus, festive greetings, and retail discounts.
- **Visual Hierarchy:** Inverts layout priority by elevating the offer badge into the upper visual anchor of the poster.
- **Offer Badge:** Rendered as a large, eye-catching badge with accent borders or ribbon geometry.
- **Copy:** Positioned beneath the badge with bulleted or well-spaced descriptive lines.

---

## 4. Contextual Templates

The application maps layout engines to **7 contextual templates** defined in `PosterTemplate`:

| Template Enum | Display Name | Default Layout Engine | Recommended Merchant Category |
| :--- | :--- | :--- | :--- |
| `MINIMAL_MODERN` | Minimal Modern | `EDITORIAL_MINIMALIST` | Boutiques, Design Studios, Professional Services |
| `BOLD_PROMOTIONAL` | Bold Promotional | `HERO_OFFER` | Clearance Sales, Flash Offers, Electronics |
| `ELEGANT_SALON` | Elegant & Wellness | `EDITORIAL_MINIMALIST` | Salons, Spas, Skincare, Luxury Goods |
| `CAFE_FOOD` | Café & Food Special | `BADGE_SHOWCASE` | Restaurants, Bakeries, Food Trucks, Cafés |
| `RETAIL_SPOTLIGHT` | Retail Product | `HERO_OFFER` | Grocery, Apparel, Hardware, General Retail |
| `FESTIVAL_OFFER` | Festival Celebration | `BADGE_SHOWCASE` | Diwali, Eid, Christmas, New Year Specials |
| `SERVICE_EXPERT` | Local Services | `EDITORIAL_MINIMALIST` | Repair, Tutoring, Plumbing, Healthcare |

---

## 5. Dynamic Text Fitting & Anti-Clipping Algorithm

To prevent text clipping, overlapping containers, or awkward word-breaks across different screen densities and aspect ratios, `PosterRenderer.kt` implements a deterministic auto-shrinking text measurement algorithm:

```kotlin
data class TextFitResult(
    val lines: List<String>,
    val fontSize: Float,
    val lineHeight: Float,
    val totalHeight: Float
)
```

### Algorithm Workflow (`fitText`):
1. **Normalization:** Trims extra whitespace and normalizes single spaces.
2. **Iterative Size Decrement:** Begins at `initialFontSize` and measures word-wrapped lines using `wrapText(cleanText, paint, maxWidth)`.
3. **Constraint Check:** If `lines.size <= maxLines` and `lines.size * lineHeight <= maxHeight`, returns the fitted result.
4. **Step-down:** If constraints are violated, decreases `fontSize` by 2.0f and re-evaluates until `minFontSize` is reached.
5. **Graceful Ellipsizing:** If text still exceeds boundaries at `minFontSize`, the algorithm truncates lines to `allowedLines = (maxHeight / lineHeight).toInt()` and appends `"..."` to the final line.

This guarantees that headlines never overflow their bounding containers regardless of length.

---

## 6. Promotional Offer Preservation & Empty Badge Handling

Implemented in `PosterContentHelper.kt`, the offer derivation pipeline enforces strict rules:

### 6.1 Exact Preservation
User-entered promotional offers are preserved verbatim without overriding them with arbitrary marketing placeholders:
- Discount percentages: `"20% OFF"`, `"Flat 50% discount"` &rarr; `"50% OFF"`
- Bundles: `"Buy 1 Get 1 Free"`, `"BOGO"` &rarr; `"BUY 1 GET 1"`
- Free services: `"Free Home Delivery"` &rarr; `"FREE DELIVERY"`
- Custom deals: `"Weekend Special Combo"` &rarr; `"WEEKEND SPECIAL"`

### 6.2 No Fake Badges
When the promotional offer field is left blank:
- `deriveOfferBadgeText` returns an empty string `""`.
- All 3 layout engines check `hasBadge = config.offerBadgeText.isNotBlank()`.
- When false, badge drawing is **completely omitted**.
- The vertical canvas space is dynamically reallocated to the headline and supporting text, eliminating empty pill shapes or broken borders.

---

## 7. AI Poster Director Review Card

When a merchant taps **"Generate AI Concept"**, Gemini generates an AI concept (headline, supporting text, color palette, and layout suggestion).

Rather than overwriting the user's active canvas destructively:
1. The concept is presented in a floating **Suggestion Review Card** in `PosterStudioScreen`.
2. The user has two explicit choices:
   - **"Apply AI Concept to Poster"**: Transfers the suggested headline, colors, and layout into the active canvas.
   - **"Dismiss"**: Discards the suggestion, leaving active user edits untouched.
3. **Offline Transparency**: If the network is unavailable or fallback templates are used, the review card explicitly displays **`"Template Suggestion (Offline)"`** with a clear disclaimer.

---

## 8. Export & Android Intent Integration

Rendered bitmaps are saved as PNG files in the application's secure cache directory:
```kotlin
val outputDir = File(context.cacheDir, "posters").apply { mkdirs() }
val outputFile = File(outputDir, "bazaarbuzz_poster_${System.currentTimeMillis()}.png")
```

The file is shared via standard Android `Intent.ACTION_SEND` using `androidx.core.content.FileProvider`, allowing merchants to share directly to Instagram, WhatsApp, Facebook, or any installed messaging client.
