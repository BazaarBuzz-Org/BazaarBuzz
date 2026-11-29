package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.PosterRenderer
import com.example.model.BusinessProfile
import com.example.model.PosterFormat
import com.example.model.PosterLayoutEngine
import com.example.model.PosterStudioUiState
import com.example.model.PosterTemplate
import com.example.ui.components.AccentActionButton
import com.example.ui.components.BazaarCard
import com.example.ui.components.BazaarSubScreenTopBar
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarCream
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarYellow
import java.io.File

data class ColorThemeOption(
    val name: String,
    val primary: String,
    val accent: String,
    val bg: String,
    val isAiTheme: Boolean = false
)

val PRESET_PALETTES = listOf(
    ColorThemeOption("Bazaar Olive & Gold", "#1D3A2F", "#F5B731", "#FDFBF7"),
    ColorThemeOption("Ruby Roast & Cream", "#6B1D1D", "#E0A96D", "#FAF6F0"),
    ColorThemeOption("Royal Indigo & Amber", "#1A237E", "#FFB300", "#F5F5FA"),
    ColorThemeOption("Modern Midnight", "#121212", "#00E676", "#FFFFFF"),
    ColorThemeOption("Warm Terracotta", "#8D3B23", "#F4A261", "#FBF7F4")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosterStudioScreen(
    profile: BusinessProfile,
    state: PosterStudioUiState,
    initialTopic: String = "",
    onTopicChange: (String) -> Unit = {},
    onHeadlineChange: (String) -> Unit = {},
    onSupportingTextChange: (String) -> Unit = {},
    onCallToActionChange: (String) -> Unit = {},
    onOfferBadgeChange: (String) -> Unit = {},
    onFormatSelect: (PosterFormat, Context) -> Unit = { _, _ -> },
    onTemplateSelect: (PosterTemplate, Context) -> Unit = { _, _ -> },
    onLayoutEngineSelect: (PosterLayoutEngine, Context) -> Unit = { _, _ -> },
    onPaletteSelect: (primary: String, accent: String, bg: String, isAiTheme: Boolean, Context) -> Unit = { _, _, _, _, _ -> },
    onGenerateConcept: (topic: String, Context) -> Unit = { _, _ -> },
    onApplySuggestedConcept: (Context) -> Unit = {},
    onDismissSuggestedConcept: () -> Unit = {},
    onRerender: (Context) -> Unit = {},
    onInitDefaults: (Context) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onSavePosterToLibrary: (postId: String, posterPath: String, title: String, caption: String) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Initialize defaults on appearance if not already done
    LaunchedEffect(Unit) {
        onInitDefaults(context)
    }

    val dynamicPalettes = remember(state.isAiCustomTheme, state.primaryColorHex, state.accentColorHex, state.backgroundColorHex) {
        if (state.isAiCustomTheme) {
            listOf(
                ColorThemeOption(
                    name = state.aiThemeName,
                    primary = state.primaryColorHex,
                    accent = state.accentColorHex,
                    bg = state.backgroundColorHex,
                    isAiTheme = true
                )
            ) + PRESET_PALETTES
        } else {
            PRESET_PALETTES
        }
    }

    Scaffold(
        topBar = {
            BazaarSubScreenTopBar(
                title = "AI Poster Studio",
                subtitle = "High-resolution promotional poster engine",
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // SECTION 1: LIVE POSTER PREVIEW
                item {
                    BazaarCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Poster Preview",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    label = state.layoutEngine.displayName.substringBefore(" &"),
                                    containerColor = BazaarOlive,
                                    contentColor = BazaarCream
                                )
                                StatusPill(
                                    label = state.format.displayName.substringBefore(" ("),
                                    containerColor = BazaarYellow,
                                    contentColor = BazaarOlive
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(state.format.aspectRatio.coerceAtLeast(0.5625f))
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.renderedPosterFile != null) {
                                AsyncImage(
                                    model = state.renderedPosterFile,
                                    contentDescription = "Rendered Marketing Poster",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            } else if (state.isRenderingPoster) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Rendering high-res canvas...", style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Preview Actions: Share & Save
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryOutlinedButton(
                                text = "Share Image",
                                icon = Icons.Filled.Share,
                                testTag = "poster_share_button",
                                enabled = state.renderedPosterFile != null && !state.isRenderingPoster,
                                onClick = {
                                    state.renderedPosterFile?.let { file ->
                                        val shareIntent = PosterRenderer.createShareIntent(
                                            context,
                                            file,
                                            "${state.headline}\n\n${state.supportingText}\n\n${state.callToAction}\n#${profile.businessName.replace(" ", "")}"
                                        )
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Poster via"))
                                    } ?: Toast.makeText(context, "Render poster first", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            )

                            PrimaryActionButton(
                                text = "Save to Library",
                                icon = Icons.Filled.BookmarkAdd,
                                testTag = "poster_save_library_button",
                                enabled = state.renderedPosterFile != null && !state.isRenderingPoster,
                                onClick = {
                                    state.renderedPosterFile?.let { file ->
                                        val postId = java.util.UUID.randomUUID().toString()
                                        runCatching {
                                            PosterRenderer.savePermanentPoster(context, file, postId)
                                        }.onSuccess { permanentFile ->
                                            onSavePosterToLibrary(
                                                postId,
                                                permanentFile.absolutePath,
                                                state.headline,
                                                "${state.supportingText}\n\n${state.callToAction}"
                                            )
                                        }.onFailure { error ->
                                            Toast.makeText(
                                                context,
                                                "Failed to save poster: ${error.localizedMessage ?: "Unknown error"}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    } ?: Toast.makeText(context, "Render poster first", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // SECTION 2: AI POSTER DIRECTOR
                item {
                    BazaarCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI Poster Director",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (state.isGeneratingConcept) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Refine your campaign into a tailored poster design concept.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Visual prompt context if available from Content Studio
                        if (state.visualPrompt.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = BazaarYellow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Art Direction Context",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = state.visualPrompt,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = state.topic,
                            onValueChange = onTopicChange,
                            label = { Text("Campaign Subject / Offer Topic") },
                            placeholder = { Text("e.g., Buy 1 Get 1 Chai, Diwali Festivity, New Weekend Menu") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ask Gemini to suggest a poster headline, layout and colors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        AccentActionButton(
                            text = if (state.isGeneratingConcept) "Generating AI Concept..." else "Generate AI Concept",
                            icon = Icons.Filled.AutoAwesome,
                            testTag = "poster_generate_concept_button",
                            enabled = !state.isGeneratingConcept && !state.isRenderingPoster && state.topic.isNotBlank(),
                            onClick = { onGenerateConcept(state.topic, context) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Review card for suggested concept (honestly distinguishes Gemini AI from offline fallback)
                        if (state.suggestedConcept != null) {
                            val concept = state.suggestedConcept
                            val isOffline = concept.isTemplateFallback
                            Spacer(modifier = Modifier.height(14.dp))
                            BazaarCard(
                                containerColor = if (isOffline) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                borderColor = if (isOffline) MaterialTheme.colorScheme.outline else BazaarYellow
                            ) {
                                Text(
                                    text = if (isOffline) "Template Suggestion (Offline)" else "Gemini Poster Concept Suggestion",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isOffline) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Gemini was unreachable. You can review or apply this offline layout template.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Headline: ${concept.headline}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Supporting: ${concept.supportingText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (concept.offerBadgeText.isNotBlank()) {
                                    Text(
                                        text = "Badge: ${concept.offerBadgeText}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BazaarOlive
                                    )
                                }
                                Text(
                                    text = "Layout: ${concept.layoutEngine.displayName} (${concept.template.displayName})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SecondaryOutlinedButton(
                                        text = "Dismiss",
                                        icon = Icons.Filled.Close,
                                        testTag = "poster_dismiss_concept_button",
                                        onClick = onDismissSuggestedConcept,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PrimaryActionButton(
                                        text = if (isOffline) "Apply Template to Poster" else "Apply AI Concept to Poster",
                                        icon = Icons.Filled.Check,
                                        testTag = "poster_apply_concept_button",
                                        onClick = { onApplySuggestedConcept(context) },
                                        modifier = Modifier.weight(1.5f)
                                    )
                                }
                            }
                        }

                        if (!state.statusMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.statusMessage.contains("failed", ignoreCase = true)) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    BazaarOlive
                                }
                            )
                        }
                    }
                }

                // SECTION 3: LAYOUT ENGINE, TEMPLATE & FORMAT CONTROLS
                item {
                    BazaarCard(contentPadding = PaddingValues(16.dp)) {
                        Text("Canvas Layout Engine (3 Structurally Distinct Styles)", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PosterLayoutEngine.entries.forEach { engine ->
                                FilterChip(
                                    selected = state.layoutEngine == engine,
                                    onClick = { onLayoutEngineSelect(engine, context) },
                                    label = { Text(engine.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BazaarOlive,
                                        selectedLabelColor = BazaarCream
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Aspect Ratio & Platform Format", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PosterFormat.entries.forEach { format ->
                                FilterChip(
                                    selected = state.format == format,
                                    onClick = { onFormatSelect(format, context) },
                                    label = { Text(format.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BazaarOlive,
                                        selectedLabelColor = BazaarCream
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Poster Design Template", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PosterTemplate.entries.forEach { template ->
                                FilterChip(
                                    selected = state.template == template,
                                    onClick = { onTemplateSelect(template, context) },
                                    label = { Text(template.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BazaarYellow,
                                        selectedLabelColor = BazaarOlive
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Brand Color Theme", style = MaterialTheme.typography.titleSmall)
                            if (state.isAiCustomTheme) {
                                StatusPill(
                                    label = "AI Dynamic Colors Active",
                                    containerColor = BazaarYellow,
                                    contentColor = BazaarOlive
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            dynamicPalettes.forEach { palette ->
                                val isSelected = if (palette.isAiTheme) {
                                    state.isAiCustomTheme
                                } else {
                                    !state.isAiCustomTheme && palette.primary.equals(state.primaryColorHex, ignoreCase = true)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable {
                                            onPaletteSelect(
                                                palette.primary,
                                                palette.accent,
                                                palette.bg,
                                                palette.isAiTheme,
                                                context
                                            )
                                        }
                                        .semantics {
                                            this.contentDescription = "${palette.name} color palette"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                runCatching { Color(android.graphics.Color.parseColor(palette.primary)) }
                                                    .getOrDefault(BazaarOlive)
                                            )
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) {
                                                    runCatching { Color(android.graphics.Color.parseColor(palette.accent)) }
                                                        .getOrDefault(BazaarYellow)
                                                } else {
                                                    Color.Transparent
                                                },
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (palette.isAiTheme) {
                                            Icon(
                                                Icons.Filled.AutoAwesome,
                                                contentDescription = "AI Palette",
                                                tint = runCatching { Color(android.graphics.Color.parseColor(palette.accent)) }.getOrDefault(Color.White),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else if (isSelected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 4: TEXT EDITING
                item {
                    BazaarCard(contentPadding = PaddingValues(16.dp)) {
                        Text("Customize Poster Copy & Badges", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = state.headline,
                            onValueChange = onHeadlineChange,
                            label = { Text("Main Headline") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = state.supportingText,
                            onValueChange = onSupportingTextChange,
                            label = { Text("Supporting Copy / Offer Details") },
                            minLines = 3,
                            maxLines = 5,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.callToAction,
                                onValueChange = onCallToActionChange,
                                label = { Text("Call to Action") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = state.offerBadgeText,
                                onValueChange = onOfferBadgeChange,
                                label = { Text("Offer Badge") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    imeAction = ImeAction.Done
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        SecondaryOutlinedButton(
                            text = "Apply Changes & Update Preview",
                            icon = Icons.Filled.Refresh,
                            testTag = "poster_rerender_button",
                            enabled = !state.isRenderingPoster,
                            onClick = { onRerender(context) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Apply your edits and refresh the poster preview.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}
