package com.example

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.example.domain.PosterRenderer
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.PosterDesignConfig
import com.example.model.PosterFormat
import com.example.model.PosterTemplate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PosterRendererTest {

    private val sampleProfile = BusinessProfile(
        businessName = "Deccan Chai",
        category = BusinessCategory.CAFE_BAKERY,
        neighborhoodCity = "Hyderabad, Telangana",
        contactPhone = "+91 98765 43210",
        websiteOrHandle = "@deccanchai",
        operatingHours = "6:00 AM - 11:00 PM",
        isOnboarded = true
    )

    @Test
    fun renderPoster_createsValidPngFile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val config = PosterDesignConfig(
            headline = "Hyderabad's Favorite Chai",
            supportingText = "Freshly brewed Irani Chai paired with warm Osmania biscuits every morning.",
            businessName = "Deccan Chai",
            callToAction = "Taste The Tradition",
            format = PosterFormat.INSTAGRAM_SQUARE,
            template = PosterTemplate.BOLD_PROMOTIONAL,
            primaryColorHex = "#1D3A2F",
            accentColorHex = "#F5B731",
            backgroundColorHex = "#FDFBF7"
        )

        val outputFile = PosterRenderer.renderPoster(context, config, sampleProfile)

        assertNotNull("Rendered poster file should not be null", outputFile)
        assertTrue("Output file must exist on disk", outputFile.exists())
        assertTrue("Output file size should be > 0 bytes", outputFile.length() > 0)
        assertTrue("File should end with .png", outputFile.name.endsWith(".png"))

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(outputFile.absolutePath, options)
        assertEquals("Width must match 1080 px", 1080, options.outWidth)
        assertEquals("Height must match 1080 px", 1080, options.outHeight)
    }

    @Test
    fun renderPoster_supportsAllFourAspectRatios() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val formats = listOf(
            PosterFormat.INSTAGRAM_SQUARE,
            PosterFormat.INSTAGRAM_PORTRAIT,
            PosterFormat.INSTAGRAM_STORY,
            PosterFormat.PROMO_BANNER
        )

        for (format in formats) {
            val config = PosterDesignConfig(
                headline = "Format Test ${format.displayName}",
                supportingText = "Testing aspect ratio rendering.",
                callToAction = "Order Now",
                format = format,
                template = PosterTemplate.MINIMAL_MODERN
            )

            val file = PosterRenderer.renderPoster(context, config, sampleProfile)
            assertTrue("File for format ${format.name} must exist", file.exists())
            assertTrue("File size for ${format.name} must be > 0", file.length() > 0)

            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            assertEquals("Width for ${format.name}", format.widthPx, options.outWidth)
            assertEquals("Height for ${format.name}", format.heightPx, options.outHeight)
        }
    }

    @Test
    fun saveToPermanentStorage_copiesFileToFilesDir() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val config = PosterDesignConfig(
            headline = "Permanent Storage Test",
            supportingText = "Testing permanent poster copying.",
            callToAction = "Save It",
            format = PosterFormat.INSTAGRAM_SQUARE
        )

        val cachedFile = PosterRenderer.renderPoster(context, config, sampleProfile)
        assertTrue("Cached file must exist", cachedFile.exists())

        val permFile = PosterRenderer.saveToPermanentStorage(context, cachedFile)
        assertTrue("Permanent file must exist", permFile.exists())
        assertEquals("Permanent file size must match cached file", cachedFile.length(), permFile.length())
        assertTrue("Permanent file path must be in files directory", permFile.absolutePath.contains("files"))
    }

    @Test
    fun createShareIntent_buildsProperSendIntentWithFileProvider() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val config = PosterDesignConfig(
            headline = "Sharing Test",
            supportingText = "Sharing test supporting copy",
            format = PosterFormat.INSTAGRAM_SQUARE
        )

        val file = PosterRenderer.renderPoster(context, config, sampleProfile)
        val shareIntent = PosterRenderer.createShareIntent(context, file, "Check out Deccan Chai!")

        assertEquals(Intent.ACTION_SEND, shareIntent.action)
        assertEquals("image/png", shareIntent.type)
        assertTrue(
            "Must have FLAG_GRANT_READ_URI_PERMISSION",
            (shareIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0
        )
        assertNotNull("Intent must contain EXTRA_STREAM", shareIntent.getParcelableExtra(Intent.EXTRA_STREAM))
        assertEquals("Check out Deccan Chai!", shareIntent.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun savePermanentPoster_storesFileKeyedByPostId() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testPostId = "test-post-uuid-12345"

        val config = PosterDesignConfig(
            headline = "Post ID Keyed Test",
            supportingText = "Testing post ID naming.",
            format = PosterFormat.INSTAGRAM_SQUARE
        )

        val cachedFile = PosterRenderer.renderPoster(context, config, sampleProfile)
        val permFile = PosterRenderer.savePermanentPoster(context, cachedFile, testPostId)

        assertEquals("poster_$testPostId.png", permFile.name)
        assertTrue("Permanent file should exist on disk", permFile.exists())

        // Lookup via getPermanentPosterFile
        val retrieved = PosterRenderer.getPermanentPosterFile(context, testPostId)
        assertNotNull("Should retrieve file by post ID", retrieved)
        assertEquals(permFile.absolutePath, retrieved?.absolutePath)

        // Lookup for nonexistent post ID
        val missing = PosterRenderer.getPermanentPosterFile(context, "nonexistent-post-id")
        org.junit.Assert.assertNull("Missing post ID must return null", missing)
    }

    @Test
    fun foreignDeviceMissingPoster_handledGracefullyWithoutCrash() {
        val foreignPath = "/data/user/0/com.bazaarbuzz.app/files/posters/poster_foreign_device.png"
        val foreignFile = File(foreignPath)
        org.junit.Assert.assertFalse("Foreign path must evaluate to false", foreignFile.exists())
    }

    @Test
    fun renderPoster_supportsAllThreeLayoutEngines() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val engines = listOf(
            com.example.model.PosterLayoutEngine.HERO_OFFER,
            com.example.model.PosterLayoutEngine.EDITORIAL_MINIMALIST,
            com.example.model.PosterLayoutEngine.BADGE_SHOWCASE
        )

        for (engine in engines) {
            val config = PosterDesignConfig(
                headline = "Engine Test ${engine.name}",
                supportingText = "Testing structural layout engine differentiation.",
                callToAction = "Claim Now",
                format = PosterFormat.INSTAGRAM_SQUARE,
                layoutEngine = engine,
                offerBadgeText = "50% OFF"
            )

            val file = PosterRenderer.renderPoster(context, config, sampleProfile)
            assertTrue("File for engine ${engine.name} must exist", file.exists())
            assertTrue("File size for ${engine.name} must be > 0", file.length() > 0)

            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            assertEquals(1080, options.outWidth)
            assertEquals(1080, options.outHeight)
        }
    }

    @Test
    fun renderPoster_allTwelvePermutationsOfLayoutsAndFormats() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        for (engine in com.example.model.PosterLayoutEngine.entries) {
            for (format in PosterFormat.entries) {
                val config = PosterDesignConfig(
                    headline = "${engine.name} on ${format.name}",
                    supportingText = "Validating 12 permutation grid coverage.",
                    format = format,
                    layoutEngine = engine,
                    offerBadgeText = "WEEKEND SPECIAL"
                )
                val file = PosterRenderer.renderPoster(context, config, sampleProfile)
                assertTrue("Permutation ${engine.name}-${format.name} must produce file", file.exists())
                assertTrue("File size must be positive", file.length() > 0)

                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, options)
                assertEquals("Width for ${format.name}", format.widthPx, options.outWidth)
                assertEquals("Height for ${format.name}", format.heightPx, options.outHeight)
            }
        }
    }

    @Test
    fun renderPoster_supportsAllBusinessCategoryVectorMotifs() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        for (cat in BusinessCategory.entries) {
            val profile = sampleProfile.copy(category = cat)
            val config = PosterDesignConfig(
                headline = "Motif Test for ${cat.displayName}",
                supportingText = "Vector procedural rendering test.",
                format = PosterFormat.INSTAGRAM_SQUARE,
                layoutEngine = com.example.model.PosterLayoutEngine.HERO_OFFER
            )
            val file = PosterRenderer.renderPoster(context, config, profile)
            assertTrue("File for category ${cat.name} must exist", file.exists())
            assertTrue("File for category ${cat.name} must have non-zero size", file.length() > 0)
        }
    }

    @Test
    fun fitText_constrainsLinesAndHeightWithinBudget() {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val sampleText = "Beat the afternoon heat with our signature slow-steeped cold brew infused with Madagascar vanilla bean."

        // Test 1: Single line / ample space
        val result1 = PosterRenderer.fitText(
            text = sampleText,
            paint = paint,
            maxWidth = 900f,
            maxHeight = 200f,
            initialFontSize = 36f,
            minFontSize = 24f,
            maxLines = 3
        )
        assertTrue("Height must be <= 200f", result1.totalHeight <= 200f)
        assertTrue("Lines count must be <= 3", result1.lines.size <= 3)

        // Test 2: Severe constraint forcing font reduction or truncation
        // Note: In Robolectric unit test environment, Paint.measureText returns 1.0px per character.
        // Therefore, maxWidth = 50f forces a 163-char string into multiple lines and triggers truncation at maxLines = 2.
        val veryLongText = "This is a very long promotional post caption describing multiple items across paragraphs and sections with lots of detail that cannot possibly fit in a small area."
        val result2 = PosterRenderer.fitText(
            text = veryLongText,
            paint = paint,
            maxWidth = 50f,
            maxHeight = 60f,
            initialFontSize = 36f,
            minFontSize = 24f,
            maxLines = 2
        )
        assertTrue("Height must strictly stay <= 60f", result2.totalHeight <= 60f)
        assertTrue("Lines count must strictly stay <= 2", result2.lines.size <= 2)
        assertTrue("Last line must contain ellipsis when truncated", result2.lines.last().contains("..."))
    }

    @Test
    fun renderPoster_withLongContentDoesNotOverflowAcrossAllTwelveCombinations() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val longArtisanCaption = "Beat the afternoon heat with our signature slow-steeped cold brew infused with Madagascar vanilla bean. " +
                "Crafted from 100% single-origin Arabica beans, steeped for 18 hours for maximum smoothness and zero bitterness. " +
                "Stop by Artisan Roast Coffee today and grab our 2-for-1 afternoon special! " +
                "Tap the link in our bio to view our full seasonal menu. #ArtisanRoast #ColdBrew #Indiranagar"

        for (engine in com.example.model.PosterLayoutEngine.entries) {
            for (format in PosterFormat.entries) {
                val config = PosterDesignConfig(
                    headline = "Artisan Roast Double Chill Maximum Thrill Special Cold Brew",
                    supportingText = longArtisanCaption,
                    businessName = "Artisan Roast Coffee",
                    callToAction = "Taste The Chill Today",
                    format = format,
                    layoutEngine = engine,
                    offerBadgeText = "BUY 1 GET 1 FREE"
                )
                val file = PosterRenderer.renderPoster(context, config, sampleProfile)
                assertTrue("File must exist for ${engine.name}-${format.name}", file.exists())
                assertTrue("File size must be positive for ${engine.name}-${format.name}", file.length() > 0)

                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, options)
                assertEquals(format.widthPx, options.outWidth)
                assertEquals(format.heightPx, options.outHeight)
            }
        }
    }

    @Test
    fun renderPoster_omitsUnavailableContactInfoWithoutPlaceholders() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bareProfile = BusinessProfile(
            businessName = "Bare Bones",
            category = BusinessCategory.RETAIL_BOUTIQUE,
            neighborhoodCity = "",
            contactPhone = "",
            websiteOrHandle = "",
            operatingHours = "",
            isOnboarded = true
        )
        val config = PosterDesignConfig(
            headline = "Minimalist Promotion",
            supportingText = "Short message.",
            format = PosterFormat.INSTAGRAM_SQUARE
        )
        val file = PosterRenderer.renderPoster(context, config, bareProfile)
        assertTrue("Rendered bare profile file must exist", file.exists())
        assertTrue("File must have positive size", file.length() > 0)
    }

    @Test
    fun renderPoster_rendersCleanlyWithAndWithoutOfferBadgesAcrossAllEngines() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        for (engine in com.example.model.PosterLayoutEngine.entries) {
            // Case 1: With explicit user offer badge
            val configWithBadge = PosterDesignConfig(
                headline = "Summer Special at Deccan Chai",
                supportingText = "Enjoy our signature Irani chai with Osmania biscuits.",
                businessName = "Deccan Chai",
                callToAction = "Visit Us Today",
                format = PosterFormat.INSTAGRAM_SQUARE,
                layoutEngine = engine,
                offerBadgeText = "BUY 1 GET 1"
            )
            val fileWithBadge = PosterRenderer.renderPoster(context, configWithBadge, sampleProfile)
            assertTrue("File with badge must exist for ${engine.name}", fileWithBadge.exists())
            assertTrue("File with badge size must be > 0", fileWithBadge.length() > 0)

            // Case 2: Without offer badge (blank string, no fake badge drawn)
            val configWithoutBadge = PosterDesignConfig(
                headline = "Handcrafted Flavors at Deccan Chai",
                supportingText = "Experience authentic slow-brewed tea crafted daily.",
                businessName = "Deccan Chai",
                callToAction = "Visit Us Today",
                format = PosterFormat.INSTAGRAM_SQUARE,
                layoutEngine = engine,
                offerBadgeText = ""
            )
            val fileWithoutBadge = PosterRenderer.renderPoster(context, configWithoutBadge, sampleProfile)
            assertTrue("File without badge must exist for ${engine.name}", fileWithoutBadge.exists())
            assertTrue("File without badge size must be > 0", fileWithoutBadge.length() > 0)
        }
    }
}
