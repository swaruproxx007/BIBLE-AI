package com.example.data.local

import java.util.Calendar

data class DailyCalendarEntry(
    val dayOfYear: Int,
    val dateLabel: String,
    val theme: String,
    val verseRef: String,
    val verseText: String,
    val reflection: String,
    val prayer: String
)

/**
 * Provides a deterministic day-by-day calendar Scripture message for every day of the year
 * (days 1..366) plus an offline canonical reading-plan sequence generator when AI is offline.
 */
object DailyCalendarCatalog {

    private val coreCalendarMessages: List<Triple<String, String, String>> = listOf(
        Triple("Psalm 23:1-3 (KJV)", "The LORD is my shepherd; I shall not want. He maketh me to lie down in green pastures: he leadeth me beside the still waters.", "Rest in the Shepherd who leads before you walk."),
        Triple("John 3:16 (KJV)", "For God so loved the world, that he gave his only begotten Son, that whosoever believeth in him should not perish, but have everlasting life.", "God's love is personal, costly, and eternal."),
        Triple("Proverbs 3:5-6 (KJV)", "Trust in the LORD with all thine heart; and lean not unto thine own understanding. In all thy ways acknowledge him, and he shall direct thy paths.", "Surrender the next step and let wisdom direct your way."),
        Triple("Philippians 4:6-7 (WEB)", "In nothing be anxious, but in everything, by prayer and petition with thanksgiving, let your requests be made known to God.", "Swap recurring worry for thanksgiving-filled prayer."),
        Triple("Romans 8:28 (KJV)", "And we know that all things work together for good to them that love God, to them who are the called according to his purpose.", "Even unanswered chapters sit inside God's faithful purpose."),
        Triple("Isaiah 40:31 (KJV)", "But they that wait upon the LORD shall renew their strength; they shall mount up with wings as eagles; they shall run, and not be weary; and they shall walk, and not faint.", "Waiting on God restores deeper endurance than rushing."),
        Triple("John 14:6 (KJV)", "Jesus saith unto him, I am the way, the truth, and the life: no man cometh unto the Father, but by me.", "Walk closely with Christ today as your truth and life."),
        Triple("Psalm 121:1-2 (KJV)", "I will lift up mine eyes unto the hills, from whence cometh my help. My help cometh from the LORD, which made heaven and earth.", "Look upward before looking around at the challenge."),
        Triple("Matthew 5:14 (KJV)", "Ye are the light of the world. A city that is set on an hill cannot be hid.", "Carry quiet gentleness and truth wherever you step today."),
        Triple("Psalm 91:1-2 (KJV)", "He that dwelleth in the secret place of the most High shall abide under the shadow of the Almighty. I will say of the LORD, He is my refuge and my fortress: my God; in him will I trust.", "Dwell close to God's shelter rather than visiting only in storms."),
        Triple("1 Corinthians 13:4 (KJV)", "Charity suffereth long, and is kind; charity envieth not; charity vaunteth not itself, is not puffed up.", "Practice patient kindness in one small conversation today."),
        Triple("Hebrews 11:1 (KJV)", "Now faith is the substance of things hoped for, the evidence of things not seen.", "Faith anchors your heart in God's promise before sight catches up."),
        Triple("Genesis 1:1 (KJV)", "In the beginning God created the heaven and the earth.", "Every beginning belongs to the Creator who speaks order into darkness."),
        Triple("John 1:4-5 (ASV)", "In him was life; and the life was the light of men. And the light shineth in the darkness; and the darkness apprehended it not.", "Christ's dawn remains stronger than every shadow."),
        Triple("Psalm 1:1-2 (KJV)", "Blessed is the man that walketh not in the counsel of the ungodly... But his delight is in the law of the LORD; and in his law doth he meditate day and night.", "Root your thoughts deeply in Scripture like a tree by water."),
        Triple("Philippians 4:13 (KJV)", "I can do all things through Christ which strengtheneth me.", "Strength for obedience flows from abiding in Christ.")
    )

