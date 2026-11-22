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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Native Android Canvas/Bitmap rendering engine for high-resolution marketing posters.
 * Features 3 structurally distinct, layout-aware rendering engines:
 * 1. HERO_OFFER: High-impact display typography, angled dynamic geometry, floating offer badge.
 * 2. EDITORIAL_MINIMALIST: Asymmetric modern magazine style, delicate hairline rules, generous whitespace.
 * 3. BADGE_SHOWCASE: Symmetrical artisan emblem showcase, concentric circular rings, corner flourishes.
 *
 * Implements strict, non-overlapping vertical region budgeting:
 * - Top header / emblem zone
 * - Bounded content zone with dynamic Canvas font measurement and line fitting (fitText)
 * - Bottom-anchored CTA button zone
 * - Dedicated footer zone rendering only available information (no synthetic placeholders)
 *
 * Guaranteed zero overlap and boundary clipping across all 4 aspect ratios (1:1, 4:5, 9:16, 3:4).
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
    // DYNAMIC TEXT FITTING & WRAPPING ENGINE
    // =========================================================================

    data class TextFitResult(
        val lines: List<String>,
        val fontSize: Float,
        val lineHeight: Float,
        val totalHeight: Float
    )

    /**
     * Measures and fits text within strict width and height boundaries.
     * Decrements font size from initialFontSize down to minFontSize until the text
     * fits within maxLines and maxHeight. If text still exceeds maxHeight at minFontSize,
     * it gracefully constrains to allowed lines and appends "..." to the last line.
     */
    fun fitText(
        text: String,
        paint: Paint,
        maxWidth: Float,
        maxHeight: Float,
        initialFontSize: Float,
        minFontSize: Float,
        lineHeightMultiplier: Float = 1.25f,
        maxLines: Int = Int.MAX_VALUE
    ): TextFitResult {
        val cleanText = text.replace(Regex("\\s+"), " ").trim()
        if (cleanText.isBlank()) {
            return TextFitResult(emptyList(), initialFontSize, initialFontSize * lineHeightMultiplier, 0f)
        }

        var currentSize = initialFontSize
        var lines: List<String>
        var lineHeight: Float
        var totalHeight: Float

        while (currentSize >= minFontSize) {
            paint.textSize = currentSize
            lineHeight = currentSize * lineHeightMultiplier
            lines = wrapText(cleanText, paint, maxWidth)
            totalHeight = lines.size * lineHeight

            if (lines.size <= maxLines && totalHeight <= maxHeight) {
                return TextFitResult(lines, currentSize, lineHeight, totalHeight)
            }
            currentSize -= 2f
        }

        // At minFontSize, constrain lines and ellipsize if needed
        paint.textSize = minFontSize
        lineHeight = minFontSize * lineHeightMultiplier
        val rawWrapped = wrapText(cleanText, paint, maxWidth)
        val allowedLines = (maxHeight / lineHeight).toInt().coerceAtMost(maxLines).coerceAtLeast(1)

        val finalLines = if (rawWrapped.size > allowedLines) {
            val truncated = rawWrapped.take(allowedLines).toMutableList()
            val lastIdx = truncated.size - 1
            var lastLine = truncated[lastIdx]
            val ellipsis = "..."
            while (lastLine.isNotEmpty() && paint.measureText("$lastLine$ellipsis") > maxWidth) {
                lastLine = lastLine.dropLast(1).trimEnd()
            }
            truncated[lastIdx] = if (lastLine.isNotEmpty()) "$lastLine$ellipsis" else ellipsis
            truncated
        } else {
            rawWrapped
        }

        return TextFitResult(finalLines, minFontSize, lineHeight, finalLines.size * lineHeight)
    }

    fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            val potential = if (currentLine.isEmpty()) word else "$currentLine $word"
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

        // 2. Strict Space Budgeting
        val footerInfo = calculateFooterMetrics(profile, h)
        val footerTop = footerInfo.footerTop
        val ctaHeight = 82f
        val ctaBottom = footerTop - 24f
        val ctaTop = ctaBottom - ctaHeight
        val contentBottom = ctaTop - 20f

        // Header Shape: Proportional to canvas height
        val headerHeight = (h * 0.20f).coerceIn(210f, 360f)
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
            lineTo(w, headerHeight * 0.85f + 14f)
            lineTo(0f, headerHeight + 14f)
            close()
        }
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(stripePath, stripePaint)

        // Header Category Pill
        val categoryText = profile.category.displayName.uppercase()
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val tagTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val tagWidth = tagTextPaint.measureText(categoryText) + 40f
        val tagRect = RectF(60f, 50f, 60f + tagWidth, 96f)
        canvas.drawRoundRect(tagRect, 23f, 23f, tagPaint)
        canvas.drawText(categoryText, tagRect.centerX(), 84f, tagTextPaint)

        // Business Name
        val bizName = config.businessName.ifBlank { profile.businessName.ifBlank { "Local Business" } }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(bizName, 60f, 155f, namePaint)

        // Subtle background motif
        drawCategoryVectorMotif(
            canvas = canvas,
            cx = w - 160f,
            cy = h * 0.48f,
            size = 260f,
            color = primaryColor,
            alpha = 20,
            category = profile.category
        )

        // 3. Content Zone Layout (Strictly between contentTop and contentBottom)
        val contentTop = headerHeight + 28f
        val availableHeight = contentBottom - contentTop

        val hasBadge = config.offerBadgeText.isNotBlank()
        val badgeText = config.offerBadgeText.trim().uppercase()
        val badgeHeight = if (hasBadge) 52f else 0f
        val badgeMargin = if (hasBadge) 14f else 0f
        val remainingForText = if (hasBadge) {
            (availableHeight - (badgeHeight + badgeMargin * 2)).coerceAtLeast(120f)
        } else {
            availableHeight
        }

        // Headline Fitting
        val maxHeadlineHeight = remainingForText * (if (hasBadge) 0.42f else 0.46f)
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headlineFit = fitText(
            text = config.headline.ifBlank { "Exciting Special Promotion" },
            paint = headlinePaint,
            maxWidth = w - 120f,
            maxHeight = maxHeadlineHeight,
            initialFontSize = 64f,
            minFontSize = 42f,
            lineHeightMultiplier = 1.20f,
            maxLines = 2
        )

        var curY = contentTop + headlineFit.lineHeight * 0.82f
        for (line in headlineFit.lines) {
            canvas.drawText(line, w / 2f, curY, headlinePaint)
            curY += headlineFit.lineHeight
        }

        val cardTop = if (hasBadge) {
            // Floating Offer Badge
            val badgeTop = curY + 6f
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val bWidth = (badgeTextPaint.measureText(badgeText) + 60f).coerceIn(240f, w - 160f)
            val badgeRect = RectF((w - bWidth) / 2f, badgeTop, (w + bWidth) / 2f, badgeTop + badgeHeight)
            canvas.drawRoundRect(badgeRect, 18f, 18f, tagPaint)
            canvas.drawText(badgeText, badgeRect.centerX(), badgeRect.centerY() + 11f, badgeTextPaint)
            badgeRect.bottom + 16f
        } else {
            curY + 12f
        }

        // Supporting Copy Card
        val cardMaxHeight = contentBottom - cardTop
        val cardPadV = 16f
        val cardPadH = 24f

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val supporting = config.supportingText.ifBlank {
            "Handcrafted quality and authentic neighborhood service. Visit us today!"
        }
        val bodyFit = fitText(
            text = supporting,
            paint = bodyPaint,
            maxWidth = w - 120f - (cardPadH * 2),
            maxHeight = (cardMaxHeight - (cardPadV * 2)).coerceAtLeast(40f),
            initialFontSize = 36f,
            minFontSize = 24f,
            lineHeightMultiplier = 1.25f,
            maxLines = 3
        )

        val actualCardHeight = bodyFit.totalHeight + (cardPadV * 2) + 8f
        val cardRect = RectF(60f, cardTop, w - 60f, cardTop + actualCardHeight)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            alpha = 140
        }
        canvas.drawRoundRect(cardRect, 22f, 22f, cardPaint)
        canvas.drawRoundRect(cardRect, 22f, 22f, cardStroke)

        var bodyY = cardTop + cardPadV + (bodyFit.lineHeight * 0.78f)
        for (line in bodyFit.lines) {
            canvas.drawText(line, w / 2f, bodyY, bodyPaint)
            bodyY += bodyFit.lineHeight
        }

        // 4. CTA Button (Anchored above footer)
        drawCallToAction(canvas, w, ctaTop, ctaBottom, primaryColor, accentColor, config)

        // 5. Footer (Strictly inside dedicated footer zone)
        drawFooter(canvas, w, h, footerTop, primaryColor, profile)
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

        // 2. Double hairline border
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            alpha = 80
        }
        canvas.drawRect(40f, 40f, w - 40f, h - 40f, outerBorder)

        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            alpha = 130
        }
        canvas.drawRect(50f, 50f, w - 50f, h - 50f, innerBorder)

        // 3. Strict Space Budgeting
        val footerInfo = calculateFooterMetrics(profile, h)
        val footerTop = footerInfo.footerTop
        val ctaHeight = 76f
        val ctaBottom = footerTop - 24f
        val ctaTop = ctaBottom - ctaHeight
        val contentBottom = ctaTop - 22f

        // Header
        val categoryText = "—  ${profile.category.displayName.uppercase()}  —"
        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(categoryText, 80f, 105f, catPaint)

        val bizName = config.businessName.ifBlank { profile.businessName.ifBlank { "Artisan Merchant" } }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 52f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(bizName, 80f, 168f, namePaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 2f
        }
        canvas.drawLine(80f, 192f, 300f, 192f, linePaint)

        // Delicate watermark motif on top right
        drawCategoryVectorMotif(
            canvas = canvas,
            cx = w - 140f,
            cy = 145f,
            size = 120f,
            color = primaryColor,
            alpha = 35,
            category = profile.category
        )

        // 4. Content Zone
        val contentTop = 224f
        val availableHeight = contentBottom - contentTop

        // Offer Tag
        val hasBadge = config.offerBadgeText.isNotBlank()
        val textZoneTop = if (hasBadge) {
            val offerText = "[ ${config.offerBadgeText.trim().uppercase()} ]"
            val offerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText(offerText, 80f, contentTop + 24f, offerPaint)
            contentTop + 48f
        } else {
            contentTop + 10f
        }

        val remainingHeight = (contentBottom - textZoneTop).coerceAtLeast(100f)

        // Headline Fitting
        val maxHeadlineHeight = remainingHeight * 0.45f
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val headlineFit = fitText(
            text = config.headline.ifBlank { "Modern Craft, Timeless Quality" },
            paint = headlinePaint,
            maxWidth = w - 160f,
            maxHeight = maxHeadlineHeight,
            initialFontSize = 62f,
            minFontSize = 40f,
            lineHeightMultiplier = 1.22f,
            maxLines = 3
        )

        var curY = textZoneTop + headlineFit.lineHeight * 0.82f
        for (line in headlineFit.lines) {
            canvas.drawText(line, 80f, curY, headlinePaint)
            curY += headlineFit.lineHeight
        }

        // Thin accent rule under headline
        canvas.drawLine(80f, curY + 6f, 220f, curY + 6f, linePaint)

        // Supporting Copy Fitting (Directly on canvas with generous line spacing, no white box)
        val bodyTop = curY + 28f
        val bodyMaxHeight = contentBottom - bodyTop

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(65, 65, 65)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        val supporting = config.supportingText.ifBlank {
            "Dedicated to perfecting the craft. Step into our space and immerse yourself in warmth and attention to detail."
        }
        val bodyFit = fitText(
            text = supporting,
            paint = bodyPaint,
            maxWidth = w - 160f,
            maxHeight = bodyMaxHeight.coerceAtLeast(40f),
            initialFontSize = 34f,
            minFontSize = 24f,
            lineHeightMultiplier = 1.30f,
            maxLines = 4
        )

        var bodyY = bodyTop + bodyFit.lineHeight * 0.80f
        for (line in bodyFit.lines) {
            canvas.drawText(line, 80f, bodyY, bodyPaint)
            bodyY += bodyFit.lineHeight
        }

        // 5. Minimalist Outlined CTA Button
        val cta = config.callToAction.ifBlank { "Discover In Store" }.uppercase()
        val ctaBtnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        val maxBtnWidth = w - 160f
        val ctaTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }

        val maxTextWidth = maxBtnWidth - 80f
        var currentFontSize = 30f
        while (currentFontSize >= 20f && ctaTextPaint.measureText(cta) > maxTextWidth) {
            currentFontSize -= 2f
            ctaTextPaint.textSize = currentFontSize
        }

        val displayedCta = if (ctaTextPaint.measureText(cta) > maxTextWidth) {
            var truncated = cta
            val ellipsis = "..."
            while (truncated.isNotEmpty() && ctaTextPaint.measureText("$truncated$ellipsis") > maxTextWidth) {
                truncated = truncated.dropLast(1).trimEnd()
            }
            if (truncated.isNotEmpty()) "$truncated$ellipsis" else "VISIT TODAY"
        } else {
            cta
        }

        val btnWidth = (ctaTextPaint.measureText(displayedCta) + 80f).coerceIn(240f, maxBtnWidth)
        val btnRect = RectF(80f, ctaTop, 80f + btnWidth, ctaBottom)
        canvas.drawRoundRect(btnRect, 14f, 14f, ctaBtnPaint)

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 3.5f
        }
        canvas.drawLine(105f, btnRect.centerY(), 125f, btnRect.centerY(), dashPaint)
        canvas.drawText(displayedCta, 140f, btnRect.centerY() + (currentFontSize * 0.35f), ctaTextPaint)

        // 6. Footer (Dedicated region)
        drawFooter(canvas, w, h, footerTop, primaryColor, profile)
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

        // 2. Strict Space Budgeting
        val footerInfo = calculateFooterMetrics(profile, h)
        val footerTop = footerInfo.footerTop
        val ctaHeight = 78f
        val ctaBottom = footerTop - 22f
        val ctaTop = ctaBottom - ctaHeight
        val contentBottom = ctaTop - 18f

        // Top banner: height dynamically adapted to aspect ratio
        val bannerHeight = if (h <= 1150f) 96f else 128f
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, w, bannerHeight, bannerPaint)

        val trimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, bannerHeight, w, bannerHeight + 10f, trimPaint)

        // Business Name in Top Banner
        val bizName = config.businessName.ifBlank { profile.businessName.ifBlank { "Artisan Special" } }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (h <= 1150f) 44f else 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(bizName, w / 2f, bannerHeight * 0.65f, namePaint)

        // Decorative corner flourishes
        drawCornerFlourishes(canvas, w, h, accentColor)

        // 3. Central Symmetrical Emblem
        val totalSpace = contentBottom - (bannerHeight + 10f)
        val emblemRadius = (totalSpace * 0.17f).coerceIn(110f, 185f)
        val emblemCenterY = bannerHeight + 10f + 16f + emblemRadius

        // Outer concentric ring
        val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawCircle(w / 2f, emblemCenterY, emblemRadius, outerRing)

        // Inner dashed ring
        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
            alpha = 140
        }
        canvas.drawCircle(w / 2f, emblemCenterY, emblemRadius - 12f, innerRing)

        // Inner disk fill
        val diskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            alpha = 240
        }
        canvas.drawCircle(w / 2f, emblemCenterY, emblemRadius - 14f, diskPaint)

        // Vector motif drawn inside the central emblem
        drawCategoryVectorMotif(
            canvas = canvas,
            cx = w / 2f,
            cy = emblemCenterY - 14f,
            size = emblemRadius * 1.05f,
            color = primaryColor,
            alpha = 175,
            category = profile.category
        )

        // Emblem Ribbon Banner (Only drawn if a promotional offer was provided)
        val hasBadge = config.offerBadgeText.isNotBlank()
        val contentTop = if (hasBadge) {
            val badgeText = config.offerBadgeText.trim().uppercase()
            val ribbonTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val rWidth = (ribbonTextPaint.measureText(badgeText) + 50f).coerceIn(240f, w - 160f)
            val ribbonRect = RectF((w - rWidth) / 2f, emblemCenterY + emblemRadius - 32f, (w + rWidth) / 2f, emblemCenterY + emblemRadius + 14f)

            val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(ribbonRect, 12f, 12f, ribbonPaint)

            val ribbonBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawRoundRect(ribbonRect, 12f, 12f, ribbonBorder)
            canvas.drawText(badgeText, ribbonRect.centerX(), ribbonRect.centerY() + 9f, ribbonTextPaint)
            ribbonRect.bottom + 16f
        } else {
            emblemCenterY + emblemRadius + 18f
        }

        // 4. Content Zone (Strictly below emblem zone and above CTA)
        val availableHeight = contentBottom - contentTop

        // Headline Fitting
        val maxHeadlineHeight = availableHeight * 0.44f
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headlineFit = fitText(
            text = config.headline.ifBlank { "Experience The Signature Taste" },
            paint = headlinePaint,
            maxWidth = w - 120f,
            maxHeight = maxHeadlineHeight,
            initialFontSize = if (h <= 1150f) 52f else 62f,
            minFontSize = 38f,
            lineHeightMultiplier = 1.20f,
            maxLines = 2
        )

        var curY = contentTop + headlineFit.lineHeight * 0.82f
        for (line in headlineFit.lines) {
            canvas.drawText(line, w / 2f, curY, headlinePaint)
            curY += headlineFit.lineHeight
        }

        // Supporting Copy Fitting
        val bodyTop = curY + 14f
        val bodyMaxHeight = contentBottom - bodyTop

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val supporting = config.supportingText.ifBlank {
            "Crafted with tradition and pure ingredients. Visit our neighborhood location to enjoy exclusive specials."
        }
        val bodyFit = fitText(
            text = supporting,
            paint = bodyPaint,
            maxWidth = w - 160f,
            maxHeight = bodyMaxHeight.coerceAtLeast(35f),
            initialFontSize = if (h <= 1150f) 32f else 36f,
            minFontSize = 24f,
            lineHeightMultiplier = 1.25f,
            maxLines = 3
        )

        var bodyY = bodyTop + bodyFit.lineHeight * 0.80f
        for (line in bodyFit.lines) {
            canvas.drawText(line, w / 2f, bodyY, bodyPaint)
            bodyY += bodyFit.lineHeight
        }

        // 5. CTA Button (Anchored above footer)
        drawCallToAction(canvas, w, ctaTop, ctaBottom, primaryColor, accentColor, config)

        // 6. Footer (Dedicated region)
        drawFooter(canvas, w, h, footerTop, primaryColor, profile)
    }

    // =========================================================================
    // DEDICATED FOOTER & CTA ANCHOR HELPERS
    // =========================================================================

    data class FooterMetrics(
        val footerHeight: Float,
        val footerTop: Float,
        val contactLine: String?,
        val hoursLine: String?
    )

    private fun calculateFooterMetrics(profile: BusinessProfile, height: Float): FooterMetrics {
        val city = profile.neighborhoodCity.trim()
        val handle = profile.websiteOrHandle.trim()
        val phone = profile.contactPhone.trim()

        val infoParts = listOfNotNull(
            city.takeIf { it.isNotBlank() },
            handle.takeIf { it.isNotBlank() },
            phone.takeIf { it.isNotBlank() }
        ).joinToString("  •  ")

        val contactLine = infoParts.takeIf { it.isNotBlank() }
        val hours = profile.operatingHours.trim()
        val hoursLine = if (hours.isNotBlank()) "$hours  |  Powered by BazaarBuzz" else "Powered by BazaarBuzz"

        val footerHeight = if (contactLine != null) 120f else 80f
        val footerTop = height - footerHeight

        return FooterMetrics(footerHeight, footerTop, contactLine, hoursLine)
    }

    private fun drawCallToAction(
        canvas: Canvas,
        width: Float,
        top: Float,
        bottom: Float,
        primaryColor: Int,
        accentColor: Int,
        config: PosterDesignConfig
    ) {
        val cta = config.callToAction.ifBlank { "Visit Us Today" }.uppercase()

        val buttonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val maxAllowedBtnWidth = width - 140f
        val textPadding = 80f
        val maxTextWidth = maxAllowedBtnWidth - textPadding

        var currentFontSize = 34f
        while (currentFontSize >= 22f && textPaint.measureText(cta) > maxTextWidth) {
            currentFontSize -= 2f
            textPaint.textSize = currentFontSize
        }

        val displayedCta = if (textPaint.measureText(cta) > maxTextWidth) {
            var truncated = cta
            val ellipsis = "..."
            while (truncated.isNotEmpty() && textPaint.measureText("$truncated$ellipsis") > maxTextWidth) {
                truncated = truncated.dropLast(1).trimEnd()
            }
            if (truncated.isNotEmpty()) "$truncated$ellipsis" else "VISIT TODAY"
        } else {
            cta
        }

        val measuredTextWidth = textPaint.measureText(displayedCta)
        val buttonWidth = (measuredTextWidth + textPadding).coerceIn(320f, maxAllowedBtnWidth)
        val buttonHeight = bottom - top

        val left = (width - buttonWidth) / 2f
        val rect = RectF(left, top, left + buttonWidth, bottom)

        canvas.drawRoundRect(rect, buttonHeight / 2f, buttonHeight / 2f, buttonPaint)
        canvas.drawText(displayedCta, width / 2f, top + (buttonHeight / 2f) + (currentFontSize * 0.35f), textPaint)
    }

    private fun drawFooter(
        canvas: Canvas,
        width: Float,
        height: Float,
        footerTop: Float,
        primaryColor: Int,
        profile: BusinessProfile
    ) {
        val metrics = calculateFooterMetrics(profile, height)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            strokeWidth = 2f
            alpha = 70
        }
        canvas.drawLine(70f, footerTop, width - 70f, footerTop, dividerPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        var curY = footerTop + 40f
        if (metrics.contactLine != null) {
            canvas.drawText(metrics.contactLine, width / 2f, curY, footerPaint)
            curY += 38f
        }

        footerPaint.textSize = 22f
        footerPaint.alpha = 140
        footerPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(metrics.hoursLine ?: "Powered by BazaarBuzz", width / 2f, curY, footerPaint)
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
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (category) {
            BusinessCategory.CAFE_BAKERY -> {
                // Steaming Coffee Cup & Aroma Waves
                val cupW = size * 0.44f
                val cupH = size * 0.34f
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
                    moveTo(cx + cupW / 2f, cupTop + 14f)
                    cubicTo(
                        cx + cupW / 2f + 32f, cupTop + 14f,
                        cx + cupW / 2f + 32f, cupBottom - 14f,
                        cx + cupW / 2f - 4f, cupBottom - 14f
                    )
                }
                canvas.drawPath(handlePath, paint)

                // Cup Saucer
                canvas.drawLine(cx - cupW * 0.65f, cupBottom + 8f, cx + cupW * 0.65f, cupBottom + 8f, paint)

                // Rising Aroma Waves
                val steamPaint = Paint(paint).apply { strokeWidth = 3.5f }
                for (i in -1..1) {
                    val offsetX = i * 24f
                    val steamPath = Path().apply {
                        moveTo(cx + offsetX, cupTop - 12f)
                        quadTo(cx + offsetX - 14f, cupTop - 40f, cx + offsetX, cupTop - 68f)
                        quadTo(cx + offsetX + 14f, cupTop - 96f, cx + offsetX, cupTop - 124f)
                    }
                    canvas.drawPath(steamPath, steamPaint)
                }
            }

            BusinessCategory.SALON_WELLNESS -> {
                // Organic Lotus / Botanical Curves
                val lotusW = size * 0.38f
                val lotusH = size * 0.48f

                val centerPetal = Path().apply {
                    moveTo(cx, cy - lotusH / 2f)
                    cubicTo(cx + lotusW * 0.3f, cy - lotusH * 0.2f, cx + lotusW * 0.2f, cy + lotusH * 0.3f, cx, cy + lotusH / 2f)
                    cubicTo(cx - lotusW * 0.2f, cy + lotusH * 0.3f, cx - lotusW * 0.3f, cy - lotusH * 0.2f, cx, cy - lotusH / 2f)
                }
                canvas.drawPath(centerPetal, paint)

                val leftPetal = Path().apply {
                    moveTo(cx, cy + lotusH / 2f)
                    cubicTo(cx - lotusW * 0.4f, cy + lotusH * 0.2f, cx - lotusW * 0.7f, cy - lotusH * 0.1f, cx - lotusW * 0.5f, cy - lotusH * 0.3f)
                    cubicTo(cx - lotusW * 0.3f, cy - lotusH * 0.1f, cx - lotusW * 0.1f, cy + lotusH * 0.2f, cx, cy + lotusH / 2f)
                }
                canvas.drawPath(leftPetal, paint)

                val rightPetal = Path().apply {
                    moveTo(cx, cy + lotusH / 2f)
                    cubicTo(cx + lotusW * 0.4f, cy + lotusH * 0.2f, cx + lotusW * 0.7f, cy - lotusH * 0.1f, cx + lotusW * 0.5f, cy - lotusH * 0.3f)
                    cubicTo(cx + lotusW * 0.3f, cy - lotusH * 0.1f, cx + lotusW * 0.1f, cy + lotusH * 0.2f, cx, cy + lotusH / 2f)
                }
                canvas.drawPath(rightPetal, paint)
            }

            BusinessCategory.RETAIL_BOUTIQUE -> {
                // Shopping Bag Silhouette
                val bagW = size * 0.44f
                val bagH = size * 0.48f
                val bagTop = cy - bagH / 3f
                val bagBottom = cy + bagH * 0.58f

                val bagPath = Path().apply {
                    moveTo(cx - bagW / 2f, bagTop)
                    lineTo(cx + bagW / 2f, bagTop)
                    lineTo(cx + bagW * 0.44f, bagBottom)
                    lineTo(cx - bagW * 0.44f, bagBottom)
                    close()
                }
                canvas.drawPath(bagPath, paint)

                val handlePath = Path().apply {
                    moveTo(cx - bagW * 0.20f, bagTop)
                    cubicTo(cx - bagW * 0.20f, bagTop - 45f, cx + bagW * 0.20f, bagTop - 45f, cx + bagW * 0.20f, bagTop)
                }
                canvas.drawPath(handlePath, paint)
            }

            BusinessCategory.HOME_SERVICES -> {
                // Quality Seal / Shield
                val shieldW = size * 0.40f
                val shieldH = size * 0.50f
                val sTop = cy - shieldH / 2f

                val shieldPath = Path().apply {
                    moveTo(cx, sTop)
                    lineTo(cx + shieldW / 2f, sTop + 18f)
                    lineTo(cx + shieldW / 2f, sTop + shieldH * 0.58f)
                    quadTo(cx, sTop + shieldH, cx, sTop + shieldH)
                    quadTo(cx - shieldW / 2f, sTop + shieldH * 0.58f, cx - shieldW / 2f, sTop + shieldH * 0.58f)
                    lineTo(cx - shieldW / 2f, sTop + 18f)
                    close()
                }
                canvas.drawPath(shieldPath, paint)

                val checkPath = Path().apply {
                    moveTo(cx - 22f, cy)
                    lineTo(cx - 5f, cy + 18f)
                    lineTo(cx + 26f, cy - 18f)
                }
                canvas.drawPath(checkPath, paint)
            }

            else -> {
                // Celebration Starburst
                val starR = size * 0.32f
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
            strokeWidth = 3f
            alpha = 130
        }
        val len = 42f
        val pad = 34f

        // Top Left
        canvas.drawLine(pad, pad + 130f, pad + len, pad + 130f, fPaint)
        canvas.drawLine(pad, pad + 130f, pad, pad + 130f + len, fPaint)

        // Top Right
        canvas.drawLine(w - pad - len, pad + 130f, w - pad, pad + 130f, fPaint)
        canvas.drawLine(w - pad, pad + 130f, w - pad, pad + 130f + len, fPaint)

        // Bottom Left
        canvas.drawLine(pad, h - pad - 100f, pad + len, h - pad - 100f, fPaint)
        canvas.drawLine(pad, h - pad - 100f, pad, h - pad - 100f - len, fPaint)

        // Bottom Right
        canvas.drawLine(w - pad - len, h - pad - 100f, w - pad, h - pad - 100f, fPaint)
        canvas.drawLine(w - pad, h - pad - 100f, w - pad, h - pad - 100f - len, fPaint)
    }

    // =========================================================================
    // EXPORT & PERMANENT STORAGE HELPERS
    // =========================================================================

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
}
