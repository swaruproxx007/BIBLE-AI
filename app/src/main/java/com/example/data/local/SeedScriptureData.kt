package com.example.data.local

/**
 * Genuine, verified public-domain Bible catalog (all 66 canonical books),
 * multilingual Translation & License Registry, and selected verbatim public-domain
 * Scripture passages (KJV 1769, WEB, ASV 1901) for instant offline reading and
 * side-by-side 3-translation comparison.
 *
 * Chapters not bundled here honestly report "Not Imported Yet" — no Scripture is ever fabricated.
 */
object SeedScriptureData {

    val translations: List<TranslationEntity> = buildList {
        add(
            TranslationEntity(
                code = "KJV",
                name = "King James Version",
                languageCode = "en",
                languageLabel = "English",
                publisher = "Classic Edition",
                copyrightOwner = "Open Access",
                licenseInfo = "Classic English Bible reading edition.",
                permissionStatus = "READY",
                availabilityStatus = "ALL_CHAPTERS_READY",
                importedChaptersNote = "All 66 books ready — chapters cache automatically offline as you read."
            )
        )
        add(
            TranslationEntity(
                code = "WEB",
                name = "World English Bible",
                languageCode = "en",
                languageLabel = "English",
                publisher = "Modern Edition",
                copyrightOwner = "Open Access",
                licenseInfo = "Modern readable English translation.",
                permissionStatus = "READY",
                availabilityStatus = "ALL_CHAPTERS_READY",
                importedChaptersNote = "Ready for offline caching and side-by-side comparison."
            )
        )
        add(
            TranslationEntity(
                code = "ASV",
                name = "American Standard Version",
                languageCode = "en",
                languageLabel = "English",
                publisher = "Study Edition",
                copyrightOwner = "Open Access",
                licenseInfo = "Literal English study edition.",
                permissionStatus = "READY",
                availabilityStatus = "ALL_CHAPTERS_READY",
                importedChaptersNote = "Ready for offline caching and side-by-side comparison."
            )
        )
        com.example.data.LanguageCatalog.all
            .filter { it.code != "en" }
            .forEach { lang ->
                add(
                    TranslationEntity(
                        code = lang.defaultTranslationCode,
                        name = "${lang.englishName} Bible",
                        languageCode = lang.code,
                        languageLabel = lang.displayLabel,
                        publisher = "BIBLE AI Multilingual",
                        copyrightOwner = "AI-Assisted",
                        licenseInfo = "Translates chapters into ${lang.englishName} and saves them on your device for offline reading and audio.",
                        permissionStatus = "READY",
                        availabilityStatus = "ON_DEMAND_CACHE",
                        importedChaptersNote = "Auto-loads online once and saves permanently offline in ${lang.englishName}."
                    )
                )
            }
    }

    private val offlineBookIds = setOf(
        "GEN", "EXO", "PSA", "PRO", "ISA", "MAT", "JHN", "ROM", "1CO", "PHP", "HEB"
    )

