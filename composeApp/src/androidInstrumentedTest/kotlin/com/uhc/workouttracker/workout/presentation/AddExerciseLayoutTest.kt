package com.uhc.workouttracker.workout.presentation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.uhc.workouttracker.core.theme.WorkoutTrackerTheme
import com.uhc.workouttracker.muscle.domain.model.MuscleGroup
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.WeightLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class AddExerciseLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val chest = MuscleGroup(id = 1L, name = "Chest")
    private val back = MuscleGroup(id = 2L, name = "Back")
    private val weightLog1 = WeightLog(id = 1L, weight = 20f, exerciseId = 1L)
    private val exercise1 = Exercise(id = 1L, name = "Bench Press", muscleGroupId = 1L, weightLogs = listOf(weightLog1))

    @Test
    fun `shows Add Exercise title`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(exercise = null)
            }
        }
        composeTestRule.onNodeWithText("Add Exercise").assertIsDisplayed()
    }

    @Test
    fun `shows Edit Exercise title`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1
                )
            }
        }
        composeTestRule.onNodeWithText("Edit Exercise").assertIsDisplayed()
    }

    @Test
    fun `exercise name pre-filled in edit mode`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1
                )
            }
        }
        composeTestRule.onNodeWithText("Bench Press").assertIsDisplayed()
    }

    @Test
    fun `weight pre-filled from last log in edit mode`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1
                )
            }
        }
        composeTestRule.onNodeWithText("20.00").assertIsDisplayed()
    }

    @Test
    fun `weight pre-filled from last log when exercise has multiple weight logs`() {
        val oldLog = WeightLog(id = 1L, weight = 20f, exerciseId = 1L)
        val newLog = WeightLog(id = 2L, weight = 60f, exerciseId = 1L)
        val exercise = Exercise(
            id = 1L, name = "Bench Press", muscleGroupId = 1L,
            weightLogs = listOf(oldLog, newLog)
        )
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(muscleGroups = listOf(chest), exercise = exercise)
            }
        }
        composeTestRule.onNodeWithText("60.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("20.00").assertDoesNotExist()
    }

    @Test
    fun `muscle group error shown when Save with no muscle selected`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(muscleGroups = emptyList())
            }
        }
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.onNodeWithText("Please select a muscle group").assertIsDisplayed()
    }

    @Test
    fun `exercise name error shown when name blank`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1.copy(name = "")
                )
            }
        }
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.onNodeWithText("Please enter an exercise name").assertIsDisplayed()
    }

    @Test
    fun `weight error shown when weight blank`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1.copy(weightLogs = emptyList())
                )
            }
        }
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.onNodeWithText("Please enter a valid weight").assertIsDisplayed()
    }

    @Test
    fun `onSaveExercise NOT called when validation fails`() {
        var called = false
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = emptyList(),
                    onSaveExercise = { _, _, _, _ -> called = true }
                )
            }
        }
        composeTestRule.onNodeWithText("Save").performClick()
        assertFalse(called)
    }

    @Test
    fun `onSaveExercise called with correct params when valid`() {
        var capturedName: String? = null
        var capturedMuscleGroupId: Long? = null
        var capturedWeight: Double? = null
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1,
                    onSaveExercise = { name, muscleGroupId, weight, _ ->
                        capturedName = name
                        capturedMuscleGroupId = muscleGroupId
                        capturedWeight = weight
                    }
                )
            }
        }
        composeTestRule.onNodeWithText("Save").performClick()
        assertEquals("Bench Press", capturedName)
        assertEquals(1L, capturedMuscleGroupId)
        assertEquals(20.0, capturedWeight)
    }

    @Test
    fun `muscle group dropdown shows options on expand`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(muscleGroups = listOf(chest, back))
            }
        }
        composeTestRule.onNodeWithText("Muscle Group").performClick()
        composeTestRule.onNodeWithText("Back").assertIsDisplayed()
    }

    @Test
    fun `View Exercises button shown when onViewExercises provided`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = emptyList(),
                    onViewExercises = {}
                )
            }
        }
        composeTestRule.onNodeWithText("View Exercises").assertIsDisplayed()
    }

    @Test
    fun `View Exercises button hidden when onViewExercises is null`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = emptyList(),
                    onViewExercises = null
                )
            }
        }
        composeTestRule.onNodeWithText("View Exercises").assertDoesNotExist()
    }

    @Test
    fun `exercise name field cleared when saveKey increments`() {
        var saveKey by mutableStateOf(0)
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = null,
                    saveKey = saveKey
                )
            }
        }
        composeTestRule.onNodeWithText("Exercise Name").performClick()
        composeTestRule.onNodeWithText("Exercise Name").performTextInput("Squats")
        composeTestRule.onNodeWithText("Squats").assertIsDisplayed()
        composeTestRule.runOnUiThread { saveKey++ }
        composeTestRule.onNodeWithText("Squats").assertDoesNotExist()
    }

    @Test
    fun `selecting muscle from dropdown clears error`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(muscleGroups = listOf(chest))
            }
        }
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.onNodeWithText("Please select a muscle group").assertIsDisplayed()
        composeTestRule.onNodeWithText("Muscle Group").performClick()
        composeTestRule.onNodeWithText("Chest").performClick()
        composeTestRule.onNodeWithText("Please select a muscle group").assertDoesNotExist()
    }

    // Delete button + confirmation dialog

    @Test
    fun `Delete Exercise button shown when onDeleteExercise provided`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1,
                    onDeleteExercise = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Delete Exercise").assertIsDisplayed()
    }

    @Test
    fun `Delete Exercise button hidden when onDeleteExercise is null`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1,
                    onDeleteExercise = null
                )
            }
        }
        composeTestRule.onNodeWithText("Delete Exercise").assertDoesNotExist()
    }

    @Test
    fun `tapping Delete Exercise shows confirmation dialog`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1,
                    onDeleteExercise = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Delete Exercise").performClick()
        composeTestRule.onNodeWithText("Are you sure you want to delete this exercise? This action cannot be undone.").assertIsDisplayed()
    }

    @Test
    fun `confirmation dialog Cancel dismisses without calling onDeleteExercise`() {
        var called = false
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1,
                    onDeleteExercise = { _ -> called = true }
                )
            }
        }
        composeTestRule.onNodeWithText("Delete Exercise").performClick()
        composeTestRule.onNodeWithText("Cancel").performClick()
        assertFalse(called)
        composeTestRule.onNodeWithText("Are you sure you want to delete this exercise? This action cannot be undone.").assertDoesNotExist()
    }

    @Test
    fun `confirmation dialog Delete calls onDeleteExercise`() {
        var called = false
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1,
                    onDeleteExercise = { _ -> called = true }
                )
            }
        }
        composeTestRule.onNodeWithText("Delete Exercise").performClick()
        composeTestRule.onNodeWithText("Delete").performClick()
        assert(called)
    }

    @Test
    fun `confirmation dialog dismissed after Delete confirmed`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest),
                    exercise = exercise1,
                    onDeleteExercise = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Delete Exercise").performClick()
        composeTestRule.onNodeWithText("Delete").performClick()
        composeTestRule.onNodeWithText("Are you sure you want to delete this exercise? This action cannot be undone.").assertDoesNotExist()
    }

    @Test
    fun `muscle group preselected from initialMuscleGroupId when adding`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest, back),
                    exercise = null,
                    initialMuscleGroupId = 2L
                )
            }
        }
        composeTestRule.onNodeWithText("Back").assertIsDisplayed()
    }

    @Test
    fun `edited exercise muscle group wins over initialMuscleGroupId`() {
        composeTestRule.setContent {
            WorkoutTrackerTheme {
                AddExerciseLayout(
                    muscleGroups = listOf(chest, back),
                    exercise = exercise1,
                    initialMuscleGroupId = 2L
                )
            }
        }
        composeTestRule.onNodeWithText("Chest").assertIsDisplayed()
    }
}
