package com.example.data.model

object DefaultNeetSyllabus {

    const val BUNDLED_SYLLABUS_VERSION: Long = 1L

    fun createSeedTopics(): List<SyllabusTopicSeed> {
        val list = mutableListOf<SyllabusTopicSeed>()
        fun addChapter(
            subjectId: String,
            subjectName: String,
            chapterId: String,
            chapterName: String,
            unitName: String,
            chapterOrder: Int,
            topics: List<Pair<String, String>>
        ) {
            topics.forEachIndexed { idx, (title, weightage) ->
                list.add(
                    SyllabusTopicSeed(
                        topicId = "${chapterId}_t${idx + 1}",
                        subjectId = subjectId,
                        subjectName = subjectName,
                        chapterId = chapterId,
                        chapterName = chapterName,
                        unitName = unitName,
                        chapterOrder = chapterOrder,
                        topicOrder = idx + 1,
                        title = title,
                        weightage = weightage
                    )
                )
            }
        }

        // PHYSICS
        addChapter(
            "physics", "Physics", "phy_c1", "Units & Measurements", "Mechanics", 1,
            listOf(
                "SI Units & Significant Figures" to "Core",
                "Dimensional Analysis & Applications" to "High",
                "Vernier Calipers & Screw Gauge Errors" to "High"
            )
        )
        addChapter(
            "physics", "Physics", "phy_c2", "Kinematics & Laws of Motion", "Mechanics", 2,
            listOf(
                "Motion in 1D & Graphical Analysis" to "High",
                "Projectile & Relative Motion" to "High",
                "Newton's Laws, Friction & Pulley Systems" to "High",
                "Circular Motion & Banking of Roads" to "Medium"
            )
        )
        addChapter(
            "physics", "Physics", "phy_c3", "Work, Energy, Power & Rotational Motion", "Mechanics", 3,
            listOf(
                "Work-Energy Theorem & Collisions" to "High",
                "Center of Mass & Conservation of Momentum" to "Medium",
                "Moment of Inertia & Torque" to "High",
                "Rolling Motion & Angular Momentum" to "High"
            )
        )
        addChapter(
            "physics", "Physics", "phy_c4", "Gravitation & Properties of Matter", "Mechanics & Thermal", 4,
            listOf(
                "Kepler's Laws & Escape Velocity" to "Medium",
                "Elasticity, Viscosity & Surface Tension" to "Medium",
                "Bernoulli's Principle & Fluid Statics" to "Medium"
            )
        )
        addChapter(
            "physics", "Physics", "phy_c5", "Thermodynamics, Oscillations & Waves", "Thermal & Waves", 5,
            listOf(
                "First & Second Laws of Thermodynamics" to "High",
                "Kinetic Theory of Gases" to "High",
                "Simple Harmonic Motion & Pendulums" to "High",
                "Standing Waves & Organ Pipes" to "Medium"
            )
        )
        addChapter(
            "physics", "Physics", "phy_c6", "Electrostatics & Current Electricity", "Electrodynamics", 6,
            listOf(
                "Coulomb's Law, Gauss's Law & Dipole" to "High",
                "Capacitors & Dielectric Combinations" to "High",
                "Ohm's Law, Kirchhoff's Rules & Bridges" to "High",
                "Potentiometer & Measuring Instruments" to "Medium"
            )
        )
        addChapter(
            "physics", "Physics", "phy_c7", "Magnetism, EMI & Alternating Current", "Electrodynamics", 7,
            listOf(
                "Biot-Savart & Ampere's Circuital Law" to "High",
                "Lorentz Force & Moving Coil Galvanometer" to "Medium",
                "Faraday's Law, Lenz's Law & Self Inductance" to "High",
                "LCR Resonance & Transformers" to "High"
            )
        )
        addChapter(
            "physics", "Physics", "phy_c8", "Optics & Modern Physics", "Optics & Quantum", 8,
            listOf(
                "Ray Optics: Lenses, Prisms & Instruments" to "High",
                "Wave Optics: YDSE & Diffraction" to "High",
                "Photoelectric Effect & de Broglie Waves" to "High",
                "Bohr Model, Radioactivity & Nuclear Binding" to "High",
                "PN Junction, Zener Diode & Logic Gates" to "High"
            )
        )

        // CHEMISTRY
        addChapter(
            "chemistry", "Chemistry", "chem_c1", "Mole Concept & Atomic Structure", "Physical Chemistry", 1,
            listOf(
                "Stoichiometry, Limiting Reagent & Concentration" to "High",
                "Quantum Numbers & Electronic Configuration" to "High",
                "Bohr Hydrogen Spectrum & Heisenberg Principle" to "Medium"
            )
        )
        addChapter(
            "chemistry", "Chemistry", "chem_c2", "Chemical Bonding & Thermodynamics", "Physical & Inorganic", 2,
            listOf(
                "VSEPR Theory, Hybridisation & Dipole Moment" to "High",
                "Molecular Orbital Theory & Bond Order" to "High",
                "Enthalpy, Hess's Law, Entropy & Gibbs Energy" to "High"
            )
        )
        addChapter(
            "chemistry", "Chemistry", "chem_c3", "Equilibrium, Solutions & Electrochemistry", "Physical Chemistry", 3,
            listOf(
                "Le Chatelier's Principle & Kp/Kc" to "High",
                "pH, Buffer Solutions & Solubility Product (Ksp)" to "High",
                "Colligative Properties & Raoult's Law" to "High",
                "Nernst Equation, Conductance & Kohlrausch Law" to "High",
                "First-Order Kinetics & Arrhenius Equation" to "High"
            )
        )
        addChapter(
            "chemistry", "Chemistry", "chem_c4", "Periodic Trends, p-Block, d/f-Block & Coordination", "Inorganic Chemistry", 4,
            listOf(
                "Periodic Trends: IE, EA & Electronegativity" to "High",
                "p-Block Group 13-18 Key Trends & Oxoacids" to "High",
                "d & f Block: KMnO4, K2Cr2O7 & Lanthanoid Contraction" to "High",
                "Coordination Compounds: IUPAC, CFT & Isomerism" to "High"
            )
        )
        addChapter(
            "chemistry", "Chemistry", "chem_c5", "GOC, Hydrocarbons & Haloalkanes", "Organic Chemistry", 5,
            listOf(
                "IUPAC, Isomerism & Electronic Effects (I, R, H)" to "High",
                "Carbocation Stability & Reaction Intermediates" to "High",
                "Alkanes, Alkenes & Alkynes Reactions" to "High",
                "SN1, SN2, E1 & E2 Mechanisms" to "High"
            )
        )
        addChapter(
            "chemistry", "Chemistry", "chem_c6", "Alcohols, Carbonyls, Amines & Biomolecules", "Organic Chemistry", 6,
            listOf(
                "Alcohols, Phenols & Ethers (Acidity & Reimer-Tiemann)" to "High",
                "Aldehydes & Ketones (Aldol, Cannizzaro, Tests)" to "High",
                "Carboxylic Acids & Derivatives" to "Medium",
                "Amines: Basicity Order & Diazonium Salts" to "High",
                "Carbohydrates, Proteins, Enzymes & Vitamins" to "High"
            )
        )

        // BIOLOGY
        addChapter(
            "biology", "Biology", "bio_c1", "Diversity in Living World & Structural Org.", "Botany & Zoology", 1,
            listOf(
                "Biological Classification & Five Kingdoms" to "High",
                "Plant Kingdom: Algae to Angiosperms" to "High",
                "Animal Kingdom: Non-Chordates & Chordates" to "High",
                "Morphology & Anatomy of Flowering Plants" to "High"
            )
        )
        addChapter(
            "biology", "Biology", "bio_c2", "Cell Biology & Biomolecules", "Cell Biology", 2,
            listOf(
                "Prokaryotic vs Eukaryotic Cell & Organelles" to "High",
                "Biomolecules: Enzymes, Proteins & Nucleic Acids" to "High",
                "Cell Cycle: Mitosis & Meiosis I/II Stages" to "High"
            )
        )
        addChapter(
            "biology", "Biology", "bio_c3", "Plant Physiology", "Botany", 3,
            listOf(
                "Photosynthesis: Light Reaction, C3 & C4 Cycles" to "High",
                "Cellular Respiration: Glycolysis, Krebs & ETS" to "High",
                "Plant Growth Regulators (Auxin, GA, ABA, Ethylene)" to "High"
            )
        )
        addChapter(
            "biology", "Biology", "bio_c4", "Human Physiology", "Zoology", 4,
            listOf(
                "Breathing, Gas Exchange & O2 Dissociation Curve" to "High",
                "Body Fluids, Cardiac Cycle & ECG" to "High",
                "Excretion: Nephron Counter-Current Mechanism" to "High",
                "Locomotion: Sarcomere & Muscle Contraction" to "High",
                "Neural Control & Synaptic Transmission" to "High",
                "Endocrine Hormones & Feedback Mechanisms" to "High"
            )
        )
        addChapter(
            "biology", "Biology", "bio_c5", "Reproduction, Genetics & Evolution", "Genetics & Repro", 5,
            listOf(
                "Sexual Reproduction in Flowering Plants" to "High",
                "Human Reproduction: Gametogenesis & Menstrual Cycle" to "High",
                "Mendelian Genetics, Linkage & Pedigree Analysis" to "High",
                "DNA Replication, Transcription & Lac Operon" to "High",
                "Hardy-Weinberg Equilibrium & Natural Selection" to "High"
            )
        )
        addChapter(
            "biology", "Biology", "bio_c6", "Human Welfare, Biotechnology & Ecology", "Applied Biology", 6,
            listOf(
                "Immunity, AIDS, Cancer & Microbes in Welfare" to "High",
                "Restriction Enzymes, PCR & Gel Electrophoresis" to "High",
                "Transgenic Applications, Bt Crops & Gene Therapy" to "High",
                "Population Interactions, Pyramids & Biodiversity" to "High"
            )
        )

        return list
    }