    private val themes = listOf(
        "Peace & Refuge", "God's Love", "Wisdom & Guidance", "Overcoming Anxiety",
        "Purpose & Hope", "Renewed Strength", "Walking with Jesus", "Help from Above",
        "Shining Light", "Protection", "Patient Love", "Living Faith",
        "New Beginnings", "Victory of Light", "Rooted in the Word", "Strength in Christ"
    )

    private val canonicalSequence = listOf(
        "Genesis 1", "Psalm 1", "Psalm 8", "Psalm 19", "Psalm 23", "Psalm 27", "Psalm 34", "Psalm 46",
        "Psalm 51", "Psalm 62", "Psalm 91", "Psalm 103", "Psalm 121", "Psalm 139", "Proverbs 3",
        "Proverbs 4", "Proverbs 16", "Isaiah 40", "Isaiah 53", "Isaiah 55", "Matthew 5", "Matthew 6",
        "Matthew 7", "Matthew 11", "Mark 4", "Luke 10", "Luke 15", "John 1", "John 3", "John 4",
        "John 10", "John 14", "John 15", "John 17", "Acts 1", "Acts 2", "Romans 5", "Romans 8",
        "Romans 12", "1 Corinthians 13", "2 Corinthians 5", "Galatians 5", "Ephesians 2", "Ephesians 6",
        "Philippians 4", "Colossians 3", "1 Thessalonians 5", "2 Timothy 3", "Hebrews 11", "Hebrews 12",
        "James 1", "1 Peter 5", "1 John 4", "Revelation 21"
    )

    private val monthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun entryForDate(year: Int, monthZeroBased: Int, dayOfMonth: Int): DailyCalendarEntry {
        val cal = Calendar.getInstance().apply {
            set(year, monthZeroBased, dayOfMonth, 12, 0, 0)
        }
        val doy = cal.get(Calendar.DAY_OF_YEAR)
        val idx = (doy - 1) % coreCalendarMessages.size
        val (ref, text, refl) = coreCalendarMessages[idx]
        val theme = themes[idx]
        val dateLabel = "${monthNames[monthZeroBased.coerceIn(0, 11)]} $dayOfMonth, $year (Day $doy)"
        return DailyCalendarEntry(
            dayOfYear = doy,
            dateLabel = dateLabel,
            theme = theme,
            verseRef = ref,
            verseText = text,
            reflection = refl,
            prayer = "Lord, thank You for Your Word on $dateLabel. Help me live out '$theme' faithfully today. Amen."
        )
    }

    fun generateOfflineReadingSchedule(theme: String, totalDays: Int): List<String> {
        val lower = theme.lowercase()
        val pool = when {
            "psalm" in lower || "peace" in lower || "comfort" in lower ->
                canonicalSequence.filter { it.startsWith("Psalm") || it.startsWith("Philippians") || it.startsWith("Isaiah 40") }
            "gospel" in lower || "jesus" in lower || "life" in lower ->
                canonicalSequence.filter { it.startsWith("Matthew") || it.startsWith("Mark") || it.startsWith("Luke") || it.startsWith("John") }
            "wisdom" in lower || "proverb" in lower ->
                canonicalSequence.filter { it.startsWith("Proverbs") || it.startsWith("James") || it.startsWith("Psalm 1") }
            "prayer" in lower || "faith" in lower ->
                canonicalSequence.filter { it.startsWith("Psalm") || it.startsWith("Hebrews") || it.startsWith("Romans") || it.startsWith("Matthew 6") }
            else -> canonicalSequence
        }.ifEmpty { canonicalSequence }

        val count = totalDays.coerceIn(1, 366)
        return (0 until count).map { dayIdx ->
            val passage = pool[dayIdx % pool.size]
            "Day ${dayIdx + 1}: $passage"
        }
    }
}
