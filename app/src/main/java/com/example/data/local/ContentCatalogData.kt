package com.example.data.local

data class DevotionalItem(
    val id: String,
    val title: String,
    val verseRef: String,
    val verseText: String,
    val reflection: String,
    val explanation: String,
    val application: String,
    val prayer: String
)

data class ReadingPlanItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val totalDays: Int,
    val category: String,
    val dailyReadings: List<String>
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val reference: String,
    val explanation: String
)

data class BibleQuiz(
    val id: String,
    val title: String,
    val category: String,
    val difficulty: String,
    val sourceType: String, // "verified" or "ai_generated"
    val questions: List<QuizQuestion>
)

data class VideoCatalogItem(
    val id: String,
    val title: String,
    val category: String,
    val speakerOrSource: String,
    val durationLabel: String,
    val licenseStatus: String,
    val description: String,
    val externalUrl: String?
)

data class WorshipCatalogItem(
    val id: String,
    val title: String,
    val category: String,
    val authorOrEra: String,
    val licenseStatus: String,
    val publicDomainExcerpt: String,
    val collection: String
)

data class SermonCatalogItem(
    val id: String,
    val title: String,
    val speaker: String,
    val scriptureRef: String,
    val category: String,
    val durationLabel: String,
    val summary: String,
    val licenseStatus: String
)

object ContentCatalogData {

    val devotionals: List<DevotionalItem> = listOf(
        DevotionalItem(
            id = "dev_peace_shepherd",
            title = "Still Waters in a Restless World",
            verseRef = "Psalm 23:1-3 (KJV)",
            verseText = "The LORD is my shepherd; I shall not want. He maketh me to lie down in green pastures: he leadeth me beside the still waters.",
            reflection = "A sheep does not lie down until it feels safe, fed, and free from fear. When the Shepherd Himself leads, rest stops being a luxury and becomes trust in action.",
            explanation = "David draws on real Judean shepherding imagery: the shepherd scouts safe pastures and quiet streams so the flock can drink without panic.",
            application = "Pause for three unhurried minutes today. Name one worry you are carrying and entrust it aloud to the Shepherd.",
            prayer = "Lord, my Shepherd, quiet my anxious thoughts and guide me along paths of righteousness for Your name's sake. Amen."
        ),
        DevotionalItem(
            id = "dev_peace_phil",
            title = "Trading Anxiety for Guarded Peace",
            verseRef = "Philippians 4:6-7 (WEB)",
            verseText = "In nothing be anxious, but in everything, by prayer and petition with thanksgiving, let your requests be made known to God.",
            reflection = "Paul wrote about joy and peace from Roman confinement. Biblical peace is not the absence of trouble — it is God's garrison standing watch over the heart.",
            explanation = "The Greek verb translated 'guard' (phroureō) was a military term for soldiers keeping watch over a walled city.",
            application = "Turn one recurring concern into a short prayer paired with two sentences of genuine thanksgiving.",
            prayer = "Father, thank You for staying near. Replace my worry with the peace that surpasses all understanding through Christ Jesus. Amen."
        ),
        DevotionalItem(
            id = "dev_light_john",
            title = "Light That Darkness Cannot Overcome",
            verseRef = "John 1:4-5 (ASV)",
            verseText = "In him was life; and the life was the light of men. And the light shineth in the darkness; and the darkness apprehended it not.",
            reflection = "Even in the quietest or heaviest season, Christ's light remains unbroken. Shadows never extinguish a dawn.",
            explanation = "John deliberately echoes Genesis 1:1 ('In the beginning') to reveal Jesus as the eternal Word through whom all life and light flow.",
            application = "Share one word of encouragement with someone walking through a difficult week today.",
            prayer = "Jesus, Light of the world, shine into every shadowed corner of my day and reflect Your grace through me. Amen."
        )
    )

    val readingPlans: List<ReadingPlanItem> = listOf(
        ReadingPlanItem(
            id = "plan_psalms_peace",
            title = "7 Days in Psalms of Peace",
            subtitle = "Anchor anxious thoughts in song and trust",
            totalDays = 7,
            category = "Comfort",
            dailyReadings = listOf("Psalm 1", "Psalm 23", "Psalm 46", "Psalm 62", "Psalm 91", "Psalm 121", "Psalm 139")
        ),
        ReadingPlanItem(
            id = "plan_john_light",
            title = "7 Days in the Gospel of John",
            subtitle = "Encounter the Word made flesh",
            totalDays = 7,
            category = "Gospels",
            dailyReadings = listOf("John 1", "John 3", "John 6", "John 10", "John 14", "John 15", "John 20")
        ),
        ReadingPlanItem(
            id = "plan_proverbs_wisdom",
            title = "5 Days of Practical Wisdom",
            subtitle = "Daily guidance for work, speech, and integrity",
            totalDays = 5,
            category = "Wisdom",
            dailyReadings = listOf("Proverbs 1", "Proverbs 3", "Proverbs 4", "Proverbs 16", "Proverbs 31")
        )
    )