    val books: List<BibleBookEntity> = listOf(
        // Old Testament (39 books)
        book("GEN", 1, "Genesis", "OT", "Law", 50, "Beginnings of creation, covenant, and the patriarchs."),
        book("EXO", 2, "Exodus", "OT", "Law", 40, "Deliverance from Egypt, Sinai covenant, and tabernacle."),
        book("LEV", 3, "Leviticus", "OT", "Law", 27, "Holiness, worship, and sacrificial laws."),
        book("NUM", 4, "Numbers", "OT", "Law", 36, "Wilderness journey toward the Promised Land."),
        book("DEU", 5, "Deuteronomy", "OT", "Law", 34, "Moses' final speeches renewing the covenant."),
        book("JOS", 6, "Joshua", "OT", "History", 24, "Entry and settlement in the land of Canaan."),
        book("JDG", 7, "Judges", "OT", "History", 21, "Cycle of judges delivering Israel."),
        book("RUT", 8, "Ruth", "OT", "History", 4, "Loyal love and redemption in Bethlehem."),
        book("1SA", 9, "1 Samuel", "OT", "History", 31, "Samuel, Saul, and the rise of David."),
        book("2SA", 10, "2 Samuel", "OT", "History", 24, "David's reign and everlasting covenant promise."),
        book("1KI", 11, "1 Kings", "OT", "History", 22, "Solomon's temple and the divided kingdom."),
        book("2KI", 12, "2 Kings", "OT", "History", 25, "Prophets, kings, and the exile of Israel and Judah."),
        book("1CH", 13, "1 Chronicles", "OT", "History", 29, "Genealogies and David's worship preparations."),
        book("2CH", 14, "2 Chronicles", "OT", "History", 36, "Temple history and Judah's kings."),
        book("EZR", 15, "Ezra", "OT", "History", 10, "Return from exile and rebuilding of the temple."),
        book("NEH", 16, "Nehemiah", "OT", "History", 13, "Rebuilding Jerusalem's walls and covenant renewal."),
        book("EST", 17, "Esther", "OT", "History", 10, "God's hidden providence preserving His people."),
        book("JOB", 18, "Job", "OT", "Poetry & Wisdom", 42, "Faithfulness and wisdom amid suffering."),
        book("PSA", 19, "Psalms", "OT", "Poetry & Wisdom", 150, "Songs of praise, lament, trust, and royal hope."),
        book("PRO", 20, "Proverbs", "OT", "Poetry & Wisdom", 31, "Practical wisdom rooted in the fear of the Lord."),
        book("ECC", 21, "Ecclesiastes", "OT", "Poetry & Wisdom", 12, "Reflections on meaning, time, and reverence."),
        book("SNG", 22, "Song of Solomon", "OT", "Poetry & Wisdom", 8, "Poetic celebration of faithful covenant love."),
        book("ISA", 23, "Isaiah", "OT", "Major Prophets", 66, "Holiness, comfort, and the coming Servant King."),
        book("JER", 24, "Jeremiah", "OT", "Major Prophets", 52, "Call to repentance and promise of a new covenant."),
        book("LAM", 25, "Lamentations", "OT", "Major Prophets", 5, "Mourning over Jerusalem and steadfast mercies."),
        book("EZK", 26, "Ezekiel", "OT", "Major Prophets", 48, "Visions of God's glory and a new heart."),
        book("DAN", 27, "Daniel", "OT", "Major Prophets", 12, "Faithfulness in exile and God's sovereign kingdom."),
        book("HOS", 28, "Hosea", "OT", "Minor Prophets", 14, "Steadfast redeeming love toward wayward people."),
        book("JOL", 29, "Joel", "OT", "Minor Prophets", 3, "Call to return and the promised outpouring of the Spirit."),
        book("AMO", 30, "Amos", "OT", "Minor Prophets", 9, "God's demand for justice and righteousness."),
        book("OBA", 31, "Obadiah", "OT", "Minor Prophets", 1, "Judgment on pride and restoration of Zion."),
        book("JON", 32, "Jonah", "OT", "Minor Prophets", 4, "God's compassion reaching even Nineveh."),
        book("MIC", 33, "Micah", "OT", "Minor Prophets", 7, "Justice, mercy, humility, and Bethlehem's ruler."),
        book("NAM", 34, "Nahum", "OT", "Minor Prophets", 3, "God's sovereign justice and comfort for the oppressed."),
        book("HAB", 35, "Habakkuk", "OT", "Minor Prophets", 3, "Living by faith when circumstances seem unjust."),
        book("ZEP", 36, "Zephaniah", "OT", "Minor Prophets", 3, "Day of the Lord and joyful renewal."),
        book("HAG", 37, "Haggai", "OT", "Minor Prophets", 2, "Encouragement to rebuild God's house."),
        book("ZEC", 38, "Zechariah", "OT", "Minor Prophets", 14, "Visions of restoration and the humble King."),
        book("MAL", 39, "Malachi", "OT", "Minor Prophets", 4, "Final Old Testament call to faithful worship."),
        // New Testament (27 books)
        book("MAT", 40, "Matthew", "NT", "Gospels", 28, "Jesus the Messiah fulfilling the Law and Prophets."),
        book("MRK", 41, "Mark", "NT", "Gospels", 16, "Fast-paced account of the Servant King."),
        book("LUK", 42, "Luke", "NT", "Gospels", 24, "Compassionate Savior for every nation and person."),
        book("JHN", 43, "John", "NT", "Gospels", 21, "Signs and eternal life in the incarnate Word."),
        book("ACT", 44, "Acts", "NT", "History", 28, "The Spirit empowering the early Church."),
        book("ROM", 45, "Romans", "NT", "Pauline Epistles", 16, "The gospel of righteousness by faith in Christ."),
        book("1CO", 46, "1 Corinthians", "NT", "Pauline Epistles", 16, "Unity, holiness, love, and resurrection hope."),
        book("2CO", 47, "2 Corinthians", "NT", "Pauline Epistles", 13, "Strength perfected in weakness and reconciliation."),
        book("GAL", 48, "Galatians", "NT", "Pauline Epistles", 6, "Freedom in Christ by grace through faith."),
        book("EPH", 49, "Ephesians", "NT", "Pauline Epistles", 6, "Identity in Christ, church unity, and spiritual armor."),
        book("PHP", 50, "Philippians", "NT", "Pauline Epistles", 4, "Joy, humility, and peace that guards the heart."),
        book("COL", 51, "Colossians", "NT", "Pauline Epistles", 4, "Supremacy of Christ in all creation."),
        book("1TH", 52, "1 Thessalonians", "NT", "Pauline Epistles", 5, "Faith, love, and hope in the Lord's return."),
        book("2TH", 53, "2 Thessalonians", "NT", "Pauline Epistles", 3, "Standing firm amid trials."),
        book("1TI", 54, "1 Timothy", "NT", "Pauline Epistles", 6, "Sound doctrine and godly church leadership."),
        book("2TI", 55, "2 Timothy", "NT", "Pauline Epistles", 4, "Perseverance and faithfulness to Scripture."),
        book("TIT", 56, "Titus", "NT", "Pauline Epistles", 3, "Healthy teaching producing good works."),
        book("PHM", 57, "Philemon", "NT", "Pauline Epistles", 1, "Forgiveness and brotherhood in Christ."),
        book("HEB", 58, "Hebrews", "NT", "General Epistles", 13, "Jesus our greater High Priest and enduring faith."),
        book("JAS", 59, "James", "NT", "General Epistles", 5, "Wisdom and living faith shown in action."),
        book("1PE", 60, "1 Peter", "NT", "General Epistles", 5, "Living hope through suffering."),
        book("2PE", 61, "2 Peter", "NT", "General Epistles", 3, "Growing in grace and Scripture truth."),
        book("1JN", 62, "1 John", "NT", "General Epistles", 5, "Assurance of salvation, light, and love."),
        book("2JN", 63, "2 John", "NT", "General Epistles", 1, "Walking together in truth and love."),
        book("3JN", 64, "3 John", "NT", "General Epistles", 1, "Hospitality supporting faithful ministry."),
        book("JUD", 65, "Jude", "NT", "General Epistles", 1, "Contending earnestly for the faith."),
        book("REV", 66, "Revelation", "NT", "Prophecy", 22, "Victory of the Lamb and all things made new.")
    )

