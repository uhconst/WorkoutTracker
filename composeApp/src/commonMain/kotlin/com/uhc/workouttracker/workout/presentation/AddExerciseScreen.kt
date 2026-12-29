package com.uhc.workouttracker.workout.presentation

import com.uhc.workouttracker.core.util.format2d
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.uhc.workouttracker.core.haptic.HapticType
import com.uhc.workouttracker.core.haptic.LocalHapticFeedback
import com.uhc.workouttracker.core.theme.Theme
import com.uhc.workouttracker.core.theme.WorkoutTrackerTheme
import com.uhc.workouttracker.core.theme.dimensions
import com.uhc.workouttracker.core.ui.AnimatedButton
import com.uhc.workouttracker.core.ui.WorkoutTextField
import com.uhc.workouttracker.core.ui.WorkoutTrackerAppBar
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.gym.presentation.GymSwitcherHost
import com.uhc.workouttracker.muscle.domain.model.MuscleGroup
import com.uhc.workouttracker.navigation.LocalNavController
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.WeightLog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AddExerciseScreen(
    drawerState: DrawerState? = null,
    exerciseId: Long? = null,
    initialMuscleGroupId: Long? = null
) {
    val navController = LocalNavController.current
    val viewModel: AddExerciseViewModel = koinViewModel()
    val muscles by viewModel.muscles.collectAsState()
    val editingExercise by viewModel.editingExercise.collectAsState()
    val gyms by viewModel.gyms.collectAsState()
    val activeGym by viewModel.activeGym.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val isEditing = exerciseId != null
    var saveKey by remember { mutableStateOf(0) }

    LaunchedEffect(exerciseId) {
        exerciseId?.let { viewModel.setExerciseToEdit(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateBack.collect {
            navController?.popBackStack()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.saveSuccess.collect {
            saveKey++
        }
    }

    LaunchedEffect(Unit) {
        viewModel.saveError.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateToList.collect {
            navController?.navigate(com.uhc.workouttracker.navigation.NavRoute.WorkoutListDestination) {
                popUpTo(com.uhc.workouttracker.navigation.NavRoute.WorkoutListDestination) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    AddExerciseLayout(
        muscleGroups = muscles,
        exercise = editingExercise,
        initialMuscleGroupId = initialMuscleGroupId,
        saveKey = saveKey,
        gyms = gyms,
        activeGymId = activeGym?.id,
        onSaveExercise = { name, muscleGroupId, weight, gymSelection ->
            viewModel.saveExercise(
                name = name,
                muscleGroupId = muscleGroupId,
                weight = weight,
                gymIds = gymSelection.gymIds,
                shared = gymSelection.shared,
                gymChanges = gymSelection.changes
            )
        },
        onDeleteExercise = if (isEditing) {
            { fromAllGyms -> viewModel.deleteExercise(fromAllGyms) }
        } else null,
        onViewExercises = if (!isEditing) {
            { navController?.navigate(com.uhc.workouttracker.navigation.NavRoute.WorkoutListDestination) { launchSingleTop = true } }
        } else null,
        drawerState = drawerState,
        snackbarHostState = snackbarHostState,
        topBarActions = { GymSwitcherHost() }
    )
}

/** Gym choices made on the form. */
data class GymSelection(
    /** Gyms to create the exercise in (create mode). */
    val gymIds: List<Long> = emptyList(),
    /** One shared weight across [gymIds] instead of a separate exercise per gym (create mode). */
    val shared: Boolean = false,
    /** Availability edits (edit mode). */
    val changes: GymChanges = GymChanges()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExerciseLayout(
    muscleGroups: List<MuscleGroup> = emptyList(),
    exercise: Exercise? = null,
    initialMuscleGroupId: Long? = null,
    saveKey: Int = 0,
    gyms: List<Gym> = emptyList(),
    activeGymId: Long? = null,
    onSaveExercise: (name: String, muscleGroupId: Long, weight: Double, gyms: GymSelection) -> Unit = { _, _, _, _ -> },
    onDeleteExercise: ((fromAllGyms: Boolean) -> Unit)? = null,
    onViewExercises: (() -> Unit)? = null,
    drawerState: DrawerState? = null,
    snackbarHostState: SnackbarHostState? = null,
    topBarActions: @Composable RowScope.() -> Unit = {}
) {
    // Gyms the exercise is in today (edit mode); a single gym means it has its own weight.
    val currentGymIds = exercise?.gymIds.orEmpty()
    var tickedGymIds by remember(exercise, activeGymId, saveKey) {
        mutableStateOf(
            if (exercise != null) currentGymIds.toSet() else setOfNotNull(activeGymId)
        )
    }
    var sharedWeight by remember(exercise, saveKey) { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var exerciseName by remember(exercise, saveKey) { mutableStateOf(exercise?.name ?: "") }
    var selectedMuscleGroup by remember(exercise, muscleGroups, saveKey, initialMuscleGroupId) {
        mutableStateOf(
            // Editing wins; otherwise start on the muscle group the user came from (if any).
            (exercise?.muscleGroupId ?: initialMuscleGroupId)?.let { id ->
                muscleGroups.find { it.id == id }
            }
        )
    }
    var weight by remember(exercise, saveKey) {
        mutableStateOf(
            exercise?.weightLogs?.lastOrNull()?.weight?.format2d() ?: ""
        )
    }
    var expanded by remember { mutableStateOf(false) }

    var exerciseNameError by remember { mutableStateOf(false) }
    var muscleGroupError by remember { mutableStateOf(false) }
    var weightError by remember { mutableStateOf(false) }
    var gymError by remember { mutableStateOf(false) }

    // Animation state
    var shineBorder by remember { mutableStateOf(false) }
    var fieldsVisible by remember { mutableStateOf(true) }
    var glowButton by remember { mutableStateOf(false) }
    var orbVisible by remember { mutableStateOf(false) }
    val orbProgress = remember { Animatable(0f) }
    val primaryColor = MaterialTheme.colorScheme.primary

    val shineColor by animateColorAsState(
        targetValue = if (shineBorder) primaryColor else Color.Transparent,
        animationSpec = tween(300),
        label = "shineColor"
    )
    val buttonScale by animateFloatAsState(
        targetValue = if (glowButton) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "buttonScale"
    )
    val buttonGlowAlpha by animateFloatAsState(
        targetValue = if (glowButton) 1f else 0f,
        animationSpec = tween(300),
        label = "buttonGlowAlpha"
    )
    val buttonContainerColor by animateColorAsState(
        targetValue = if (glowButton) primaryColor.copy(alpha = 0.15f) else Color.Transparent,
        animationSpec = tween(300),
        label = "buttonContainerColor"
    )

    val haptic = LocalHapticFeedback.current

    LaunchedEffect(saveKey) {
        if (saveKey > 0) {
            shineBorder = true
            delay(80)
            fieldsVisible = false
            orbVisible = true
            orbProgress.snapTo(0f)

            launch {
                haptic.perform(HapticType.ImpactLight)
                delay(125)
                haptic.perform(HapticType.ImpactLight)
                delay(125)
                haptic.perform(HapticType.ImpactMedium)
                delay(125)
                haptic.perform(HapticType.ImpactMedium)
                delay(125)
                haptic.perform(HapticType.ImpactStrong)
            }

            orbProgress.animateTo(1f, animationSpec = tween(500, easing = FastOutSlowInEasing))
            orbVisible = false
            glowButton = true
            delay(250)
            shineBorder = false
            fieldsVisible = true
            delay(750)
            glowButton = false
        }
    }

    fun adjustWeight(current: String, delta: Double): String {
        val parsed = current.toDoubleOrNull() ?: 0.0
        val result = (parsed + delta).coerceAtLeast(0.0)
        return result.format2d()
    }

    val isEditing = exercise != null

    if (showDeleteConfirmation) {
        val sharedAcrossGyms = currentGymIds.size > 1
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Exercise") },
            text = {
                Text(
                    if (sharedAcrossGyms) {
                        "This exercise is shared by ${currentGymIds.size} gyms. Remove it from this gym only, or delete it everywhere?"
                    } else {
                        "Are you sure you want to delete this exercise? This action cannot be undone."
                    }
                )
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    if (sharedAcrossGyms) {
                        TextButton(
                            onClick = {
                                showDeleteConfirmation = false
                                haptic.perform(HapticType.Confirm)
                                onDeleteExercise?.invoke(false)
                            }
                        ) { Text("Remove from this gym") }
                    }
                    TextButton(
                        onClick = {
                            showDeleteConfirmation = false
                            haptic.perform(HapticType.Confirm)
                            onDeleteExercise?.invoke(true)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text(if (sharedAcrossGyms) "Delete from all gyms" else "Delete") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    WorkoutTrackerAppBar(
        title = if (isEditing) "Edit Exercise" else "Add Exercise",
        drawerState = drawerState,
        snackbarHostState = snackbarHostState,
        actions = topBarActions
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(
                visible = fieldsVisible,
                enter = fadeIn(tween(600)),
                exit = shrinkVertically(animationSpec = tween(350), shrinkTowards = Alignment.CenterVertically) + fadeOut(tween(300))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Theme.dimensions.spacing.medium)
                        .padding(bottom = 160.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                                .shineBorder(shineColor),
                            readOnly = true,
                            value = selectedMuscleGroup?.name ?: "",
                            onValueChange = {},
                            label = { Text("Muscle Group") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            isError = muscleGroupError,
                            supportingText = if (muscleGroupError) {
                                { Text("Please select a muscle group") }
                            } else null,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.3f),
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            )
                        )

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            muscleGroups.forEach { muscleGroup ->
                                DropdownMenuItem(
                                    text = { Text(muscleGroup.name) },
                                    onClick = {
                                        selectedMuscleGroup = muscleGroup
                                        expanded = false
                                        muscleGroupError = false
                                    }
                                )
                            }
                        }
                    }

                    WorkoutTextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Theme.dimensions.spacing.medium)
                            .shineBorder(shineColor),
                        value = exerciseName,
                        onValueChange = {
                            exerciseName = it
                            exerciseNameError = false
                        },
                        label = "Exercise Name",
                        isError = exerciseNameError,
                        supportingText = if (exerciseNameError) {
                            { Text("Please enter an exercise name") }
                        } else null
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Theme.dimensions.spacing.medium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(onClick = { weight = adjustWeight(weight, -1.0); weightError = false; haptic.perform(HapticType.Selection) }) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease weight")
                        }
                        WorkoutTextField(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = Theme.dimensions.spacing.small)
                                .shineBorder(shineColor),
                            value = weight,
                            onValueChange = {
                                if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                    weight = it
                                    weightError = false
                                }
                            },
                            label = "Weight (kg)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = weightError,
                            supportingText = if (weightError) {
                                { Text("Please enter a valid weight") }
                            } else null
                        )
                        FilledIconButton(onClick = { weight = adjustWeight(weight, 1.0); weightError = false; haptic.perform(HapticType.Selection) }) {
                            Icon(Icons.Default.Add, contentDescription = "Increase weight")
                        }
                    }

                    if (gyms.isNotEmpty()) {
                        GymAvailabilitySection(
                            gyms = gyms,
                            activeGymId = activeGymId,
                            tickedGymIds = tickedGymIds,
                            isEditing = isEditing,
                            currentGymIds = currentGymIds,
                            sharedWeight = sharedWeight,
                            onToggleGym = { id, checked ->
                                haptic.perform(HapticType.Selection)
                                tickedGymIds = if (checked) tickedGymIds + id else tickedGymIds - id
                            },
                            onSharedChange = { sharedWeight = it }
                        )
                    }
                }
            }

            if (orbVisible) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val orbY = size.height * 0.22f + (size.height * 0.66f) * orbProgress.value
                    val orbAlpha = 1f - orbProgress.value * 0.3f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = orbAlpha * 0.4f), Color.Transparent),
                            center = Offset(size.width / 2f, orbY),
                            radius = 40.dp.toPx()
                        ),
                        radius = 40.dp.toPx(),
                        center = Offset(size.width / 2f, orbY)
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = orbAlpha * 0.9f),
                        radius = 14.dp.toPx(),
                        center = Offset(size.width / 2f, orbY)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(Theme.dimensions.spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Theme.dimensions.spacing.small)
            ) {
                AnimatedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        exerciseNameError = exerciseName.isBlank()
                        gymError = tickedGymIds.isEmpty() && gyms.isNotEmpty()
                        muscleGroupError = selectedMuscleGroup == null
                        weightError = weight.isBlank() || weight.toDoubleOrNull() == null

                        if (!exerciseNameError && !muscleGroupError && !weightError && !gymError) {
                            haptic.perform(HapticType.Confirm)
                            val selection = if (isEditing) {
                                val added = (tickedGymIds - currentGymIds.toSet()).toList()
                                val removed = (currentGymIds.toSet() - tickedGymIds).toList()
                                if (currentGymIds.size > 1) {
                                    GymSelection(changes = GymChanges(linkTo = added, unlinkFrom = removed))
                                } else {
                                    GymSelection(changes = GymChanges(copyTo = added))
                                }
                            } else {
                                GymSelection(gymIds = tickedGymIds.toList(), shared = sharedWeight)
                            }
                            onSaveExercise(
                                exerciseName,
                                selectedMuscleGroup!!.id,
                                weight.toDouble(),
                                selection
                            )
                        } else {
                            haptic.perform(HapticType.Reject)
                        }
                    }
                ) {
                    Text("Save")
                }
                if (onDeleteExercise != null) {
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            haptic.perform(HapticType.Selection)
                            showDeleteConfirmation = true
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete Exercise")
                    }
                }
                if (onViewExercises != null) {
                    TextButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { scaleX = buttonScale; scaleY = buttonScale }
                            .border(
                                width = 2.dp,
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        primaryColor.copy(alpha = buttonGlowAlpha),
                                        Color.White.copy(alpha = buttonGlowAlpha * 0.7f),
                                        primaryColor.copy(alpha = buttonGlowAlpha)
                                    )
                                ),
                                shape = CircleShape
                            ),
                        colors = ButtonDefaults.textButtonColors(containerColor = buttonContainerColor),
                        onClick = onViewExercises
                    ) {
                        Text("View Exercises")
                    }
                }
            }
        }
    }
}