    val verifiedQuizzes: List<BibleQuiz> = listOf(
        BibleQuiz(
            id = "quiz_psalms_core",
            title = "Psalms of Trust",
            category = "Old Testament",
            difficulty = "Easy",
            sourceType = "verified",
            questions = listOf(
                QuizQuestion(
                    question = "In Psalm 23:1, what metaphor describes the LORD?",
                    options = listOf("A builder", "My shepherd", "A merchant", "A watchman"),
                    correctIndex = 1,
                    reference = "Psalm 23:1",
                    explanation = "David opens Psalm 23 declaring: 'The LORD is my shepherd; I shall not want.'"
                ),
                QuizQuestion(
                    question = "In Psalm 121:2, from whom does help come?",
                    options = listOf("The armies of Judah", "The hills alone", "The LORD, who made heaven and earth", "The elders"),
                    correctIndex = 2,
                    reference = "Psalm 121:2",
                    explanation = "Verse 2 answers verse 1's question by affirming help comes from the Creator."
                ),
                QuizQuestion(
                    question = "According to Psalm 1:3, the blessed person is compared to what?",
                    options = listOf("A lamp on a hill", "A tree planted by rivers of water", "A roaring river", "A bronze pillar"),
                    correctIndex = 1,
                    reference = "Psalm 1:3",
                    explanation = "Meditating on God's law yields rooted endurance and fruit in season."
                )
            )
        ),
        BibleQuiz(
            id = "quiz_gospels_foundation",
            title = "Gospel Foundations",
            category = "New Testament",
            difficulty = "Medium",
            sourceType = "verified",
            questions = listOf(
                QuizQuestion(
                    question = "Which Gospel begins with 'In the beginning was the Word'?",
                    options = listOf("Matthew", "Mark", "Luke", "John"),
                    correctIndex = 3,
                    reference = "John 1:1",
                    explanation = "John's prologue mirrors Genesis 1:1 to declare Christ's eternal deity."
                ),
                QuizQuestion(
                    question = "In Matthew 5:9, who shall be called children of God?",
                    options = listOf("The wealthy", "The peacemakers", "The rulers", "The scribes"),
                    correctIndex = 1,
                    reference = "Matthew 5:9",
                    explanation = "Jesus teaches in the Beatitudes that peacemakers reflect God's family character."
                ),
                QuizQuestion(
                    question = "In John 14:6, Jesus declares Himself to be:",
                    options = listOf(
                        "The law, the crown, and the throne",
                        "The way, the truth, and the life",
                        "The prophet, the judge, and the river",
                        "The temple, the altar, and the scroll"
                    ),
                    correctIndex = 1,
                    reference = "John 14:6",
                    explanation = "Jesus answers Thomas directly about knowing the way to the Father."
                )
            )
        ),
        BibleQuiz(
            id = "quiz_epistles_grace",
            title = "Grace, Love & Faith",
            category = "Bible Characters & Epistles",
            difficulty = "Medium",
            sourceType = "verified",
            questions = listOf(
                QuizQuestion(
                    question = "In 1 Corinthians 13:13, which of faith, hope, and love is the greatest?",
                    options = listOf("Faith", "Hope", "Love (Charity)", "Knowledge"),
                    correctIndex = 2,
                    reference = "1 Corinthians 13:13",
                    explanation = "Paul concludes the love chapter affirming that love endures supreme."
                ),
                QuizQuestion(
                    question = "Which verse teaches that 'all things work together for good to them that love God'?",
                    options = listOf("Romans 8:28", "Hebrews 11:1", "Genesis 1:3", "Proverbs 3:6"),
                    correctIndex = 0,
                    reference = "Romans 8:28",
                    explanation = "Romans 8:28 reassures believers of God's purposeful providence."
                ),
                QuizQuestion(
                    question = "How does Hebrews 11:1 define faith?",
                    options = listOf(
                        "Following every ritual perfectly",
                        "Assurance of things hoped for, evidence of things not seen",
                        "Blind wishful thinking",
                        "Knowledge without humility"
                    ),
                    correctIndex = 1,
                    reference = "Hebrews 11:1",
                    explanation = "Hebrews 11 introduces the hall of faith with this foundational definition."
                )
            )
        )
    )

    val videoCategories = listOf(
        "All", "Bible Stories", "Life of Jesus", "Old Testament",
        "New Testament", "Teachings", "Documentaries", "Children", "Sermons", "Worship"
    )

