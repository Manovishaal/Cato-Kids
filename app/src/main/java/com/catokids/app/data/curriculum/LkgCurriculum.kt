package com.catokids.app.data.curriculum

import com.catokids.app.data.model.*
import com.catokids.app.data.model.LkgAction.*

/** Canva Level 2 books, checked 2026-11-17. Reading and Written remain separate sequences. */
internal object LkgCurriculum {
    private const val ENGLISH = "DAG4HA3c4Vo"
    private const val WRITTEN = "DAG4aNqAX5Q"
    private const val MATH = "DAG4xcntoyA"
    private const val EVS = "DAG44Kct39A"
    private val writtenOrder = "LITJFVWXZCODAGQENMHUYBPKRS"

    private fun LessonBuilder.chapter(id: String, title: String, activity: String, book: String,
        pages: IntRange, rounds: List<GameRound>) {
        val bookTitle = when (book) { ENGLISH -> "LKG English"; WRITTEN -> "LKG Written"; MATH -> "LKG Math"; else -> "LKG EVS" }
        lesson(id, title, subtitle = activity, description = rounds.first().prompt,
            game = GameType.QUIZ, intro = activity, rounds = rounds, activity = activity,
            workbook = WorkbookRef(book, bookTitle, pages.first, pages.last))
    }