@Composable
private fun GymAvailabilitySection(
    gyms: List<Gym>,
    activeGymId: Long?,
    tickedGymIds: Set<Long>,
    isEditing: Boolean,
    currentGymIds: List<Long>,
    sharedWeight: Boolean,
    onToggleGym: (Long, Boolean) -> Unit,
    onSharedChange: (Boolean) -> Unit
) {
    val activeName = gyms.firstOrNull { it.id == activeGymId }?.name
    Column(modifier = Modifier.fillMaxWidth().padding(top = Theme.dimensions.spacing.medium)) {
        Text(
            text = if (isEditing) "Available in" else "Add to",
            style = MaterialTheme.typography.titleSmall
        )
        if (!isEditing && activeName != null && tickedGymIds == setOfNotNull(activeGymId)) {
            Text(
                text = "Adding to: $activeName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        gyms.forEach { gym ->
            val checked = gym.id in tickedGymIds
            // Never allow leaving an exercise with no gym (and an own-gym exercise keeps its own gym).
            val locked = (checked && tickedGymIds.size == 1) ||
                (isEditing && currentGymIds.size == 1 && gym.id in currentGymIds)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = checked,
                        enabled = !locked,
                        role = Role.Checkbox,
                        onValueChange = { onToggleGym(gym.id, it) }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = checked, onCheckedChange = null, enabled = !locked)
                Text(
                    text = gym.name,
                    modifier = Modifier.padding(start = Theme.dimensions.spacing.small)
                )
            }
        }
        if (isEditing && currentGymIds.size == 1 && tickedGymIds.size > 1) {
            Text(
                text = "Other gyms get their own copy, starting at the current weight.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (isEditing && currentGymIds.size > 1) {
            Text(
                text = "Weight and history are shared across these gyms.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!isEditing && tickedGymIds.size > 1) {
            Text(
                text = "Weight across gyms",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = Theme.dimensions.spacing.small)
            )
            listOf(
                false to "Separate weight per gym (machines)",
                true to "Same weight in every gym (free weights)"
            ).forEach { (value, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = sharedWeight == value,
                            role = Role.RadioButton,
                            onValueChange = { onSharedChange(value) }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = sharedWeight == value, onClick = null)
                    Text(text = label, modifier = Modifier.padding(start = Theme.dimensions.spacing.small))
                }
            }
        }
    }
}

