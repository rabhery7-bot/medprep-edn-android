package com.example.data.repository

import com.example.data.local.MedDao
import com.example.data.model.EcosStation
import com.example.data.model.FicheRevision
import com.example.data.model.QcmItem
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserStats
import com.example.data.remote.GeminiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class MedRepository(private val dao: MedDao) {

    val allQcms: Flow<List<QcmItem>> = dao.getAllQcms()
    val allEcos: Flow<List<EcosStation>> = dao.getAllEcos()
    val allFiches: Flow<List<FicheRevision>> = dao.getAllFiches()
    val userStats: Flow<UserStats?> = dao.getUserStats()

    suspend fun seedDatabaseIfEmpty() {
        // Seed Stats
        val currentStats = dao.getUserStats().firstOrNull()
        if (currentStats == null) {
            dao.insertUserStats(
                UserStats(
                    id = 1,
                    totalQcmAnswered = 14,
                    totalCorrect = 11,
                    streakDays = 6,
                    isProUser = false,
                    currentPlan = SubscriptionPlan.FREE.name,
                    daysUntilExam = 138
                )
            )
        }

        // Seed QCMs if empty
        val existingQcms = dao.getAllQcms().firstOrNull()
        if (existingQcms.isNullOrEmpty()) {
            dao.insertQcms(getSeedQcms())
        }

        // Seed ECOS if empty
        val existingEcos = dao.getAllEcos().firstOrNull()
        if (existingEcos.isNullOrEmpty()) {
            dao.insertEcos(getSeedEcos())
        }

        // Seed Fiches if empty
        val existingFiches = dao.getAllFiches().firstOrNull()
        if (existingFiches.isNullOrEmpty()) {
            dao.insertFiches(getSeedFiches())
        }
    }

    suspend fun updateQcmAnswer(qcmId: String, selectedIndicesCsv: String, isCorrect: Boolean) {
        val qcms = dao.getAllQcms().firstOrNull() ?: return
        val item = qcms.find { it.id == qcmId } ?: return
        val updated = item.copy(
            userLastAnswerCsv = selectedIndicesCsv,
            isAnswered = true,
            isCorrect = isCorrect
        )
        dao.updateQcm(updated)

        // Update stats
        val stats = dao.getUserStats().firstOrNull() ?: UserStats()
        dao.updateUserStats(
            stats.copy(
                totalQcmAnswered = stats.totalQcmAnswered + 1,
                totalCorrect = if (isCorrect) stats.totalCorrect + 1 else stats.totalCorrect
            )
        )
    }

    suspend fun toggleQcmBookmark(qcmId: String) {
        val qcms = dao.getAllQcms().firstOrNull() ?: return
        val item = qcms.find { it.id == qcmId } ?: return
        dao.updateQcm(item.copy(isBookmarked = !item.isBookmarked))
    }

    suspend fun toggleFicheBookmark(ficheId: String) {
        val fiches = dao.getAllFiches().firstOrNull() ?: return
        val item = fiches.find { it.id == ficheId } ?: return
        dao.updateFiche(item.copy(isBookmarked = !item.isBookmarked))
    }

    suspend fun completeEcosStation(stationId: String, score: Int) {
        val stations = dao.getAllEcos().firstOrNull() ?: return
        val item = stations.find { it.id == stationId } ?: return
        dao.updateEcos(item.copy(userScore = score, isCompleted = true))
    }

    suspend fun updateUserSubscription(isPro: Boolean, plan: SubscriptionPlan) {
        val stats = dao.getUserStats().firstOrNull() ?: UserStats()
        dao.updateUserStats(
            stats.copy(
                isProUser = isPro,
                currentPlan = plan.name
            )
        )
    }

    suspend fun queryGeminiTutor(prompt: String, context: String = ""): String {
        return GeminiClient.askMedicalTutor(prompt, context)
    }

    private fun getSeedQcms(): List<QcmItem> {
        return listOf(
            QcmItem(
                id = "qcm_01",
                itemCode = "Item 228",
                title = "Lombalgie aiguë commune chez l'adulte",
                specialty = "Rhumatologie",
                question = "Concernant la prise en charge initiale d'une lombalgie aiguë commune sans signe de gravité (drapeaux rouges) chez un adulte de 35 ans, quelles sont les propositions exactes ?",
                optionsJson = "Le repos strict au lit pendant 7 jours est recommandé|Les AINS sont indiqués en 1ère intention en l'absence de contre-indication|Une radiographie lombaire doit être réalisée en urgence|Le maintien des activités de la vie quotidienne est vivement encouragé|L'IRM lombaire est systématique avant 6 semaines",
                correctIndicesCsv = "1,3", // B, D
                explanation = "A : Faux. Le repos au lit est délétère et prolonge la chronicisation.\nB : Vrai. Les AINS à dose minimale efficace et durée courte sont recommandés.\nC : Faux. Aucun examen d'imagerie n'est indiqué en l'absence de drapeaux rouges.\nD : Vrai. Le maintien ou la reprise rapide des activités est le pilier du traitement.\nE : Faux. Indiquée uniquement en cas de suspicion de pathologie sous-jacente grave.",
                rang = "Rang A",
                isProOnly = false
            ),
            QcmItem(
                id = "qcm_02",
                itemCode = "Item 334",
                title = "Syndrome coronarien aigu (SCA)",
                specialty = "Cardiologie",
                question = "Un homme de 62 ans consulte aux urgences pour une douleur rétrosternale constrictive évoluant depuis 1h30. L'ECG montre un sus-décalage du segment ST dans les dérivations V1 à V4. Quelles sont les affirmations exactes ?",
                optionsJson = "Il s'agit d'un SCA ST+ antérieur (STEMI)|La coronarographie en urgence doit être réalisée dans les 120 min|L'acide acétylsalicylique (Aspirine) doit être administré immédiatement|Il faut attendre le résultat de la Troponinémie avant d'appeler l'équipe de cardiologie interventionnelle|L'héparine de bas poids moléculaire ou HNF fait partie de la trithérapie antitrombotique initiale",
                correctIndicesCsv = "0,1,2,4", // A, B, C, E
                explanation = "A, B, C, E sont vrais. C'est un STEMI antérieur aigu. Le délai de reperfusion doit être inférieur à 120 min (coronarographie). L'Aspirine + anti-P2Y12 + anticoagulation sont administrés d'emblée. Ne JAMAIS attendre la troponine si l'ECG montre un ST+ évident !",
                rang = "Rang A",
                isProOnly = false
            ),
            QcmItem(
                id = "qcm_03",
                itemCode = "Item 152",
                title = "Infections broncho-pulmonaires communautaires",
                specialty = "Pneumologie",
                question = "Une patiente de 70 ans présente une pneumopathie franche lobaire aiguë (PFLA) au Streptococcus pneumoniae. Elle ne présente aucun critère de gravité (CRB-65 = 0). Quel est le traitement antibiotique de 1ère intention ?",
                optionsJson = "Amoxicilline 1g x 3/jour per os|Cefotaxime IV|Levofloxacine per os|Amoxicilline + Acide Clavulanique|Pénicilline G IV",
                correctIndicesCsv = "0", // A
                explanation = "L'Amoxicilline orale (1g x 3/j pendant 7 jours) est le traitement de 1ère intention recommandé par la SPILF/HAS pour une pneumopathie aiguë communautaire à pneumocoque présumé ambulatoire sans comorbidité ni signe de gravité.",
                rang = "Rang A",
                isProOnly = false
            ),
            QcmItem(
                id = "qcm_04",
                itemCode = "Item 330",
                title = "Accident Vasculaire Cérébral (AVC) ischémique",
                specialty = "Neurologie",
                question = "Parmi les thérapeutiques suivantes, lesquelles sont indiquées à la phase aiguë d'un AVC ischémique vu à 2h30 du début des symptômes sans contre-indication à la thrombolyse ?",
                optionsJson = "Thrombolyse intraveineuse par rt-PA (Alteplase)|Thrombectomie mécanique si occlusion d'une grosse artère cérébrale|Faire baisser la pression artérielle si PAS < 220 mmHg|Aspirine dans les 24 à 48 heures|Anticoagulation curative systématique par Héparine",
                correctIndicesCsv = "0,1,3", // A, B, D
                explanation = "A : Vrai (fenêtre < 4h30).\nB : Vrai (fenêtre classique < 6h pour les gros vaisseaux).\nC : Faux. Respecter la poussée hypertensive si PAS < 185 mmHg pré-thrombolyse (ou < 220 mmHg sans thrombolyse).\nD : Vrai. Antiagrégation plaquettaire instaurée rapidement.\nE : Faux. Anticoagulation curative non indiquée d'emblée.",
                rang = "Rang B",
                isProOnly = true
            ),
            QcmItem(
                id = "qcm_05",
                itemCode = "Item 268",
                title = "Hypercalcémie aiguë sévère",
                specialty = "Endocrinologie",
                question = "Devant une hypercalcémie menaçante à 3,6 mmol/L avec troubles de conscience et déshydratation globale, quelle est la séquence thérapeutique immédiate ?",
                optionsJson = "Réhydratation veineuse au Sérum Physiologique 0.9% à fort débit|Injections de Bisphosphonates IV (Zolédronate ou Pamidronate)|Diurétiques thiazidiques d'emblée|Calcitonine IV pour une action hypocalcémiante rapide|Hémodialyse si insuffisance rénale aiguë anurique associee",
                correctIndicesCsv = "0,1,3,4", // A, B, D, E
                explanation = "La réhydratation saline IV abondante est l'urgence absolue. Les bisphosphonates mettent 48h à agir, la Calcitonine apporte un effet rapide en quelques heures. Les thiazidiques sont contre-indiqués car ils augmentent la réabsorption du calcium !",
                rang = "Rang B",
                isProOnly = true
            ),
            QcmItem(
                id = "qcm_06",
                itemCode = "Item 198",
                title = "DyspnéE aiguë de l'enfant et nourrisson",
                specialty = "Pédiatrie",
                question = "Un nourrisson de 5 mois présente une première crise de bronchiolite aiguë dyspnéisante. Quels sont les éléments recommandés dans la prise en charge ambulatoire ?",
                optionsJson = "Désobstruction Rhinopharyngée (DRP) au sérum physiologique avant les repas|Bronchodilatateurs (Salbutamol) en nébulisation systématique|Antibiothérapie par Amoxicilline|Fractionnement des repas et hydratation adéquate|Kinésithérapie respiratoire de désencombrement systématique",
                correctIndicesCsv = "0,3", // A, D
                explanation = "Selon les recommandations de la HAS : la DRP et le fractionnement des repas sont la base. Les bronchodilatateurs, les corticoïdes, les antibiotiques et la kinésithérapie respiratoire systématique ne sont PAS recommandés dans la bronchiolite aiguë du nourrisson !",
                rang = "Rang A",
                isProOnly = true
            )
        )
    }

    private fun getSeedEcos(): List<EcosStation> {
        return listOf(
            EcosStation(
                id = "ecos_01",
                title = "Consultation pour Douleur Thoracique Aiguë",
                specialty = "Cardiologie",
                timeMinutes = 7,
                clinicalVignette = "Vous êtes interne aux urgences. M. Martin, 58 ans, fumeur (30 PA), se présente pour une douleur thoracique d'apparition soudaine pendant son jardinage il y a 45 minutes. Constantes : PA 145/85 mmHg, FC 88 bpm, SpO2 98% en air ambiant.",
                patientRoleInfo = "Le patient est anxieux, se tient la poitrine avec le poing. La douleur est rétro-sternale serrante, irradie vers la mâchoire et le bras gauche. Pas d'amélioration à la respiration.",
                checklistJson = "Accueil courtois et installation du patient|Interrogatoire sur le siège, le type et l'irradiation de la douleur|Recherche des facteurs de risque cardiovasculaires|Recherche des signes de gravité (choc, détresses respiratoire)|Demande immédiate d'un ECG 12 dérivations|Pose de voie veineuse et monitorage Scope|Prescription d'Aspirine et appel de l'équipe de soins intensifs",
                maxScore = 20,
                isProOnly = false
            ),
            EcosStation(
                id = "ecos_02",
                title = "Annonce d'une Maladie Chronique (Diabète de Type 2)",
                specialty = "Endocrinologie",
                timeMinutes = 7,
                clinicalVignette = "Mme Dubois, 48 ans, vient chercher ses résultats de bilan biologique (HbA1c à 8.2% contrôlée à deux reprises). Vous devez lui annoncer le diagnostic et convenir des premières mesures.",
                patientRoleInfo = "La patiente ne s'y attendait pas, exprime de la crainte par rapport à ses membres de famille amputés et craint de devoir se piquer quotidiennement.",
                checklistJson = "Évaluation des représentations initiales de la patiente|Annonce progressive avec des termes clairs et adaptés|Accueil bienveillant de l'émotion et réassurance|Explication des objectifs (HbA1c < 7%) et des règles hygiéno-diététiques|Information sur l'absence de piqûre d'insuline initiale obligatoire|Planification d'une consultation de suivi et éducation thérapeutique",
                maxScore = 20,
                isProOnly = true
            ),
            EcosStation(
                id = "ecos_03",
                title = "Examen Neurologique d'un Deficit Moteur Brutal",
                specialty = "Neurologie",
                timeMinutes = 7,
                clinicalVignette = "M. Chen, 65 ans, présente un déficit du membre supérieur droit d'apparition brutale à 8h10 ce matin. Vous devez réaliser l'examen neurologique focalisé et établir l'orientation.",
                patientRoleInfo = "Le patient a une faiblesse marquée du bras droit et une légère asymétrie du visage. Le langage est légèrement ralenti mais compréhensible.",
                checklistJson = "Évaluation du score NIHSS rapide|Recherche de la parésie faciale centrale droite|Test de la force musculaire des 4 membres (épreuve de Barré)|Évaluation de la parole (aphasie de Broca ou dysarthrie)|Vérification de l'heure précise de début des symptômes|Demande en urgence d'une imagerie cérébrale (IRM ou Scanner)",
                maxScore = 20,
                isProOnly = true
            )
        )
    }

    private fun getSeedFiches(): List<FicheRevision> {
        return listOf(
            FicheRevision(
                id = "fiche_01",
                itemCode = "Item 228",
                title = "Lombalgie Aiguë et Chronique",
                specialty = "Rhumatologie",
                rangAContent = "• Définition : Lombalgie commune = sans cause sous-jacente grave identifiable.\n• Drapeaux rouges (Red Flags) à rechercher systématiquement : âge < 20 ans ou > 50 ans, traumatisme, antécédents de cancer, fièvre/symptômes généraux, déficit moteur progressif, syndrome de la queue de cheval.\n• Traitement : Antalgiques palier 1 ou 2, AINS courte durée. Pas de repos au lit !",
                rangBContent = "• Drapeaux jaunes (Yellow Flags) : facteurs psychosociaux de passage à la chronicité (croyances de peur/évitement, insatisfaction professionnelle).\n• Prise en charge multidisciplinaire si chronicisation (> 3 mois) : rééducation fonctionnelle, activité physique adaptée.",
                keyTakeawaysJson = "Le mouvement est le meilleur soin de la lombalgie|Radiographies inutiles si absence de drapeaux rouges|AINS en courte durée si pas de contre-indication",
                treatment1stLine = "Antalgiques de palier 1 + AINS per os courte durée + maintien des activités quotidiennes",
                isProOnly = false
            ),
            FicheRevision(
                id = "fiche_02",
                itemCode = "Item 334",
                title = "Syndrome Coronarien Aigu (SCA ST+ / ST-)",
                specialty = "Cardiologie",
                rangAContent = "• Triade diagnostique : Douleur rétrosternale constrictive + ECG + Troponine.\n• STEMI (SCA ST+) = Urgence de reperfusion coronaire (< 2h par angioplastie primaire ou thrombolyse si coronarographie > 120 min).\n• Traitement médical immédiat (BASIC) : Bêtabloquant, Aspirine, Statine, IEC, Clopidogrel/Ticagrelor.",
                rangBContent = "• Stratification du risque dans le NSTEMI (Score GRACE).\n• Bilan des complications post-infarctus : insuffisance cardiaque, troubles du rythme ventriculaire, péricardite (Syndrome de Dressler).",
                keyTakeawaysJson = "ECG 12 dérivations dans les 10 minutes suivant le premier contact médical|Ne pas attendre la Troponine si sus-décalage ST|Trithérapie antithrombotique d'urgence",
                treatment1stLine = "Aspirine 250-300mg IV/PO + Inhibiteur P2Y12 (Ticagrelor/Prasugrel) + Anticoagulant + Coronarographie",
                isProOnly = false
            ),
            FicheRevision(
                id = "fiche_03",
                itemCode = "Item 330",
                title = "Accident Vasculaire Cérébral (AVC)",
                specialty = "Neurologie",
                rangAContent = "• Signes d'alerte (FAST) : Visage dévié, Inertie d'un membre, Trouble de la parole.\n• IMAGERIE EN URGENCE : IRM cérébrale (séquences Diffusion, FLAIR, T2*, EG, 3D TOF) ou Scanner sans injection.\n• Fenêtres thérapeutiques : Thrombolyse IV < 4h30, Thrombectomie mécanique < 6h (voire 24h selon imagerie de perfusion).",
                rangBContent = "• Bilan étiologique post-AVC : Holter-ECG des 24-72h (recherche de Fibrillation Atriale), Écho-doppler des troncs supra-aortiques, ETT/ETO.\n• Bilan d'AVC ischémique du sujet jeune : vascularites, dissection artérielle, foramen ovale perméable (FOP).",
                keyTakeawaysJson = "Time is Brain : chaque minute compte|IRM en 1ère intention pour différencier ischémie vs hématome|Respect de l'HTA réactionnelle initiale",
                treatment1stLine = "Thrombolyse IV rt-PA (si < 4h30) +/- Thrombectomie mécanique + Unité Neuro-Vasculaire (UNV)",
                isProOnly = true
            )
        )
    }
}
