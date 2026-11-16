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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.GeminiContentService
import com.example.domain.PosterRenderer
import com.example.model.BusinessProfile
import com.example.model.PosterDesignConfig
import com.example.model.PosterFormat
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
import kotlinx.coroutines.launch
import java.io.File

data class ColorThemeOption(
    val name: String,
    val primary: String,
    val accent: String,
    val bg: String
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
    initialTopic: String = "",
    onNavigateBack: () -> Unit,
    onSavePosterToLibrary: (postId: String, posterPath: String, title: String, caption: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val geminiService = remember { GeminiContentService() }

    var topic by remember { mutableStateOf(initialTopic.ifBlank { "Weekend Special Offer" }) }
    var headline by remember {
        mutableStateOf(
            if (profile.businessName.isNotBlank()) "${profile.businessName} Special" else "Fresh Weekend Deals"
        )
    }
    var supportingText by remember {
        mutableStateOf("Experience our handcrafted quality. Visit us this week for exclusive local specials.")
    }
    var callToAction by remember { mutableStateOf("Visit In-Store Today") }
    var selectedFormat by remember { mutableStateOf(PosterFormat.INSTAGRAM_SQUARE) }
    var selectedTemplate by remember { mutableStateOf(PosterTemplate.BOLD_PROMOTIONAL) }
    var selectedPalette by remember { mutableStateOf(PRESET_PALETTES[0]) }

    var isGeneratingConcept by remember { mutableStateOf(false) }
    var isRenderingPoster by remember { mutableStateOf(false) }
    var renderedPosterFile by remember { mutableStateOf<File?>(null) }

    fun triggerRender() {
        scope.launch {
            isRenderingPoster = true
            val config = PosterDesignConfig(
                headline = headline,
                supportingText = supportingText,
                businessName = profile.businessName,
                contactInfo = profile.contactPhone.ifBlank { profile.websiteOrHandle },
                callToAction = callToAction,
                format = selectedFormat,
                template = selectedTemplate,
                primaryColorHex = selectedPalette.primary,
                accentColorHex = selectedPalette.accent,
                backgroundColorHex = selectedPalette.bg
            )
            val file = PosterRenderer.renderPoster(context, config, profile)
            renderedPosterFile = file
            isRenderingPoster = false
        }
    }

    // Auto-render on first appearance
    LaunchedEffect(Unit) {
        triggerRender()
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
                            StatusPill(
                                label = selectedFormat.displayName,
                                containerColor = BazaarYellow,
                                contentColor = BazaarOlive
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(selectedFormat.aspectRatio.coerceAtLeast(0.6f))
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (renderedPosterFile != null) {
                                AsyncImage(
                                    model = renderedPosterFile,
                                    contentDescription = "Rendered Marketing Poster",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            } else if (isRenderingPoster) {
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

                        // Preview Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryOutlinedButton(
                                text = "Share Image",
                                icon = Icons.Filled.Share,
                                testTag = "poster_share_button",
                                enabled = renderedPosterFile != null && !isRenderingPoster,
                                onClick = {
                                    renderedPosterFile?.let { file ->
                                        val shareIntent = PosterRenderer.createShareIntent(
                                            context,
                                            file,
                                            "$headline\n\n$supportingText\n\n$callToAction\n#${profile.businessName.replace(" ", "")}"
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
                                enabled = renderedPosterFile != null && !isRenderingPoster,
                                onClick = {
                                    renderedPosterFile?.let { file ->
                                        val postId = java.util.UUID.randomUUID().toString()
                                        runCatching {
                                            PosterRenderer.savePermanentPoster(context, file, postId)
                                        }.onSuccess { permanentFile ->
                                            onSavePosterToLibrary(
                                                postId,
                                                permanentFile.absolutePath,
                                                headline,
                                                "$supportingText\n\n$callToAction"
                                            )
                                        }.onFailure { error ->
                                            Toast.makeText(
                                                context,
                                                "Failed to save poster to device storage: ${error.localizedMessage ?: "Unknown error"}",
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

                // SECTION 2: AI CONCEPT GENERATION & FORMAT CONTROLS
                item {
                    BazaarCard(contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = "AI Poster Director",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Describe your campaign and let Gemini suggest headlines, layouts & copy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Campaign Subject / Offer") },
                            placeholder = { Text("e.g., Buy 1 Get 1 Chai, Diwali Festivity, New Weekend Menu") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        AccentActionButton(
                            text = if (isGeneratingConcept) "Generating AI Concept..." else "Generate AI Concept",
                            icon = Icons.Filled.AutoAwesome,
                            testTag = "poster_generate_concept_button",
                            enabled = !isGeneratingConcept && !isRenderingPoster && topic.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    isGeneratingConcept = true
                                    val concept = geminiService.generatePosterConcept(topic, profile, selectedFormat)
                                    headline = concept.headline
                                    supportingText = concept.supportingText
                                    callToAction = concept.callToAction
                                    selectedTemplate = concept.template
                                    isGeneratingConcept = false
                                    triggerRender()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // SECTION 3: FORMAT & TEMPLATE SELECTORS
                item {
                    BazaarCard(contentPadding = PaddingValues(16.dp)) {
                        Text("Aspect Ratio & Platform Format", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PosterFormat.entries.forEach { format ->
                                FilterChip(
                                    selected = selectedFormat == format,
                                    onClick = {
                                        selectedFormat = format
                                        triggerRender()
                                    },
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
                                    selected = selectedTemplate == template,
                                    onClick = {
                                        selectedTemplate = template
                                        triggerRender()
                                    },
                                    label = { Text(template.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BazaarYellow,
                                        selectedLabelColor = BazaarOlive
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Brand Color Theme", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PRESET_PALETTES.forEach { palette ->
                                val isSelected = selectedPalette.name == palette.name
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable {
                                            selectedPalette = palette
                                            triggerRender()
                                        }
                                        .semantics {
                                            this.contentDescription = "${palette.name} color palette"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(android.graphics.Color.parseColor(palette.primary)))
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) Color(android.graphics.Color.parseColor(palette.accent)) else Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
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
                        Text("Customize Poster Text", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = headline,
                            onValueChange = { headline = it },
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
                            value = supportingText,
                            onValueChange = { supportingText = it },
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

                        OutlinedTextField(
                            value = callToAction,
                            onValueChange = { callToAction = it },
                            label = { Text("Call to Action") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        SecondaryOutlinedButton(
                            text = "Re-Render Poster",
                            icon = Icons.Filled.Refresh,
                            testTag = "poster_rerender_button",
                            enabled = !isRenderingPoster,
                            onClick = { triggerRender() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}