private fun Modifier.shineBorder(color: Color): Modifier = this.drawWithContent {
    drawContent()
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(16.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )
}

private val previewMuscleGroups = listOf(
    MuscleGroup(id = 1, name = "Chest"),
    MuscleGroup(id = 2, name = "Back"),
    MuscleGroup(id = 3, name = "Legs")
)

@Preview
@Composable
private fun AddExercisePreview() {
    WorkoutTrackerTheme {
        AddExerciseLayout(
            muscleGroups = previewMuscleGroups,
            onSaveExercise = { _, _, _, _ -> },
            onViewExercises = {}
        )
    }
}

@Preview
@Composable
private fun AddExerciseEditPreview() {
    WorkoutTrackerTheme {
        AddExerciseLayout(
            muscleGroups = previewMuscleGroups,
            exercise = Exercise(
                id = 1,
                name = "Bench Press",
                muscleGroupId = 1,
                weightLogs = listOf(WeightLog(id = 1, weight = 80f, exerciseId = 1))
            ),
            onSaveExercise = { _, _, _, _ -> },
            onDeleteExercise = {}
        )
    }
}

@Preview
@Composable
private fun AddExerciseGlowPreview() {
    WorkoutTrackerTheme {
        AddExerciseLayout(
            muscleGroups = previewMuscleGroups,
            onViewExercises = {}
        )
    }
}
