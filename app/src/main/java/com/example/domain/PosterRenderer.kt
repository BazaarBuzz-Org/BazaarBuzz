package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.PosterDesignConfig
import com.example.model.PosterFormat
import com.example.model.PosterLayoutEngine
import com.example.model.PosterTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Native Android Canvas/Bitmap rendering engine for high-resolution marketing posters.
 * Features 3 structurally distinct layout engines:
 * 1. HERO_OFFER: High-impact display typography, angled dynamic geometry, floating offer badge.
 * 2. EDITORIAL_MINIMALIST: Asymmetric modern magazine style, delicate divider rules, generous whitespace.
 * 3. BADGE_SHOWCASE: Symmetrical artisan emblem showcase, ornamental concentric rings, corner flourishes.
 *
 * Includes procedural vector Canvas motifs tailored to business categories (Cafe, Wellness, Retail, Services, Festival),
 * and dynamically adapts across all 4 aspect ratios (1:1, 4:5, 9:16, 3:4).
 */
object PosterRenderer {

    suspend fun renderPoster(
        context: Context,
        config: PosterDesignConfig,
        profile: BusinessProfile
    ): File = withContext(Dispatchers.IO) {
        val width = config.format.widthPx
        val height = config.format.heightPx

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val primaryColor = parseColorSafe(config.primaryColorHex, Color.parseColor("#1D3A2F"))
        val accentColor = parseColorSafe(config.accentColorHex, Color.parseColor("#F5B731"))
        val bgColor = parseColorSafe(config.backgroundColorHex, Color.parseColor("#FDFBF7"))

        // Dispatch to the active layout engine
        val engine = config.layoutEngine
        when (engine) {
            PosterLayoutEngine.HERO_OFFER -> {
                renderHeroOfferLayout(canvas, width, height, primaryColor, accentColor, bgColor, config, profile)
            }
            PosterLayoutEngine.EDITORIAL_MINIMALIST -> {
                renderEditorialMinimalistLayout(canvas, width, height, primaryColor, accentColor, bgColor, config, profile)
            }
            PosterLayoutEngine.BADGE_SHOWCASE -> {
                renderBadgeShowcaseLayout(canvas, width, height, primaryColor, accentColor, bgColor, config, profile)
            }
        }

        // Export Bitmap to PNG file
        val outputDir = File(context.cacheDir, "posters").apply { mkdirs() }
        val outputFile = File(outputDir, "bazaarbuzz_poster_${System.currentTimeMillis()}.png")

        FileOutputStream(outputFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }

        outputFile
    }

    // =========================================================================
    // LAYOUT ENGINE 1: HERO OFFER & BIG TYPOGRAPHY
    // =========================================================================
    private fun renderHeroOfferLayout(
        canvas: Canvas,
        width: Int,
        height: Int,
        primaryColor: Int,
        accentColor: Int,
        bgColor: Int,
        config: PosterDesignConfig,
        profile: BusinessProfile
    ) {
        val w = width.toFloat()
        val h = height.toFloat()

        // 1. Base background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Bold angled dynamic header shape
        val headerHeight = (h * 0.28f).coerceIn(280f, 480f)
        val headerPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, headerHeight * 0.85f)
            lineTo(0f, headerHeight)
            close()
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(headerPath, headerPaint)

        // Accent slant stripe
        val stripePath = Path().apply {
            moveTo(0f, headerHeight)
            lineTo(w, headerHeight * 0.85f)
            lineTo(w, headerHeight * 0.85f + 18f)
            lineTo(0f, headerHeight + 18f)
            close()
        }
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(stripePath, stripePaint)

        // 3. Category tag & Business Name in Header
        val categoryText = profile.category.displayName.uppercase()
        val bizName = config.businessName.ifBlank { profile.businessName.ifBlank { "Local Business" } }

        // Category Tag Pill in Header
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val tagTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val tagWidth = tagTextPaint.measureText(categoryText) + 48f
        val tagRect = RectF(60f, 60f, 60f + tagWidth, 110f)
        canvas.drawRoundRect(tagRect, 25f, 25f, tagPaint)
        canvas.drawText(categoryText, tagRect.centerX(), 96f, tagTextPaint)

        // Business Name
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(bizName, 60f, 175f, namePaint)

