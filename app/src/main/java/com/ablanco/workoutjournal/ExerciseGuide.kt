package com.ablanco.workoutjournal

import androidx.compose.ui.graphics.Color
import java.net.URI
import java.util.Locale

enum class ExerciseArt(val equipment: EquipmentArt, val tint: Color) {
    GobletSquat(EquipmentArt.Dumbbell, SquatTint),
    DumbbellFloorPress(EquipmentArt.Pair, PressTint),
    GluteBridge(EquipmentArt.Mat, BridgeTint),
    HandlePushUp(EquipmentArt.PushUpHandles, HandleTint),
    ChestExpanderPullApart(EquipmentArt.ExpanderBand, ExpanderTint),
    BentOverDumbbellRow(EquipmentArt.Pair, RowTint),
    DumbbellRomanianDeadlift(EquipmentArt.Pair, DeadliftTint),
    AnkleWeightDonkeyKick(EquipmentArt.AnkleWeights, AnkleTint),
    DeadBug(EquipmentArt.Mat, CoreTint),
}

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
    ExerciseGuide(
        exerciseName = "Push-up on handles",
        equipment = "Push-up handles",
        art = ExerciseArt.HandlePushUp,
        summary = "Upper-body pressing movement for chest, triceps, front shoulders, and core using push-up handles for neutral wrists and deeper range of motion.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Set both push-up handles firmly on the floor slightly wider than shoulder-width apart.",
                "Grip the handles with neutral wrists stacked under your shoulders and step your feet back into a high plank.",
                "Brace your core and squeeze your glutes so your head, hips, and heels form a straight line.",
            ),
            illustrationDescription =
                "Starting position illustration for push-up on handles: high plank with straight arms gripping push-up handles on the floor and a straight body line from head to heels.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Bend your elbows at about a 45-degree angle from your torso to lower your chest smoothly toward the space between the handles.",
                "Pause briefly at a comfortable depth while keeping your shoulders away from your ears.",
                "Press evenly through both handles to extend your arms and return to the high plank.",
            ),
            illustrationDescription =
                "Movement illustration for push-up on handles: chest lowered toward the floor between the push-up handles with elbows bent back and a vertical double-headed arrow showing lowering and pressing up.",
        ),
        cues = listOf(
            "Keep your wrists straight and neutral rather than letting them bend backward.",
            "Hold a rigid plank so your hips neither sag toward the floor nor pike upward.",
            "Inhale as you lower with control and exhale as you press back up.",
        ),
        video = TechniqueVideo(
            title = "Pushup Bars | Freeletics HOW TO",
            channel = "Freeletics",
            url = "https://www.youtube.com/watch?v=kQay9CmcGuU",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Chest expander pull-apart",
        equipment = "Chest expander band",
        art = ExerciseArt.ChestExpanderPullApart,
        summary = "Upper-back and rear-shoulder pulling movement using a chest expander band to build scapular strength and posture.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand tall with your feet hip-width apart and knees slightly unlocked.",
                "Hold a handle of the chest expander in each hand straight out in front of your chest with light tension on the band.",
                "Drop your shoulders down away from your ears and brace your core.",
            ),
            illustrationDescription =
                "Starting position illustration for chest expander pull-apart: front view standing tall holding the chest expander handles in front of the chest with light tension.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Pull both handles straight out to your sides until your arms open wide and the band nears your chest.",
                "Squeeze your shoulder blades together and hold the stretched position for a brief beat.",
                "Return your hands slowly to the front under control without letting the band snap back.",
            ),
            illustrationDescription =
                "Movement illustration for chest expander pull-apart: front view standing tall with arms stretched wide horizontally and the expander band taut across the chest, with outward arrows above both arms.",
        ),
        cues = listOf(
            "Keep your shoulders low instead of shrugging upward as tension builds.",
            "Keep a slight softness in your elbows while pulling straight across chest height.",
            "Keep your ribcage stacked over your hips so your lower back does not arch.",
        ),
        video = TechniqueVideo(
            title = "Chest Expander Reverse Fly",
            channel = "SKLZ",
            url = "https://www.youtube.com/watch?v=LKKxpjx1YjE",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Bent-over dumbbell row",
        equipment = "Dumbbells",
        art = ExerciseArt.BentOverDumbbellRow,
        summary = "Bilateral upper-back pulling movement targeting the lats, mid-back, rhomboids, and biceps with a pair of dumbbells.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand with your feet hip-width apart holding a dumbbell in each hand with palms facing your sides.",
                "Soften your knees and hinge at your hips until your torso leans forward about 45 degrees with a flat back.",
                "Let both arms hang straight down below your shoulders while keeping your neck neutral.",
            ),
            illustrationDescription =
                "Starting position illustration for bent-over dumbbell row: side view hinged forward at the hips with a flat back and arms hanging straight down holding dumbbells.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Drive your elbows back and slightly inward to pull both dumbbells toward your lower ribs and hips.",
                "Pause briefly at the top while squeezing your shoulder blades together.",
                "Lower both dumbbells slowly back to straight arms without losing your hip hinge.",
            ),
            illustrationDescription =
                "Movement illustration for bent-over dumbbell row: side view hinged forward with elbows driven back past the torso and dumbbells pulled toward the ribs, with an upward-back arrow showing the rowing path.",
        ),
        cues = listOf(
            "Keep your spine neutral and look slightly ahead on the floor.",
            "Pull with your back and elbows rather than jerking your torso upright.",
            "Exhale as you row the dumbbells up and inhale as you lower under control.",
        ),
        video = TechniqueVideo(
            title = "Master The Dumbbell Bent Over Row: Ultimate Form Guide",
            channel = "J2FIT Strength & Conditioning",
            url = "https://www.youtube.com/watch?v=QPHnoqAuFXg",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Dumbbell Romanian deadlift",
        equipment = "Dumbbells",
        art = ExerciseArt.DumbbellRomanianDeadlift,
        summary = "Posterior-chain hip hinge using a pair of dumbbells to strengthen the hamstrings, glutes, and lower-back control.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand tall with your feet hip-width apart and knees softly unlocked.",
                "Hold a dumbbell in each hand in front of your thighs with palms facing your legs.",
                "Draw your shoulder blades back gently and brace your core before hinging.",
            ),
            illustrationDescription =
                "Starting position illustration for dumbbell Romanian deadlift: side view standing tall with soft knees holding dumbbells in front of the thighs.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Push your hips straight back while gliding the dumbbells close down your thighs and shins.",
                "Lower until you feel a strong hamstring stretch with a flat back, typically around mid-shin.",
                "Drive your hips forward and squeeze your glutes to return to standing tall.",
            ),
            illustrationDescription =
                "Movement illustration for dumbbell Romanian deadlift: side view in a flat-back hip hinge with hips pushed back and dumbbells close to the shins, with arrows showing backward hip hinge and vertical dumbbell path.",
        ),
        cues = listOf(
            "Hinge backward at the hips rather than bending deeply into a squat.",
            "Keep the dumbbells close to your legs and your shins nearly vertical.",
            "Stop lowering before your lower back begins to round.",
        ),
        video = TechniqueVideo(
            title = "Dumbbell Romanian (RDL) Deadlift | TECHNIQUE for Beginners",
            channel = "J2FIT Strength & Conditioning",
            url = "https://www.youtube.com/watch?v=hQgFixeXdZo",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Ankle-weight donkey kick",
        equipment = "Ankle weights & mat",
        art = ExerciseArt.AnkleWeightDonkeyKick,
        summary = "Focused glute and hamstring hip-extension movement on hands and knees with ankle weights, alternating sides across the set.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Secure an ankle weight snugly above each ankle and kneel on the exercise mat on hands and knees.",
                "Stack your wrists directly under your shoulders and your knees directly under your hips.",
                "Brace your core gently so your back stays flat and level.",
            ),
            illustrationDescription =
                "Starting position illustration for ankle-weight donkey kick: side view on hands and knees on an exercise mat with ankle weights strapped above both ankles and a flat back.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Keeping one knee bent at about 90 degrees, drive your heel up toward the ceiling until your thigh aligns with your torso.",
                "Squeeze your glute briefly at the top without letting your lower back dip.",
                "Lower your knee smoothly back to the mat and alternate legs for 6 reps per side (12 reps total).",
            ),
            illustrationDescription =
                "Movement illustration for ankle-weight donkey kick: side view on hands and knees on the mat driving one bent leg upward with an ankle weight toward the ceiling and an upward arrow above the lifted leg.",
        ),
        cues = listOf(
            "Keep both hips square to the mat rather than twisting open toward the working leg.",
            "Stop lifting once your thigh is level with your torso so your lower back does not arch.",
            "Move smoothly under control instead of swinging momentum from the ankle weight.",
        ),
        video = TechniqueVideo(
            title = "How to Do Donkey Kicks with Ankle Weights",
            channel = "Your House Fitness",
            url = "https://www.youtube.com/watch?v=5AFwD1LgN1M",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Dead bug",
        equipment = "Exercise mat",
        art = ExerciseArt.DeadBug,
        summary = "Controlled deep-core stability exercise on the mat, alternating opposite arm and leg extensions while keeping the lower back steady.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Lie flat on your back on the mat and reach both arms straight up toward the ceiling above your shoulders.",
                "Lift your legs into tabletop with your hips and knees bent at 90 degrees and shins parallel to the floor.",
                "Exhale slightly to draw your ribs down and press your lower back gently into the mat.",
            ),
            illustrationDescription =
                "Starting position illustration for dead bug: lying on back on an exercise mat with arms extended straight up above the shoulders and legs lifted in a 90-degree tabletop position.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Exhale as you slowly extend one arm overhead and straighten the opposite leg low toward the mat while the other arm and leg stay still.",
                "Pause just before your heel touches the floor while keeping your lower back grounded.",
                "Return smoothly to tabletop and alternate sides for 6 reps per side (12 reps total).",
            ),
            illustrationDescription =
                "Movement illustration for dead bug: lying on back on the mat with one arm reaching overhead and the opposite leg extended straight low above the mat while the other arm stays raised vertically and the other leg stays bent at 90 degrees, with opposing outward arrows above the extending arm and leg.",
        ),
        cues = listOf(
            "Keep your lower back gently pressed into the mat throughout the entire movement.",
            "Lower your leg only as far as you can without your ribs flaring or back lifting.",
            "Move slowly and keep your breathing steady on every alternating repetition.",
        ),
        video = TechniqueVideo(
            title = "Deadbug Tutorial - Proper Form and Technique",
            channel = "Runna",
            url = "https://www.youtube.com/watch?v=g5XKMzr5gUs",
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
