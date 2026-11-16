package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import com.example.model.BazaarDate
import com.example.model.MarketingPost
import com.example.ui.components.AccentActionButton
import com.example.ui.components.BackendNoticeBanner
import com.example.ui.components.BazaarCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PostEditorDialog
import com.example.ui.components.PostStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarCream
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarSage
import com.example.ui.theme.BazaarYellow
import com.example.ui.viewmodel.BazaarUiState

@Composable
fun ContentPlannerScreen(
    state: BazaarUiState,
    onSelectDate: (BazaarDate) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onSavePost: (MarketingPost) -> Unit,
    onCyclePostStatus: (MarketingPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onScheduleSavedPost: (MarketingPost) -> Unit,
    onOpenSavedPosts: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingPost by remember { mutableStateOf<MarketingPost?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val selectedDate = state.selectedPlannerDate
    val (displayMonth, displayYear) = state.plannerMonthYear
    val postsForSelectedDay = state.posts.filter { it.scheduledDate == selectedDate }
    val allPlannedPosts = state.upcomingPlannedPosts
    val savedUnscheduled = state.savedPosts.filter { it.scheduledDate == null }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Content Planner",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Plan, review & update local posts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AccentActionButton(
                        text = "New Post",
                        icon = Icons.Filled.Add,
                        testTag = "planner_new_post_button",
                        onClick = { showCreateDialog = true }
                    )
                }
            }

            item {
                BackendNoticeBanner(
                    title = if (state.userAccount.isSignedIn) "Cloud Sync Active" else "Local Demonstration Planner",
                    description = if (state.userAccount.isSignedIn)
                        "All scheduled posts and status changes sync securely to Cloud Firestore."
                    else
                        "Sign in to automatically sync your scheduled campaigns across all your team's devices."
                )
            }

            // Interactive Month Calendar Card
            item {
                PlannerCalendarCard(
                    month = displayMonth,
                    year = displayYear,
                    selectedDate = selectedDate,
                    posts = state.posts,
                    onShiftMonth = onShiftMonth,
                    onSelectDate = onSelectDate
                )
            }

            // Selected Day Section
            item {
                SectionHeader(
                    title = "Schedule for ${selectedDate.shortLabel()}",
                    subtitle = "${postsForSelectedDay.size} post(s) on this date",
                    actionLabel = "Add Here",
                    onActionClick = { showCreateDialog = true }
                )
            }

            if (postsForSelectedDay.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.CalendarToday,
                        title = "Nothing planned for ${selectedDate.shortLabel()}",
                        message = "Tap Add Here to schedule a new post or pick a draft from your Saved Content below."
                    )
                }
            } else {
                items(postsForSelectedDay, key = { "day_${it.id}" }) { post ->
                    PlannedPostCard(
                        post = post,
                        onCycleStatus = { onCyclePostStatus(post) },
                        onEdit = { editingPost = post },
                        onDelete = { onDeletePost(post.id) }
                    )
                }
            }

            // Saved Content Strip
            item {
                SectionHeader(
                    title = "Saved Content Ready to Schedule",
                    subtitle = "Tap Schedule to drop onto ${selectedDate.shortLabel()}",
                    actionLabel = "All Saved",
                    onActionClick = onOpenSavedPosts
                )
            }

            if (savedUnscheduled.isEmpty() && state.savedPosts.isEmpty()) {
                item {
                    BazaarCard {
                        Text(
                            text = "No saved posts yet. Generate a draft in Content Studio to save it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val stripList = if (savedUnscheduled.isNotEmpty()) savedUnscheduled else state.savedPosts
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(stripList, key = { "strip_${it.id}" }) { saved ->
                            BazaarCard(
                                modifier = Modifier.width(248.dp),
                                containerColor = BazaarYellow.copy(alpha = 0.25f),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlatformBadge(platform = saved.platform)
                                    PostStatusBadge(status = saved.status)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = saved.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = saved.caption,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(
                                    onClick = { onScheduleSavedPost(saved) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.testTag("planner_quick_schedule_${saved.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = BazaarBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Schedule for ${selectedDate.shortLabel()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BazaarBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Full Planned Queue
            if (allPlannedPosts.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "All Planned Posts (${allPlannedPosts.size})",
                        subtitle = "Tap any status badge to cycle status"
                    )
                }

                items(allPlannedPosts, key = { "all_${it.id}" }) { post ->
                    PlannedPostCard(
                        post = post,
                        onCycleStatus = { onCyclePostStatus(post) },
                        onEdit = { editingPost = post },
                        onDelete = { onDeletePost(post.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showCreateDialog) {
        PostEditorDialog(
            initialPost = null,
            defaultDate = selectedDate,
            onDismiss = { showCreateDialog = false },
            onSave = { newPost ->
                onSavePost(newPost)
                showCreateDialog = false
            }
        )
    }

    editingPost?.let { post ->
        PostEditorDialog(
            initialPost = post,
            defaultDate = post.scheduledDate ?: selectedDate,
            onDismiss = { editingPost = null },
            onSave = { updated ->
                onSavePost(updated)
                editingPost = null
            }
        )
    }
}

@Composable
private fun PlannerCalendarCard(
    month: Int,
    year: Int,
    selectedDate: BazaarDate,
    posts: List<MarketingPost>,
    onShiftMonth: (Int) -> Unit,
    onSelectDate: (BazaarDate) -> Unit
) {
    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val monthLabel = "${monthNames.getOrElse(month - 1) { "Month" }} $year"
    val daysCount = BazaarDate.daysInMonth(year, month)
    val offset = BazaarDate.firstDayOfWeekOffset(year, month)
    val scheduledDaysInMonth = posts.mapNotNull { it.scheduledDate }
        .filter { it.year == year && it.month == month }
        .map { it.dayOfMonth }
        .toSet()

    BazaarCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onShiftMonth(-1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("planner_prev_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous month"
                )
            }
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = { onShiftMonth(1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("planner_next_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next month"
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val dayHeaders = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val totalCells = offset + daysCount
        val rows = (totalCells + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - offset + 1
                        if (dayNum in 1..daysCount) {
                            val cellDate = BazaarDate(year, month, dayNum)
                            val isSelected = cellDate == selectedDate
                            val hasPosts = dayNum in scheduledDaysInMonth
                            val isToday = cellDate == BazaarDate.today()

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            hasPosts -> BazaarYellow.copy(alpha = 0.6f)
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                    )
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(
                                                1.5.dp,
                                                BazaarBlue,
                                                RoundedCornerShape(12.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable { onSelectDate(cellDate) }
                                    .testTag("planner_day_$dayNum"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (hasPosts) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else BazaarBlue)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannedPostCard(
    post: MarketingPost,
    onCycleStatus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    BazaarCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformBadge(platform = post.platform)
                Surface(
                    onClick = onCycleStatus,
                    shape = RoundedCornerShape(50),
                    color = BazaarSage.copy(alpha = 0.1f),
                    modifier = Modifier.testTag("planner_status_${post.id}")
                ) {
                    PostStatusBadge(status = post.status)
                }
            }
            Text(
                text = "${post.scheduledDate?.shortLabel() ?: "Unscheduled"} • ${post.scheduledTime}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = post.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = post.caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )

        val posterFile = post.posterLocalPath?.let { File(it) }
        if (posterFile != null && posterFile.exists()) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(10.dp))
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
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onEdit,
                modifier = Modifier.testTag("planner_edit_${post.id}")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit post", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Edit")
            }
            TextButton(
                onClick = onDelete,
                modifier = Modifier.testTag("planner_delete_${post.id}")
            ) {
                Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Delete post",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