        // Background procedural vector motif (subtle watermark)
        drawCategoryVectorMotif(
            canvas = canvas,
            cx = w - 160f,
            cy = h * 0.50f,
            size = 280f,
            color = primaryColor,
            alpha = 22,
            category = profile.category
        )

        // 4. Headline (Prominent, High-Contrast Display)
        var currentY = headerHeight + 60f
        val headline = config.headline.ifBlank { "Unbeatable Special Offer" }
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headlineLines = wrapText(headline, headlinePaint, w - 120f)
        for (line in headlineLines) {
            canvas.drawText(line, w / 2f, currentY, headlinePaint)
            currentY += 84f
        }

        // 5. Floating High-Energy Offer Badge
        val badgeText = config.offerBadgeText.ifBlank { "SPECIAL DEAL" }.uppercase()
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bWidth = (badgeTextPaint.measureText(badgeText) + 70f).coerceAtLeast(320f)
        val bHeight = 74f
        val badgeRect = RectF((w - bWidth) / 2f, currentY + 10f, (w + bWidth) / 2f, currentY + 10f + bHeight)
        canvas.drawRoundRect(badgeRect, 20f, 20f, badgePaint)
        canvas.drawText(badgeText, badgeRect.centerX(), badgeRect.centerY() + 13f, badgeTextPaint)
        currentY += bHeight + 40f

        // 6. Supporting text card
        val supporting = config.supportingText.ifBlank {
            "Visit our neighborhood store today to experience handcrafted quality and authentic service."
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
            alpha = 150
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val bodyLines = wrapText(supporting, bodyPaint, w - 180f)
        val cardHeight = (bodyLines.size * 54f) + 60f
        val cardRect = RectF(60f, currentY, w - 60f, currentY + cardHeight)
        canvas.drawRoundRect(cardRect, 24f, 24f, cardPaint)
        canvas.drawRoundRect(cardRect, 24f, 24f, cardStroke)

        var textY = currentY + 52f
        for (line in bodyLines) {
            canvas.drawText(line, w / 2f, textY, bodyPaint)
            textY += 54f
        }
        currentY += cardHeight + 36f

        // 7. Bold CTA Button
        drawCallToAction(canvas, width, currentY, primaryColor, accentColor, config)

        // 8. Footer
        drawFooter(canvas, width, height, primaryColor, accentColor, config, profile)
    }

