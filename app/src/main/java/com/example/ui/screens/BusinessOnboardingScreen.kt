package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocalBazaarRepository
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.ui.components.BazaarCard
import com.example.ui.components.BazaarSubScreenTopBar
import com.example.ui.components.ErrorMessageCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessOnboardingScreen(
    currentProfile: BusinessProfile,
    isEditingExisting: Boolean,
    onSaveProfile: (BusinessProfile) -> Unit,
    onNavigateBack: (() -> Unit)? = null
) {
    var businessName by remember(currentProfile) { mutableStateOf(currentProfile.businessName) }
    var category by remember(currentProfile) { mutableStateOf(currentProfile.category) }
    var neighborhoodCity by remember(currentProfile) { mutableStateOf(currentProfile.neighborhoodCity) }
    var description by remember(currentProfile) { mutableStateOf(currentProfile.description) }
    var targetAudience by remember(currentProfile) { mutableStateOf(currentProfile.targetAudience) }
    var websiteOrHandle by remember(currentProfile) { mutableStateOf(currentProfile.websiteOrHandle) }
    var operatingHours by remember(currentProfile) { mutableStateOf(currentProfile.operatingHours) }
    var contactPhone by remember(currentProfile) { mutableStateOf(currentProfile.contactPhone) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val draftProfile = BusinessProfile(
        businessName = businessName,
        category = category,
        neighborhoodCity = neighborhoodCity,
        description = description,
        targetAudience = targetAudience,
        websiteOrHandle = websiteOrHandle,
        operatingHours = operatingHours,
        contactPhone = contactPhone,
        isOnboarded = true
    )

    Scaffold(
        topBar = {
            if (onNavigateBack != null) {
                BazaarSubScreenTopBar(
                    title = if (isEditingExisting) "Edit Business Profile" else "Business Onboarding",
                    subtitle = "Tell BazaarBuzz about your local business",
                    onNavigateBack = onNavigateBack
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (onNavigateBack == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Set up your business",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Powers your Presence Score & Studio tone",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                val sample = LocalBazaarRepository.defaultSampleBusiness()
                                businessName = sample.businessName
                                category = sample.category
                                neighborhoodCity = sample.neighborhoodCity
                                description = sample.description
                                targetAudience = sample.targetAudience
                                websiteOrHandle = sample.websiteOrHandle
                                operatingHours = sample.operatingHours
                                contactPhone = sample.contactPhone
                                errorText = null
                            },
                            modifier = Modifier.testTag("onboarding_fill_sample_button")
                        ) {
                            Text("Fill Sample Shop", color = BazaarBlue)
                        }
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_bazaar_hero),
                    contentDescription = "Local storefront artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(MaterialTheme.shapes.large)
                )

                BazaarCard(containerColor = BazaarYellow.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profile Completion",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${draftProfile.completionPercentage}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { draftProfile.completionPercentage / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(MaterialTheme.shapes.small),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                }

                BazaarCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Core Identity", style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = businessName,
                            onValueChange = {
                                businessName = it
                                errorText = null
                            },
                            label = { Text("Business Name *") },
                            placeholder = { Text("e.g., Sunnyside Roastery & Bakehouse") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_business_name_input")
                        )

                        Text("Category", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BusinessCategory.entries.forEach { item ->
                                FilterChip(
                                    selected = category == item,
                                    onClick = { category = item },
                                    label = { Text(item.displayName) },
                                    leadingIcon = if (category == item) {
                                        { Icon(Icons.Filled.Check, contentDescription = null) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BazaarYellow,
                                        selectedLabelColor = BazaarOlive
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = neighborhoodCity,
                            onValueChange = {
                                neighborhoodCity = it
                                errorText = null
                            },
                            label = { Text("Neighborhood & City *") },
                            placeholder = { Text("e.g., Maple District, Austin") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_city_input")
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it
                                errorText = null
                            },
                            label = { Text("What makes your business special? *") },
                            placeholder = { Text("Describe your products, vibe, or story (15+ chars)") },
                            minLines = 3,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_description_input")
                        )
                    }
                }

                BazaarCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Audience & Local Discovery", style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = targetAudience,
                            onValueChange = { targetAudience = it },
                            label = { Text("Target Customers") },
                            placeholder = { Text("e.g., Neighborhood families, students & coffee lovers") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_audience_input")
                        )

                        OutlinedTextField(
                            value = websiteOrHandle,
                            onValueChange = { websiteOrHandle = it },
                            label = { Text("Instagram / Website Handle") },
                            placeholder = { Text("e.g., @sunnysideroastery") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = operatingHours,
                            onValueChange = { operatingHours = it },
                            label = { Text("Operating Hours") },
                            placeholder = { Text("e.g., Tue–Sun, 7:00 AM – 4:00 PM") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            label = { Text("Customer Phone") },
                            placeholder = { Text("e.g., (512) 555-0194") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (errorText != null) {
                    ErrorMessageCard(message = errorText!!)
                }

                PrimaryActionButton(
                    text = if (isEditingExisting) "Save Business Changes" else "Launch My Dashboard",
                    icon = Icons.Filled.AutoFixHigh,
                    testTag = "onboarding_save_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        when {
                            businessName.trim().length < 2 -> {
                                errorText = "Please enter your business name."
                            }
                            neighborhoodCity.trim().length < 2 -> {
                                errorText = "Please enter your neighborhood or city."
                            }
                            description.trim().length < 15 -> {
                                errorText = "Please add a short description (at least 15 characters)."
                            }
                            else -> onSaveProfile(draftProfile)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
