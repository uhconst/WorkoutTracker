package com.uhc.workouttracker.workout.presentation

import com.uhc.workouttracker.core.util.format2d
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.uhc.workouttracker.core.haptic.HapticType
import com.uhc.workouttracker.core.haptic.LocalHapticFeedback
import com.uhc.workouttracker.core.theme.Theme
import com.uhc.workouttracker.core.theme.WorkoutTrackerTheme
import com.uhc.workouttracker.core.theme.dimensions
import com.uhc.workouttracker.core.ui.WorkoutTrackerAppBar
import com.uhc.workouttracker.muscle.domain.model.MuscleGroup
import com.uhc.workouttracker.navigation.LocalNavController
import com.uhc.workouttracker.navigation.NavRoute
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.MuscleWithExercises
import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import com.uhc.workouttracker.workout.domain.model.WeightLog
import androidx.compose.foundation.layout.RowScope
import com.uhc.workouttracker.gym.presentation.GymSwitcherHost
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExerciseListScreen(drawerState: DrawerState? = null) {
    val navController = LocalNavController.current

    val viewModel: ExerciseListViewModel = koinViewModel()
    val exercisesGroupedByMuscle by viewModel.filteredExercises.collectAsState()
    val muscles by viewModel.muscles.collectAsState()
    val selectedMuscleIds by viewModel.selectedMuscleIds.collectAsState()
    val progressions by viewModel.progressions.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.error.collect { message ->
            message?.let { snackbarHostState.showSnackbar(it) }
        }
    }

    ExerciseListLayout(
        exercisesGroupedByMuscle = exercisesGroupedByMuscle,
        muscles = muscles,
        selectedMuscleIds = selectedMuscleIds,
        progressions = progressions,
        isLoading = isLoading,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        onMuscleSelected = viewModel::selectMuscleFilter,
        onAddExercise = { muscleGroupId ->
            navController?.navigate(NavRoute.AddExerciseDestination(muscleGroupId = muscleGroupId)) {
                launchSingleTop = true
            }
        },
        drawerState = drawerState,
        navController = navController,
        snackbarHostState = snackbarHostState,
        topBarActions = { GymSwitcherHost() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseListLayout(
    exercisesGroupedByMuscle: List<MuscleWithExercises> = emptyList(),
    muscles: List<MuscleGroup> = emptyList(),
    selectedMuscleIds: Set<Long> = emptySet(),
    progressions: Map<Long, ProgressionReadiness> = emptyMap(),
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onMuscleSelected: (Long?) -> Unit = {},
    onAddExercise: (muscleGroupId: Long?) -> Unit = {},
    drawerState: DrawerState? = null,
    navController: NavController? = null,
    snackbarHostState: SnackbarHostState? = null,
    expandedState: SnapshotStateMap<Long, Boolean> = remember { mutableStateMapOf() },
    topBarActions: @Composable RowScope.() -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current

    WorkoutTrackerAppBar(
        title = "Exercises",
        drawerState = drawerState,
        snackbarHostState = snackbarHostState,
        actions = topBarActions,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptic.perform(HapticType.Selection)
                    // Preselect only when the filter points at exactly one muscle group.
                    onAddExercise(selectedMuscleIds.singleOrNull())
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add exercise")
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = Theme.dimensions.spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(Theme.dimensions.spacing.small),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Theme.dimensions.spacing.small)
            ) {
                item {
                    val allScale by animateFloatAsState(
                        targetValue = if (selectedMuscleIds.isEmpty()) 1.08f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "allChipScale"
                    )
                    FilterChip(
                        modifier = Modifier.graphicsLayer { scaleX = allScale; scaleY = allScale },
                        selected = selectedMuscleIds.isEmpty(),
                        onClick = { haptic.perform(HapticType.Selection); onMuscleSelected(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }

                items(muscles) { muscle ->
                    val isSelected = muscle.id in selectedMuscleIds
                    val chipScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "chipScale"
                    )
                    FilterChip(
                        modifier = Modifier.graphicsLayer { scaleX = chipScale; scaleY = chipScale },
                        selected = isSelected,
                        onClick = { haptic.perform(HapticType.Selection); onMuscleSelected(muscle.id) },
                        label = { Text(muscle.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            if (isLoading && exercisesGroupedByMuscle.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (!isLoading && exercisesGroupedByMuscle.none { it.exercises.isNotEmpty() } && selectedMuscleIds.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Theme.dimensions.spacing.large),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No exercises here yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Add the first exercise for this gym.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Theme.dimensions.spacing.small)
                    )
                    Button(
                        onClick = { onAddExercise(null) },
                        modifier = Modifier.padding(top = Theme.dimensions.spacing.medium)
                    ) {
                        Text("Add exercise")
                    }
                }
            } else LazyColumn(
                contentPadding = PaddingValues(Theme.dimensions.spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Theme.dimensions.spacing.small),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = exercisesGroupedByMuscle,
                    key = { it.id }
                ) { muscleGroup ->
                    val isExpanded = expandedState[muscleGroup.id] ?: false
                    val rotationState by animateFloatAsState(
                        targetValue = if (isExpanded) 180f else 0f
                    )

                    Card(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedState[muscleGroup.id] = !isExpanded
                                    }
                                    .padding(Theme.dimensions.spacing.medium)
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    text = muscleGroup.muscleName
                                )

                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                                    modifier = Modifier.rotate(rotationState)
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (muscleGroup.exercises.isEmpty()) {
                                        Text(
                                            text = "No exercises available for this muscle group",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(Theme.dimensions.spacing.small)
                                        )
                                    } else {
                                        muscleGroup.exercises.forEach { exercise ->
                                            val readiness = progressions[exercise.id]
                                                ?: ProgressionReadiness.ON_TRACK
                                            ExerciseItem(
                                                exercise = exercise,
                                                readiness = readiness,
                                                onEdit = {
                                                    navController?.navigate(NavRoute.AddExerciseDestination(exercise.id)) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onViewGraph = {
                                                    navController?.navigate(
                                                        NavRoute.ExerciseProgressionGraphDestination(exercise.id, exercise.name)
                                                    ) { launchSingleTop = true }
                                                },
                                                onProgressionReadiness = {
                                                    navController?.navigate(
                                                        NavRoute.ProgressionReadinessDestination(
                                                            exerciseId = exercise.id,
                                                            exerciseName = exercise.name
                                                        )
                                                    ) { launchSingleTop = true }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ExerciseItem(
    exercise: Exercise,
    readiness: ProgressionReadiness = ProgressionReadiness.ON_TRACK,
    onEdit: () -> Unit = {},
    onViewGraph: () -> Unit = {},
    onProgressionReadiness: () -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var showMenu by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "exerciseCardScale"
    )

    Card(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onEdit
            ),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = Theme.dimensions.spacing.medium,
                    end = Theme.dimensions.spacing.small,
                    top = Theme.dimensions.spacing.small,
                    bottom = Theme.dimensions.spacing.small
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                exercise.weightLogs.lastOrNull()?.let { lastLog ->
                    Text(
                        text = "${lastLog.weight.format2d()} kg",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (readiness != ProgressionReadiness.ON_TRACK) {
                IconButton(onClick = onProgressionReadiness) {
                    Icon(
                        imageVector = when (readiness) {
                            ProgressionReadiness.INCREASE_WEIGHT -> Icons.Default.ArrowUpward
                            ProgressionReadiness.REDUCE_WEIGHT -> Icons.Default.ArrowDownward
                            ProgressionReadiness.ON_TRACK -> Icons.Default.ArrowUpward
                        },
                        contentDescription = readiness.name,
                        tint = when (readiness) {
                            ProgressionReadiness.INCREASE_WEIGHT -> Color(0xFF2E7D32)
                            ProgressionReadiness.REDUCE_WEIGHT -> Color(0xFFC62828)
                            ProgressionReadiness.ON_TRACK -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = { showMenu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("History") },
                        onClick = { showMenu = false; onViewGraph() }
                    )
                    DropdownMenuItem(
                        text = { Text("Progression Readiness") },
                        onClick = { showMenu = false; onProgressionReadiness() }
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun WorkoutListPreview() {
    WorkoutTrackerTheme {
        ExerciseListLayout(
            exercisesGroupedByMuscle = listOf(
                MuscleWithExercises(
                    id = 1,
                    muscleName = "Biceps",
                    exercises = listOf(
                        Exercise(
                            id = 1,
                            name = "Barbell Curl",
                            weightLogs = listOf(WeightLog(id = 1, weight = 15f, exerciseId = 1))
                        ),
                        Exercise(
                            id = 2,
                            name = "Dumbbell Curl",
                            weightLogs = listOf(WeightLog(id = 2, weight = 10f, exerciseId = 2))
                        ),
                        Exercise(
                            id = 3,
                            name = "Hammer Curl",
                            weightLogs = listOf(WeightLog(id = 3, weight = 12.5f, exerciseId = 3))
                        )
                    )
                ),
                MuscleWithExercises(
                    id = 2,
                    muscleName = "Triceps",
                    exercises = listOf(
                        Exercise(
                            id = 4,
                            name = "Tricep Pushdown",
                            weightLogs = listOf(WeightLog(id = 4, weight = 20f, exerciseId = 4))
                        ),
                        Exercise(
                            id = 5,
                            name = "Overhead Extension",
                            weightLogs = listOf(WeightLog(id = 5, weight = 8f, exerciseId = 5))
                        )
                    )
                ),
                MuscleWithExercises(
                    id = 3,
                    muscleName = "Chest",
                    exercises = listOf(
                        Exercise(
                            id = 6,
                            name = "Bench Press",
                            weightLogs = listOf(WeightLog(id = 6, weight = 60f, exerciseId = 6))
                        ),
                        Exercise(
                            id = 7,
                            name = "Incline Press",
                            weightLogs = listOf(WeightLog(id = 7, weight = 50f, exerciseId = 7))
                        ),
                        Exercise(
                            id = 8,
                            name = "Chest Fly",
                            weightLogs = listOf(WeightLog(id = 8, weight = 15f, exerciseId = 8))
                        )
                    )
                ),
                MuscleWithExercises(
                    id = 4,
                    muscleName = "Shoulders",
                    exercises = emptyList()
                )
            ),
            muscles = listOf(
                MuscleGroup(id = 1, name = "Biceps"),
                MuscleGroup(id = 2, name = "Triceps"),
                MuscleGroup(id = 3, name = "Chest"),
                MuscleGroup(id = 4, name = "Shoulders")
            ),
            selectedMuscleIds = setOf(1L, 3L),
            expandedState = remember { mutableStateMapOf(1L to true) }
        )
    }
}

@Preview
@Composable
private fun ExerciseListEmptyPreview() {
    WorkoutTrackerTheme {
        ExerciseListLayout(
            exercisesGroupedByMuscle = emptyList(),
            muscles = emptyList()
        )
    }
}

@Preview
@Composable
private fun ExerciseItemPreview() {
    WorkoutTrackerTheme {
        ExerciseItem(
            exercise = Exercise(
                id = 1,
                name = "Barbell Curl",
                weightLogs = listOf(WeightLog(id = 1, weight = 15f, exerciseId = 1))
            )
        )
    }
}
