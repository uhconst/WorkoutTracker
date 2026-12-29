package com.uhc.workouttracker.gym.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uhc.workouttracker.core.haptic.HapticType
import com.uhc.workouttracker.core.haptic.LocalHapticFeedback
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.navigation.LocalNavController
import com.uhc.workouttracker.navigation.NavRoute
import org.koin.compose.viewmodel.koinViewModel

/** Toolbar action: shows the active gym and lets the user switch, add or manage gyms. */
@Composable
fun GymSwitcherHost() {
    val viewModel: GymsViewModel = koinViewModel()
    val navController = LocalNavController.current
    val gyms by viewModel.gyms.collectAsState()
    val activeGym by viewModel.activeGym.collectAsState()
    val error by viewModel.error.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    GymSwitcher(
        gyms = gyms,
        activeGym = activeGym,
        onSelect = viewModel::selectGym,
        onAddGym = { viewModel.clearError(); showAddDialog = true },
        onManageGyms = {
            navController?.navigate(NavRoute.GymsDestination) { launchSingleTop = true }
        }
    )

    if (showAddDialog) {
        GymNameDialog(
            title = "Add gym",
            confirmLabel = "Add",
            error = error,
            saved = viewModel.saved,
            onConfirm = { viewModel.createGym(it, activate = true) },
            onDismiss = { showAddDialog = false; viewModel.clearError() }
        )
    }
}

@Composable
fun GymSwitcher(
    gyms: List<Gym>,
    activeGym: Gym?,
    onSelect: (Long) -> Unit,
    onAddGym: () -> Unit,
    onManageGyms: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val label = activeGym?.name ?: "Gym"

    Box(modifier = modifier.padding(end = 8.dp)) {
        AssistChip(
            modifier = Modifier
                .testTag("gym_switcher")
                .semantics { contentDescription = "Current gym: $label. Double tap to change gym" },
            onClick = { expanded = true },
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp)
                )
            },
            trailingIcon = {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            gyms.forEach { gym ->
                val selected = gym.id == activeGym?.id
                DropdownMenuItem(
                    text = {
                        Text(
                            text = gym.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    leadingIcon = {
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        } else {
                            Spacer(Modifier.size(24.dp))
                        }
                    },
                    onClick = {
                        expanded = false
                        if (!selected) {
                            haptic.perform(HapticType.Selection)
                            onSelect(gym.id)
                        }
                    }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Add gym…") },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                onClick = { expanded = false; onAddGym() }
            )
            DropdownMenuItem(
                text = { Text("Manage gyms") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                onClick = { expanded = false; onManageGyms() }
            )
        }
    }
}
