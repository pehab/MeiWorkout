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

@Composable
internal fun ExerciseHelp(exercise: Exercise) {
    ExerciseInstruction(exercise)
    ExerciseIllustration(exercise)
    if (PoseCoverage.hasSequence(exercise.key)) PosePlayback(exercise.key)
    else if (exercise.key !in setOf("hang", "plank")) ExerciseMotion(exercise.key, controls = true)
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