    // =========================================================================
    // LAYOUT ENGINE 2: EDITORIAL & MINIMALIST
    // =========================================================================
    private fun renderEditorialMinimalistLayout(
        canvas: Canvas,
        width: Int,
        height: Int,
        primaryColor: Int,
        accentColor: Int,
        bgColor: Int,
        config: PosterDesignConfig,
        profile: BusinessProfile
    ) {
        val w = width.toFloat()
        val h = height.toFloat()

        // 1. Base Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Elegant double hairline border
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
            alpha = 90
        }
        canvas.drawRect(44f, 44f, w - 44f, h - 44f, outerBorder)

        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            alpha = 140
        }
        canvas.drawRect(56f, 56f, w - 56f, h - 56f, innerBorder)

        // 3. Header: Refined letter-spaced category label & business name
        val categoryText = "—  ${profile.category.displayName.uppercase()}  —"
        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(categoryText, 90f, 130f, catPaint)

        val bizName = config.businessName.ifBlank { profile.businessName.ifBlank { "Artisan Merchant" } }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 58f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(bizName, 90f, 205f, namePaint)

        // Fine horizontal divider line
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 2.5f
        }
        canvas.drawLine(90f, 235f, 320f, 235f, linePaint)

        // Subtle decorative botanical/category motif on top-right
        drawCategoryVectorMotif(
            canvas = canvas,
            cx = w - 160f,
            cy = 170f,
            size = 140f,
            color = primaryColor,
            alpha = 40,
            category = profile.category
        )

        // 4. Headline: Asymmetric Left-Aligned Typography
        var currentY = 330f
        val headline = config.headline.ifBlank { "Modern Craft, Timeless Quality" }
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 68f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val headlineLines = wrapText(headline, headlinePaint, w - 180f)
        for (line in headlineLines) {
            canvas.drawText(line, 90f, currentY, headlinePaint)
            currentY += 82f
        }

        currentY += 24f

        // Tag / Offer line in Minimalist style
        val offerText = "[ ${config.offerBadgeText.ifBlank { "CURATED SPECIAL" }.uppercase()} ]"
        val offerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(offerText, 90f, currentY, offerPaint)
        currentY += 50f

        // 5. Supporting Text (Spacious, set directly with generous line height, NO heavy white card)
        val supporting = config.supportingText.ifBlank {
            "Dedicated to perfecting the local craft. Step into our space and immerse yourself in warmth and attention to detail."
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 60, 60)
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        val bodyLines = wrapText(supporting, bodyPaint, w - 180f)
        for (line in bodyLines) {
            canvas.drawText(line, 90f, currentY, bodyPaint)
            currentY += 56f
        }

        currentY += 30f

        // 6. Minimalist Outlined CTA Button
        val cta = config.callToAction.ifBlank { "Discover In Store" }.uppercase()
        val ctaBtnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val ctaTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val btnWidth = ctaTextPaint.measureText(cta) + 90f
        val btnHeight = 84f
        val btnRect = RectF(90f, currentY, 90f + btnWidth, currentY + btnHeight)
        canvas.drawRoundRect(btnRect, 16f, 16f, ctaBtnPaint)

        // Accent dash inside button
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 4f
        }
        canvas.drawLine(115f, btnRect.centerY(), 135f, btnRect.centerY(), dashPaint)
        canvas.drawText(cta, 155f, btnRect.centerY() + 13f, ctaTextPaint)

        // 7. Refined Editorial Footer
        drawFooter(canvas, width, height, primaryColor, accentColor, config, profile)
    }

    // =========================================================================
    // LAYOUT ENGINE 3: BADGE & SHOWCASE
    // =========================================================================
    private fun renderBadgeShowcaseLayout(
        canvas: Canvas,
        width: Int,
        height: Int,
        primaryColor: Int,
        accentColor: Int,
        bgColor: Int,
        config: PosterDesignConfig,
        profile: BusinessProfile
    ) {
        val w = width.toFloat()
        val h = height.toFloat()

        // 1. Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Top Banner band
        val bannerHeight = 150f
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, w, bannerHeight, bannerPaint)

        // Accent trim below top banner
        val trimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, bannerHeight, w, bannerHeight + 14f, trimPaint)

        // Business Name in Top Banner
        val bizName = config.businessName.ifBlank { profile.businessName.ifBlank { "Artisan Special" } }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(bizName, w / 2f, 96f, namePaint)

        // Decorative corner flourishes
        drawCornerFlourishes(canvas, w, h, accentColor)

        // 3. Central Symmetrical Emblem / Showcase Badge
        val emblemCenterY = (h * 0.36f).coerceIn(380f, 620f)
        val emblemRadius = (w * 0.23f).coerceIn(180f, 250f)

        // Outer concentric ring
        val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawCircle(w / 2f, emblemCenterY, emblemRadius, outerRing)

        // Inner dashed ring
        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            alpha = 150
        }
        canvas.drawCircle(w / 2f, emblemCenterY, emblemRadius - 16f, innerRing)

        // Inner disk fill
        val diskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            alpha = 240
        }
        canvas.drawCircle(w / 2f, emblemCenterY, emblemRadius - 18f, diskPaint)

        // Vector motif drawn inside the central emblem
        drawCategoryVectorMotif(
            canvas = canvas,
            cx = w / 2f,
            cy = emblemCenterY - 20f,
            size = emblemRadius * 1.1f,
            color = primaryColor,
            alpha = 180,
            category = profile.category
        )

        // Emblem Banner Ribbon
        val badgeText = config.offerBadgeText.ifBlank { "SIGNATURE SPECIAL" }.uppercase()
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.FILL
        }
        val ribbonTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val rWidth = ribbonTextPaint.measureText(badgeText) + 60f
        val ribbonRect = RectF((w - rWidth) / 2f, emblemCenterY + emblemRadius - 38f, (w + rWidth) / 2f, emblemCenterY + emblemRadius + 16f)
        canvas.drawRoundRect(ribbonRect, 14f, 14f, ribbonPaint)

        val ribbonBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(ribbonRect, 14f, 14f, ribbonBorder)
        canvas.drawText(badgeText, ribbonRect.centerX(), ribbonRect.centerY() + 10f, ribbonTextPaint)

        // 4. Headline (Symmetrically positioned below emblem)
        var currentY = emblemCenterY + emblemRadius + 70f
        val headline = config.headline.ifBlank { "Experience The Signature Taste" }
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 66f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headlineLines = wrapText(headline, headlinePaint, w - 140f)
        for (line in headlineLines) {
            canvas.drawText(line, w / 2f, currentY, headlinePaint)
            currentY += 76f
        }

        currentY += 16f

        // 5. Supporting Copy (Balanced centered text)
        val supporting = config.supportingText.ifBlank {
            "Crafted with tradition and pure ingredients. Visit our neighborhood location to enjoy exclusive specials."
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val bodyLines = wrapText(supporting, bodyPaint, w - 200f)
        for (line in bodyLines) {
            canvas.drawText(line, w / 2f, currentY, bodyPaint)
            currentY += 50f
        }

        currentY += 28f

        // 6. Symmetrical CTA Pill Button
        drawCallToAction(canvas, width, currentY, primaryColor, accentColor, config)

        // 7. Footer
        drawFooter(canvas, width, height, primaryColor, accentColor, config, profile)
    }

    // =========================================================================
    // PROCEDURAL VECTOR MOTIFS TAILORED TO BUSINESS CATEGORIES
    // =========================================================================
    private fun drawCategoryVectorMotif(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        color: Int,
        alpha: Int,
        category: BusinessCategory
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.alpha = alpha
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (category) {
            BusinessCategory.CAFE_BAKERY -> {
                // Steaming Coffee Cup & Rising Aroma Curls
                val cupW = size * 0.45f
                val cupH = size * 0.35f
                val cupTop = cy
                val cupBottom = cy + cupH

                // Cup Body
                val cupPath = Path().apply {
                    moveTo(cx - cupW / 2f, cupTop)
                    lineTo(cx + cupW / 2f, cupTop)
                    quadTo(cx + cupW / 2f, cupBottom, cx + cupW / 3f, cupBottom)
                    lineTo(cx - cupW / 3f, cupBottom)
                    quadTo(cx - cupW / 2f, cupBottom, cx - cupW / 2f, cupTop)
                }
                canvas.drawPath(cupPath, paint)

                // Cup Handle
                val handlePath = Path().apply {
                    moveTo(cx + cupW / 2f, cupTop + 15f)
                    cubicTo(
                        cx + cupW / 2f + 35f, cupTop + 15f,
                        cx + cupW / 2f + 35f, cupBottom - 15f,
                        cx + cupW / 2f - 5f, cupBottom - 15f
                    )
                }
                canvas.drawPath(handlePath, paint)

                // Cup Saucer
                canvas.drawLine(cx - cupW * 0.7f, cupBottom + 10f, cx + cupW * 0.7f, cupBottom + 10f, paint)

                // Rising Steam Aroma Waves (3 wavy curls)
                val steamPaint = Paint(paint).apply { strokeWidth = 4f }
                for (i in -1..1) {
                    val offsetX = i * 26f
                    val steamPath = Path().apply {
                        moveTo(cx + offsetX, cupTop - 15f)
                        quadTo(cx + offsetX - 15f, cupTop - 45f, cx + offsetX, cupTop - 75f)
                        quadTo(cx + offsetX + 15f, cupTop - 105f, cx + offsetX, cupTop - 135f)
                    }
                    canvas.drawPath(steamPath, steamPaint)
                }
            }

            BusinessCategory.SALON_WELLNESS -> {
                // Organic Lotus / Botanical Leaf Curves
                val lotusW = size * 0.40f
                val lotusH = size * 0.50f

                // Central Petal
                val centerPetal = Path().apply {
                    moveTo(cx, cy - lotusH / 2f)
                    cubicTo(cx + lotusW * 0.3f, cy - lotusH * 0.2f, cx + lotusW * 0.2f, cy + lotusH * 0.3f, cx, cy + lotusH / 2f)
                    cubicTo(cx - lotusW * 0.2f, cy + lotusH * 0.3f, cx - lotusW * 0.3f, cy - lotusH * 0.2f, cx, cy - lotusH / 2f)
                }
                canvas.drawPath(centerPetal, paint)

                // Left Petal
                val leftPetal = Path().apply {
                    moveTo(cx, cy + lotusH / 2f)
                    cubicTo(cx - lotusW * 0.4f, cy + lotusH * 0.2f, cx - lotusW * 0.7f, cy - lotusH * 0.1f, cx - lotusW * 0.5f, cy - lotusH * 0.3f)
                    cubicTo(cx - lotusW * 0.3f, cy - lotusH * 0.1f, cx - lotusW * 0.1f, cy + lotusH * 0.2f, cx, cy + lotusH / 2f)
                }
                canvas.drawPath(leftPetal, paint)

                // Right Petal
                val rightPetal = Path().apply {
                    moveTo(cx, cy + lotusH / 2f)
                    cubicTo(cx + lotusW * 0.4f, cy + lotusH * 0.2f, cx + lotusW * 0.7f, cy - lotusH * 0.1f, cx + lotusW * 0.5f, cy - lotusH * 0.3f)
                    cubicTo(cx + lotusW * 0.3f, cy - lotusH * 0.1f, cx + lotusW * 0.1f, cy + lotusH * 0.2f, cx, cy + lotusH / 2f)
                }
                canvas.drawPath(rightPetal, paint)
            }

            BusinessCategory.RETAIL_BOUTIQUE -> {
                // Modern Shopping Bag Silhouette with Handles
                val bagW = size * 0.46f
                val bagH = size * 0.50f
                val bagTop = cy - bagH / 3f
                val bagBottom = cy + bagH * 0.6f

                // Bag Outline
                val bagPath = Path().apply {
                    moveTo(cx - bagW / 2f, bagTop)
                    lineTo(cx + bagW / 2f, bagTop)
                    lineTo(cx + bagW * 0.45f, bagBottom)
                    lineTo(cx - bagW * 0.45f, bagBottom)
                    close()
                }
                canvas.drawPath(bagPath, paint)

                // Curved Bag Handle
                val handlePath = Path().apply {
                    moveTo(cx - bagW * 0.22f, bagTop)
                    cubicTo(cx - bagW * 0.22f, bagTop - 50f, cx + bagW * 0.22f, bagTop - 50f, cx + bagW * 0.22f, bagTop)
                }
                canvas.drawPath(handlePath, paint)
            }

            BusinessCategory.HOME_SERVICES -> {
                // Quality Seal / Shield
                val shieldW = size * 0.42f
                val shieldH = size * 0.52f
                val sTop = cy - shieldH / 2f

                val shieldPath = Path().apply {
                    moveTo(cx, sTop)
                    lineTo(cx + shieldW / 2f, sTop + 20f)
                    lineTo(cx + shieldW / 2f, sTop + shieldH * 0.6f)
                    quadTo(cx, sTop + shieldH, cx, sTop + shieldH)
                    quadTo(cx - shieldW / 2f, sTop + shieldH * 0.6f, cx - shieldW / 2f, sTop + shieldH * 0.6f)
                    lineTo(cx - shieldW / 2f, sTop + 20f)
                    close()
                }
                canvas.drawPath(shieldPath, paint)

                // Checkmark in center
                val checkPath = Path().apply {
                    moveTo(cx - 24f, cy)
                    lineTo(cx - 6f, cy + 20f)
                    lineTo(cx + 28f, cy - 20f)
                }
                canvas.drawPath(checkPath, paint)
            }

            else -> {
                // Festive 8-point celebration starburst
                val starR = size * 0.35f
                val starPath = Path()
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45).toDouble())
                    val r = if (i % 2 == 0) starR else starR * 0.45f
                    val px = (cx + r * Math.cos(angle)).toFloat()
                    val py = (cy + r * Math.sin(angle)).toFloat()
                    if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                }
                starPath.close()
                canvas.drawPath(starPath, paint)
            }
        }
    }

    private fun drawCornerFlourishes(canvas: Canvas, w: Float, h: Float, color: Int) {
        val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            alpha = 140
        }
        val len = 48f
        val pad = 36f

        // Top Left
        canvas.drawLine(pad, pad + 160f, pad + len, pad + 160f, fPaint)
        canvas.drawLine(pad, pad + 160f, pad, pad + 160f + len, fPaint)

        // Top Right
        canvas.drawLine(w - pad - len, pad + 160f, w - pad, pad + 160f, fPaint)
        canvas.drawLine(w - pad, pad + 160f, w - pad, pad + 160f + len, fPaint)

        // Bottom Left
        canvas.drawLine(pad, h - pad - 120f, pad + len, h - pad - 120f, fPaint)
        canvas.drawLine(pad, h - pad - 120f, pad, h - pad - 120f - len, fPaint)

        // Bottom Right
        canvas.drawLine(w - pad - len, h - pad - 120f, w - pad, h - pad - 120f, fPaint)
        canvas.drawLine(w - pad, h - pad - 120f, w - pad, h - pad - 120f - len, fPaint)
    }

    // =========================================================================
    // COMMON HELPERS: CTA BUTTON, FOOTER, COLOR PARSER, TEXT WRAPPER
    // =========================================================================
    private fun drawCallToAction(
        canvas: Canvas,
        width: Int,
        startY: Float,
        primaryColor: Int,
        accentColor: Int,
        config: PosterDesignConfig
    ): Float {
        val cta = config.callToAction.ifBlank { "Visit Us Today" }.uppercase()

        val buttonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val textBounds = Rect()
        textPaint.getTextBounds(cta, 0, cta.length, textBounds)
        val buttonWidth = (textBounds.width() + 120f).coerceIn(400f, width - 160f)
        val buttonHeight = 100f

        val left = (width - buttonWidth) / 2f
        val rect = RectF(left, startY, left + buttonWidth, startY + buttonHeight)

        canvas.drawRoundRect(rect, buttonHeight / 2f, buttonHeight / 2f, buttonPaint)
        canvas.drawText(cta, width / 2f, startY + (buttonHeight / 2f) + 16f, textPaint)

        return startY + buttonHeight
    }

    private fun drawFooter(
        canvas: Canvas,
        width: Int,
        height: Int,
        primaryColor: Int,
        accentColor: Int,
        config: PosterDesignConfig,
        profile: BusinessProfile
    ) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            strokeWidth = 2f
            alpha = 70
        }

        val footerTop = height - 150f
        canvas.drawLine(80f, footerTop, width - 80f, footerTop, dividerPaint)

        // Contact details
        val handle = profile.websiteOrHandle.ifBlank { "@${profile.businessName.lowercase().replace(" ", "")}" }
        val phone = profile.contactPhone.ifBlank { "" }
        val city = profile.neighborhoodCity.ifBlank { "" }

        val infoParts = listOfNotNull(
            city.takeIf { it.isNotBlank() },
            handle.takeIf { it.isNotBlank() },
            phone.takeIf { it.isNotBlank() }
        ).joinToString("  •  ")

        canvas.drawText(infoParts, width / 2f, footerTop + 48f, footerPaint)

        // Operating hours & watermark
        footerPaint.textSize = 24f
        footerPaint.alpha = 150
        footerPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        val hours = profile.operatingHours.takeIf { it.isNotBlank() }?.let { "Hours: $it  |  " } ?: ""
        canvas.drawText("${hours}Powered by BazaarBuzz", width / 2f, footerTop + 92f, footerPaint)
    }

    fun savePermanentPoster(context: Context, sourceFile: File, postId: String): File {
        val permanentDir = File(context.filesDir, "posters").apply { mkdirs() }
        val targetFile = File(permanentDir, "poster_${postId}.png")
        sourceFile.copyTo(targetFile, overwrite = true)
        return targetFile
    }

    fun getPermanentPosterFile(context: Context, postId: String): File? {
        val file = File(File(context.filesDir, "posters"), "poster_${postId}.png")
        return if (file.exists() && file.length() > 0) file else null
    }

    fun saveToPermanentStorage(context: Context, cachedFile: File, postId: String = java.util.UUID.randomUUID().toString()): File {
        return savePermanentPoster(context, cachedFile, postId)
    }

    fun createShareIntent(context: Context, imageFile: File, caption: String): Intent {
        val uri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
        }.getOrElse {
            android.net.Uri.fromFile(imageFile)
        }

        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun parseColorSafe(hex: String, fallback: Int): Int {
        return runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            val potential = if (currentLine.isEmpty()) word else "${currentLine} $word"
            if (paint.measureText(potential) <= maxWidth) {
                currentLine = StringBuilder(potential)
            } else {
                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine.toString())
                }
                currentLine = StringBuilder(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return lines
    }
}
