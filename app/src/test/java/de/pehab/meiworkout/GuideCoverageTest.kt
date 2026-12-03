package de.pehab.meiworkout

import org.junit.Assert.assertTrue
import org.junit.Test

class GuideCoverageTest {
    @Test
    fun initialTestsHaveMovementInstructionsAndArtwork() {
        for (test in Benchmark.entries) {
            val key = test.exercise.key
            assertTrue(key, PoseCoverage.hasFrames(key))
            assertTrue(key, ExerciseArtwork.resolve(key) in ExerciseArtwork.imageKeys)
            assertTrue(key, test.measurementRule.isNotBlank())
        }
    }

    @Test
    fun catalogCoverageReport() {
        val catalog = Catalog.exercises
        val withInstructions = catalog.filter {
            PoseGuideLibrary.resolve(it.key)?.let { guide ->
                guide.start.isNotBlank() && guide.movement.isNotBlank()
            } == true
        }
        for (exercise in withInstructions) {
            val guide = PoseGuideLibrary.resolve(exercise.key) ?: continue
            if (guide.first != null || guide.second != null) {
                assertTrue(exercise.key, PoseCoverage.hasFrames(exercise.key))
            }
        }
        val withPictures = catalog.filter {
            ExerciseArtwork.resolve(it.key) in ExerciseArtwork.imageKeys ||
                PoseCoverage.hasVisual(it.key) || IllustrationLibrary.resolve(it.key) != null
        }
        val withMotion = catalog.filter { hasExercisePlayback(it.key) }
        val missing = catalog.filter { it !in withInstructions || it !in withPictures }
        val static = catalog.count { exercise ->
            val base = exercise.key.substringBefore("_tech_")
            val guide = PoseGuideLibrary.resolve(exercise.key)
            (guide?.first != null && guide.first == guide.second && exercise.reps == null) ||
                base in setOf("hang", "plank", "wall_sit", "side_plank")
        }
        assertTrue(missing.joinToString { it.key }, missing.isEmpty())
        for (key in listOf("heaven", "flying", "dbsnatch", "kbclean", "kbcleanpress", "kbsnatch", "kbtgu")) {
            assertTrue(key, PoseCoverage.hasFrames(key))
            assertTrue(key, PoseCoverage.hasSequence(key))
        }
        val variants = catalog.count { "_tech_" in it.key }
        val references = catalog.count {
            (ExerciseArtwork.resolve(it.key) != null && ExerciseArtwork.isReference(it.key)) ||
                (ExerciseArtwork.resolve(it.key) == null && IllustrationLibrary.isReference(it.key)) ||
                ("_tech_" in it.key && PoseCoverage.hasFrames(it.key))
        }
        println("Katalog ${catalog.size}, Grundübungen ${catalog.size - variants}, Varianten $variants")
        println("Ausformulierte Anleitungen ${withInstructions.size}, Bildzuordnungen ${withPictures.size}, Bewegungsansichten ${withMotion.size}, Haltepositionen $static, Referenzen $references")
        println("Offen (Anleitung oder Bildzuordnung): " + missing.joinToString { "${it.key} (${it.name})" })
    }
}
