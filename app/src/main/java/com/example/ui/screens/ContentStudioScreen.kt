package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.model.CampaignObjective
import com.example.model.ContentLanguage
import com.example.model.ContentTone
import com.example.model.ContentType
import com.example.model.GeneratedContentDraft
import com.example.model.SocialPlatform
import com.example.ui.components.AccentActionButton
import com.example.ui.components.BackendNoticeBanner
import com.example.ui.components.BazaarCard
import com.example.ui.components.ErrorMessageCard
import com.example.ui.components.LoadingStateBanner
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarBlueSoft
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarSage
import com.example.ui.theme.BazaarYellow
import com.example.ui.viewmodel.BazaarUiState
import com.example.ui.viewmodel.StudioGenerationStatus
import com.example.model.BazaarDate
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.foundation.layout.width

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentStudioScreen(
    state: BazaarUiState,
    onSelectPlatform: (SocialPlatform) -> Unit,
    onSelectContentType: (ContentType) -> Unit,
    onUpdateDescription: (String) -> Unit,
    onUpdatePromoOffer: (String) -> Unit,
    onSelectObjective: (CampaignObjective) -> Unit,
    onSelectTone: (ContentTone) -> Unit,
    onSelectLanguage: (ContentLanguage) -> Unit,
    onSelectScheduleDate: (BazaarDate) -> Unit,
    onSelectScheduleTime: (String) -> Unit,
    onGenerate: (isRegenerate: Boolean) -> Unit,
    onOpenPosterStudio: (GeneratedContentDraft) -> Unit = {},
    onUpdateGeneratedDraft: (title: String?, caption: String?, hashtags: String?, visualPrompt: String?) -> Unit,
    onSaveDraft: (scheduleImmediately: Boolean) -> Unit,
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val input = state.studioInput
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "AI Content Studio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Compose on-brand posts for ${state.businessProfile.businessName.ifBlank { "your business" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            BackendNoticeBanner(
                title = "Gemini AI Logic Engine Active",
                description = "Structured post generation powered by Gemini (gemini-3.8-flash) via Firebase AI Logic. Automatic on-device template fallback engages if offline."
            )

            // Platform & Content Type
            BazaarCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("1. Platform", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SocialPlatform.entries.forEach { platform ->
                            FilterChip(
                                selected = input.platform == platform,
                                onClick = { onSelectPlatform(platform) },
                                label = { Text(platform.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BazaarYellow,
                                    selectedLabelColor = BazaarOlive
                                ),
                                modifier = Modifier.testTag("studio_platform_${platform.name}")
                            )
                        }
                    }

                    Text("2. Content Type", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContentType.entries.forEach { type ->
                            FilterChip(
                                selected = input.contentType == type,
                                onClick = { onSelectContentType(type) },
                                label = { Text(type.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BazaarSage,
                                    selectedLabelColor = BazaarOlive
                                ),
                                modifier = Modifier.testTag("studio_type_${type.name}")
                            )
                        }
                    }
                }
            }

            // Product / Offer Inputs
            BazaarCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("3. What are you promoting?", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = input.productDescription,
                        onValueChange = onUpdateDescription,
                        label = { Text("Product, Service, or Story *") },
                        placeholder = { Text("e.g., Freshly baked pistachio croissants & iced maple latte") },
                        minLines = 3,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_product_input")
                    )

                    OutlinedTextField(
                        value = input.promotionalOffer,
                        onValueChange = onUpdatePromoOffer,
                        label = { Text("Promotional Offer (Optional)") },
                        placeholder = { Text("e.g., Buy 1 pastry, get 50% off any cold brew before 11 AM") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_offer_input")
                    )
                }
            }

            // Objective, Tone & Language
            BazaarCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("4. Campaign Objective", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CampaignObjective.entries.forEach { obj ->
                            FilterChip(
                                selected = input.objective == obj,
                                onClick = { onSelectObjective(obj) },
                                label = { Text(obj.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BazaarBlueSoft,
                                    selectedLabelColor = BazaarBlue
                                )
                            )
                        }
                    }

                    Text("5. Tone of Voice", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContentTone.entries.forEach { tone ->
                            FilterChip(
                                selected = input.tone == tone,
                                onClick = { onSelectTone(tone) },
                                label = { Text(tone.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BazaarYellow,
                                    selectedLabelColor = BazaarOlive
                                )
                            )
                        }
                    }

                    Text("6. Language", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContentLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = input.language == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BazaarSage,
                                    selectedLabelColor = BazaarOlive
                                )
                            )
                        }
                    }
                }
            }
