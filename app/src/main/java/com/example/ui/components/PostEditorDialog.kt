package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.model.BazaarDate
import com.example.model.ContentType
import com.example.model.MarketingPost
import com.example.model.PostStatus
import com.example.model.SocialPlatform
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarYellow
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostEditorDialog(
    initialPost: MarketingPost?,
    defaultDate: BazaarDate,
    onDismiss: () -> Unit,
    onSave: (MarketingPost) -> Unit
) {
    var title by remember(initialPost) { mutableStateOf(initialPost?.title ?: "") }
    var caption by remember(initialPost) { mutableStateOf(initialPost?.caption ?: "") }
    var hashtags by remember(initialPost) { mutableStateOf(initialPost?.hashtags ?: "#SupportLocal #BazaarBuzz") }
    var timeLabel by remember(initialPost) { mutableStateOf(initialPost?.scheduledTime ?: "10:30 AM") }
    var platform by remember(initialPost) { mutableStateOf(initialPost?.platform ?: SocialPlatform.INSTAGRAM) }
    var status by remember(initialPost) { mutableStateOf(initialPost?.status ?: PostStatus.SCHEDULED) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialPost == null) "New Planned Post" else "Edit Post",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Target date: ${(initialPost?.scheduledDate ?: defaultDate).fullLabel()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Post Title") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_post_title_input")
                )

                OutlinedTextField(
                    value = caption,
                    onValueChange = {
                        caption = it
                        validationError = null
                    },
                    label = { Text("Caption") },
                    minLines = 3,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_post_caption_input")
                )

                OutlinedTextField(
                    value = hashtags,
                    onValueChange = { hashtags = it },
                    label = { Text("Hashtags") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = timeLabel,
                    onValueChange = { timeLabel = it },
                    label = { Text("Scheduled Time") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Platform", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SocialPlatform.entries.forEach { item ->
                        FilterChip(
                            selected = platform == item,
                            onClick = { platform = item },
                            label = { Text(item.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BazaarYellow,
                                selectedLabelColor = BazaarOlive
                            )
                        )
                    }
                }

                Text("Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PostStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BazaarYellow,
                                selectedLabelColor = BazaarOlive
                            )
                        )
                    }
                }

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    ErrorMessageCard(message = validationError!!)
                }
            }
        },
        confirmButton = {
            PrimaryActionButton(
                text = "Save Post",
                testTag = "dialog_save_post_button",
                onClick = {
                    if (title.isBlank() || caption.isBlank()) {
                        validationError = "Please enter both a title and caption."
                    } else {
                        onSave(
                            MarketingPost(
                                id = initialPost?.id ?: UUID.randomUUID().toString(),
                                title = title.trim(),
                                caption = caption.trim(),
                                hashtags = hashtags.trim(),
                                platform = platform,
                                contentType = initialPost?.contentType ?: ContentType.PROMOTIONAL_POST,
                                scheduledDate = initialPost?.scheduledDate ?: defaultDate,
                                scheduledTime = timeLabel.ifBlank { "10:00 AM" },
                                status = status,
                                isSaved = true,
                                isDemonstrationItem = initialPost?.isDemonstrationItem ?: false,
                                posterLocalPath = initialPost?.posterLocalPath
                            )
                        )
                    }
                }
            )
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
