package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import com.example.R
import com.example.model.BazaarDate
import com.example.model.MarketingPost
import com.example.model.SocialPlatform
import com.example.ui.components.BazaarCard
import com.example.ui.components.BazaarSubScreenTopBar
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PostEditorDialog
import com.example.ui.components.PostStatusBadge
import com.example.ui.components.PrimaryActionButton
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarYellow

@Composable
fun SavedPostsScreen(
    savedPosts: List<MarketingPost>,
    selectedPlannerDate: BazaarDate,
    onNavigateBack: () -> Unit,
    onOpenStudio: () -> Unit,
    onUpdatePost: (MarketingPost) -> Unit,
    onScheduleToPlanner: (MarketingPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf<SocialPlatform?>(null) }
    var editingPost by remember { mutableStateOf<MarketingPost?>(null) }

    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val filtered = remember(savedPosts, searchQuery, selectedPlatform) {
        savedPosts.filter { post ->
            val matchesPlatform = selectedPlatform == null || post.platform == selectedPlatform
            val matchesQuery = searchQuery.isBlank() ||
                post.title.contains(searchQuery, ignoreCase = true) ||
                post.caption.contains(searchQuery, ignoreCase = true)
            matchesPlatform && matchesQuery
        }
    }

    Scaffold(
        topBar = {
            BazaarSubScreenTopBar(
                title = "Saved Posts",
                subtitle = "${savedPosts.size} item(s) in your library",
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search saved captions or titles...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search icon") },
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_posts_search_input")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedPlatform == null,
                                onClick = { selectedPlatform = null },
                                label = { Text("All Platforms") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BazaarYellow,
                                    selectedLabelColor = BazaarOlive
                                )
                            )
                        }
                        items(SocialPlatform.entries) { platform ->
                            FilterChip(
                                selected = selectedPlatform == platform,
                                onClick = {
                                    selectedPlatform = if (selectedPlatform == platform) null else platform
                                },
                                label = { Text(platform.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BazaarYellow,
                                    selectedLabelColor = BazaarOlive
                                )
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        BazaarCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_studio_empty),
                                    contentDescription = "Creative content desk illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (savedPosts.isEmpty()) "No saved posts yet" else "No matching saved posts",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Create and save campaign drafts in AI Content Studio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BazaarOliveMuted
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                PrimaryActionButton(
                                    text = "Create in Content Studio",
                                    icon = Icons.Filled.AutoAwesome,
                                    onClick = onOpenStudio
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { post ->
                        BazaarCard(contentPadding = PaddingValues(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PlatformBadge(platform = post.platform)
                                    PostStatusBadge(status = post.status)
                                }
                                if (post.scheduledDate != null) {
                                    Text(
                                        text = post.scheduledDate.shortLabel(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BazaarBlue
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = post.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (post.hashtags.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = post.hashtags,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BazaarBlue
                                )
                            }

                            val posterFile = post.posterLocalPath?.let { File(it) }
                            if (posterFile != null && posterFile.exists()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = posterFile,
                                        contentDescription = "Associated Marketing Poster",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onScheduleToPlanner(post) },
                                    modifier = Modifier.testTag("saved_schedule_${post.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = BazaarBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Schedule (${selectedPlannerDate.shortLabel()})", color = BazaarBlue)
                                }

                                Row {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString("${post.caption}\n\n${post.hashtags}".trim()))
                                            onCopiedMessage("Copied \"${post.title}\"")
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy post")
                                    }
                                    IconButton(
                                        onClick = { editingPost = post },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit post")
                                    }
                                    IconButton(
                                        onClick = { onDeletePost(post.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete post",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    editingPost?.let { post ->
        PostEditorDialog(
            initialPost = post,
            defaultDate = post.scheduledDate ?: selectedPlannerDate,
            onDismiss = { editingPost = null },
            onSave = { updated ->
                onUpdatePost(updated)
                editingPost = null
            }
        )
    }
}