    val videos: List<VideoCatalogItem> = listOf(
        VideoCatalogItem(
            id = "vid_creation_overview",
            title = "Genesis 1 — Light & Creation",
            category = "Old Testament",
            speakerOrSource = "BIBLE AI Video Classes",
            durationLabel = "Next Update (v00.1.3)",
            licenseStatus = "COMING_SOON",
            description = "Structured Genesis study class coming in v00.1.3. Watch the animated storyboard or open curated YouTube teachings now.",
            externalUrl = null
        ),
        VideoCatalogItem(
            id = "vid_life_of_jesus",
            title = "The Sermon on the Mount (Matthew 5)",
            category = "Life of Jesus",
            speakerOrSource = "BIBLE AI Video Classes",
            durationLabel = "Next Update (v00.1.3)",
            licenseStatus = "COMING_SOON",
            description = "In-app video class teaching through the Beatitudes arrives in v00.1.3. Use Storyboard Player below right now.",
            externalUrl = null
        ),
        VideoCatalogItem(
            id = "vid_psalm23_doc",
            title = "Shepherds of Judea — Background Study",
            category = "Documentaries",
            speakerOrSource = "Historical Context Series",
            durationLabel = "Next Update (v00.1.3)",
            licenseStatus = "COMING_SOON",
            description = "Cultural background exploring ancient Near Eastern shepherding practices reflected in Psalm 23.",
            externalUrl = null
        ),
        VideoCatalogItem(
            id = "vid_kids_parables",
            title = "Stories of Kindness for Children",
            category = "Children",
            speakerOrSource = "Family Faith Library",
            durationLabel = "Next Update (v00.1.3)",
            licenseStatus = "COMING_SOON",
            description = "Family-friendly Bible storytelling video lessons scheduled for v00.1.3.",
            externalUrl = null
        )
    )

    val worshipHymns: List<WorshipCatalogItem> = listOf(
        WorshipCatalogItem(
            id = "hymn_amazing_grace",
            title = "Amazing Grace",
            category = "Classic Hymns",
            authorOrEra = "John Newton (1779)",
            licenseStatus = "CLASSIC_HYMN",
            collection = "Sanctuary Classics",
            publicDomainExcerpt = "Amazing grace! how sweet the sound\nThat saved a wretch like me!\nI once was lost, but now am found;\nWas blind, but now I see."
        ),
        WorshipCatalogItem(
            id = "hymn_be_thou_my_vision",
            title = "Be Thou My Vision",
            category = "Devotional Hymns",
            authorOrEra = "Ancient Irish Hymn (trans. Mary Byrne, 1905)",
            licenseStatus = "CLASSIC_HYMN",
            collection = "Morning Prayer",
            publicDomainExcerpt = "Be Thou my Vision, O Lord of my heart;\nNaught be all else to me, save that Thou art—\nThou my best Thought, by day or by night,\nWaking or sleeping, Thy presence my light."
        ),
        WorshipCatalogItem(
            id = "hymn_it_is_well",
            title = "It Is Well With My Soul",
            category = "Peace & Comfort",
            authorOrEra = "Horatio Spafford (1873)",
            licenseStatus = "CLASSIC_HYMN",
            collection = "Evening Comfort",
            publicDomainExcerpt = "When peace, like a river, attendeth my way,\nWhen sorrows like sea billows roll;\nWhatever my lot, Thou hast taught me to say,\nIt is well, it is well with my soul."
        ),
        WorshipCatalogItem(
            id = "hymn_holy_holy_holy",
            title = "Holy, Holy, Holy",
            category = "Praise & Adoration",
            authorOrEra = "Reginald Heber (1826)",
            licenseStatus = "CLASSIC_HYMN",
            collection = "Sanctuary Classics",
            publicDomainExcerpt = "Holy, holy, holy! Lord God Almighty!\nEarly in the morning our song shall rise to Thee;\nHoly, holy, holy, merciful and mighty,\nGod in three Persons, blessed Trinity."
        )
    )

    val sermons: List<SermonCatalogItem> = listOf(
        SermonCatalogItem(
            id = "sermon_peace_storm",
            title = "Peace That Guards the Heart",
            speaker = "Pastor Teaching Notes",
            scriptureRef = "Philippians 4:6-8",
            category = "Spiritual Growth",
            durationLabel = "Study Outline",
            summary = "Three anchors from Paul's letter from prison: honest prayer, active thanksgiving, and guarding the mind with what is true and noble.",
            licenseStatus = "STUDY_OUTLINE"
        ),
        SermonCatalogItem(
            id = "sermon_word_became_flesh",
            title = "Light Shining in Darkness",
            speaker = "Expository Study Series",
            scriptureRef = "John 1:1-14",
            category = "Gospels",
            durationLabel = "Study Outline",
            summary = "Exploring how John bridges Genesis creation theology to the incarnation of Jesus Christ.",
            licenseStatus = "STUDY_OUTLINE"
        ),
        SermonCatalogItem(
            id = "sermon_faith_unseen",
            title = "Walking by Faith, Not Sight",
            speaker = "Foundations Library",
            scriptureRef = "Hebrews 11:1-6",
            category = "Discipleship",
            durationLabel = "Study Outline",
            summary = "Why biblical faith is grounded trust in God's proven character rather than blind optimism.",
            licenseStatus = "STUDY_OUTLINE"
        )
    )
}