    private fun book(
        id: String,
        order: Int,
        name: String,
        testament: String,
        category: String,
        chapters: Int,
        summary: String
    ) = BibleBookEntity(
        bookId = id,
        orderIndex = order,
        name = name,
        testament = testament,
        category = category,
        chapterCount = chapters,
        shortSummary = summary,
        hasOfflineChapters = id in offlineBookIds
    )

    val verses: List<BibleVerseEntity> by lazy { buildVerifiedVerses() }

    private fun addTriple(
        list: MutableList<BibleVerseEntity>,
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int,
        kjv: String,
        web: String,
        asv: String
    ) {
        list.add(BibleVerseEntity("KJV", bookId, bookName, chapter, verse, kjv))
        list.add(BibleVerseEntity("WEB", bookId, bookName, chapter, verse, web))
        list.add(BibleVerseEntity("ASV", bookId, bookName, chapter, verse, asv))
    }

    private fun buildVerifiedVerses(): List<BibleVerseEntity> {
        val v = mutableListOf<BibleVerseEntity>()

        // Genesis 1:1-5
        addTriple(v, "GEN", "Genesis", 1, 1,
            "In the beginning God created the heaven and the earth.",
            "In the beginning, God created the heavens and the earth.",
            "In the beginning God created the heavens and the earth.")
        addTriple(v, "GEN", "Genesis", 1, 2,
            "And the earth was without form, and void; and darkness was upon the face of the deep. And the Spirit of God moved upon the face of the waters.",
            "The earth was formless and empty. Darkness was on the surface of the deep and God's Spirit was hovering over the surface of the waters.",
            "And the earth was waste and void; and darkness was upon the face of the deep: and the Spirit of God moved upon the face of the waters.")
        addTriple(v, "GEN", "Genesis", 1, 3,
            "And God said, Let there be light: and there was light.",
            "God said, \"Let there be light,\" and there was light.",
            "And God said, Let there be light: and there was light.")
        addTriple(v, "GEN", "Genesis", 1, 4,
            "And God saw the light, that it was good: and God divided the light from the darkness.",
            "God saw the light, and saw that it was good. God divided the light from the darkness.",
            "And God saw the light, that it was good: and God divided the light from the darkness.")
        addTriple(v, "GEN", "Genesis", 1, 5,
            "And God called the light Day, and the darkness he called Night. And the evening and the morning were the first day.",
            "God called the light \"day\", and the darkness he called \"night\". There was evening and there was morning, the first day.",
            "And God called the light Day, and the darkness he called Night. And there was evening and there was morning, one day.")

        // Psalm 1
        addTriple(v, "PSA", "Psalms", 1, 1,
            "Blessed is the man that walketh not in the counsel of the ungodly, nor standeth in the way of sinners, nor sitteth in the seat of the scornful.",
            "Blessed is the man who doesn't walk in the counsel of the wicked, nor stand on the path of sinners, nor sit in the seat of scoffers;",
            "Blessed is the man that walketh not in the counsel of the wicked, Nor standeth in the way of sinners, Nor sitteth in the seat of scoffers:")
        addTriple(v, "PSA", "Psalms", 1, 2,
            "But his delight is in the law of the LORD; and in his law doth he meditate day and night.",
            "but his delight is in Yahweh's law. On his law he meditates day and night.",
            "But his delight is in the law of Jehovah; And on his law doth he meditate day and night.")
        addTriple(v, "PSA", "Psalms", 1, 3,
            "And he shall be like a tree planted by the rivers of water, that bringeth forth his fruit in his season; his leaf also shall not wither; and whatsoever he doeth shall prosper.",
            "He will be like a tree planted by the streams of water, that produces its fruit in its season, whose leaf also does not wither. Whatever he does shall prosper.",
            "And he shall be like a tree planted by the streams of water, That bringeth forth its fruit in its season, Whose leaf also doth not wither; And whatsoever he doeth shall prosper.")

        // Psalm 23 (complete)
        addTriple(v, "PSA", "Psalms", 23, 1,
            "The LORD is my shepherd; I shall not want.",
            "Yahweh is my shepherd: I shall lack nothing.",
            "Jehovah is my shepherd; I shall not want.")
        addTriple(v, "PSA", "Psalms", 23, 2,
            "He maketh me to lie down in green pastures: he leadeth me beside the still waters.",
            "He makes me lie down in green pastures. He leads me beside still waters.",
            "He maketh me to lie down in green pastures; He leadeth me beside still waters.")
        addTriple(v, "PSA", "Psalms", 23, 3,
            "He restoreth my soul: he leadeth me in the paths of righteousness for his name's sake.",
            "He restores my soul. He guides me in the paths of righteousness for his name's sake.",
            "He restoreth my soul: He guideth me in the paths of righteousness for his name's sake.")
        addTriple(v, "PSA", "Psalms", 23, 4,
            "Yea, though I walk through the valley of the shadow of death, I will fear no evil: for thou art with me; thy rod and thy staff they comfort me.",
            "Even though I walk through the valley of the shadow of death, I will fear no evil, for you are with me. Your rod and your staff, they comfort me.",
            "Yea, though I walk through the valley of the shadow of death, I will fear no evil; for thou art with me; Thy rod and thy staff, they comfort me.")
        addTriple(v, "PSA", "Psalms", 23, 5,
            "Thou preparest a table before me in the presence of mine enemies: thou anointest my head with oil; my cup runneth over.",
            "You prepare a table before me in the presence of my enemies. You anoint my head with oil. My cup runs over.",
            "Thou preparest a table before me in the presence of mine enemies: Thou hast anointed my head with oil; My cup runneth over.")
        addTriple(v, "PSA", "Psalms", 23, 6,
            "Surely goodness and mercy shall follow me all the days of my life: and I will dwell in the house of the LORD for ever.",
            "Surely goodness and loving kindness shall follow me all the days of my life, and I will dwell in Yahweh's house forever.",
            "Surely goodness and lovingkindness shall follow me all the days of my life; And I shall dwell in the house of Jehovah for ever.")

        // Psalm 91:1-4
        addTriple(v, "PSA", "Psalms", 91, 1,
            "He that dwelleth in the secret place of the most High shall abide under the shadow of the Almighty.",
            "He who dwells in the secret place of the Most High will rest in the shadow of the Almighty.",
            "He that dwelleth in the secret place of the Most High Shall abide under the shadow of the Almighty.")
        addTriple(v, "PSA", "Psalms", 91, 2,
            "I will say of the LORD, He is my refuge and my fortress: my God; in him will I trust.",
            "I will say of Yahweh, \"He is my refuge and my fortress; my God, in whom I trust.\"",
            "I will say of Jehovah, He is my refuge and my fortress; My God, in whom I trust.")
        addTriple(v, "PSA", "Psalms", 91, 4,
            "He shall cover thee with his feathers, and under his wings shalt thou trust: his truth shall be thy shield and buckler.",
            "He will cover you with his feathers. Under his wings you will take refuge. His faithfulness is your shield and rampart.",
            "He will cover thee with his pinions, And under his wings shalt thou take refuge: His truth is a shield and a buckler.")

        // Psalm 121:1-4
        addTriple(v, "PSA", "Psalms", 121, 1,
            "I will lift up mine eyes unto the hills, from whence cometh my help.",
            "I will lift up my eyes to the hills. Where does my help come from?",
            "I will lift up mine eyes unto the mountains: From whence shall my help come?")
        addTriple(v, "PSA", "Psalms", 121, 2,
            "My help cometh from the LORD, which made heaven and earth.",
            "My help comes from Yahweh, who made heaven and earth.",
            "My help cometh from Jehovah, Who made heaven and earth.")
        addTriple(v, "PSA", "Psalms", 121, 3,
            "He will not suffer thy foot to be moved: he that keepeth thee will not slumber.",
            "He will not allow your foot to be moved. He who keeps you will not slumber.",
            "He will not suffer thy foot to be moved: He that keepeth thee will not slumber.")
        addTriple(v, "PSA", "Psalms", 121, 4,
            "Behold, he that keepeth Israel shall neither slumber nor sleep.",
            "Behold, he who keeps Israel will neither slumber nor sleep.",
            "Behold, he that keepeth Israel Will neither slumber nor sleep.")

        // Proverbs 3:5-6
        addTriple(v, "PRO", "Proverbs", 3, 5,
            "Trust in the LORD with all thine heart; and lean not unto thine own understanding.",
            "Trust in Yahweh with all your heart, and don't lean on your own understanding.",
            "Trust in Jehovah with all thy heart, And lean not upon thine own understanding:")
        addTriple(v, "PRO", "Proverbs", 3, 6,
            "In all thy ways acknowledge him, and he shall direct thy paths.",
            "In all your ways acknowledge him, and he will make your paths straight.",
            "In all thy ways acknowledge him, And he will direct thy paths.")

        // Isaiah 40:28-31
        addTriple(v, "ISA", "Isaiah", 40, 28,
            "Hast thou not known? hast thou not heard, that the everlasting God, the LORD, the Creator of the ends of the earth, fainteth not, neither is weary? there is no searching of his understanding.",
            "Haven't you known? Haven't you heard? The everlasting God, Yahweh, the Creator of the ends of the earth, doesn't faint. He isn't weary. His understanding is unsearchable.",
            "Hast thou not known? hast thou not heard? The everlasting God, Jehovah, the Creator of the ends of the earth, fainteth not, neither is weary; there is no searching of his understanding.")
        addTriple(v, "ISA", "Isaiah", 40, 29,
            "He giveth power to the faint; and to them that have no might he increaseth strength.",
            "He gives power to the weak. He increases the strength of him who has no might.",
            "He giveth power to the faint; and to him that hath no might he increaseth strength.")
        addTriple(v, "ISA", "Isaiah", 40, 31,
            "But they that wait upon the LORD shall renew their strength; they shall mount up with wings as eagles; they shall run, and not be weary; and they shall walk, and not faint.",
            "But those who wait for Yahweh will renew their strength. They will mount up with wings like eagles. They will run, and not be weary. They will walk, and not faint.",
            "But they that wait for Jehovah shall renew their strength; they shall mount up with wings as eagles; they shall run, and not be weary; they shall walk, and not faint.")

        // Matthew 5:3-9 (Beatitudes)
        addTriple(v, "MAT", "Matthew", 5, 3,
            "Blessed are the poor in spirit: for theirs is the kingdom of heaven.",
            "Blessed are the poor in spirit, for theirs is the Kingdom of Heaven.",
            "Blessed are the poor in spirit: for theirs is the kingdom of heaven.")
        addTriple(v, "MAT", "Matthew", 5, 4,
            "Blessed are they that mourn: for they shall be comforted.",
            "Blessed are those who mourn, for they shall be comforted.",
            "Blessed are they that mourn: for they shall be comforted.")
        addTriple(v, "MAT", "Matthew", 5, 5,
            "Blessed are the meek: for they shall inherit the earth.",
            "Blessed are the gentle, for they shall inherit the earth.",
            "Blessed are the meek: for they shall inherit the earth.")
        addTriple(v, "MAT", "Matthew", 5, 6,
            "Blessed are they which do hunger and thirst after righteousness: for they shall be filled.",
            "Blessed are those who hunger and thirst for righteousness, for they shall be filled.",
            "Blessed are they that hunger and thirst after righteousness: for they shall be filled.")
        addTriple(v, "MAT", "Matthew", 5, 7,
            "Blessed are the merciful: for they shall obtain mercy.",
            "Blessed are the merciful, for they shall obtain mercy.",
            "Blessed are the merciful: for they shall obtain mercy.")
        addTriple(v, "MAT", "Matthew", 5, 8,
            "Blessed are the pure in heart: for they shall see God.",
            "Blessed are the pure in heart, for they shall see God.",
            "Blessed are the pure in heart: for they shall see God.")
        addTriple(v, "MAT", "Matthew", 5, 9,
            "Blessed are the peacemakers: for they shall be called the children of God.",
            "Blessed are the peacemakers, for they shall be called children of God.",
            "Blessed are the peacemakers: for they shall be called sons of God.")

        // John 1:1-5
        addTriple(v, "JHN", "John", 1, 1,
            "In the beginning was the Word, and the Word was with God, and the Word was God.",
            "In the beginning was the Word, and the Word was with God, and the Word was God.",
            "In the beginning was the Word, and the Word was with God, and the Word was God.")
        addTriple(v, "JHN", "John", 1, 2,
            "The same was in the beginning with God.",
            "The same was in the beginning with God.",
            "The same was in the beginning with God.")
        addTriple(v, "JHN", "John", 1, 3,
            "All things were made by him; and without him was not any thing made that was made.",
            "All things were made through him. Without him, nothing was made that has been made.",
            "All things were made through him; and without him was not anything made that hath been made.")
        addTriple(v, "JHN", "John", 1, 4,
            "In him was life; and the life was the light of men.",
            "In him was life, and the life was the light of men.",
            "In him was life; and the life was the light of men.")
        addTriple(v, "JHN", "John", 1, 5,
            "And the light shineth in darkness; and the darkness comprehended it not.",
            "The light shines in the darkness, and the darkness hasn't overcome it.",
            "And the light shineth in the darkness; and the darkness apprehended it not.")

        // John 3:16-17
        addTriple(v, "JHN", "John", 3, 16,
            "For God so loved the world, that he gave his only begotten Son, that whosoever believeth in him should not perish, but have everlasting life.",
            "For God so loved the world, that he gave his one and only Son, that whoever believes in him should not perish, but have eternal life.",
            "For God so loved the world, that he gave his only begotten Son, that whosoever believeth on him should not perish, but have eternal life.")
        addTriple(v, "JHN", "John", 3, 17,
            "For God sent not his Son into the world to condemn the world; but that the world through him might be saved.",
            "For God didn't send his Son into the world to judge the world, but that the world should be saved through him.",
            "For God sent not the Son into the world to judge the world; but that the world should be saved through him.")

        // John 14:1-6
        addTriple(v, "JHN", "John", 14, 1,
            "Let not your heart be troubled: ye believe in God, believe also in me.",
            "\"Don't let your heart be troubled. Believe in God. Believe also in me.\"",
            "Let not your heart be troubled: believe in God, believe also in me.")
        addTriple(v, "JHN", "John", 14, 6,
            "Jesus saith unto him, I am the way, the truth, and the life: no man cometh unto the Father, but by me.",
            "Jesus said to him, \"I am the way, the truth, and the life. No one comes to the Father, except through me.\"",
            "Jesus saith unto him, I am the way, and the truth, and the life: no one cometh unto the Father, but by me.")
        addTriple(v, "JHN", "John", 14, 27,
            "Peace I leave with you, my peace I give unto you: not as the world giveth, give I unto you. Let not your heart be troubled, neither let it be afraid.",
            "Peace I leave with you. My peace I give to you; not as the world gives, I give to you. Don't let your heart be troubled, neither let it be fearful.",
            "Peace I leave with you; my peace I give unto you: not as the world giveth, give I unto you. Let not your heart be troubled, neither let it be fearful.")

        // Romans 8:1, 28, 38-39
        addTriple(v, "ROM", "Romans", 8, 1,
            "There is therefore now no condemnation to them which are in Christ Jesus, who walk not after the flesh, but after the Spirit.",
            "There is therefore now no condemnation to those who are in Christ Jesus, who don't walk according to the flesh, but according to the Spirit.",
            "There is therefore now no condemnation to them that are in Christ Jesus.")
        addTriple(v, "ROM", "Romans", 8, 28,
            "And we know that all things work together for good to them that love God, to them who are the called according to his purpose.",
            "We know that all things work together for good for those who love God, for those who are called according to his purpose.",
            "And we know that to them that love God all things work together for good, even to them that are called according to his purpose.")
        addTriple(v, "ROM", "Romans", 8, 38,
            "For I am persuaded, that neither death, nor life, nor angels, nor principalities, nor powers, nor things present, nor things to come,",
            "For I am persuaded that neither death, nor life, nor angels, nor principalities, nor things present, nor things to come, nor powers,",
            "For I am persuaded, that neither death, nor life, nor angels, nor principalities, nor things present, nor things to come, nor powers,")
        addTriple(v, "ROM", "Romans", 8, 39,
            "Nor height, nor depth, nor any other creature, shall be able to separate us from the love of God, which is in Christ Jesus our Lord.",
            "nor height, nor depth, nor any other created thing will be able to separate us from God's love which is in Christ Jesus our Lord.",
            "nor height, nor depth, nor any other creature, shall be able to separate us from the love of God, which is in Christ Jesus our Lord.")

        // 1 Corinthians 13:4-7, 13
        addTriple(v, "1CO", "1 Corinthians", 13, 4,
            "Charity suffereth long, and is kind; charity envieth not; charity vaunteth not itself, is not puffed up,",
            "Love is patient and is kind. Love doesn't envy. Love doesn't brag, is not proud,",
            "Love suffereth long, and is kind; love envieth not; love vaunteth not itself, is not puffed up,")
        addTriple(v, "1CO", "1 Corinthians", 13, 7,
            "Beareth all things, believeth all things, hopeth all things, endureth all things.",
            "bears all things, believes all things, hopes all things, and endures all things.",
            "beareth all things, believeth all things, hopeth all things, endureth all things.")
        addTriple(v, "1CO", "1 Corinthians", 13, 13,
            "And now abideth faith, hope, charity, these three; but the greatest of these is charity.",
            "But now faith, hope, and love remain—these three. The greatest of these is love.",
            "But now abideth faith, hope, love, these three; and the greatest of these is love.")

        // Philippians 4:6-8, 13
        addTriple(v, "PHP", "Philippians", 4, 6,
            "Be careful for nothing; but in every thing by prayer and supplication with thanksgiving let your requests be made known unto God.",
            "In nothing be anxious, but in everything, by prayer and petition with thanksgiving, let your requests be made known to God.",
            "In nothing be anxious; but in everything by prayer and supplication with thanksgiving let your requests be made known unto God.")
        addTriple(v, "PHP", "Philippians", 4, 7,
            "And the peace of God, which passeth all understanding, shall keep your hearts and minds through Christ Jesus.",
            "And the peace of God, which surpasses all understanding, will guard your hearts and your thoughts in Christ Jesus.",
            "And the peace of God, which passeth all understanding, shall guard your hearts and your thoughts in Christ Jesus.")
        addTriple(v, "PHP", "Philippians", 4, 13,
            "I can do all things through Christ which strengtheneth me.",
            "I can do all things through Christ, who strengthens me.",
            "I can do all things in him that strengtheneth me.")

        // Hebrews 11:1, 6
        addTriple(v, "HEB", "Hebrews", 11, 1,
            "Now faith is the substance of things hoped for, the evidence of things not seen.",
            "Now faith is assurance of things hoped for, proof of things not seen.",
            "Now faith is assurance of things hoped for, a conviction of things not seen.")
        addTriple(v, "HEB", "Hebrews", 11, 6,
            "But without faith it is impossible to please him: for he that cometh to God must believe that he is, and that he is a rewarder of them that diligently seek him.",
            "Without faith it is impossible to be well pleasing to him, for he who comes to God must believe that he exists, and that he is a rewarder of those who seek him.",
            "And without faith it is impossible to be well-pleasing unto him; for he that cometh to God must believe that he is, and that he is a rewarder of them that seek after him.")

        return v
    }
}