    val letterLand = lessons(SubjectId.LETTER_LAND, Grade.LKG) {
        chapter("picture_post", "Pictures A to D", "Picture post office", ENGLISH, 4..4,
            listOf(choose("apple", "Post the picture that begins with A.", "Apple" to "🍎", "Ball" to "⚽", "Cat" to "🐱"),
                choose("dog", "Post the picture that begins with D.", "Dog" to "🐶", "Cup" to "☕", "Bus" to "🚌")))
        chapter("picture_memory", "Pictures E to H", "Picture memory picnic", ENGLISH, 5..5,
            listOf(memory("picnic", "Turn over two cards. Find the same picture.", "Egg" to "🥚", "Fish" to "🐟", "Grapes" to "🍇"),
                choose("hat", "Find the picture that begins with H.", "Hat" to "🎩", "Egg" to "🥚", "Fish" to "🐟")))
        chapter("sound_safari", "Pictures I to L", "Listen on safari", ENGLISH, 6..6,
            listOf(choose("lion", "Listen: lion. Find its picture.", "Lion" to "🦁", "Key" to "🔑", "Ice cream" to "🍦"),
                choose("key", "Listen: key. Find its first letter.", "K" to "", "I" to "", "J" to "")))
        chapter("picture_bridges", "Pictures M to P", "Letter picture bridges", ENGLISH, 7..7,
            listOf(connect("bridge", "Join each picture to its first letter.",
                MatchPair("Moon", "M", "🌙"), MatchPair("Nose", "N", "👃"), MatchPair("Orange", "O", "🍊"), MatchPair("Pig", "P", "🐷"))))
        chapter("letter_cupboards", "Pictures Q to T", "Letter cupboards", ENGLISH, 8..8,
            listOf(sort("cupboards", "Put each picture in its letter cupboard.",
                BucketItem("Queen", "👸", "Q"), BucketItem("Rabbit", "🐰", "R"), BucketItem("Sun", "☀️", "S"), BucketItem("Tree", "🌳", "T"))))
        chapter("picture_detective", "Pictures U to X", "Picture detective", ENGLISH, 9..9,
            listOf(hunt("van", "Find both vans.", listOf(Option("Van 1", "🚐", true), Option("Watch", "⌚"), Option("Van 2", "🚐", true), Option("Umbrella", "☂️"))),
                choose("x", "Box has an X at the end. Find X.", "X" to "", "W" to "", "V" to "")))
        chapter("alphabet_finish", "Pictures Y and Z", "Alphabet stepping stones", ENGLISH, 10..10,
            listOf(sequence("yz", "Step from Y to Z.", listOf("Y", "Z")),
                choose("zebra", "Find the picture that begins with Z.", "Zebra" to "🦓", "Yak" to "🐂", "Lion" to "🦁")))
        chapter("sound_train", "Letter sounds", "Sound train tickets", ENGLISH, 11..11,
            listOf(choose("s", "Sun begins with sss. Find S.", "S" to "", "M" to "", "T" to ""),
                choose("m", "Moon begins with mmm. Find M.", "M" to "", "S" to "", "P" to ""),
                choose("b", "Ball begins with b. Find B.", "B" to "", "D" to "", "P" to "")))
        chapter("same_pictures", "Pictures that match", "Twin picture windows", ENGLISH, 12..15,
            listOf(memory("twins", "Open the windows and find picture twins.", "Ball" to "⚽", "Truck" to "🚚", "Sheep" to "🐑")))
        chapter("vowels", "Meet the vowels", "Vowel garden", ENGLISH, 16..21,
            listOf(hunt("vowel", "Pick all five vowels from the garden.", "AEIOUBMS".map { Option(it.toString(), correct = it in "AEIOU") }),
                sort("vowel_pic", "Put the pictures beside their vowel.", BucketItem("Apple", "🍎", "A"), BucketItem("Egg", "🥚", "E"), BucketItem("Orange", "🍊", "O"))))
        chapter("beginning_sounds", "First sounds", "Sound fishing pond", ENGLISH, 22..25,
            listOf(choose("fish", "Catch the picture that begins with F.", "Fish" to "🐟", "Moon" to "🌙", "Lion" to "🦁"),
                choose("rabbit", "Catch the picture that begins with R.", "Rabbit" to "🐰", "Ball" to "⚽", "Dog" to "🐶")))
        chapter("colour_parrot", "Parrot and apple", "Colour studio", ENGLISH, 26..27,
            listOf(colour("parrot", "Colour the parrot green.", "🦜", "Green"), colour("apple", "Colour the apple red.", "🍎", "Red")))
        chapter("first_words", "My first words", "Word treasure chests", ENGLISH, 28..29,
            listOf(connect("words", "Listen to a word. Find its picture partner.", MatchPair("ball", "Ball", "⚽"), MatchPair("book", "Book", "📕"), MatchPair("cat", "Cat", "🐱")),
                choose("tree", "Find the word tree.", "tree" to "", "ball" to "", "cat" to "")))
        chapter("articles", "A and an", "Little word lunchboxes", ENGLISH, 30..33,
            listOf(sort("articles", "Listen. An apple. A ball. Put the pictures in a or an.", BucketItem("apple", "🍎", "an"), BucketItem("egg", "🥚", "an"), BucketItem("ball", "⚽", "a"), BucketItem("cat", "🐱", "a")),
                choose("uniform", "We say a uniform. Choose the little word.", "a" to "", "an" to "")))
        chapter("word_match", "Words and pictures", "Word sticker album", ENGLISH, 34..41,
            listOf(connect("album", "Put each word beside its picture.", MatchPair("horse", "Horse", "🐴"), MatchPair("carrot", "Carrot", "🥕"), MatchPair("moon", "Moon", "🌙")),
                memory("word_twins", "Find matching word cards.", "fan" to "", "cat" to "", "dog" to "")))
        chapter("this", "This is close to me", "This sentence workshop", ENGLISH, 42..47,
            listOf(sentence("box", "Build: This is a box.", "This is a box", "📦"), sentence("egg", "Build: This is an egg.", "This is an egg", "🥚")))
        chapter("that", "That is over there", "That sentence telescope", ENGLISH, 48..55,
            listOf(sentence("dog", "Build: That is a dog.", "That is a dog", "🐶"), sentence("orange", "Build: That is an orange.", "That is an orange", "🍊")))
        chapter("pronouns", "He, she and it", "Pronoun puppet stage", ENGLISH, 56..59,
            listOf(choose("she", "Mum is at work. She is at work. Pick she.", "She" to "", "He" to "", "It" to ""),
                choose("he", "Dad is a farmer. He is a farmer. Pick he.", "He" to "", "She" to "", "It" to ""),
                choose("it", "The car is red. It is red. Pick it.", "It" to "", "He" to "", "She" to "")))
        chapter("positions", "Where is it?", "Move the little ball", ENGLISH, 60..63,
            listOf(position("in", "Put the ball in the box.", "in"), position("on", "Put the ball on the box.", "on"), position("under", "Put the ball under the box.", "under")))
        chapter("reading_steps", "Growing sentences", "Sentence staircase", ENGLISH, 64..67,
            listOf(sequence("grow", "Grow the sentence, one step at a time.", listOf("A ball", "A blue ball", "A blue round ball")),
                sentence("rose", "Build: This is a red apple.", "This is a red apple", "🍎")))
        chapter("same_words", "Words I recognise", "Sight word memory", ENGLISH, 68..69,
            listOf(memory("sight", "Turn over the cards. Find the same words.", "this" to "", "she" to "", "the" to ""),
                choose("an", "An apple. Pick an.", "an" to "", "a" to "")))
        chapter("yes_no", "Yes or no?", "Yes no signal station", ENGLISH, 70..74,
            listOf(choose("sun", "Is the sun cold?", "No" to "", "Yes" to "").copy(emoji = "☀️", explanation = "The sun is hot."),
                choose("fish", "Can a fish swim?", "Yes" to "", "No" to "").copy(emoji = "🐟")))
        chapter("actions", "Action words", "Action word charades", ENGLISH, 75..78,
            listOf(connect("act", "Listen to the clue. Match the action word.", MatchPair("Move through water", "swim", "🐟"), MatchPair("Use a book", "read", "📕"), MatchPair("Have some water", "drink", "💧"))))
        chapter("little_stories", "Little stories", "Story scene builder", ENGLISH, 79..80,
            listOf(sequence("bee", "The bee flies to a flower, drinks, then flies away. Put the story in order.", listOf("Fly to flower", "Drink sweet juice", "Fly away")),
                sequence("help", "Help at home. First clean, then water, then rest.", listOf("Clean the room", "Water the plants", "Rest together"))))
        chapter("rabbit_path", "Rabbit's burrow", "Burrow trail", ENGLISH, 81..81,
            listOf(path("trail", "Help the rabbit follow 1, 2, 3, 4 to its burrow.", "🐰", listOf("1", "2", "3", "4"))))
        chapter("two_words", "Two-letter words", "Two letter word machine", ENGLISH, 82..82,
            listOf(word("am", "Build am.", "AM"), word("in", "Build in.", "IN"), word("on", "Build on.", "ON"), word("we", "Build we.", "WE")))
        chapter("rhymes", "Rhyme and move", "Rhyme rhythm parade", ENGLISH, 84..93,
            listOf(sequence("hop", "Listen, then tap the actions in order: hop, jump, stomp, clap.", listOf("Hop", "Jump", "Stomp", "Clap")),
                choose("boat", "Row, row, row your boat. What do we row?", "Boat" to "⛵", "Bus" to "🚌", "Car" to "🚗")))
        chapter("story_questions", "Listen and understand", "Story listening den", ENGLISH, 94..101,
            listOf(choose("mia", "Mia has a white cat. The cat plays with a ball. What does the cat play with?", "Ball" to "⚽", "Book" to "📕", "Car" to "🚗"),
                choose("farm", "On the farm, cows give milk and hens lay eggs. Which animal gives milk?", "Cow" to "🐄", "Hen" to "🐔", "Duck" to "🦆")))

        // A separate workbook starts here; never interleave its stroke order with A–Z reading.
        chapter("strokes", "Ready to write", "Road tracing warm up", WRITTEN, 2..5,
            listOf(trace("straight", "Trace the straight road.", "│"), trace("slant", "Trace the sloping road.", "/"), trace("curve", "Trace the curved road.", "C")))
        writtenOrder.chunked(5).forEachIndexed { index, letters ->
            val activity = listOf("Tall letter ladders", "Zigzag writing tracks", "Curved letter tunnels", "Letter mountain trails", "Loop letter ribbons", "Final letter spiral")[index]
            chapter("write_${index + 1}", "Write ${letters.toList().joinToString(" ")}", activity, WRITTEN,
                (6 + index * 5)..minOf(31, 10 + index * 5), letters.flatMap { c ->
                    listOf(trace("${c}_big", "Trace big $c.", c.toString()), trace("${c}_small", "Trace small ${c.lowercaseChar()}.", c.lowercaseChar().toString()))
                })
        }
        chapter("case_match", "Big and small partners", "Alphabet partner puzzle", WRITTEN, 32..33,
            listOf(connect("partners", "Join big letters to their small partners.", MatchPair("B", "b"), MatchPair("D", "d"), MatchPair("P", "p")),
                connect("partners2", "Find these small partners too.", MatchPair("L", "l"), MatchPair("I", "i"), MatchPair("T", "t"))))
        chapter("write_words", "Write little words", "Little word writing desk", WRITTEN, 34..40,
            listOf(trace("am", "Trace am.", "am"), word("by", "Build by, then say it.", "BY"), trace("in", "Trace in.", "in"), word("up", "Build up.", "UP")))
    }