    fun defaultStudyTemplates(): List<StudyTemplateItem> = listOf(
        StudyTemplateItem(
            templateId = "tpl_ncert_bio",
            title = "NCERT Biology High-Yield Sprint",
            description = "Structured 3-session daily block focused on Genetics, Cell Cycle, and Human Physiology.",
            subject = "Biology",
            tasks = listOf(
                TemplateTaskItem("NCERT Line-by-Line: Cell Cycle & Meiosis", "Biology", "Cell Biology & Biomolecules", 60, "High", "07:00 AM"),
                TemplateTaskItem("Diagram Drill: Cardiac Cycle & Nephron", "Biology", "Human Physiology", 45, "High", "04:00 PM"),
                TemplateTaskItem("90 PYQs on Molecular Basis of Inheritance", "Biology", "Reproduction, Genetics & Evolution", 60, "Medium", "08:00 PM")
            )
        ),
        StudyTemplateItem(
            templateId = "tpl_physics_num",
            title = "Physics Formula & Numericals Block",
            description = "Balanced mechanics and electrodynamics problem-solving routine.",
            subject = "Physics",
            tasks = listOf(
                TemplateTaskItem("Electrostatics Gauss Law Derivations", "Physics", "Electrostatics & Current Electricity", 60, "High", "09:00 AM"),
                TemplateTaskItem("30 Timed Rotational Motion Numericals", "Physics", "Work, Energy, Power & Rotational Motion", 75, "High", "05:30 PM"),
                TemplateTaskItem("Modern Physics Formula Sheet Revision", "Physics", "Optics & Modern Physics", 40, "Medium", "09:15 PM")
            )
        ),
        StudyTemplateItem(
            templateId = "tpl_chem_mixed",
            title = "Organic + Physical Chemistry Combo",
            description = "Daily reaction mechanism recall paired with ionic equilibrium practice.",
            subject = "Chemistry",
            tasks = listOf(
                TemplateTaskItem("Named Reactions: Aldol & Cannizzaro", "Chemistry", "Alcohols, Carbonyls, Amines & Biomolecules", 50, "High", "10:00 AM"),
                TemplateTaskItem("Buffer & Ksp Numericals (25 Questions)", "Chemistry", "Equilibrium, Solutions & Electrochemistry", 60, "High", "06:00 PM")
            )
        )
    )
}
