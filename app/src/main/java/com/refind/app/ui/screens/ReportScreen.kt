package com.refind.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.refind.app.data.Category
import com.refind.app.data.DemoData
import com.refind.app.data.ItemMatch
import com.refind.app.data.ItemReport
import com.refind.app.R
import com.refind.app.ui.str
import com.refind.app.ui.tr
import com.refind.app.data.ItemStatus
import com.refind.app.data.ItemColour
import com.refind.app.data.LText
import com.refind.app.data.Times
import com.refind.app.ui.components.ItemPhotoPicker
import com.refind.app.ui.components.categoryIcon
import com.refind.app.ui.components.pressScale

/** Quick time picks; a custom date/time is added beside them. */
private val TIMES = listOf(Times.JUST_NOW, Times.H1, Times.YESTERDAY, Times.DAYS2)
private val REWARDS = listOf(null, 5, 20)

/**
 * Three-step report wizard (type -> item -> where&when) followed by a
 * success page. Steps slide horizontally with the progress bar growing.
 * Submitting hands the report to [onSubmitted], which stores it, runs the
 * matcher, and returns the strongest new match — surfaced here as a
 * "View match" shortcut so the demo flow (report -> match) is one tap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    onSubmitted: (ItemReport) -> ItemMatch?,
    onViewMatch: (ItemMatch) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    // System back steps through the wizard (type -> item -> where&when)
    // before falling through to the root handler, which closes the modal.
    BackHandler(enabled = step in 1..2) { step -= 1 }
    var status by rememberSaveable { mutableStateOf(ItemStatus.LOST) }
    var category by remember { mutableStateOf<Category?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    // Wizard state holds stable keys (enum names, English time key) so it
    // survives recreation; bilingual text is built only on submit.
    var colour by rememberSaveable { mutableStateOf<ItemColour?>(null) }
    var photo by rememberSaveable { mutableStateOf<String?>(null) }
    // Owner-only note the verification questions are generated from.
    var privateDetails by rememberSaveable { mutableStateOf("") }
    val defaultLocation = DemoData.DEFAULT_LOCATION.str()
    var location by rememberSaveable { mutableStateOf(defaultLocation) }
    var timeAgo by rememberSaveable { mutableStateOf(Times.JUST_NOW.en) }
    var customTimeText by rememberSaveable { mutableStateOf("") }
    var customTimeMillis by remember { mutableStateOf<Long?>(null) }
    var reward by remember { mutableStateOf<Int?>(null) }
    // The match created by this submission, if the matcher paired one.
    var submittedMatch by remember { mutableStateOf<ItemMatch?>(null) }

    val progress by animateFloatAsState(
        targetValue = (step + 1) / 4f,
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "reportProgress",
    )

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Cancel",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = tr(R.string.new_report),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (step < 3) tr(R.string.step_of, step + 1, 3) else tr(R.string.done),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val forward = targetState > initialState
                val enter = slideInHorizontally(tween(300)) { full ->
                    if (forward) full / 3 else -full / 3
                } + fadeIn(tween(300))
                val exit = slideOutHorizontally(tween(300)) { full ->
                    if (forward) -full / 3 else full / 3
                } + fadeOut(tween(300))
                enter togetherWith exit
            },
            label = "reportStep",
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                when (currentStep) {
                    0 -> TypeStep(
                        selected = status,
                        onSelect = { status = it },
                    )

                    1 -> ItemStep(
                        category = category,
                        onCategory = { category = it },
                        title = title,
                        onTitle = { title = it },
                        colour = colour,
                        onColour = { colour = it },
                        photoUri = photo,
                        onPhoto = { photo = it },
                        privateDetails = privateDetails,
                        onPrivateDetails = { privateDetails = it },
                    )

                    2 -> WhereWhenStep(
                        location = location,
                        onLocation = { location = it },
                        timeAgo = timeAgo,
                        onTime = { timeAgo = it },
                        customTimeText = customTimeText,
                        onCustomTime = { text, millis ->
                            customTimeText = text
                            customTimeMillis = millis
                        },
                        reward = reward,
                        onReward = { reward = it },
                    )

                    else -> SuccessStep()
                }
            }
        }

        // Footer action
        Box(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            when (step) {
                0 -> NextButton(
                    text = tr(R.string.action_continue),
                    enabled = true,
                ) { step = 1 }
                1 -> NextButton(
                    text = tr(R.string.action_continue),
                    enabled = category != null && title.isNotBlank(),
                ) { step = 2 }
                2 -> NextButton(
                    text = tr(R.string.submit_report),
                    enabled = true,
                ) {
                    step = 3
                    // Real timestamp behind the quick-pick label, so the
                    // matcher compares actual time windows, not labels.
                    val now = System.currentTimeMillis()
                    val quickPickHours = Times.offsetHours[TIMES.firstOrNull { it.en == timeAgo }]
                    val createdAt = customTimeMillis
                        ?: quickPickHours?.let { now - it * 3_600_000L }
                        ?: now
                    // id = 0 placeholder: the store assigns the real id on insert.
                    submittedMatch = onSubmitted(
                        ItemReport(
                            id = 0,
                            title = LText(title.trim()),
                            category = category ?: Category.OTHER,
                            location = if (location == defaultLocation) {
                                DemoData.DEFAULT_LOCATION
                            } else {
                                LText(location)
                            },
                            timeAgo = TIMES.firstOrNull { it.en == timeAgo }
                                ?: LText(timeAgo),
                            status = status,
                            colour = colour,
                            reward = reward,
                            reporter = DemoData.USER_NAME,
                            photoUri = photo,
                            createdAt = createdAt,
                            privateDetails = privateDetails.trim().takeIf { it.isNotEmpty() },
                        ),
                    )
                }
                else -> Column {
                    submittedMatch?.let { match ->
                        NextButton(
                            text = tr(R.string.action_view_match),
                            enabled = true,
                        ) { onViewMatch(match) }
                        Spacer(Modifier.height(10.dp))
                    }
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(tr(R.string.back_to_feed))
                    }
                }
            }
        }
    }
}

@Composable
private fun NextButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun TypeStep(
    selected: ItemStatus,
    onSelect: (ItemStatus) -> Unit,
) {
    Text(
        text = tr(R.string.what_happened),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = tr(R.string.pick_kind),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(20.dp))

    listOf(
        Triple(
            ItemStatus.LOST,
            tr(R.string.lost_heading),
            tr(R.string.lost_description),
        ),
        Triple(
            ItemStatus.FOUND,
            tr(R.string.found_heading),
            tr(R.string.found_description),
        ),
    ).forEach { (status, heading, description) ->
        val isSelected = selected == status
        val interaction = remember { MutableInteractionSource() }
        val scale by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (isSelected) 1.02f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "typeScale",
        )
        Surface(
            onClick = { onSelect(status) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .pressScale(interaction, pressedScale = 0.98f),
            interactionSource = interaction,
            shape = RoundedCornerShape(20.dp),
            color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = if (isSelected) {
                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            },
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (status == ItemStatus.LOST) Icons.Outlined.SearchOff else Icons.Outlined.Search,
                    contentDescription = null,
                    tint = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(34.dp),
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemStep(
    category: Category?,
    onCategory: (Category) -> Unit,
    title: String,
    onTitle: (String) -> Unit,
    colour: ItemColour?,
    onColour: (ItemColour) -> Unit,
    photoUri: String?,
    onPhoto: (String?) -> Unit,
    privateDetails: String,
    onPrivateDetails: (String) -> Unit,
) {
    Text(
        text = tr(R.string.what_is_it),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(16.dp))
    Text(
        text = tr(R.string.label_category),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    val grid = Category.entries
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        grid.chunked(4).forEach { rowCategories ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowCategories.forEach { cat ->
                    val isSelected = category == cat
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            )
                            .clickable { onCategory(cat) }
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            categoryIcon(cat),
                            contentDescription = cat.label.str(),
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = cat.label.str(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    OutlinedTextField(
        value = title,
        onValueChange = onTitle,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(tr(R.string.item_name)) },
        placeholder = { Text(tr(R.string.item_name_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    )
    // One-tap names for the chosen category: less typing on a phone, and
    // consistent titles make matching easier. Slides in with the category.
    AnimatedVisibility(
        visible = category != null,
        enter = expandVertically(tween(260)) + fadeIn(tween(260)),
        exit = shrinkVertically(tween(200)) + fadeOut(tween(200)),
    ) {
        val suggestions = category?.suggestions.orEmpty()
        val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            suggestions.forEach { suggestion ->
                val text = suggestion.str()
                val picked = title == text
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (picked) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        )
                        .clickable {
                            onTitle(text)
                            focusManager.clearFocus()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (picked) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    Text(
        text = tr(R.string.label_item_photo),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    ItemPhotoPicker(
        photoUri = photoUri,
        onPhotoChanged = onPhoto,
    )

    Spacer(Modifier.height(18.dp))
    Text(
        text = tr(R.string.label_colour),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ItemColour.entries.forEach { option ->
            val isSelected = colour == option
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    )
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onColour(option) }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(androidx.compose.ui.graphics.Color(option.swatch))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = androidx.compose.foundation.shape.CircleShape,
                        ),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = option.label.str(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    Text(
        text = tr(R.string.label_private_details),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = privateDetails,
        onValueChange = onPrivateDetails,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(tr(R.string.private_details_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    )
    Text(
        text = tr(R.string.private_details_note),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun WhereWhenStep(
    location: String,
    onLocation: (String) -> Unit,
    timeAgo: String,
    onTime: (String) -> Unit,
    customTimeText: String,
    onCustomTime: (text: String, millis: Long?) -> Unit,
    reward: Int?,
    onReward: (Int?) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pickedDateMillis by remember { mutableStateOf<Long?>(null) }
    val customSelected = customTimeText.isNotBlank()
    Text(
        text = tr(R.string.label_where_when),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(16.dp))
    Text(
        text = tr(R.string.label_last_seen),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = location,
        onValueChange = onLocation,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    )
    Spacer(Modifier.height(18.dp))
    Text(
        text = tr(R.string.label_when),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TIMES.forEach { t ->
            val isSelected = timeAgo == t.en && !customSelected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    )
                    .clickable {
                        onTime(t.en)
                        onCustomTime("", null)
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(
                    text = t.str(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        // Custom: opens the date + time pickers below.
        val isCustom = customSelected
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isCustom) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                )
                .clickable { showDatePicker = true }
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(
                text = tr(R.string.custom),
                style = MaterialTheme.typography.labelLarge,
                color = if (isCustom) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
    if (customSelected) {
        Text(
            text = tr(R.string.custom_time_prefix, customTimeText),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    // Date picker, then time picker, in sequence.
    if (showDatePicker) {
        val datePickerState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis(),
        )
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickedDateMillis = datePickerState.selectedDateMillis
                            ?: System.currentTimeMillis()
                        showDatePicker = false
                        showTimePicker = true
                    },
                ) { Text(tr(R.string.action_next)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(tr(R.string.action_cancel)) }
            },
        ) {
            androidx.compose.material3.DatePicker(state = datePickerState)
        }
    }
    if (showTimePicker) {
        // Start the dial at the current time of day: reports are usually
        // about something lost earlier today, so midnight (the default) is
        // the worst starting point — users had to spin several times to
        // reach a plausible hour (user feedback U01/U06/U12).
        val nowOfDay = remember { java.util.Calendar.getInstance() }
        val timeState = androidx.compose.material3.rememberTimePickerState(
            is24Hour = true,
            initialHour = nowOfDay.get(java.util.Calendar.HOUR_OF_DAY),
            initialMinute = nowOfDay.get(java.util.Calendar.MINUTE),
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(tr(R.string.pick_a_time)) },
            text = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val calendar = java.util.Calendar.getInstance().apply {
                            timeInMillis = pickedDateMillis ?: System.currentTimeMillis()
                            set(java.util.Calendar.HOUR_OF_DAY, timeState.hour)
                            set(java.util.Calendar.MINUTE, timeState.minute)
                        }
                        val zh = com.refind.app.ui.AppLanguage.current == "zh"
                        val text = java.text.SimpleDateFormat(
                            if (zh) "M月d日 HH:mm" else "d MMM, HH:mm",
                            if (zh) java.util.Locale.CHINESE else java.util.Locale.ENGLISH,
                        ).format(calendar.time)
                        onCustomTime(text, calendar.timeInMillis)
                        onTime(text)
                        showTimePicker = false
                    },
                ) { Text(tr(R.string.action_set)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(tr(R.string.action_cancel)) }
            },
        )
    }
    Spacer(Modifier.height(18.dp))
    Text(
        text = tr(R.string.label_reward),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        REWARDS.forEach { r ->
            val label = r?.let { tr(R.string.reward_points, it) } ?: tr(R.string.reward_none)
            val isSelected = reward == r
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    )
                    .clickable { onReward(r) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

/** The check-mark reveal after submitting. */
@Composable
private fun SuccessStep() {
    val circleScale = remember { androidx.compose.animation.core.Animatable(0f) }
    val checkAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        circleScale.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 300f),
        )
        checkAlpha.animateTo(1f, tween(220, delayMillis = 60))
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(60.dp))
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    scaleX = circleScale.value
                    scaleY = circleScale.value
                }
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(52.dp)
                    .graphicsLayer { alpha = checkAlpha.value },
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = tr(R.string.report_submitted),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr(R.string.report_success_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
