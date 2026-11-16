package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.model.BusinessProfile
import com.example.model.PosterDesignConfig
import com.example.model.PosterFormat
import com.example.model.PosterTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Native Android Canvas/Bitmap rendering engine for high-resolution marketing posters.
 * Renders multiple aspect ratios (1:1, 4:5, 9:16, 3:4), business typography,
 * template styles, promotional badges, and exports to PNG image files.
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

        // 1. Draw Base Background
        drawBackground(canvas, width, height, bgColor, primaryColor, accentColor, config.template)

        // 2. Draw Decorative Template Accents
        drawTemplateAccents(canvas, width, height, primaryColor, accentColor, config.template)

        // 3. Draw Header (Business Name & Category)
        val headerBottom = drawHeader(canvas, width, primaryColor, accentColor, config, profile)

        // 4. Draw Headline & Supporting Text
        val bodyBottom = drawContentBody(
            canvas = canvas,
            width = width,
            startY = headerBottom + 40f,
            maxHeight = height - 340f,
            primaryColor = primaryColor,
            accentColor = accentColor,
            config = config
        )

        // 5. Draw Call To Action Button / Badge
        val ctaBottom = drawCallToAction(canvas, width, bodyBottom + 30f, primaryColor, accentColor, config)

        // 6. Draw Footer (Location, Contact, Hours & Handle)
        drawFooter(canvas, width, height, primaryColor, accentColor, config, profile)

        // Export Bitmap to PNG file
        val outputDir = File(context.cacheDir, "posters").apply { mkdirs() }
        val outputFile = File(outputDir, "bazaarbuzz_poster_${System.currentTimeMillis()}.png")

        FileOutputStream(outputFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }

        outputFile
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

    private fun drawBackground(
        canvas: Canvas,
        width: Int,
        height: Int,
        bgColor: Int,
        primaryColor: Int,
        accentColor: Int,
        template: PosterTemplate
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        // Background styling based on template
        when (template) {
            PosterTemplate.BOLD_PROMOTIONAL -> {
                // Diagonal header block
                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primaryColor
                    style = Paint.Style.FILL
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height * 0.28f, headerPaint)

                // Accent stripe
                val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.FILL
                }
                canvas.drawRect(0f, height * 0.28f, width.toFloat(), height * 0.28f + 16f, stripePaint)
            }
            PosterTemplate.CAFE_FOOD -> {
                // Top curved shape
                val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primaryColor
                    style = Paint.Style.FILL
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height * 0.22f, curvePaint)
            }
            PosterTemplate.ELEGANT_SALON -> {
                // Elegant double inner border
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                }
                canvas.drawRect(36f, 36f, width - 36f, height - 36f, borderPaint)
                borderPaint.strokeWidth = 2f
                canvas.drawRect(48f, 48f, width - 48f, height - 48f, borderPaint)
            }
            PosterTemplate.FESTIVAL_OFFER -> {
                // Festival top band
                val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primaryColor
                    style = Paint.Style.FILL
                }
                canvas.drawRect(0f, 0f, width.toFloat(), 180f, bandPaint)
            }
            else -> {
                // Minimal clean border
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primaryColor
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    alpha = 60
                }
                canvas.drawRoundRect(
                    RectF(28f, 28f, width - 28f, height - 28f),
                    32f, 32f, borderPaint
                )
            }
        }
    }

    private fun drawTemplateAccents(
        canvas: Canvas,
        width: Int,
        height: Int,
        primaryColor: Int,
        accentColor: Int,
        template: PosterTemplate
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (template) {
            PosterTemplate.BOLD_PROMOTIONAL, PosterTemplate.FESTIVAL_OFFER -> {
                // "SPECIAL PROMOTION" Corner / Ribbon Badge
                paint.color = accentColor
                paint.style = Paint.Style.FILL
                val badgeRect = RectF(width - 320f, 50f, width - 40f, 130f)
                canvas.drawRoundRect(badgeRect, 24f, 24f, paint)

                paint.color = Color.BLACK
                paint.textSize = 34f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText("SPECIAL DEAL", badgeRect.centerX(), badgeRect.centerY() + 12f, paint)
            }
            PosterTemplate.RETAIL_SPOTLIGHT -> {
                // Ribbon banner
                paint.color = accentColor
                paint.style = Paint.Style.FILL
                canvas.drawRect(40f, 160f, 380f, 230f, paint)
                paint.color = Color.BLACK
                paint.textSize = 32f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText("FEATURED SPOTLIGHT", 65f, 208f, paint)
            }
            else -> {}
        }
    }

    private fun drawHeader(
        canvas: Canvas,
        width: Int,
        primaryColor: Int,
        accentColor: Int,
        config: PosterDesignConfig,
        profile: BusinessProfile
    ): Float {
        val bizName = config.businessName.ifBlank { profile.businessName.ifBlank { "BazaarBuzz Merchant" } }
        val category = profile.category.displayName.uppercase()

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val isDarkHeader = config.template == PosterTemplate.BOLD_PROMOTIONAL ||
            config.template == PosterTemplate.CAFE_FOOD ||
            config.template == PosterTemplate.FESTIVAL_OFFER

        // Category Tag
        textPaint.textSize = 32f
        textPaint.color = if (isDarkHeader) accentColor else primaryColor
        textPaint.alpha = if (isDarkHeader) 255 else 180
        val categoryY = 110f
        canvas.drawText(category, width / 2f, categoryY, textPaint)

        // Business Name
        textPaint.textSize = 58f
        textPaint.color = if (isDarkHeader) Color.WHITE else primaryColor
        textPaint.alpha = 255
        val nameY = categoryY + 70f
        canvas.drawText(bizName, width / 2f, nameY, textPaint)

        return nameY + 30f
    }

    private fun drawContentBody(
        canvas: Canvas,
        width: Int,
        startY: Float,
        maxHeight: Float,
        primaryColor: Int,
        accentColor: Int,
        config: PosterDesignConfig
    ): Float {
        var currentY = startY

        // 1. Headline
        val headline = config.headline.ifBlank { "Exciting News & Special Offers" }
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val headlineLines = wrapText(headline, headlinePaint, width - 140f)
        for (line in headlineLines) {
            canvas.drawText(line, width / 2f, currentY, headlinePaint)
            currentY += 80f
        }

        currentY += 24f

        // 2. Supporting Text / Offer Card
        val supporting = config.supportingText.ifBlank { "Visit our store today to discover high-quality products and warm neighborhood service." }

        // Decorative background card for supporting copy
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            alpha = 230
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
            alpha = 140
        }

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val bodyLines = wrapText(supporting, bodyPaint, width - 200f)
        val cardHeight = (bodyLines.size * 56f) + 60f
        val cardRect = RectF(70f, currentY, width - 70f, currentY + cardHeight)

        canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)
        canvas.drawRoundRect(cardRect, 28f, 28f, cardStroke)

        var textY = currentY + 54f
        for (line in bodyLines) {
            canvas.drawText(line, width / 2f, textY, bodyPaint)
            textY += 56f
        }

        currentY += cardHeight + 20f
        return currentY
    }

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
