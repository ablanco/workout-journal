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
    DumbbellReverseLunge(EquipmentArt.Pair, SquatTint),
    DumbbellOverheadPress(EquipmentArt.Pair, PressTint),
    BirdDog(EquipmentArt.Mat, CoreTint),
    DiamondHandlePushUp(EquipmentArt.PushUpHandles, HandleTint),
    ChestExpanderBicepCurl(EquipmentArt.ExpanderBand, ExpanderTint),
    DumbbellLateralRaise(EquipmentArt.Pair, RowTint),
    DumbbellSumoSquat(EquipmentArt.Dumbbell, DeadliftTint),
    AnkleWeightSideLyingLegLift(EquipmentArt.AnkleWeights, AnkleTint),
    BicycleCrunch(EquipmentArt.Mat, BridgeTint),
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
    ExerciseGuide(
        exerciseName = "Dumbbell reverse lunge",
        equipment = "Dumbbells",
        art = ExerciseArt.DumbbellReverseLunge,
        summary = "Single-leg lower-body strength and balance movement for quads, glutes, and hip stability, alternating legs across the set.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand tall with your feet hip-width apart and hold a dumbbell in each hand at your sides with palms facing inward.",
                "Draw your shoulders gently back, brace your core, and fix your gaze straight ahead.",
                "Keep your weight evenly distributed across both feet before stepping back.",
            ),
            illustrationDescription =
                "Starting position illustration for dumbbell reverse lunge: side view standing tall with dumbbells hanging straight down at both sides.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Step one foot smoothly backward and lower your hips straight down until both knees bend to about 90 degrees and your back knee hovers just above the floor.",
                "Keep your torso tall and your front knee stacked directly over your front foot.",
                "Drive through your front heel to stand back up and alternate legs for 5 reps per leg (10 reps total).",
            ),
            illustrationDescription =
                "Movement illustration for dumbbell reverse lunge: side view in a deep reverse lunge with front knee bent at 90 degrees, back knee hovering above the floor, torso upright, and dumbbells at sides, with a backward step arrow and vertical lowering arrow.",
        ),
        cues = listOf(
            "Step straight back on hip-width tracks instead of directly behind your front heel to stay balanced.",
            "Keep your front heel planted flat and push straight up rather than leaning forward.",
            "Lower gently without slamming your back knee into the floor.",
        ),
        video = TechniqueVideo(
            title = "How To: Dumbbell Reverse Lunge",
            channel = "ScottHermanFitness",
            url = "https://www.youtube.com/watch?v=sjlsISvHyZs",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Dumbbell overhead press",
        equipment = "Dumbbells",
        art = ExerciseArt.DumbbellOverheadPress,
        summary = "Vertical upper-body pressing movement strengthening the shoulders, triceps, and standing core stability with a pair of dumbbells.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand tall with your feet shoulder-width apart and knees softly unlocked.",
                "Hold a dumbbell in each hand at shoulder height with palms facing forward and elbows slightly ahead of your torso.",
                "Brace your core and squeeze your glutes to keep your ribcage stacked over your pelvis.",
            ),
            illustrationDescription =
                "Starting position illustration for dumbbell overhead press: front view standing tall holding a dumbbell at each shoulder with elbows bent and forearms upright.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Press both dumbbells straight overhead until your arms are extended and biceps finish near your ears.",
                "Pause briefly at the top without shrugging your shoulders or arching your lower back.",
                "Lower both dumbbells smoothly back to shoulder height under control.",
            ),
            illustrationDescription =
                "Movement illustration for dumbbell overhead press: front view standing tall with both arms pressed straight overhead holding dumbbells, with upward arrows outside each arm.",
        ),
        cues = listOf(
            "Keep your ribs pulled down and glutes engaged so your lower back stays neutral.",
            "Keep your wrists straight and stacked over your forearms as you press.",
            "Exhale as you drive the dumbbells overhead and inhale as you lower with control.",
        ),
        video = TechniqueVideo(
            title = "Dumbbell Overhead Press - How To",
            channel = "Bobby Maximus",
            url = "https://www.youtube.com/watch?v=Did01dFR3Lk",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Bird dog",
        equipment = "Exercise mat",
        art = ExerciseArt.BirdDog,
        summary = "Anti-rotation core and posterior-chain stability movement on hands and knees, alternating opposite arm and leg extensions.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Kneel on the exercise mat on hands and knees with your wrists stacked directly under your shoulders and knees directly under your hips.",
                "Keep your neck neutral by looking down at the mat just ahead of your hands.",
                "Brace your core lightly so your back stays flat and steady.",
            ),
            illustrationDescription =
                "Starting position illustration for bird dog: side view on hands and knees on an exercise mat with wrists under shoulders, knees under hips, and a flat back.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Reach one arm straight forward while simultaneously extending the opposite leg straight back until both line up with your torso.",
                "Pause for a steady beat at full extension without letting your hips twist or lower back dip.",
                "Return your hand and knee smoothly to the mat and alternate sides for 6 reps per side (12 reps total).",
            ),
            illustrationDescription =
                "Movement illustration for bird dog: side view on the mat extending one arm straight forward and the opposite leg straight back while the supporting hand and knee stay grounded, with opposing outward arrows above the extended arm and leg.",
        ),
        cues = listOf(
            "Extend straight out rather than lifting too high so your lower back stays flat.",
            "Keep both shoulders and hips level with the mat as if balancing a cup on your back.",
            "Move deliberately with steady breathing on every alternating repetition.",
        ),
        video = TechniqueVideo(
            title = "How To PROPERLY Do The Bird Dog Exercise",
            channel = "Mind Pump TV",
            url = "https://www.youtube.com/watch?v=wGh2fZU20-M",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Diamond push-up on handles",
        equipment = "Push-up handles",
        art = ExerciseArt.DiamondHandlePushUp,
        summary = "Close-grip push-up variation using push-up handles set close beneath the chest to emphasize the triceps, inner chest, and neutral wrists.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Place both push-up handles close together on the floor directly beneath the center of your chest in a narrow diamond stance.",
                "Grip the handles firmly with neutral wrists and step your feet back into a rigid high plank.",
                "Brace your core and squeeze your glutes so your body forms a straight line from head to heels.",
            ),
            illustrationDescription =
                "Starting position illustration for diamond push-up on handles: side view in a high plank with straight arms gripping two close-set push-up handles directly beneath the chest.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Bend your elbows close alongside your ribs to lower your chest smoothly toward the close-set handles.",
                "Pause briefly near the handles while keeping your shoulders away from your ears and hips level.",
                "Press evenly through both handles to extend your arms back to the high plank.",
            ),
            illustrationDescription =
                "Movement illustration for diamond push-up on handles: side view with chest lowered toward the close-set push-up handles and elbows tucked tightly back beside the ribs, with a vertical double-headed arrow above the torso.",
        ),
        cues = listOf(
            "Keep your elbows tracking tight along your ribcage rather than flaring wide.",
            "Maintain straight, neutral wrists stacked over the handles throughout each rep.",
            "Keep your hips level with your shoulders without sagging or piking.",
        ),
        video = TechniqueVideo(
            title = "Diamond Stance Push Up on 321 STRONG Push Up Bars",
            channel = "321 STRONG",
            url = "https://www.youtube.com/watch?v=tnGaqyvVKEQ",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Chest expander bicep curl",
        equipment = "Chest expander band",
        art = ExerciseArt.ChestExpanderBicepCurl,
        summary = "Elastic-resistance elbow-flexion movement targeting the biceps and forearms by standing on the chest expander band and curling both handles.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand tall with both feet planted securely over the center of the chest expander cords at hip width.",
                "Hold one handle in each hand at your sides with palms facing forward and light tension on the band.",
                "Tuck your elbows gently against your ribs and brace your core.",
            ),
            illustrationDescription =
                "Starting position illustration for chest expander bicep curl: front view standing tall with both feet anchoring the elastic band on the floor and arms extended at the sides gripping both handles.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Keep your upper arms still at your sides and curl both handles upward toward your shoulders against the band tension.",
                "Squeeze your biceps briefly at the top while keeping your wrists straight.",
                "Lower both handles slowly back to your thighs under control without letting the band snap down.",
            ),
            illustrationDescription =
                "Movement illustration for chest expander bicep curl: front view standing on the stretched expander band with elbows tucked at the sides and both handles curled up toward the shoulders, with upward arrows outside each arm.",
        ),
        cues = listOf(
            "Keep your elbows pinned near your sides instead of swinging them forward.",
            "Stand tall without leaning back to pull the band upward.",
            "Control the lowering phase all the way back to full extension.",
        ),
        video = TechniqueVideo(
            title = "Chest Expander Bicep Curl",
            channel = "SKLZ",
            url = "https://www.youtube.com/watch?v=Yg0PVbxTaLg",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Dumbbell lateral raise",
        equipment = "Dumbbells",
        art = ExerciseArt.DumbbellLateralRaise,
        summary = "Targeted shoulder isolation movement building the lateral deltoids and shoulder control with a pair of dumbbells.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand tall with your feet hip-width apart and hold a dumbbell in each hand at your sides with palms facing your thighs.",
                "Keep a slight, natural bend in your elbows and relax your shoulders down away from your ears.",
                "Brace your core so your torso stays still throughout the set.",
            ),
            illustrationDescription =
                "Starting position illustration for dumbbell lateral raise: front view standing tall with arms hanging softly at the sides holding dumbbells.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Raise both arms smoothly out to your sides with elbows slightly bent until your hands reach shoulder height.",
                "Pause briefly at shoulder level with palms facing the floor and shoulders relaxed down.",
                "Lower both dumbbells slowly back to your sides under control.",
            ),
            illustrationDescription =
                "Movement illustration for dumbbell lateral raise: front view standing tall with both arms raised laterally to shoulder height holding dumbbells, with upward lifting arrows beneath both arms.",
        ),
        cues = listOf(
            "Lead with your elbows and stop around shoulder height rather than shrugging your traps.",
            "Avoid swinging your torso or using hip momentum to lift the weights.",
            "Keep your wrists neutral and lower slowly on every repetition.",
        ),
        video = TechniqueVideo(
            title = "How to Perform Dumbbell Lateral Raise | Form Tutorial",
            channel = "Physique Development",
            url = "https://www.youtube.com/watch?v=Y29xKcze8Ik",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Dumbbell sumo squat",
        equipment = "Dumbbell",
        art = ExerciseArt.DumbbellSumoSquat,
        summary = "Wide-stance lower-body squat using a single dumbbell hanging between the legs to strengthen the inner thighs, glutes, and quads.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Stand with your feet wider than shoulder-width apart and turn your toes outward about 30 to 45 degrees.",
                "Hold one dumbbell vertically by its top end with both hands, letting your arms hang straight down in front of your hips.",
                "Lift your chest tall, draw your shoulders back, and brace your core.",
            ),
            illustrationDescription =
                "Starting position illustration for dumbbell sumo squat: front view standing tall in a wide stance with toes turned outward and both arms hanging straight down holding a single vertical dumbbell.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Push your hips back and bend your knees outward in line with your toes to lower into a deep squat while the dumbbell lowers straight toward the floor.",
                "Keep your chest upright and heels planted firmly as your thighs approach parallel.",
                "Drive through your whole foot and squeeze your glutes to stand back up.",
            ),
            illustrationDescription =
                "Movement illustration for dumbbell sumo squat: front view in a wide deep squat with knees pushed outward, torso tall, and a single vertical dumbbell hanging between the legs, with a double-headed vertical arrow on the left.",
        ),
        cues = listOf(
            "Actively press your knees outward over your toes so they do not cave inward.",
            "Keep your torso upright and let your arms stay long and straight.",
            "Inhale as you lower smoothly and exhale as you drive back to standing.",
        ),
        video = TechniqueVideo(
            title = "Dumbbell Sumo Squat",
            channel = "OPEX Fitness",
            url = "https://www.youtube.com/watch?v=vBA3vyOxJv0",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Ankle-weight side-lying leg lift",
        equipment = "Ankle weights & mat",
        art = ExerciseArt.AnkleWeightSideLyingLegLift,
        summary = "Targeted hip-abduction movement lying on the mat with ankle weights to strengthen the outer glutes and lateral hip stabilizers.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Secure an ankle weight snugly above each ankle and lie on one side on the exercise mat with your body in a straight line.",
                "Rest your head comfortably on your extended bottom arm and place your top hand on the mat in front of your chest for balance.",
                "Stack your hips directly on top of each other with your top leg straight and foot lightly flexed.",
            ),
            illustrationDescription =
                "Starting position illustration for ankle-weight side-lying leg lift: side-lying on an exercise mat with ankle weights above both ankles, hips stacked, and legs extended straight together.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Keeping your top leg straight and toes pointing forward, lift it smoothly upward to about a 40-degree angle.",
                "Pause briefly at the top to feel your outer hip work without rolling your hips backward.",
                "Lower your leg slowly back toward the bottom leg and complete 6 reps per side (12 reps total).",
            ),
            illustrationDescription =
                "Movement illustration for ankle-weight side-lying leg lift: side-lying on the mat with the weighted top leg lifted straight upward while hips stay stacked and bottom leg rests on the mat, with an upward arrow beside the lifted ankle.",
        ),
        cues = listOf(
            "Keep your top hip stacked straight over your bottom hip rather than rolling backward.",
            "Lead slightly with your heel with toes pointing forward instead of turning your toes up.",
            "Lift and lower smoothly without letting momentum swing the ankle weight.",
        ),
        video = TechniqueVideo(
            title = "Side Lying Leg Lifts With Weights",
            channel = "Margaret Martin, Physical Therapist",
            url = "https://www.youtube.com/watch?v=UjalJ6dUv00",
        ),
    ),
    ExerciseGuide(
        exerciseName = "Bicycle crunch",
        equipment = "Exercise mat",
        art = ExerciseArt.BicycleCrunch,
        summary = "Rotational core movement on the mat engaging the obliques and deep abdominals through controlled opposite elbow-to-knee repetitions.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Lie flat on your back on the mat with your lower back gently pressed into the floor.",
                "Lift your legs into a 90-degree tabletop position with shins parallel to the floor.",
                "Rest your fingertips lightly behind your head with elbows open wide and lift your shoulder blades just off the mat.",
            ),
            illustrationDescription =
                "Starting position illustration for bicycle crunch: lying on back on an exercise mat with legs lifted in tabletop, fingertips resting lightly behind the head, and elbows open.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Exhale as you curl and rotate your upper torso to bring one shoulder and elbow across toward the opposite knee while extending the other leg straight out low above the mat.",
                "Pause briefly to feel your obliques contract without pulling on your neck.",
                "Switch sides smoothly in a controlled pedaling rhythm for 6 reps per side (12 reps total).",
            ),
            illustrationDescription =
                "Movement illustration for bicycle crunch: lying on the mat with upper torso rotated so one elbow reaches toward the opposite tucked knee while the other leg extends straight out low above the mat, with a converging arrow above the elbow and knee and an outward arrow above the extended leg.",
        ),
        cues = listOf(
            "Rotate through your ribcage and shoulder rather than yanking your head with your hands.",
            "Keep your lower back anchored to the mat as your straight leg extends outward.",
            "Move at a slow, deliberate tempo so your core controls every alternating rep.",
        ),
        video = TechniqueVideo(
            title = "Strengthening the core: Bicycle Crunch",
            channel = "UCLA Health",
            url = "https://www.youtube.com/watch?v=eqg47ZuGZXQ",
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
