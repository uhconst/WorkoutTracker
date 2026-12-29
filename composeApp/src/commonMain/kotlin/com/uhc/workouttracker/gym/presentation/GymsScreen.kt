package com.uhc.workouttracker.gym.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.DrawerState
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uhc.workouttracker.core.theme.Theme
import com.uhc.workouttracker.core.theme.WorkoutTrackerTheme
import com.uhc.workouttracker.core.theme.dimensions
import com.uhc.workouttracker.core.ui.WorkoutTrackerAppBar
import com.uhc.workouttracker.gym.domain.model.Gym
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GymsScreen(drawerState: DrawerState? = null) {
    val viewModel: GymsViewModel = koinViewModel()
    val gyms by viewModel.gyms.collectAsState()
    val activeGym by viewModel.activeGym.collectAsState()
    val error by viewModel.error.collectAsState()

    GymsLayout(
        gyms = gyms,
        activeGymId = activeGym?.id,
        error = error,
        saved = viewModel.saved,
        onSelect = viewModel::selectGym,
        onAdd = { viewModel.createGym(it, activate = false) },
        onRename = viewModel::renameGym,
        onClearError = viewModel::clearError,
        drawerState = drawerState
    )
}

@Composable
internal fun GymsLayout(
    gyms: List<Gym> = emptyList(),
    activeGymId: Long? = null,
    error: String? = null,
    saved: Flow<Unit> = emptyFlow(),
    onSelect: (Long) -> Unit = {},
    onAdd: (String) -> Unit = {},
    onRename: (Long, String) -> Unit = { _, _ -> },
    onClearError: () -> Unit = {},
    drawerState: DrawerState? = null
) {
    var showAdd by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Gym?>(null) }

    WorkoutTrackerAppBar(
        title = "Gyms",
        drawerState = drawerState,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onClearError(); showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add gym")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Theme.dimensions.spacing.small,
                end = Theme.dimensions.spacing.small,
                bottom = 96.dp
            )
        ) {
            item {
                Text(
                    text = "Tap a gym to switch to it. Exercises can be available in several gyms.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(Theme.dimensions.spacing.medium)
                )
            }
            items(gyms, key = { it.id }) { gym ->
                val isActive = gym.id == activeGymId
                ListItem(
                    modifier = Modifier.clickable { onSelect(gym.id) },
                    headlineContent = {
                        Text(gym.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    supportingContent = if (isActive) {
                        { Text("Active", color = MaterialTheme.colorScheme.primary) }
                    } else null,
                    leadingContent = if (isActive) {
                        { Icon(Icons.Default.Check, contentDescription = "Active gym", tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    trailingContent = {
                        IconButton(onClick = { onClearError(); renaming = gym }) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename ${gym.name}")
                        }
                    }
                )
            }
        }
    }

    if (showAdd) {
        GymNameDialog(
            title = "Add gym",
            confirmLabel = "Add",
            error = error,
            saved = saved,
            onConfirm = onAdd,
            onDismiss = { showAdd = false; onClearError() }
        )
    }
    renaming?.let { gym ->
        GymNameDialog(
            title = "Rename gym",
            confirmLabel = "Save",
            error = error,
            saved = saved,
            initialName = gym.name,
            onConfirm = { onRename(gym.id, it) },
            onDismiss = { renaming = null; onClearError() }
        )
    }
}

@Preview
@Composable
private fun GymsPreview() {
    WorkoutTrackerTheme {
        GymsLayout(
            gyms = listOf(Gym(1, "Default"), Gym(2, "Downtown Gym")),
            activeGymId = 2
        )
    }
}