// Publication Date & Time
            val context = LocalContext.current

            BazaarCard(contentPadding = PaddingValues(16.dp)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "7. When should this post be published?",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Publication Date",
                        style = MaterialTheme.typography.labelMedium
                    )

                    OutlinedButton(
                        onClick = {
                            val selectedDate = state.createScheduleDate

                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    onSelectScheduleDate(
                                        BazaarDate(
                                            year = year,
                                            month = month + 1,
                                            dayOfMonth = day
                                        )
                                    )
                                },
                                selectedDate.year,
                                selectedDate.month - 1,
                                selectedDate.dayOfMonth
                            ).apply {
                                datePicker.minDate =
                                    Calendar.getInstance().timeInMillis
                            }.show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Choose publication date"
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(state.createScheduleDate.fullLabel())
                    }

                    Text(
                        text = "Publication Time",
                        style = MaterialTheme.typography.labelMedium
                    )

                    OutlinedButton(
                        onClick = {
                            val formatter =
                                SimpleDateFormat("h:mm a", Locale.US)

                            val parsedTime = runCatching {
                                formatter.parse(state.createScheduleTime)
                            }.getOrNull()

                            val calendar = Calendar.getInstance()

                            if (parsedTime != null) {
                                calendar.time = parsedTime
                            }

                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    calendar.set(Calendar.HOUR_OF_DAY, hour)
                                    calendar.set(Calendar.MINUTE, minute)

                                    onSelectScheduleTime(
                                        formatter.format(calendar.time)
                                    )
                                },
                                calendar.get(Calendar.HOUR_OF_DAY),
                                calendar.get(Calendar.MINUTE),
                                false
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = "Choose publication time"
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(state.createScheduleTime)
                    }

                    Text(
                        text = "You can save a draft without scheduling it. " +
                                "Choose a date and time before adding it to your planner.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BazaarOliveMuted
                    )
                }
            }
            // Generate Action Button
            AccentActionButton(
                text = if (state.studioStatus is StudioGenerationStatus.Generating) "Generating AI Post..." else "Generate AI Post",
                icon = Icons.Filled.AutoAwesome,
                testTag = "studio_generate_button",
                enabled = state.studioStatus !is StudioGenerationStatus.Generating && input.productDescription.isNotBlank(),
                onClick = { onGenerate(false) },
                modifier = Modifier.fillMaxWidth()
            )

            // Studio Output Area
            when (val status = state.studioStatus) {
                StudioGenerationStatus.Idle -> {
                    BazaarCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                        Text(
                            text = "Ready to compose",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enter a product or service above and tap Generate AI Post. You can edit, copy, regenerate, and save every draft.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                StudioGenerationStatus.Generating -> {
                    LoadingStateBanner(label = "Gemini is creating your promotional content...")
                }

                is StudioGenerationStatus.Error -> {
                    ErrorMessageCard(message = status.message)
                }

                is StudioGenerationStatus.Ready -> {
                    val draft = status.draft
                    BazaarCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = BazaarBlue.copy(alpha = 0.45f)
                    ) {
                        if (draft.isPreviewTemplate) {
                            BackendNoticeBanner(
                                title = "Gemini unavailable — template draft shown.",
                                description = "Offline or API unreachable. Displaying an on-device structured template draft. You can still edit, regenerate, copy, or save."
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Editable Generated Draft",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (draft.isPreviewTemplate) {
                                StatusPill(
                                    label = "Template #${draft.variationIndex + 1}",
                                    containerColor = BazaarYellow,
                                    contentColor = BazaarOlive
                                )
                            } else {
                                StatusPill(
                                    label = "✨ Gemini AI #${draft.variationIndex + 1}",
                                    containerColor = BazaarSage,
                                    contentColor = BazaarOlive
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = draft.title,
                            onValueChange = { onUpdateGeneratedDraft(it, null, null, null) },
                            label = { Text("Draft Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_output_title")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = draft.caption,
                            onValueChange = { onUpdateGeneratedDraft(null, it, null, null) },
                            label = { Text("Generated Caption (Editable)") },
                            minLines = 5,
                            maxLines = 9,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_output_caption")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = draft.hashtags,
                            onValueChange = { onUpdateGeneratedDraft(null, null, it, null) },
                            label = { Text("Hashtags") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (draft.visualPrompt.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = draft.visualPrompt,
                                    onValueChange = { onUpdateGeneratedDraft(null, null, null, it) },
                                    label = { Text("Visual Concept / Poster Prompt (Gemini)") },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_output_visual_prompt")
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Copy this description to use in an external AI image generator.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    SecondaryOutlinedButton(
                                        text = "Copy Visual Prompt",
                                        icon = Icons.Filled.ContentCopy,
                                        testTag = "studio_copy_visual_prompt_button",
                                        onClick = {
                                            if (draft.visualPrompt.isNotBlank()) {
                                                clipboard.setText(AnnotatedString(draft.visualPrompt.trim()))
                                                onCopiedMessage("Visual prompt copied")
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryOutlinedButton(
                                text = "Regenerate",
                                icon = Icons.Filled.Refresh,
                                testTag = "studio_regenerate_button",
                                onClick = { onGenerate(true) },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryOutlinedButton(
                                text = "Copy",
                                icon = Icons.Filled.ContentCopy,
                                testTag = "studio_copy_button",
                                onClick = {
                                    val fullText = buildString {
                                        append(draft.caption.trim())
                                        if (draft.hashtags.isNotBlank()) {
                                            append("\n\n")
                                            append(draft.hashtags.trim())
                                        }
                                    }
                                    clipboard.setText(AnnotatedString(fullText))
                                    onCopiedMessage("Post caption copied to clipboard")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        SecondaryOutlinedButton(
                            text = "Design Poster for this Draft",
                            icon = Icons.Filled.Image,
                            testTag = "studio_to_poster_button",
                            onClick = { onOpenPosterStudio(draft) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PrimaryActionButton(
                                text = "Save Post",
                                icon = Icons.Filled.BookmarkAdd,
                                testTag = "studio_save_button",
                                enabled = draft.caption.isNotBlank(),
                                onClick = { onSaveDraft(false) },
                                modifier = Modifier.weight(1f)
                            )
                            AccentActionButton(
                                text = "Add to Planner",
                                icon = Icons.Filled.CalendarMonth,
                                testTag = "studio_schedule_button",
                                enabled = draft.caption.isNotBlank(),
                                onClick = { onSaveDraft(true) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
