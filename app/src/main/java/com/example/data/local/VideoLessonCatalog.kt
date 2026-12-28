package com.example.data.local

data class VideoLessonStep(
    val stepNumber: Int,
    val heading: String,
    val visualTheme: String,
    val iconKey: String,
    val scriptureRef: String,
    val scriptureQuote: String,
    val narration: String,
    val keyTakeaway: String,
    val durationSec: Int = 10
)

data class VideoLesson(
    val id: String,
    val title: String,
    val category: String,
    val instructor: String,
    val estimatedMinutes: Int,
    val scriptureRef: String,
    val description: String,
    val youtubeQuery: String,
    val steps: List<VideoLessonStep>
)

object VideoLessonCatalog {

    val categories: List<String> = listOf(
        "All",
        "Foundations",
        "Old Testament",
        "Life of Jesus",
        "Gospels & Parables",
        "Apostles & Epistles",
        "Prayer & Faith",
        "Children & Family"
    )

    val lessons: List<VideoLesson> = listOf(
        VideoLesson(
            id = "lesson_genesis_creation",
            title = "Genesis 1 — Light & Creation",
            category = "Old Testament",
            instructor = "Armor Of The Lord Ministries",
            estimatedMinutes = 4,
            scriptureRef = "Genesis 1:1-5",
            description = "Step-by-step teaching on God's creative Word, bringing order out of darkness, and how Genesis 1 points to Christ.",
            youtubeQuery = "Genesis 1 creation Bible lesson explainer",
            steps = listOf(
                VideoLessonStep(
                    stepNumber = 1,
                    heading = "In the Beginning",
                    visualTheme = "dawn",
                    iconKey = "star",
                    scriptureRef = "Genesis 1:1",
                    scriptureQuote = "In the beginning God created the heaven and the earth.",
                    narration = "Before anything existed, God stood eternal, sovereign, and full of purpose. Scripture opens by reminding us that creation is not an accident — it flows from God's intentional love.",
                    keyTakeaway = "God is the Author and Sustainer of all life.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 2,
                    heading = "Light Over Darkness",
                    visualTheme = "sanctuary",
                    iconKey = "light",
                    scriptureRef = "Genesis 1:3-4",
                    scriptureQuote = "And God said, Let there be light: and there was light.",
                    narration = "With a single spoken word, God parted darkness and filled the void with light. Whenever God speaks into our chaotic seasons, clarity and hope follow.",
                    keyTakeaway = "God's Word still brings light into dark seasons.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 3,
                    heading = "Made in His Image",
                    visualTheme = "olive",
                    iconKey = "heart",
                    scriptureRef = "Genesis 1:27",
                    scriptureQuote = "So God created man in his own image.",
                    narration = "Every human being carries dignity, worth, and purpose because we are shaped in the image of our Creator to love, steward, and reflect His goodness.",
                    keyTakeaway = "You are created with value, dignity, and purpose.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 4,
                    heading = "Connection to John 1",
                    visualTheme = "crown",
                    iconKey = "cross",
                    scriptureRef = "John 1:1-5",
                    scriptureQuote = "In him was life; and the life was the light of men.",
                    narration = "John opens his Gospel with the very words of Genesis 1. The Word through whom light shone in creation stepped into human history as Jesus Christ.",
                    keyTakeaway = "Jesus is the living Word and Light of the world.",
                    durationSec = 11
                )
            )
        ),
        VideoLesson(
            id = "lesson_psalm23_shepherd",
            title = "Psalm 23 — The Good Shepherd",
            category = "Foundations",
            instructor = "Armor Of The Lord Ministries",
            estimatedMinutes = 5,
            scriptureRef = "Psalm 23:1-6",
            description = "Walk verse by verse through David's song of comfort, guidance, courage in the valley, and everlasting hope.",
            youtubeQuery = "Psalm 23 study Bible teaching",
            steps = listOf(
                VideoLessonStep(
                    stepNumber = 1,
                    heading = "I Shall Not Want",
                    visualTheme = "olive",
                    iconKey = "shield",
                    scriptureRef = "Psalm 23:1",
                    scriptureQuote = "The LORD is my shepherd; I shall not want.",
                    narration = "Because David cared for sheep himself, he knew a flock thrives only when a faithful shepherd watches closely. With the LORD leading, our deepest needs are held in His hands.",
                    keyTakeaway = "Contentment begins with trusting who leads you.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 2,
                    heading = "Green Pastures & Still Waters",
                    visualTheme = "sea",
                    iconKey = "compass",
                    scriptureRef = "Psalm 23:2-3",
                    scriptureQuote = "He leadeth me beside the still waters. He restoreth my soul.",
                    narration = "Sheep avoid rushing currents because their wool weighs them down. God invites weary hearts beside quiet streams to restore strength, peace, and direction.",
                    keyTakeaway = "True rest is a gift received in God's presence.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 3,
                    heading = "Walking Through the Valley",
                    visualTheme = "desert",
                    iconKey = "flame",
                    scriptureRef = "Psalm 23:4",
                    scriptureQuote = "For thou art with me; thy rod and thy staff they comfort me.",
                    narration = "Notice how David shifts from 'He' to 'Thou' in the darkest valley. Hard seasons often bring us into closer, personal awareness of God standing right beside us.",
                    keyTakeaway = "God does not leave you alone in the valley.",
                    durationSec = 11
                ),
                VideoLessonStep(
                    stepNumber = 4,
                    heading = "Goodness & Mercy Forever",
                    visualTheme = "dawn",
                    iconKey = "crown",
                    scriptureRef = "Psalm 23:6",
                    scriptureQuote = "Surely goodness and mercy shall follow me all the days of my life.",
                    narration = "The Hebrew word implies mercy actively pursuing you. Whether on sunlit hillsides or shadowed paths, God's covenant house is your eternal destination.",
                    keyTakeaway = "God's mercy follows you every single day.",
                    durationSec = 10
                )
            )
        ),
        VideoLesson(
            id = "lesson_sermon_mount",
            title = "Sermon on the Mount — The Beatitudes",
            category = "Life of Jesus",
            instructor = "Armor Of The Lord Ministries",
            estimatedMinutes = 5,
            scriptureRef = "Matthew 5:1-12",
            description = "Discover how Jesus turned worldly values upside down by blessing the humble, merciful, and peacemakers.",
            youtubeQuery = "Sermon on the Mount Matthew 5 Beatitudes teaching",
            steps = listOf(
                VideoLessonStep(
                    stepNumber = 1,
                    heading = "A New Kingdom Manifesto",
                    visualTheme = "dawn",
                    iconKey = "book",
                    scriptureRef = "Matthew 5:1-2",
                    scriptureQuote = "He went up into a mountain... and taught them.",
                    narration = "Like Moses on Sinai, Jesus climbed a hillside overlooking Galilee to reveal the heart of God's Kingdom — not just outward rules, but transformed hearts.",
                    keyTakeaway = "Jesus cares deeply about the posture of our hearts.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 2,
                    heading = "Poor in Spirit & Meek",
                    visualTheme = "scroll",
                    iconKey = "heart",
                    scriptureRef = "Matthew 5:3-5",
                    scriptureQuote = "Blessed are the poor in spirit: for theirs is the kingdom of heaven.",
                    narration = "Being poor in spirit means knowing we depend completely on God's grace. Humility opens the door that pride keeps closed.",
                    keyTakeaway = "Humility invites God's Kingdom power.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 3,
                    heading = "Merciful & Pure in Heart",
                    visualTheme = "sanctuary",
                    iconKey = "light",
                    scriptureRef = "Matthew 5:7-8",
                    scriptureQuote = "Blessed are the merciful: for they shall obtain mercy.",
                    narration = "Forgiven people learn to forgive. When mercy shapes our words and choices, we reflect the character of our Heavenly Father clearly.",
                    keyTakeaway = "Receiving grace trains us to show mercy.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 4,
                    heading = "Children of God as Peacemakers",
                    visualTheme = "olive",
                    iconKey = "star",
                    scriptureRef = "Matthew 5:9",
                    scriptureQuote = "Blessed are the peacemakers: for they shall be called the children of God.",
                    narration = "Peacemakers do not avoid conflict silently; they build bridges of truth, patience, and reconciliation wherever division appears.",
                    keyTakeaway = "Bring Christ's peace into your home and community.",
                    durationSec = 10
                )
            )
        ),
        VideoLesson(
            id = "lesson_prodigal_son",
            title = "Parable of the Prodigal Son",
            category = "Gospels & Parables",
            instructor = "Armor Of The Lord Ministries",
            estimatedMinutes = 4,
            scriptureRef = "Luke 15:11-32",
            description = "See the lavish compassion of the Father running toward a returning child and warning against silent resentment.",
            youtubeQuery = "Parable of the Prodigal Son Luke 15 teaching",
            steps = listOf(
                VideoLessonStep(
                    stepNumber = 1,
                    heading = "Leaving Home",
                    visualTheme = "desert",
                    iconKey = "compass",
                    scriptureRef = "Luke 15:13",
                    scriptureQuote = "And wasted his substance with riotous living.",
                    narration = "The younger son chased freedom away from his father's house, only to discover emptiness when the gifts ran out.",
                    keyTakeaway = "Distance from the Father never satisfies the soul.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 2,
                    heading = "Coming to Himself",
                    visualTheme = "scroll",
                    iconKey = "light",
                    scriptureRef = "Luke 15:17-18",
                    scriptureQuote = "I will arise and go to my father.",
                    narration = "True repentance starts when we stop hiding and turn honestly back toward home, trusting God's heart more than our excuses.",
                    keyTakeaway = "No failure is too far to turn back to God.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 3,
                    heading = "The Father Runs",
                    visualTheme = "cross",
                    iconKey = "heart",
                    scriptureRef = "Luke 15:20",
                    scriptureQuote = "His father saw him, and had compassion, and ran, and fell on his neck.",
                    narration = "While the son was still far away, the Father ran to embrace him — restoring him with a robe, ring, and celebration.",
                    keyTakeaway = "God welcomes repentant hearts with joyful grace.",
                    durationSec = 11
                )
            )
        ),
        VideoLesson(
            id = "lesson_romans8_victory",
            title = "Romans 8 — No Condemnation",
            category = "Apostles & Epistles",
            instructor = "Armor Of The Lord Ministries",
            estimatedMinutes = 5,
            scriptureRef = "Romans 8:1-39",
            description = "Learn how life in the Spirit replaces fear and guilt with unshakable security in Christ's love.",
            youtubeQuery = "Romans 8 Bible study teaching",
            steps = listOf(
                VideoLessonStep(
                    stepNumber = 1,
                    heading = "Freedom From Guilt",
                    visualTheme = "cross",
                    iconKey = "shield",
                    scriptureRef = "Romans 8:1",
                    scriptureQuote = "There is therefore now no condemnation to them which are in Christ Jesus.",
                    narration = "Paul anchors the believer's identity in Christ's finished work: forgiveness is not fragile probation — it is complete freedom.",
                    keyTakeaway = "In Christ, your past does not define your future.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 2,
                    heading = "Working Together for Good",
                    visualTheme = "dawn",
                    iconKey = "star",
                    scriptureRef = "Romans 8:28",
                    scriptureQuote = "All things work together for good to them that love God.",
                    narration = "God does not call pain good, yet He masterfully weaves even difficult chapters into Christlike character and testimony.",
                    keyTakeaway = "God wastes nothing entrusted to Him.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 3,
                    heading = "Nothing Can Separate Us",
                    visualTheme = "crown",
                    iconKey = "flame",
                    scriptureRef = "Romans 8:38-39",
                    scriptureQuote = "Nothing shall be able to separate us from the love of God.",
                    narration = "Neither trouble, distance, nor tomorrow can break God's grip on His children. Stand firm in His steadfast love.",
                    keyTakeaway = "Christ's love holds you secure forever.",
                    durationSec = 11
                )
            )
        ),
        VideoLesson(
            id = "lesson_prayer_phil4",
            title = "Philippians 4 — Praying Through Anxiety",
            category = "Prayer & Faith",
            instructor = "Armor Of The Lord Ministries",
            estimatedMinutes = 4,
            scriptureRef = "Philippians 4:4-8",
            description = "Practical steps from Paul's prison letter to replace worry with prayer, thanksgiving, and guarded peace.",
            youtubeQuery = "Philippians 4 6 7 prayer peace Bible study",
            steps = listOf(
                VideoLessonStep(
                    stepNumber = 1,
                    heading = "Bring Everything in Prayer",
                    visualTheme = "sanctuary",
                    iconKey = "heart",
                    scriptureRef = "Philippians 4:6",
                    scriptureQuote = "In everything by prayer and supplication with thanksgiving let your requests be made known unto God.",
                    narration = "Paul invites us to turn every worry into an honest conversation with God, mixed with gratitude for how He has carried us before.",
                    keyTakeaway = "Trade quiet worrying for honest prayer.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 2,
                    heading = "Peace That Guards the Heart",
                    visualTheme = "sea",
                    iconKey = "shield",
                    scriptureRef = "Philippians 4:7",
                    scriptureQuote = "And the peace of God... shall keep your hearts and minds through Christ Jesus.",
                    narration = "The Greek word for 'keep' describes a sentinel standing guard. God's peace protects your heart even while circumstances stay loud.",
                    keyTakeaway = "God's peace guards your mind like a watchman.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 3,
                    heading = "Focus on What Is True",
                    visualTheme = "olive",
                    iconKey = "light",
                    scriptureRef = "Philippians 4:8",
                    scriptureQuote = "Whatsoever things are true, honest, just, pure... think on these things.",
                    narration = "Where your thoughts linger shapes your peace. Fill your mind daily with Scripture, gratitude, and encouraging truth.",
                    keyTakeaway = "Guard your mind with truth and praise.",
                    durationSec = 10
                )
            )
        ),
        VideoLesson(
            id = "lesson_kids_good_samaritan",
            title = "The Good Samaritan — Kindness in Action",
            category = "Children & Family",
            instructor = "Armor Of The Lord Ministries",
            estimatedMinutes = 3,
            scriptureRef = "Luke 10:25-37",
            description = "A warm family-friendly Bible class teaching kids and parents how to love neighbors with brave kindness.",
            youtubeQuery = "Good Samaritan Luke 10 Bible story for kids",
            steps = listOf(
                VideoLessonStep(
                    stepNumber = 1,
                    heading = "Who Is My Neighbor?",
                    visualTheme = "desert",
                    iconKey = "compass",
                    scriptureRef = "Luke 10:29-30",
                    scriptureQuote = "A certain man went down from Jerusalem to Jericho.",
                    narration = "Jesus told a story about a traveler who was hurt along a dangerous road and needed someone willing to stop and help.",
                    keyTakeaway = "Every person who needs kindness is our neighbor.",
                    durationSec = 9
                ),
                VideoLessonStep(
                    stepNumber = 2,
                    heading = "Choosing Compassion",
                    visualTheme = "dawn",
                    iconKey = "heart",
                    scriptureRef = "Luke 10:33-34",
                    scriptureQuote = "When he saw him, he had compassion on him.",
                    narration = "When others hurried past, a Samaritan paused, bandaged the traveler's wounds, and cared for him generously.",
                    keyTakeaway = "Love means stopping to help, even when inconvenient.",
                    durationSec = 10
                ),
                VideoLessonStep(
                    stepNumber = 3,
                    heading = "Go and Do Likewise",
                    visualTheme = "olive",
                    iconKey = "star",
                    scriptureRef = "Luke 10:37",
                    scriptureQuote = "Then said Jesus unto him, Go, and do thou likewise.",
                    narration = "At school, work, or home, small acts of kindness show God's big love to people around us every single day.",
                    keyTakeaway = "Show God's kindness with your hands today.",
                    durationSec = 9
                )
            )
        )
    )

    fun byId(id: String): VideoLesson? = lessons.firstOrNull { it.id == id }
}
