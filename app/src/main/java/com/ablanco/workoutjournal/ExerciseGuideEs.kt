package com.ablanco.workoutjournal

internal data class LocalizedGuideContent(
    val exerciseName: String,
    val equipment: String,
    val summary: String,
    val startingPosition: GuidePhase,
    val movement: GuidePhase,
    val cues: List<String>,
)

internal fun spanishGuideContent(art: ExerciseArt): LocalizedGuideContent = when (art) {
    ExerciseArt.GobletSquat -> LocalizedGuideContent(
        exerciseName = "Sentadilla copa",
        equipment = "Mancuerna",
        summary = "Ejercicio de fuerza para el tren inferior que trabaja cuádriceps, glúteos y core sujetando una mancuerna a la altura del pecho.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Colócate de pie con los pies al ancho de los hombros y las puntas ligeramente hacia fuera.",
                "Sujeta una mancuerna en vertical contra el pecho, rodeando el extremo superior con ambas manos y pegando los codos hacia abajo.",
                "Activa el core y mantén el pecho erguido.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para sentadilla copa: de pie con los pies al ancho de los hombros, sujetando una mancuerna vertical a la altura del pecho con los codos recogidos.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Lleva las caderas hacia atrás y flexiona las rodillas para bajar en sentadilla hasta que los muslos queden aproximadamente paralelos al suelo.",
                "Mantén los codos por dentro de las rodillas y los talones bien apoyados en el suelo.",
                "Empuja con toda la planta del pie para volver a ponerte de pie en la posición inicial.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para sentadilla copa: bajando en sentadilla con las caderas atrás, muslos paralelos al suelo, pecho erguido y mancuerna al pecho, con flechas verticales indicando bajada y subida.",
        ),
        cues = listOf(
            "Mantén la columna neutra y el pecho elevado durante toda la sentadilla.",
            "Deja que las rodillas sigan la línea de las puntas de los pies sin hundirse hacia dentro.",
            "Inhala al bajar con control y exhala al subir.",
        ),
    )

    ExerciseArt.DumbbellFloorPress -> LocalizedGuideContent(
        exerciseName = "Press de suelo con mancuernas",
        equipment = "Mancuernas y esterilla",
        summary = "Ejercicio de empuje para el tren superior que trabaja pecho, hombros y tríceps tumbado en el suelo.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Túmbate boca arriba sobre la esterilla con las rodillas flexionadas y los pies apoyados al ancho de las caderas.",
                "Sujeta una mancuerna en cada mano con la parte posterior de los brazos apoyada en el suelo formando un ángulo de unos 45 grados respecto al torso.",
                "Alinea las muñecas justo encima de los codos con los antebrazos verticales.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para press de suelo con mancuernas: tumbado boca arriba sobre una esterilla con rodillas flexionadas, brazos apoyados en el suelo y antebrazos verticales sujetando mancuernas.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Empuja ambas mancuernas en línea recta hacia arriba sobre el pecho hasta extender los brazos manteniendo los hombros apoyados en la esterilla.",
                "Baja las mancuernas despacio hasta que la parte posterior de los brazos toque suavemente el suelo.",
                "Haz una breve pausa sin rebotar los codos y vuelve a empujar para la siguiente repetición.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para press de suelo con mancuernas: tumbado en la esterilla con los brazos extendidos hacia arriba sobre el pecho sujetando mancuernas, con flechas ascendentes indicando el empuje.",
        ),
        cues = listOf(
            "Mantén los omóplatos suavemente retraídos y apoyados contra la esterilla.",
            "Evita abrir los codos completamente hacia los lados.",
            "Exhala al empujar hacia arriba e inhala al bajar con control.",
        ),
    )

    ExerciseArt.GluteBridge -> LocalizedGuideContent(
        exerciseName = "Puente de glúteos",
        equipment = "Esterilla",
        summary = "Ejercicio de extensión de cadera con peso corporal centrado en glúteos, isquiotibiales y estabilidad del core.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Túmbate boca arriba sobre la esterilla con las rodillas flexionadas y los pies planos al ancho de las caderas.",
                "Coloca los talones a una distancia cómoda de los glúteos para que las espinillas queden casi verticales arriba.",
                "Apoya los brazos a los lados del cuerpo con las palmas hacia abajo.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para puente de glúteos: tumbado boca arriba sobre una esterilla con rodillas flexionadas, pies apoyados, brazos a los lados y caderas en el suelo.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Activa el core y empuja con los talones para elevar las caderas hacia el techo.",
                "Aprieta los glúteos arriba hasta que hombros, caderas y rodillas formen una línea recta.",
                "Baja las caderas lentamente de vuelta a la esterilla con control antes de iniciar la siguiente repetición.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para puente de glúteos: caderas elevadas formando una línea recta desde los hombros hasta las rodillas, con una flecha hacia arriba sobre las caderas.",
        ),
        cues = listOf(
            "Mantén las costillas bajas para no arquear en exceso la zona lumbar arriba.",
            "Mantén las rodillas alineadas con las caderas sin dejar que caigan hacia fuera ni hacia dentro.",
            "Exhala al elevar las caderas y haz una breve pausa arriba en cada repetición.",
        ),
    )

    ExerciseArt.HandlePushUp -> LocalizedGuideContent(
        exerciseName = "Flexión con agarraderas",
        equipment = "Agarraderas para flexiones",
        summary = "Ejercicio de empuje para pecho, tríceps, hombros anteriores y core utilizando agarraderas para mantener muñecas neutras y mayor recorrido.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Coloca ambas agarraderas firmemente en el suelo ligeramente más anchas que los hombros.",
                "Agarra los mangos con las muñecas neutras alineadas bajo los hombros y lleva los pies atrás a una plancha alta.",
                "Activa el core y aprieta los glúteos para formar una línea recta de la cabeza a los talones.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para flexión con agarraderas: plancha alta con brazos extendidos sujetando las agarraderas en el suelo y cuerpo alineado de cabeza a talones.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Flexiona los codos a unos 45 grados del torso para bajar el pecho de forma controlada hacia el espacio entre las agarraderas.",
                "Haz una breve pausa a una profundidad cómoda manteniendo los hombros lejos de las orejas.",
                "Empuja por igual con ambas agarraderas para extender los brazos y volver a la plancha alta.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para flexión con agarraderas: pecho descendido hacia el suelo entre las agarraderas con codos flexionados hacia atrás y una flecha vertical doble indicando bajada y subida.",
        ),
        cues = listOf(
            "Mantén las muñecas rectas y neutras en lugar de doblarlas hacia atrás.",
            "Sostén una plancha firme para que las caderas no se hundan ni se eleven.",
            "Inhala al bajar con control y exhala al volver a empujar.",
        ),
    )

    ExerciseArt.ChestExpanderPullApart -> LocalizedGuideContent(
        exerciseName = "Apertura con tensor de pecho",
        equipment = "Tensor de pecho",
        summary = "Ejercicio de tracción para la espalda alta y deltoides posteriores con tensor de pecho para fortalecer la estabilidad escapular y la postura.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Ponte de pie erguido con los pies al ancho de las caderas y las rodillas ligeramente desbloqueadas.",
                "Sujeta un mango del tensor en cada mano al frente a la altura del pecho con una ligera tensión inicial.",
                "Baja los hombros lejos de las orejas y activa el core.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para apertura con tensor de pecho: vista frontal de pie sujetando los mangos del tensor frente al pecho con tensión ligera.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Tira de ambos mangos hacia los lados hasta abrir bien los brazos y acercar el tensor al pecho.",
                "Junta los omóplatos y mantén la apertura durante un instante.",
                "Vuelve lentamente con las manos al frente controlando el regreso sin dejar que la banda rebote.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para apertura con tensor de pecho: vista frontal de pie con los brazos abiertos horizontalmente y el tensor estirado frente al pecho, con flechas hacia fuera sobre ambos brazos.",
        ),
        cues = listOf(
            "Mantén los hombros bajos en lugar de encogerlos al aumentar la tensión.",
            "Conserva una ligera flexión en los codos mientras tiras recto a la altura del pecho.",
            "Mantén la caja torácica alineada sobre las caderas para no arquear la espalda baja.",
        ),
    )

    ExerciseArt.BentOverDumbbellRow -> LocalizedGuideContent(
        exerciseName = "Remo inclinado con mancuernas",
        equipment = "Mancuernas",
        summary = "Ejercicio bilateral de tracción de espalda dirigido a dorsales, espalda media, romboides y bíceps con un par de mancuernas.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Colócate de pie con los pies al ancho de las caderas sujetando una mancuerna en cada mano con las palmas hacia los costados.",
                "Flexiona ligeramente las rodillas e inclina el torso desde las caderas unos 45 grados manteniendo la espalda plana.",
                "Deja caer ambos brazos rectos bajo los hombros manteniendo el cuello neutro.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para remo inclinado con mancuernas: vista lateral con bisagra de cadera, espalda plana y brazos colgando rectos con mancuernas.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Lleva los codos hacia atrás y ligeramente hacia dentro para acercar ambas mancuernas hacia las costillas bajas y caderas.",
                "Haz una breve pausa arriba apretando los omóplatos.",
                "Baja ambas mancuernas despacio hasta estirar los brazos sin perder la inclinación de cadera.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para remo inclinado con mancuernas: vista lateral inclinado hacia delante con los codos llevados atrás del torso y las mancuernas hacia las costillas, con una flecha indicando la trayectoria del remo.",
        ),
        cues = listOf(
            "Mantén la columna neutra y la mirada ligeramente adelantada en el suelo.",
            "Tira con la espalda y los codos en lugar de dar tirones con el torso.",
            "Exhala al subir las mancuernas e inhala al bajarlas con control.",
        ),
    )

    ExerciseArt.DumbbellRomanianDeadlift -> LocalizedGuideContent(
        exerciseName = "Peso muerto rumano con mancuernas",
        equipment = "Mancuernas",
        summary = "Bisagra de cadera para la cadena posterior con un par de mancuernas que fortalece isquiotibiales, glúteos y control lumbar.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Colócate de pie erguido con los pies al ancho de las caderas y las rodillas suavemente desbloqueadas.",
                "Sujeta una mancuerna en cada mano delante de los muslos con las palmas mirando hacia las piernas.",
                "Lleva suavemente los omóplatos atrás y activa el core antes de flexionar las caderas.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para peso muerto rumano con mancuernas: vista lateral de pie con rodillas suaves sujetando las mancuernas frente a los muslos.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Empuja las caderas rectas hacia atrás deslizando las mancuernas pegadas a los muslos y las espinillas.",
                "Baja hasta notar un estiramiento firme en los isquiotibiales manteniendo la espalda plana, normalmente a mitad de espinilla.",
                "Impulsa las caderas hacia delante y aprieta los glúteos para volver a ponerte erguido.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para peso muerto rumano con mancuernas: vista lateral en bisagra de cadera con espalda plana, caderas atrás y mancuernas pegadas a las espinillas, con flechas indicando la cadera atrás y el recorrido vertical.",
        ),
        cues = listOf(
            "Haz la bisagra llevando las caderas atrás en lugar de bajar en una sentadilla profunda.",
            "Mantén las mancuernas pegadas a las piernas y las espinillas casi verticales.",
            "Detén la bajada antes de que la espalda baja empiece a redondearse.",
        ),
    )

    ExerciseArt.AnkleWeightDonkeyKick -> LocalizedGuideContent(
        exerciseName = "Patada de glúteo con lastres",
        equipment = "Lastres de tobillo y esterilla",
        summary = "Extensión de cadera focalizada en glúteos e isquiotibiales en cuadrupedia con lastres de tobillo, alternando lados durante la serie.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Ajusta firmemente un lastre por encima de cada tobillo y colócate en cuadrupedia sobre la esterilla.",
                "Alinea las muñecas justo debajo de los hombros y las rodillas justo debajo de las caderas.",
                "Activa suavemente el core para mantener la espalda plana y nivelada.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para patada de glúteo con lastres: vista lateral en cuadrupedia sobre una esterilla con lastres sobre ambos tobillos y espalda plana.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Manteniendo una rodilla flexionada a unos 90 grados, impulsa el talón hacia el techo hasta que el muslo quede alineado con el torso.",
                "Aprieta el glúteo brevemente arriba sin dejar que se hunda la zona lumbar.",
                "Baja la rodilla suavemente de vuelta a la esterilla y alterna piernas hasta completar 6 repeticiones por lado (12 en total).",
            ),
            illustrationDescription =
                "Ilustración de movimiento para patada de glúteo con lastres: vista lateral en cuadrupedia elevando una pierna flexionada con lastre hacia el techo y una flecha ascendente sobre la pierna elevada.",
        ),
        cues = listOf(
            "Mantén ambas caderas paralelas a la esterilla sin girar hacia la pierna que trabaja.",
            "Detén la subida cuando el muslo esté al nivel del torso para evitar arquear la espalda baja.",
            "Muévete con control sin balancear el lastre por inercia.",
        ),
    )

    ExerciseArt.DeadBug -> LocalizedGuideContent(
        exerciseName = "Bicho muerto",
        equipment = "Esterilla",
        summary = "Ejercicio controlado de estabilidad profunda del core en esterilla, alternando la extensión de brazo y pierna contrarios con la zona lumbar firme.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Túmbate boca arriba sobre la esterilla y extiende ambos brazos rectos hacia el techo sobre los hombros.",
                "Eleva las piernas en mesa con caderas y rodillas flexionadas a 90 grados y espinillas paralelas al suelo.",
                "Exhala ligeramente para bajar las costillas y apoyar suavemente la zona lumbar contra la esterilla.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para bicho muerto: tumbado boca arriba sobre una esterilla con los brazos extendidos hacia el techo y piernas en posición de mesa a 90 grados.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Exhala mientras extiendes lentamente un brazo hacia atrás y estiras la pierna contraria cerca de la esterilla manteniendo quietos el otro brazo y la otra pierna.",
                "Haz una breve pausa justo antes de que el talón toque el suelo manteniendo la zona lumbar apoyada.",
                "Vuelve con control a la posición de mesa y alterna lados hasta completar 6 repeticiones por lado (12 en total).",
            ),
            illustrationDescription =
                "Ilustración de movimiento para bicho muerto: tumbado en la esterilla extendiendo un brazo atrás y la pierna contraria cerca del suelo mientras el otro brazo y pierna permanecen en posición inicial, con flechas opuestas hacia fuera.",
        ),
        cues = listOf(
            "Mantén la zona lumbar suavemente pegada a la esterilla durante todo el ejercicio.",
            "Baja la pierna solo hasta donde puedas sin que se abran las costillas ni se despegue la espalda.",
            "Muévete despacio y respira de forma constante en cada repetición alterna.",
        ),
    )

    ExerciseArt.DumbbellReverseLunge -> LocalizedGuideContent(
        exerciseName = "Zancada atrás con mancuernas",
        equipment = "Mancuernas",
        summary = "Ejercicio unilateral de fuerza y equilibrio para cuádriceps, glúteos y estabilidad de cadera, alternando piernas en la serie.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Ponte de pie erguido con los pies al ancho de las caderas sujetando una mancuerna en cada mano a los lados con las palmas hacia dentro.",
                "Lleva suavemente los hombros atrás, activa el core y fija la mirada al frente.",
                "Reparte el peso por igual entre ambos pies antes de dar el paso atrás.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para zancada atrás con mancuernas: vista lateral de pie erguido con las mancuernas colgando rectas a ambos lados.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Da un paso suave hacia atrás con un pie y baja las caderas en vertical hasta que ambas rodillas formen unos 90 grados y la rodilla trasera roce casi el suelo.",
                "Mantén el torso erguido y la rodilla delantera alineada sobre el pie delantero.",
                "Empuja con el talón delantero para volver a ponerte de pie y alterna piernas para 5 repeticiones por pierna (10 en total).",
            ),
            illustrationDescription =
                "Ilustración de movimiento para zancada atrás con mancuernas: vista lateral en zancada profunda con la rodilla delantera a 90 grados, rodilla trasera cerca del suelo, torso erguido y mancuernas a los lados, con flechas de paso atrás y descenso.",
        ),
        cues = listOf(
            "Da el paso recto hacia atrás al ancho de las caderas y no detrás del talón delantero para mantener el equilibrio.",
            "Mantén apoyado el talón delantero y sube en vertical sin inclinarte hacia delante.",
            "Baja con suavidad sin golpear la rodilla trasera contra el suelo.",
        ),
    )

    ExerciseArt.DumbbellOverheadPress -> LocalizedGuideContent(
        exerciseName = "Press militar con mancuernas",
        equipment = "Mancuernas",
        summary = "Empuje vertical de tren superior que fortalece hombros, tríceps y estabilidad del core de pie con un par de mancuernas.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Colócate de pie erguido con los pies al ancho de los hombros y las rodillas ligeramente desbloqueadas.",
                "Sujeta una mancuerna en cada mano a la altura de los hombros con las palmas al frente y los codos ligeramente por delante del torso.",
                "Activa el core y aprieta los glúteos para mantener la caja torácica alineada sobre la pelvis.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para press militar con mancuernas: vista frontal de pie sujetando una mancuerna en cada hombro con los codos flexionados y antebrazos verticales.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Empuja ambas mancuernas en línea recta por encima de la cabeza hasta extender los brazos con los bíceps cerca de las orejas.",
                "Haz una breve pausa arriba sin encoger los hombros ni arquear la espalda baja.",
                "Baja ambas mancuernas suavemente de vuelta a la altura de los hombros con control.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para press militar con mancuernas: vista frontal de pie con ambos brazos extendidos sobre la cabeza sujetando mancuernas, con flechas ascendentes fuera de cada brazo.",
        ),
        cues = listOf(
            "Mantén las costillas recogidas y los glúteos activos para conservar la espalda baja neutra.",
            "Mantén las muñecas rectas y alineadas sobre los antebrazos al empujar.",
            "Exhala al elevar las mancuernas e inhala al bajar con control.",
        ),
    )

    ExerciseArt.BirdDog -> LocalizedGuideContent(
        exerciseName = "Perro pájaro",
        equipment = "Esterilla",
        summary = "Ejercicio antirrotación de core y cadena posterior en cuadrupedia, alternando extensiones de brazo y pierna contrarios.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Colócate en cuadrupedia sobre la esterilla con las muñecas justo debajo de los hombros y las rodillas justo debajo de las caderas.",
                "Mantén el cuello neutro mirando hacia la esterilla justo delante de tus manos.",
                "Activa suavemente el core para que la espalda permanezca plana y estable.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para perro pájaro: vista lateral en cuadrupedia sobre una esterilla con muñecas bajo hombros, rodillas bajo caderas y espalda plana.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Extiende un brazo recto hacia delante mientras estiras simultáneamente la pierna contraria hacia atrás hasta alinearlos con el torso.",
                "Haz una pausa estable en extensión completa sin girar las caderas ni hundir la zona lumbar.",
                "Vuelve suavemente con la mano y la rodilla a la esterilla y alterna lados para 6 repeticiones por lado (12 en total).",
            ),
            illustrationDescription =
                "Ilustración de movimiento para perro pájaro: vista lateral sobre la esterilla extendiendo un brazo hacia delante y la pierna contraria hacia atrás mientras la mano y rodilla de apoyo quedan firmes, con flechas opuestas hacia fuera.",
        ),
        cues = listOf(
            "Extiende en línea recta en lugar de subir demasiado alto para mantener la espalda plana.",
            "Mantén hombros y caderas nivelados con la esterilla como si equilibraras una taza en la espalda.",
            "Muévete de forma deliberada y con respiración estable en cada repetición alterna.",
        ),
    )

    ExerciseArt.DiamondHandlePushUp -> LocalizedGuideContent(
        exerciseName = "Flexión diamante con agarraderas",
        equipment = "Agarraderas para flexiones",
        summary = "Variación de flexión con agarre cerrado usando agarraderas juntas bajo el pecho para enfatizar tríceps, parte interna del pecho y muñecas neutras.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Coloca ambas agarraderas juntas en el suelo justo debajo del centro del pecho en una postura estrecha tipo diamante.",
                "Sujeta los mangos con firmeza y muñecas neutras y lleva los pies atrás a una plancha alta rígida.",
                "Activa el core y aprieta los glúteos para formar una línea recta de la cabeza a los talones.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para flexión diamante con agarraderas: vista lateral en plancha alta con brazos extendidos sujetando dos agarraderas juntas directamente bajo el pecho.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Flexiona los codos pegados a las costillas para bajar el pecho de forma suave hacia las agarraderas.",
                "Haz una breve pausa cerca de las agarraderas manteniendo los hombros lejos de las orejas y las caderas niveladas.",
                "Empuja de forma equilibrada sobre ambas agarraderas para volver a extender los brazos en plancha alta.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para flexión diamante con agarraderas: vista lateral con el pecho bajando hacia las agarraderas juntas y los codos pegados a las costillas, con una flecha vertical doble sobre el torso.",
        ),
        cues = listOf(
            "Mantén los codos bien pegados a la caja torácica en lugar de abrirlos hacia fuera.",
            "Conserva las muñecas rectas y neutras alineadas sobre las agarraderas en cada repetición.",
            "Mantén las caderas niveladas con los hombros sin hundirte ni elevarte.",
        ),
    )

    ExerciseArt.ChestExpanderBicepCurl -> LocalizedGuideContent(
        exerciseName = "Curl de bíceps con tensor de pecho",
        equipment = "Tensor de pecho",
        summary = "Flexión de codo con resistencia elástica para bíceps y antebrazos pisando la banda del tensor y flexionando ambos mangos.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Ponte de pie erguido pisando con firmeza el centro de las bandas del tensor con ambos pies al ancho de las caderas.",
                "Sujeta un mango en cada mano a los lados con las palmas al frente y una ligera tensión inicial.",
                "Pega suavemente los codos a las costillas y activa el core.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para curl de bíceps con tensor de pecho: vista frontal de pie anclando la banda elástica con ambos pies y brazos extendidos a los lados sujetando los mangos.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Mantén la parte superior de los brazos quieta a los lados y flexiona los codos llevando ambos mangos hacia los hombros contra la tensión.",
                "Aprieta brevemente los bíceps arriba manteniendo las muñecas rectas.",
                "Baja ambos mangos despacio hacia los muslos controlando el regreso sin que la banda tire de golpe.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para curl de bíceps con tensor de pecho: vista frontal de pie sobre el tensor estirado con codos pegados a los lados y ambos mangos elevados hacia los hombros, con flechas ascendentes fuera de cada brazo.",
        ),
        cues = listOf(
            "Mantén los codos fijos cerca de los costados en lugar de balancearlos hacia delante.",
            "Permanece erguido sin inclinarte hacia atrás para tirar de la banda.",
            "Controla toda la fase de bajada hasta extender de nuevo los brazos.",
        ),
    )

    ExerciseArt.DumbbellLateralRaise -> LocalizedGuideContent(
        exerciseName = "Elevación lateral con mancuernas",
        equipment = "Mancuernas",
        summary = "Ejercicio de aislamiento de hombros para desarrollar los deltoides laterales y el control escapular con un par de mancuernas.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Colócate de pie erguido con los pies al ancho de las caderas sujetando una mancuerna en cada mano a los lados con las palmas hacia los muslos.",
                "Mantén una ligera flexión natural en los codos y relaja los hombros lejos de las orejas.",
                "Activa el core para mantener el torso quieto durante toda la serie.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para elevación lateral con mancuernas: vista frontal de pie con los brazos relajados a los lados sujetando mancuernas.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Eleva ambos brazos suavemente hacia los lados con los codos ligeramente flexionados hasta que las manos lleguen a la altura de los hombros.",
                "Haz una breve pausa a la altura de los hombros con las palmas mirando al suelo y los hombros relajados.",
                "Baja ambas mancuernas lentamente de vuelta a los costados con control.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para elevación lateral con mancuernas: vista frontal de pie con ambos brazos elevados lateralmente a la altura de los hombros sujetando mancuernas, con flechas ascendentes bajo ambos brazos.",
        ),
        cues = listOf(
            "Dirige el movimiento con los codos y detente a la altura de los hombros sin encoger los trapecios.",
            "Evita balancear el torso o usar impulso de cadera para subir el peso.",
            "Mantén las muñecas neutras y baja despacio en cada repetición.",
        ),
    )

    ExerciseArt.DumbbellSumoSquat -> LocalizedGuideContent(
        exerciseName = "Sentadilla sumo con mancuerna",
        equipment = "Mancuerna",
        summary = "Sentadilla con postura amplia sujetando una sola mancuerna entre las piernas para fortalecer aductores, glúteos y cuádriceps.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Colócate con los pies más abiertos que el ancho de los hombros y gira las puntas hacia fuera entre 30 y 45 grados.",
                "Sujeta una mancuerna verticalmente por el extremo superior con ambas manos dejando los brazos estirados delante de las caderas.",
                "Eleva el pecho, lleva los hombros hacia atrás y activa el core.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para sentadilla sumo con mancuerna: vista frontal de pie en postura amplia con puntas hacia fuera y ambos brazos estirados sujetando una mancuerna vertical.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Lleva las caderas atrás y flexiona las rodillas hacia fuera siguiendo las puntas de los pies para bajar en sentadilla profunda mientras la mancuerna desciende recta hacia el suelo.",
                "Mantén el pecho erguido y los talones firmes cuando los muslos se acerquen al paralelo.",
                "Empuja con toda la planta del pie y aprieta los glúteos para volver a ponerte de pie.",
            ),
            illustrationDescription =
                "Ilustración de movimiento para sentadilla sumo con mancuerna: vista frontal en sentadilla amplia profunda con rodillas hacia fuera, torso erguido y una mancuerna vertical entre las piernas, con una flecha vertical doble a la izquierda.",
        ),
        cues = listOf(
            "Empuja activamente las rodillas hacia fuera sobre las puntas de los pies para evitar que colapsen hacia dentro.",
            "Mantén el torso erguido y los brazos largos y estirados.",
            "Inhala al bajar suavemente y exhala al volver a subir.",
        ),
    )

    ExerciseArt.AnkleWeightSideLyingLegLift -> LocalizedGuideContent(
        exerciseName = "Elevación lateral de pierna con lastres",
        equipment = "Lastres de tobillo y esterilla",
        summary = "Abducción de cadera tumbado de lado en la esterilla con lastres de tobillo para fortalecer los glúteos medios y estabilizadores laterales.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Ajusta firmemente un lastre por encima de cada tobillo y túmbate de lado sobre la esterilla con el cuerpo en línea recta.",
                "Apoya la cabeza cómodamente sobre el brazo inferior extendido y coloca la mano superior en la esterilla delante del pecho para equilibrarte.",
                "Alinea una cadera justo encima de la otra con la pierna superior recta y el pie ligeramente flexionado.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para elevación lateral de pierna con lastres: tumbado de lado sobre una esterilla con lastres sobre ambos tobillos, caderas apiladas y piernas extendidas juntas.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Manteniendo la pierna superior recta y los dedos del pie mirando al frente, elévala suavemente hasta un ángulo de unos 40 grados.",
                "Haz una breve pausa arriba sintiendo el trabajo lateral de la cadera sin girar las caderas hacia atrás.",
                "Baja la pierna despacio hacia la pierna inferior y completa 6 repeticiones por lado (12 en total).",
            ),
            illustrationDescription =
                "Ilustración de movimiento para elevación lateral de pierna con lastres: tumbado de lado en la esterilla elevando la pierna superior con lastre recta hacia arriba mientras las caderas siguen apiladas, con una flecha ascendente junto al tobillo elevado.",
        ),
        cues = listOf(
            "Mantén la cadera superior alineada sobre la inferior en lugar de rodar hacia atrás.",
            "Dirige ligeramente con el talón y las puntas mirando al frente en lugar de girarlas hacia arriba.",
            "Sube y baja con suavidad sin dejar que el impulso balancee el lastre.",
        ),
    )

    ExerciseArt.BicycleCrunch -> LocalizedGuideContent(
        exerciseName = "Abdominales bicicleta",
        equipment = "Esterilla",
        summary = "Ejercicio rotacional de core sobre la esterilla que activa oblicuos y abdominales profundos mediante repeticiones controladas de codo a rodilla contraria.",
        startingPosition = GuidePhase(
            instructions = listOf(
                "Túmbate boca arriba sobre la esterilla con la zona lumbar suavemente apoyada en el suelo.",
                "Eleva las piernas en posición de mesa a 90 grados con las espinillas paralelas al suelo.",
                "Apoya suavemente las yemas de los dedos detrás de la cabeza con los codos abiertos y despega ligeramente los omóplatos de la esterilla.",
            ),
            illustrationDescription =
                "Ilustración de posición inicial para abdominales bicicleta: tumbado boca arriba sobre una esterilla con piernas en mesa, dedos suavemente detrás de la cabeza y codos abiertos.",
        ),
        movement = GuidePhase(
            instructions = listOf(
                "Exhala mientras flexionas y rotas el torso superior llevando un hombro y codo hacia la rodilla contraria a la vez que estiras la otra pierna recta cerca de la esterilla.",
                "Haz una breve pausa para sentir la contracción de los oblicuos sin tirar del cuello.",
                "Cambia de lado con fluidez en un ritmo de pedaleo controlado durante 6 repeticiones por lado (12 en total).",
            ),
            illustrationDescription =
                "Ilustración de movimiento para abdominales bicicleta: tumbado en la esterilla rotando el torso para acercar un codo a la rodilla contraria recogida mientras la otra pierna se extiende recta cerca del suelo, con flechas indicando el cruce y la extensión.",
        ),
        cues = listOf(
            "Rota desde la caja torácica y el hombro en lugar de tirar de la cabeza con las manos.",
            "Mantén la zona lumbar apoyada en la esterilla al extender la pierna.",
            "Muévete a un ritmo lento y deliberado para que el core controle cada repetición alterna.",
        ),
    )
}