    val numberLand = lessons(SubjectId.NUMBER_LAND, Grade.LKG) {
        chapter("big_small", "Big and small", "Size sorting shelf", MATH, 2..2,
            listOf(compare("size", "Tap the bigger apple.", "🍎", "size", 3, 1), compare("size2", "Tap the bigger ball.", "⚽", "size", 1, 3)))
        chapter("full_empty", "Full and empty", "Fill the picnic tray", MATH, 3..3,
            listOf(makeSet("full", "Fill the tray with four apples.", "🍎", 4), makeSet("empty", "Make the tray empty. Take every apple out.", "🍎", 0, 4)))
        chapter("tall_short", "Tall and short", "Tower builder", MATH, 4..4,
            listOf(compare("tower", "Tap the taller tower.", "", "height", 4, 2), compare("tower2", "Tap the taller tower.", "", "height", 2, 5)))
        chapter("long_short", "Long and short", "Ribbon measuring table", MATH, 5..5,
            listOf(compare("ribbon", "Tap the longer ribbon.", "", "length", 5, 2), compare("ribbon2", "Tap the longer ribbon.", "", "length", 1, 4)))
        chapter("heavy_light", "Heavy and light", "Balance scale lab", MATH, 6..6,
            listOf(compare("weight", "The heavy side goes down. Tap the heavy side.", "", "weight", 4, 1), compare("weight2", "Tap the heavy side.", "", "weight", 1, 3)))
        chapter("colours", "Nine colours", "Paint pot mixer", MATH, 7..7,
            listOf(colour("red", "Paint the balloon red.", "🎈", "Red"), colour("blue", "Paint the balloon blue.", "🎈", "Blue"), colour("yellow", "Paint the balloon yellow.", "🎈", "Yellow"), colour("green", "Paint the balloon green.", "🎈", "Green"), colour("orange", "Paint the balloon orange.", "🎈", "Orange"), colour("purple", "Paint the balloon purple.", "🎈", "Purple"), colour("pink", "Paint the balloon pink.", "🎈", "Pink"), colour("brown", "Paint the balloon brown.", "🎈", "Brown"), colour("black", "Paint the balloon black.", "🎈", "Black")))
        chapter("shapes2", "Six shapes", "Shape window hunt", MATH, 8..13,
            listOf(choose("circle", "Find the circle.", "Circle" to "⚪", "Square" to "🟥", "Triangle" to "🔺"),
                choose("rectangle", "Find the rectangle.", "Rectangle" to "▭", "Oval" to "⬭", "Diamond" to "🔷"),
                connect("shape_pair", "Join each shape to its name.", MatchPair("Square", "Four equal sides", "🟥"), MatchPair("Triangle", "Three sides", "🔺"), MatchPair("Oval", "Like an egg", "⬭"))))
        chapter("numbers_1_5", "Numbers 1 to 5", "Apple packing kitchen", MATH, 14..22,
            (1..5).map { makeSet("cookie_$it", "Pack $it apples in the tray.", "🍎", it) })
        chapter("match_qty", "Numbers and groups", "Number delivery vans", MATH, 23..26,
            listOf(connect("delivery", "Deliver each group to its number.", MatchPair("🍎", "1"), MatchPair("🍎🍎", "2"), MatchPair("🍎🍎🍎", "3")),
                makeSet("boxes", "Pack five apples.", "🍎", 5)))
        chapter("before_5", "Before and after to 5", "Number neighbour houses", MATH, 27..28,
            listOf(sequence("street", "Put the house numbers in order.", listOf("1", "2", "3", "4", "5")),
                choose("before", "Who lives before 4?", "3" to "", "2" to "", "5" to "")))
        chapter("shape_train", "Shapes in a train", "Shape train painter", MATH, 29..30,
            listOf(colour("train", "Paint the square window blue.", "🟥", "Blue"), makeSet("wheels", "The train needs four wheels. Make four.", "⚪", 4)))
        chapter("numbers_6_9", "Numbers 6 to 9", "Balloon bunch workshop", MATH, 31..38,
            (6..9).map { makeSet("balloon_$it", "Make a bunch of $it balloons.", "🎈", it) })
        chapter("zero", "Zero means none", "Empty basket rescue", MATH, 39..40,
            listOf(makeSet("none", "Take all the balls out. Zero means none.", "⚽", 0, 3), choose("zero", "Which number means none?", "0" to "", "1" to "", "3" to "")))
        chapter("number_names_9", "Groups and number names", "Number name memory fair", MATH, 41..44,
            listOf(connect("names", "Join the number to its name.", MatchPair("6", "Six"), MatchPair("7", "Seven"), MatchPair("8", "Eight"), MatchPair("9", "Nine")),
                memory("digits", "Find the matching number cards.", "6" to "", "7" to "", "9" to "")))
        chapter("before_after", "Before, after and between", "Missing number stepping path", MATH, 45..51,
            listOf(path("path", "Cross the stones in order, from five to nine.", "🐰", listOf("5", "6", "7", "8", "9")),
                choose("between", "What comes between 6 and 8?", "7" to "", "5" to "", "9" to "")))
        chapter("ten", "A bundle of ten", "Ten stick bundler", MATH, 52..53,
            listOf(tens("bundle", "Make ten: one bundle of ten and no loose sticks.", 10), makeSet("apples", "Fill two rows with ten apples.", "🍎", 10)))
        chapter("teens", "Numbers 11 to 20", "Tens and ones workshop", MATH, 54..62,
            (11..20).map { tens("t$it", "Build $it using tens and ones.", it) })
        chapter("numbers_21_50", "Numbers 21 to 50", "Number railway", MATH, 63..66,
            listOf(sequence("twenties", "Drive through 21 to 25 in order.", (21..25).map { it.toString() }),
                sequence("twenties_end", "Continue through 26 to 30.", (26..30).map { it.toString() }),
                sequence("thirties", "Drive through 31 to 35 in order.", (31..35).map { it.toString() }),
                sequence("thirties_end", "Continue through 36 to 40.", (36..40).map { it.toString() }),
                sequence("forties_start", "Drive through 41 to 45.", (41..45).map { it.toString() }),
                sequence("forties", "Drive through 46 to 50 in order.", (46..50).map { it.toString() }),
                tens("fifty", "Make 50 with five bundles of ten.", 50)))
        chapter("add_intro", "Put groups together", "Apple addition orchard", MATH, 67..70,
            listOf(makeSet("two_one", "Two apples and one apple make how many? Build the answer.", "🍎", 3).copy(glyph = "2 + 1"),
                makeSet("three_two", "Three apples and two apples. Build the answer.", "🍎", 5).copy(glyph = "3 + 2"),
                tens("twelve_three", "Twelve plus three is fifteen. Build fifteen.", 15).copy(glyph = "12 + 3")))
        chapter("number_dots", "Join and write numbers", "Number dot rocket", MATH, 71..73,
            listOf(path("dots", "Join one to six to launch the rocket.", "🚀", (1..6).map { it.toString() }), trace("twenty", "Trace twenty.", "20")))
        chapter("number_names", "Number names to ten", "Number word puzzle shop", MATH, 74..77,
            listOf(connect("words", "Match digits and number words.", MatchPair("1", "One"), MatchPair("5", "Five"), MatchPair("10", "Ten")), word("ten", "Build TEN.", "TEN"), word("six", "Build SIX.", "SIX")))
        chapter("number_colour", "Colour by number", "Number colour mosaic", MATH, 78..78,
            listOf(colour("one", "One means yellow. Paint tile one yellow.", "🟨", "Yellow").copy(glyph = "1 = Yellow"), colour("two", "Two means red. Paint tile two red.", "🟥", "Red").copy(glyph = "2 = Red")))
        chapter("skip_twos", "Count in twos", "Two step hopscotch", MATH, 79..80,
            listOf(path("hop", "Hop in twos: two, four, six, eight, ten.", "🐰", listOf("2", "4", "6", "8", "10")),
                sequence("twos", "Keep counting in twos to twenty.", listOf("12", "14", "16", "18", "20"))))
        chapter("days", "Days of the week", "Seven day wheel", MATH, 81..81,
            listOf(sequence("days", "Start with Sunday. Put the days in order.", listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"))))
        chapter("months", "Months of the year", "Birthday calendar train", MATH, 82..82,
            listOf(sequence("m1", "Start the year with January.", listOf("January", "February", "March", "April")), sequence("m2", "May comes next. Continue the calendar.", listOf("May", "June", "July", "August")), sequence("m3", "Finish the year, September to December.", listOf("September", "October", "November", "December"))))
        chapter("time", "O'clock time", "Move the clock hands", MATH, 83..86,
            (1..12).map { GameRound("clock$it", "Move the short hand to $it o'clock.", speak = "Make $it o'clock. The long hand stays at twelve.", count = it, lkg = LkgTask(CLOCK, instruction = "Tap a number to move the short hand. The long hand stays at twelve.", amount = it)) })
    }

    val knowMyWorld = lessons(SubjectId.KNOW_MY_WORLD, Grade.LKG) {
        chapter("my_family", "Me and my family", "Family photo board", EVS, 2..3,
            listOf(connect("family", "Listen and match the family words.", MatchPair("My mum", "Mother", "👩"), MatchPair("My dad", "Father", "👨"), MatchPair("My sister", "Sister", "👧"))))
        chapter("my_body", "My body parts", "Body clue detective", EVS, 4..7,
            listOf(choose("eyes", "Find what helps you see.", "Eyes" to "👀", "Ear" to "👂", "Nose" to "👃"), choose("hands", "Find what helps you clap.", "Hands" to "🖐️", "Foot" to "🦶", "Ear" to "👂")))
        chapter("family_members", "Family members", "Family word memory", EVS, 8..9,
            listOf(memory("relatives", "Find the matching family cards.", "Mother" to "👩", "Father" to "👨", "Child" to "👧")))
        chapter("my_home", "Rooms in my home", "Room tidy up", EVS, 10..15,
            listOf(sort("rooms", "Put each thing in its room.", BucketItem("Bed", "🛏️", "Bedroom"), BucketItem("Pillow", "", "Bedroom"), BucketItem("Cup", "☕", "Kitchen"), BucketItem("Spoon", "🥄", "Kitchen"), BucketItem("Television", "📺", "Living room"))))
        chapter("my_school", "Places at school", "School day route", EVS, 16..19,
            listOf(sequence("school_day", "Arrive, learn, play, then eat. Plan your school day.", listOf("School gate", "Classroom", "Playground", "Dining hall")),
                choose("classroom", "Where do we learn with our teacher?", "Classroom" to "🏫", "Kitchen" to "☕", "Bedroom" to "🛏️")))
        chapter("senses", "My five senses", "Sense discovery lab", EVS, 20..22,
            listOf(connect("senses", "Match each sense to the body part.", MatchPair("See", "Eyes", "👀"), MatchPair("Hear", "Ears", "👂"), MatchPair("Smell", "Nose", "👃")),
                connect("senses2", "Two more senses.", MatchPair("Taste", "Tongue", "👅"), MatchPair("Feel", "Skin", "🖐️"))))
        chapter("school_path", "The way to school", "School path finder", EVS, 23..23,
            listOf(path("school", "Follow home, road, school gate, classroom.", "👧", listOf("Home", "Road", "School gate", "Classroom"))))
        chapter("daily_routine", "Morning to night", "Daily routine ribbon", EVS, 24..25,
            listOf(sequence("day", "Make a day: wake up, brush, school, then bed.", listOf("Wake up", "Brush teeth", "Go to school", "Go to bed"))))
        chapter("fruits", "Fruits", "Fruit market basket", EVS, 26..26,
            listOf(hunt("fruit", "Collect all the fruits.", listOf(Option("Apple", "🍎", true), Option("Banana", "🍌", true), Option("Carrot", "🥕"), Option("Grapes", "🍇", true), Option("Potato", "🥔")))))
        chapter("vegetables", "Vegetables", "Vegetable stall memory", EVS, 27..27,
            listOf(memory("veg", "Turn over the cards and find vegetable twins.", "Carrot" to "🥕", "Potato" to "🥔", "Onion" to "🧅")))
        chapter("trees", "Trees around us", "Tree fruit partners", EVS, 28..29,
            listOf(connect("tree", "Match the tree with what grows on it.", MatchPair("Mango tree", "Mango", "🥭"), MatchPair("Coconut tree", "Coconut", "🥥"), MatchPair("Banana plant", "Banana", "🍌"))))
        chapter("plant_types", "Types of plants", "Plant nursery shelves", EVS, 30..31,
            listOf(sort("plants", "Trees have trunks. Climbers need support. Creepers spread on the ground. Sort the plants.", BucketItem("Mango tree", "🌳", "Tree"), BucketItem("Grape vine", "🍇", "Climber"), BucketItem("Watermelon plant", "🍉", "Creeper"))))
        chapter("animals", "Wild and domestic animals", "Farm and forest gates", EVS, 32..33,
            listOf(sort("habitat", "Send domestic animals to the farm and wild animals to the forest.", BucketItem("Cow", "🐄", "Farm"), BucketItem("Goat", "🐐", "Farm"), BucketItem("Lion", "🦁", "Forest"), BucketItem("Elephant", "🐘", "Forest"))))
        chapter("animal_gifts", "Things animals give us", "Animal thank you parcels", EVS, 34..35,
            listOf(connect("gifts", "Match the animal with what we get.", MatchPair("Cow", "Milk", "🐄"), MatchPair("Hen", "Eggs", "🐔"), MatchPair("Sheep", "Wool", "🐑"), MatchPair("Bee", "Honey", "🐝"))))
        chapter("animal_sounds", "Animal sounds", "Animal sound studio", EVS, 36..37,
            listOf(choose("moo", "Moo, moo. Find the animal.", "Cow" to "🐄", "Cat" to "🐱", "Dog" to "🐶"), choose("meow", "Meow, meow. Find the animal.", "Cat" to "🐱", "Sheep" to "🐑", "Hen" to "🐔"), choose("quack", "Quack, quack. Find the animal.", "Duck" to "🦆", "Horse" to "🐴", "Bee" to "🐝")))
        chapter("animal_homes", "Where animals live", "Animal home delivery", EVS, 38..41,
            listOf(connect("homes", "Help each animal find its home.", MatchPair("Rabbit", "Burrow", "🐰"), MatchPair("Bear", "Cave", "🐻"), MatchPair("Monkey", "Tree", "🐵"), MatchPair("Fish", "Water", "🐟"))))
        chapter("young_ones", "Animals and young ones", "Baby animal reunion", EVS, 42..45,
            listOf(connect("babies", "Join each grown animal to its baby name.", MatchPair("Lion", "Cub", "🦁"), MatchPair("Elephant", "Calf", "🐘"), MatchPair("Zebra", "Foal", "🦓"))))
        chapter("insects", "Little insects", "Insect explorer magnifier", EVS, 46..47,
            listOf(hunt("bugs", "Find the insects. Leave the birds and animals.", listOf(Option("Bee", "🐝", true), Option("Butterfly", "🦋", true), Option("Ant", "🐜", true), Option("Bird", "🐦"), Option("Cat", "🐱")))))
        chapter("reptiles", "Meet the reptiles", "Reptile rock pool", EVS, 48..49,
            listOf(hunt("reptiles", "Find the reptiles. A frog is an amphibian, so leave it.", listOf(Option("Snake", "🐍", true), Option("Crocodile", "🐊", true), Option("Turtle", "🐢", true), Option("Frog", "🐸"), Option("Fish", "🐟")))))
        chapter("national_symbols", "Symbols of India", "India discovery album", EVS, 50..53,
            listOf(connect("india", "Match the symbols of India.", MatchPair("National animal", "Tiger", "🐅"), MatchPair("National flower", "Lotus", "🪷"), MatchPair("National fruit", "Mango", "🥭")),
                colour("lotus", "Paint the lotus pink.", "🪷", "Pink")))
        chapter("scavenger", "Garden scavenger hunt", "Nature treasure trail", EVS, 54..55,
            listOf(hunt("nature", "Collect a leaf, a flower and a feather.", listOf(Option("Leaf", "🍃", true), Option("Flower", "🌻", true), Option("Feather", "🪶", true), Option("Car", "🚗"), Option("Book", "📕")))))
        chapter("helpers", "People who help us", "Helper tool station", EVS, 56..59,
            listOf(connect("helpers", "Find the helper for each job.", MatchPair("Grows food", "Farmer", "👨‍🌾"), MatchPair("Teaches children", "Teacher", "👩‍🏫"), MatchPair("Puts out fires", "Firefighter", "👨‍🚒")),
                connect("helpers2", "Find these helpers too.", MatchPair("Cooks food", "Chef", "👩‍🍳"), MatchPair("Keeps us safe", "Police officer", "👮"))))
        chapter("transport", "Air, water and land", "Travel ticket harbour", EVS, 60..65,
            listOf(sort("travel", "Send each vehicle to air, water or land.", BucketItem("Plane", "✈️", "Air"), BucketItem("Helicopter", "🚁", "Air"), BucketItem("Boat", "⛵", "Water"), BucketItem("Ship", "🚢", "Water"), BucketItem("Bus", "🚌", "Land"), BucketItem("Car", "🚗", "Land")),
                colour("balloon", "Paint the hot air balloon red.", "🎈", "Red")))
        chapter("town", "Places around me", "Town errand planner", EVS, 66..68,
            listOf(connect("town", "Where would you go? Join the errand to the place.", MatchPair("Borrow books", "Library", "📚"), MatchPair("See a doctor", "Hospital", "🏥"), MatchPair("Report a fire", "Fire station", "👨‍🚒")),
                sequence("errand", "First borrow a book, then buy fruit, then play. Plan the trip.", listOf("Library", "Grocery shop", "Park"))))
        chapter("body_rhymes", "Sing, point and move", "Body movement parade", EVS, 69..74,
            listOf(sequence("body", "Point in order: head, shoulders, knees, toes.", listOf("Head", "Shoulders", "Knees", "Toes")),
                choose("spider", "The spider climbs up. Rain washes it down. What helps dry the rain?", "Sun" to "☀️", "Moon" to "🌙", "Snow" to "❄️")))
    }

    val all get() = letterLand + numberLand + knowMyWorld
}

// Helpers keep every round explicit and serialisable; no answer is derived from UI text.
private fun choose(id: String, prompt: String, answer: Pair<String, String>, vararg others: Pair<String, String>) =
    pickRound(id, prompt, prompt, answer, others.toList()).copy(lkg = LkgTask(PICK, instruction = "Listen, then tap your answer."))
private fun hunt(id: String, prompt: String, options: List<Option>) =
    GameRound(id, prompt, speak = prompt, options = options, lkg = LkgTask(HUNT, instruction = "Find all the pictures asked for."))
private fun memory(id: String, prompt: String, vararg pictures: Pair<String, String>) =
    GameRound(id, prompt, speak = prompt, options = pictures.map { Option(it.first, it.second) }, lkg = LkgTask(MEMORY, instruction = "Turn two cards. Remember where they are."))
private fun connect(id: String, prompt: String, vararg pairs: MatchPair) =
    matchRound(id, prompt, pairs.toList()).copy(lkg = LkgTask(CONNECT, instruction = "Tap a card on the left, then its partner."))
private fun sort(id: String, prompt: String, vararg items: BucketItem) =
    sortRound(id, prompt, items.map { it.bucket }.distinct(), items.toList()).copy(lkg = LkgTask(SORT, instruction = "Choose a picture, then choose its home."))
private fun sequence(id: String, prompt: String, pieces: List<String>) =
    GameRound(id, prompt, speak = prompt, lkg = LkgTask(ORDER, pieces, "Tap the cards in order. Listen to each card."))
private fun sentence(id: String, prompt: String, text: String, emoji: String) =
    GameRound(id, prompt, speak = prompt, emoji = emoji, lkg = LkgTask(SENTENCE, text.split(" "), "Build the sentence from left to right."))
private fun word(id: String, prompt: String, text: String) =
    GameRound(id, prompt, speak = prompt, target = text, lkg = LkgTask(WORD, text.map { it.toString() }, "Tap the letters to build the word."))
private fun trace(id: String, prompt: String, glyph: String) =
    traceRound(id, glyph, prompt, speak = prompt).copy(lkg = LkgTask(TRACE, instruction = "Follow the pale line with your finger."))
private fun makeSet(id: String, prompt: String, emoji: String, target: Int, initial: Int = 0) =
    GameRound(id, prompt, speak = prompt, emoji = emoji, count = target, lkg = LkgTask(MAKE_SET, instruction = "Tap a space to add. Tap a picture to take it out.", amount = target, otherAmount = initial))
private fun tens(id: String, prompt: String, target: Int) =
    GameRound(id, prompt, speak = prompt, count = target, lkg = LkgTask(TENS, instruction = "Add bundles of ten and loose ones.", amount = target))
private fun position(id: String, prompt: String, rule: String) =
    GameRound(id, prompt, speak = prompt, emoji = "⚽", lkg = LkgTask(POSITION, instruction = "Tap the place where the ball should go.", rule = rule))
private fun compare(id: String, prompt: String, emoji: String, rule: String, a: Int, b: Int) =
    GameRound(id, prompt, speak = prompt, emoji = emoji, lkg = LkgTask(COMPARE, instruction = "Look at both sides. Tap the one asked for.", rule = rule, amount = a, otherAmount = b))
private fun colour(id: String, prompt: String, emoji: String, target: String) =
    GameRound(id, prompt, speak = prompt, emoji = emoji, target = target, lkg = LkgTask(COLOUR, instruction = "Choose a paint pot, then tap the picture.", rule = target))
private fun path(id: String, prompt: String, emoji: String, steps: List<String>) =
    GameRound(id, prompt, speak = prompt, emoji = emoji, lkg = LkgTask(PATH, steps, "Follow the trail in the right order."))

internal fun numberWord(n: Int): String = listOf("Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten").getOrElse(n) { n.toString() }
