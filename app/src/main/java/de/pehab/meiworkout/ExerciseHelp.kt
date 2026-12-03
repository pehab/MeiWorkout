package de.pehab.meiworkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal fun hasExercisePlayback(key: String) = PoseCoverage.hasSequence(key) ||
    (key !in setOf("hang", "plank", "wall_sit") && MotionLibrary.resolve(key) != null)

@Composable
internal fun ExerciseHelp(exercise: Exercise) {
    ExerciseInstruction(exercise)
    if (PoseGuideLibrary.resolve(exercise.key) == null) {
        Text("Für diese Übung fehlt noch eine vollständige Bewegungsanleitung.")
    }
    ExerciseIllustration(exercise)
    val hasVisual = PoseCoverage.hasVisual(exercise.key) ||
        ExerciseArtwork.resolve(exercise.key) != null || IllustrationLibrary.resolve(exercise.key) != null
    if (!hasVisual) Text("Für diese Übung fehlt noch eine passende visuelle Anleitung.")
    if (PoseCoverage.hasSequence(exercise.key)) PosePlayback(exercise.key)
    else if (hasExercisePlayback(exercise.key)) ExerciseMotion(exercise.key, controls = true)
    if (ExerciseArtwork.resolve(exercise.key) != null && PoseCoverage.hasFrames(exercise.key) &&
        !PoseCoverage.hasSequence(exercise.key)
    ) {
        PoseGuide(exercise, thumbnail = false)
    }
}

@Composable
internal fun ExerciseHelpDialog(exercise: Exercise, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(exercise.name) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExerciseHelp(exercise)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Schließen") } }
    )
}
