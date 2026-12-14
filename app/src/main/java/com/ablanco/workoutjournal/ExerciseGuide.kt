package com.ablanco.workoutjournal

import java.net.URI
import java.util.Locale

enum class ExerciseArt { GobletSquat, DumbbellFloorPress, GluteBridge }

enum class GuideStep { Start, Movement }

data class TechniqueVideo(
    val title: String,
    val channel: String,
    val url: String,
)

data class GuidePhase(
    val instructions: List<String>,
    val illustrationDescription: String,
)

data class ExerciseGuide(
    val exerciseName: String,
    val equipment: String,
    val art: ExerciseArt,
    val summary: String,
    val startingPosition: GuidePhase,
    val movement: GuidePhase,
    val cues: List<String>,
    val video: TechniqueVideo? = null,
)

private val builtInGuides = listOf(
    ExerciseGuide(
        exerciseName = "Goblet squat",
        equipment = "Dumbbell",
        art = ExerciseArt.GobletSquat,
        summary = "Lower-body strength movement for quads, glutes, and core using a single dumbbell held at chest height.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand with your feet shoulder-width apart and toes turned slightly outward.",
                "Hold one dumbbell vertically against your chest, cupping the top end with both hands and tucking your elbows down.",
                "Brace your core and keep your chest tall.",
            ),
            illustrationDescription =
                "Starting position illustration for goblet squat: standing tall with feet shoulder-width apart, holding a dumbbell vertically at chest height with elbows tucked.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Push your hips back and bend your knees to lower into a squat until your thighs are about parallel to the floor.",
                "Keep your elbows inside your knees and your heels planted flat on the floor.",
                "Drive through your whole foot to stand back up to the starting position.",
            ),
            illustrationDescription =
                "Movement illustration for goblet squat: squatting down with hips back, thighs parallel to the floor, chest upright, and dumbbell held at chest height, with vertical arrows showing lowering and standing up.",
        ),
        cues = listOf(
            "Keep your spine neutral and chest lifted throughout the squat.",
            "Let your knees track in line with your toes rather than caving inward.",
            "Inhale as you lower under control and exhale as you stand up.",
        ),
        video = TechniqueVideo(
            title = "How to Perform Dumbbell Goblet Squat",
            channel = "Physique Development",
            url = "https://www.youtube.com/watch?v=CkFzgR55gho",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Dumbbell floor press",
        equipment = "Dumbbells & mat",
        art = ExerciseArt.DumbbellFloorPress,
        summary = "Upper-body pressing movement for chest, shoulders, and triceps performed lying on the floor.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Lie flat on your back on the mat with your knees bent and feet planted hip-width apart.",
                "Hold a dumbbell in each hand with the backs of your upper arms resting on the floor at about a 45-degree angle from your torso.",
                "Stack your wrists directly over your elbows with your forearms vertical.",
            ),
            illustrationDescription =
                "Starting position illustration for dumbbell floor press: lying on back on an exercise mat with knees bent, upper arms resting on the floor, and forearms vertical holding dumbbells.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Press both dumbbells straight up over your chest until your arms are extended while keeping your shoulders grounded on the mat.",
                "Lower the dumbbells slowly until the backs of your upper arms lightly touch the floor.",
                "Pause briefly without bouncing your elbows, then press into the next repetition.",
            ),
            illustrationDescription =
                "Movement illustration for dumbbell floor press: lying on the mat with arms extended straight up above the chest holding dumbbells, with upward arrows showing the pressing path.",
        ),
        cues = listOf(
            "Keep your shoulder blades pulled gently back and flat against the mat.",
            "Avoid flaring your elbows straight out to the sides.",
            "Exhale as you press up and inhale as you lower under control.",
        ),
        video = TechniqueVideo(
            title = "Dumbbell Floor Press",
            channel = "J2FIT Strength & Conditioning",
            url = "https://www.youtube.com/watch?v=oRAF41LDrW8",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Glute bridge",
        equipment = "Exercise mat",
        art = ExerciseArt.GluteBridge,
        summary = "Bodyweight hip-hinge movement targeting the glutes, hamstrings, and core stability.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Lie flat on your back on the mat with your knees bent and feet flat on the floor, hip-width apart.",
                "Set your heels a comfortable distance from your glutes so your shins are nearly vertical at the top.",
                "Rest your arms flat along your sides with palms down.",
            ),
            illustrationDescription =
                "Starting position illustration for glute bridge: lying on back on an exercise mat with knees bent, feet flat on the mat, arms at sides, and hips resting on the floor.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Brace your core and drive through your heels to lift your hips toward the ceiling.",
                "Squeeze your glutes at the top until your shoulders, hips, and knees form a straight line.",
                "Lower your hips slowly back to the mat under control before starting the next repetition.",
            ),
            illustrationDescription =
                "Movement illustration for glute bridge: hips lifted off the mat to form a straight line from shoulders through hips to knees, with an upward arrow above the hips.",
        ),
        cues = listOf(
            "Keep your ribcage down so your lower back does not overarch at the top.",
            "Keep your knees aligned with your hips instead of letting them fall outward or inward.",
            "Exhale as you lift your hips and pause briefly at the top of each repetition.",
        ),
        video = TechniqueVideo(
            title = "How To: Glute Bridge",
            channel = "ScottHermanFitness",
            url = "https://www.youtube.com/watch?v=8bbE64NuDTU",
        ),
    ),
)

private val guidesByKey = builtInGuides.associateBy { normalizeExerciseKey(it.exerciseName) }

private fun normalizeExerciseKey(name: String): String = name.trim().lowercase(Locale.ROOT)

fun exerciseGuide(name: String): ExerciseGuide? = guidesByKey[normalizeExerciseKey(name)]

fun Exercise.guide(): ExerciseGuide? = exerciseGuide(name)

fun isSafeExternalVideoUrl(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return false
    return try {
        val uri = URI(trimmed)
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    } catch (_: Exception) {
        false
    }
}
