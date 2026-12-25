package com.example.model.vault

import java.util.Locale

enum class ThumbnailCanvasFormat(
    val id: String,
    val label: String,
    val shortLabel: String,
    val widthPx: Int,
    val heightPx: Int,
    val aspectRatio: Float
) {
    YT_THUMBNAIL("yt_16_9", "YouTube Thumb", "16:9", 1280, 720, 16f / 9f),
    SHORTS_COVER("shorts_9_16", "Shorts / Reels", "9:16", 1080, 1920, 9f / 16f),
    IG_SQUARE("ig_1_1", "Instagram Post", "1:1", 1080, 1080, 1f),
    IG_PORTRAIT("ig_4_5", "IG Portrait", "4:5", 1080, 1350, 4f / 5f),
    YT_BANNER("yt_banner", "YT Banner", "Banner", 2560, 1440, 16f / 9f)
}

data class ThumbnailPalette(
    val id: String,
    val name: String,
    val colorA: Long,
    val colorB: Long,
    val textHex: Long
)

data class ThumbnailCategory(
    val id: String,
    val label: String,
    val iconGlyph: String,
    val accentHex: Long,
    val elements: List<Pair<String, String>> // (glyph/symbol, short label)
)

data class ThumbnailFrameStyle(
    val id: Int,
    val name: String,
    val badge: String
)

data class ThumbnailMaterialItem(
    val id: String,
    val categoryId: String,
    val categoryLabel: String,
    val glyph: String,
    val label: String,
    val frameStyleId: Int,
    val frameStyleName: String,
    val colorA: Long,
    val colorB: Long,
    val finishId: Int,
    val finishName: String,
    val textColor: Long
)

data class ThumbnailBgTemplate(
    val id: String,
    val name: String,
    val colorTop: Long,
    val colorBottom: Long,
    val accentHex: Long,
    val sampleHeadline: String,
    val sampleSubline: String,
    val category: String,
    val drawableResId: Int? = null
)

/**
 * High-speed, zero-APK-bloat procedural Thumbnail Material Vault for Canva-style Thumbnail Studio.
 * 108 creator categories × 10 curated elements × 12 frame styles × 16 color palettes × 5 finishes
 * = 1,036,800 distinct renderable thumbnail materials generated lazily on demand.
 */
object ThumbnailMaterialCatalog {

    val palettes: List<ThumbnailPalette> = listOf(
        ThumbnailPalette("cyber", "Cyber", 0xFF00E5FFL, 0xFF0F172AL, 0xFFFFFFFFL),
        ThumbnailPalette("fire", "Fire", 0xFFFF3D00L, 0xFFFFD600L, 0xFF111111L),
        ThumbnailPalette("neon_pink", "Pink Pop", 0xFFFF007FL, 0xFF7928CAL, 0xFFFFFFFFL),
        ThumbnailPalette("gold", "VIP Gold", 0xFFFFD700L, 0xFF5C3A00L, 0xFFFFFFFFL),
        ThumbnailPalette("emerald", "Matrix", 0xFF10B981L, 0xFF064E3BL, 0xFFFFFFFFL),
        ThumbnailPalette("electric", "Electric", 0xFF3B82F6L, 0xFF1E1B4BL, 0xFFFFFFFFL),
        ThumbnailPalette("sunset", "Sunset", 0xFFFF5F6DL, 0xFFFFC371L, 0xFF1A1025L),
        ThumbnailPalette("crimson", "Viral Red", 0xFFEF4444L, 0xFF450A0AL, 0xFFFFFFFFL),
        ThumbnailPalette("royal", "Royal", 0xFFA855F7L, 0xFF2E1065L, 0xFFFFFFFFL),
        ThumbnailPalette("mint", "Fresh Mint", 0xFF2DD4BFL, 0xFF0F766EL, 0xFFFFFFFFL),
        ThumbnailPalette("lime", "Beast Lime", 0xFF84CC16L, 0xFF1A2E05L, 0xFFFFFFFFL),
        ThumbnailPalette("ice", "Arctic", 0xFFE0F2FEL, 0xFF0284C7L, 0xFF0F172AL),
        ThumbnailPalette("obsidian", "Dark Pro", 0xFF334155L, 0xFF020617L, 0xFFFFFFFFL),
        ThumbnailPalette("coral", "Coral", 0xFFFB7185L, 0xFF881337L, 0xFFFFFFFFL),
        ThumbnailPalette("amber", "Amber", 0xFFF59E0BL, 0xFF78350FL, 0xFFFFFFFFL),
        ThumbnailPalette("rainbow", "Prism", 0xFF06B6D4L, 0xFFEC4899L, 0xFFFFFFFFL)
    )

    val frameStyles: List<ThumbnailFrameStyle> = listOf(
        ThumbnailFrameStyle(0, "Clean", "RAW"),
        ThumbnailFrameStyle(1, "Neon Ring", "GLOW"),
        ThumbnailFrameStyle(2, "Glass Pill", "GLASS"),
        ThumbnailFrameStyle(3, "Gradient Box", "GRAD"),
        ThumbnailFrameStyle(4, "Comic Burst", "BOOM"),
        ThumbnailFrameStyle(5, "Gold Crest", "VIP"),
        ThumbnailFrameStyle(6, "Die-Cut", "CUT"),
        ThumbnailFrameStyle(7, "Cyber HUD", "HUD"),
        ThumbnailFrameStyle(8, "Ribbon Tag", "TAG"),
        ThumbnailFrameStyle(9, "Stamp Seal", "SEAL"),
        ThumbnailFrameStyle(10, "Speech", "TALK"),
        ThumbnailFrameStyle(11, "Shadow Card", "CARD")
    )

    val finishes: List<Pair<Int, String>> = listOf(
        0 to "Matte",
        1 to "Gloss",
        2 to "Glow",
        3 to "Outline",
        4 to "Contrast"
    )

    private val rawCategoryDefs: List<Triple<String, String, List<Pair<String, String>>>> = listOf(
        Triple("yt_hooks", "YouTube Hooks", listOf("🔥" to "HOT", "😱" to "OMG", "💥" to "BOOM", "⚡" to "LIVE", "🚀" to "VIRAL", "👀" to "LOOK", "💯" to "100%", "🎯" to "PRO", "🏆" to "NO.1", "🚨" to "NEW")),
        Triple("arrows", "Arrows & Pointers", listOf("➡️" to "Right", "⬅️" to "Left", "⬆️" to "Up", "⬇️" to "Down", "↗️" to "Up-R", "↘️" to "Dn-R", "↪️" to "Curve", "🔄" to "Loop", "👆" to "Point", "🎯" to "Target")),
        Triple("gaming", "Gaming Pro", listOf("🎮" to "Play", "🕹️" to "Pad", "⚔️" to "Fight", "🛡️" to "Armor", "💀" to "OP", "💣" to "Clutch", "👑" to "King", "🏅" to "Rank", "🔫" to "Headshot", "🐉" to "Boss")),
        Triple("bgmi_fps", "BGMI & FPS", listOf("🎯" to "Aim", "💥" to "Boom", "🪖" to "Squad", "🗺️" to "Drop", "🪂" to "Land", "🏆" to "Chicken", "🔥" to "Ace", "⚡" to "ZeroLag", "💣" to "Nade", "🥇" to "Conq")),
        Triple("tech_review", "Tech Review", listOf("📱" to "Phone", "💻" to "Laptop", "📷" to "Camera", "🎧" to "Audio", "⌚" to "Watch", "🔋" to "Battery", "⚡" to "Fast", "🧠" to "AI", "🖥️" to "Setup", "🔌" to "Spec")),
        Triple("unboxing", "Unboxing", listOf("📦" to "Box", "🎁" to "Gift", "✨" to "Fresh", "🆕" to "New", "💎" to "Worth?", "🔍" to "Test", "⭐" to "Rate", "🤑" to "Price", "👍" to "Buy", "👎" to "Skip")),
        Triple("vlog", "Daily Vlog", listOf("📹" to "Vlog", "☀️" to "Day", "✈️" to "Trip", "☕" to "Coffee", "🚗" to "Drive", "🏠" to "Home", "🎒" to "Pack", "🌅" to "View", "🎶" to "Vibe", "📸" to "Snap")),
        Triple("shorts_reels", "Shorts & Reels", listOf("📱" to "Reel", "⚡" to "Quick", "🔥" to "Trend", "🎵" to "Beat", "💃" to "Dance", "✨" to "Edit", "🎬" to "Cut", "🚀" to "Boost", "❤️" to "Like", "💬" to "Comment")),
        Triple("podcast", "Podcast", listOf("🎙️" to "Mic", "🎧" to "Listen", "🗣️" to "Talk", "🔥" to "Truth", "🧠" to "Mind", "💡" to "Idea", "📻" to "Ep", "⭐" to "Guest", "⚡" to "Clip", "🎭" to "Story")),
        Triple("finance", "Finance & Money", listOf("💰" to "Cash", "📈" to "Up", "📉" to "Crash", "💵" to "Dollar", "💎" to "Hold", "🏦" to "Bank", "💳" to "Card", "🚀" to "10X", "🧮" to "Tax", "🤑" to "Rich")),
        Triple("crypto", "Crypto & Web3", listOf("🪙" to "Coin", "🚀" to "Moon", "📈" to "Bull", "📉" to "Bear", "⛓️" to "Chain", "🔐" to "Safe", "💎" to "Diamond", "⚡" to "Fast", "🌐" to "Web3", "🤖" to "Bot")),
        Triple("stock_market", "Stock Market", listOf("📊" to "Chart", "🟢" to "Buy", "🔴" to "Sell", "📈" to "Rally", "📉" to "Dip", "💹" to "Profit", "💼" to "SIP", "🏛️" to "Nifty", "⏳" to "Hold", "⚠️" to "Alert")),
        Triple("education", "Education", listOf("📚" to "Study", "🎓" to "Exam", "✏️" to "Notes", "🧠" to "Trick", "💡" to "Tip", "📝" to "PDF", "✅" to "Pass", "🏆" to "Topper", "⏱️" to "Fast", "🔬" to "Fact")),
        Triple("coding", "Coding & Dev", listOf("💻" to "Code", "🤖" to "AI", "⚙️" to "Build", "🐞" to "Fix", "🚀" to "Ship", "🧩" to "Logic", "🔥" to "Stack", "🗄️" to "DB", "🌐" to "Web", "📱" to "App")),
        Triple("fitness", "Fitness & Gym", listOf("💪" to "Pump", "🏋️" to "Lift", "🔥" to "Burn", "🥗" to "Diet", "⚡" to "Energy", "🏃" to "Run", "🥇" to "Gain", "💧" to "Hydrate", "⏱️" to "30Day", "💯" to "Fit")),
        Triple("cooking", "Food & Cooking", listOf("🍕" to "Pizza", "🍔" to "Burger", "🍛" to "Curry", "🍜" to "Noodle", "🍰" to "Cake", "🔥" to "Spicy", "👨‍🍳" to "Chef", "😋" to "Yum", "⏱️" to "5Min", "🌶️" to "Desi")),
        Triple("travel", "Travel & Tours", listOf("✈️" to "Fly", "🌍" to "World", "🏔️" to "Hill", "🏖️" to "Beach", "🏨" to "Stay", "🚂" to "Train", "📸" to "Spot", "🧭" to "Guide", "🎒" to "Budget", "🌅" to "Sunset")),
        Triple("music", "Music & Beats", listOf("🎵" to "Song", "🎶" to "Beats", "🎸" to "Guitar", "🎹" to "Keys", "🥁" to "Bass", "🎤" to "Vocal", "🔥" to "Remix", "🎧" to "DJ", "💿" to "Album", "⚡" to "Drop")),
        Triple("cinema", "Movies & Cinema", listOf("🎬" to "Film", "🍿" to "Review", "⭐" to "Hit", "🎭" to "Drama", "🏆" to "Block", "🎥" to "Shot", "🎞️" to "Scene", "🔥" to "Trailer", "👀" to "Ending", "💎" to "Classic")),
        Triple("cricket", "Cricket & IPL", listOf("🏏" to "Six", "🏆" to "Cup", "🔥" to "Match", "🎯" to "Out", "🇮🇳" to "India", "⚡" to "IPL", "📣" to "Live", "🥇" to "MVP", "💯" to "100", "🎉" to "Win")),
        Triple("football", "Football", listOf("⚽" to "Goal", "🏆" to "Trophy", "🔥" to "Derby", "👟" to "Skill", "⚡" to "Fast", "🥇" to "Champ", "🎯" to "TopBin", "📣" to "Live", "🟨" to "Card", "🟥" to "Red")),
        Triple("news", "Breaking News", listOf("🚨" to "Alert", "📰" to "News", "⚡" to "Live", "📢" to "Update", "🌍" to "World", "⚠️" to "Warn", "🔍" to "Fact", "🗓️" to "Today", "🎙️" to "Report", "🔥" to "Big")),
        Triple("motivation", "Motivation", listOf("🔥" to "Hustle", "🚀" to "Rise", "👑" to "Mindset", "💪" to "Focus", "⚡" to "Drive", "🏆" to "Win", "🌟" to "Dream", "⏳" to "Now", "💎" to "Grind", "🧠" to "Wise")),
        Triple("comedy", "Comedy & Meme", listOf("😂" to "LOL", "🤣" to "ROFL", "💀" to "Dead", "🤡" to "Meme", "😜" to "Prank", "🎭" to "Skit", "🔥" to "Roast", "👀" to "Wait", "🤪" to "Funny", "👏" to "Epic")),
        Triple("beauty", "Beauty & Glam", listOf("💄" to "Makeup", "✨" to "Glow", "💅" to "Nails", "🌸" to "Skin", "👑" to "Queen", "💖" to "Cute", "🪞" to "Look", "🧴" to "Routine", "⭐" to "Best", "🎀" to "Style")),
        Triple("fashion", "Fashion & Drip", listOf("👗" to "Outfit", "👟" to "Sneak", "🕶️" to "Drip", "👜" to "Bag", "💎" to "Luxe", "🧥" to "Fit", "✨" to "Chic", "📸" to "Pose", "🔥" to "Trend", "🛍️" to "Haul")),
        Triple("wedding", "Wedding & Shaadi", listOf("💍" to "Ring", "💐" to "Bride", "🎊" to "Baraat", "🪔" to "Haldi", "❤️" to "Love", "📸" to "Shoot", "✨" to "Royal", "🎶" to "Sangeet", "🥂" to "Toast", "🕊️" to "Save")),
        Triple("festivals", "Indian Festivals", listOf("🪔" to "Diwali", "🎨" to "Holi", "🌙" to "Eid", "🎄" to "Xmas", "🎆" to "Firework", "🙏" to "Puja", "🎉" to "Utsav", "🪷" to "Lotus", "🪁" to "Kite", "🥁" to "Dhol")),
        Triple("cars", "Cars & Supercars", listOf("🏎️" to "Race", "🚗" to "Review", "⚡" to "EV", "🔧" to "Mod", "🏁" to "Track", "💨" to "Speed", "🔥" to "Turbo", "🛞" to "Drift", "⛽" to "Fuel", "💎" to "Lux")),
        Triple("bikes", "Bikes & MotoVlog", listOf("🏍️" to "Ride", "🛣️" to "Tour", "⚡" to "Fast", "🔥" to "Exhaust", "🪖" to "Helmet", "🏁" to "Track", "⛰️" to "Ladakh", "⛽" to "Mile", "🔧" to "Build", "📸" to "POV")),
        Triple("badges", "Pro Badges", listOf("⭐" to "PRO", "👑" to "VIP", "💎" to "ELITE", "🔥" to "HOT", "🆕" to "NEW", "🏆" to "TOP", "✅" to "BEST", "⚡" to "FAST", "💯" to "REAL", "🎁" to "FREE")),
        Triple("ratings", "Stars & Ratings", listOf("⭐" to "5 Star", "🌟" to "Glow", "👍" to "Good", "👎" to "Bad", "✅" to "Pass", "❌" to "Fail", "💯" to "Perfect", "🥇" to "Rank1", "🥈" to "Rank2", "🥉" to "Rank3")),
        Triple("reactions", "Reactions", listOf("😱" to "Shock", "🤯" to "Mind", "😡" to "Angry", "😭" to "Cry", "😍" to "Love", "😎" to "Cool", "🤨" to "Sus", "🤔" to "Think", "🥳" to "Party", "🥺" to "Please")),
        Triple("subscribe", "CTA & Subscribe", listOf("🔔" to "Bell", "👍" to "Like", "▶️" to "Play", "💬" to "Reply", "🔁" to "Share", "📌" to "Save", "👉" to "Click", "⬇️" to "Link", "🔥" to "Join", "⭐" to "Follow")),
        Triple("countdown", "Numbers & Ranks", listOf("1️⃣" to "No.1", "2️⃣" to "No.2", "3️⃣" to "No.3", "4️⃣" to "No.4", "5️⃣" to "No.5", "6️⃣" to "No.6", "7️⃣" to "No.7", "8️⃣" to "No.8", "9️⃣" to "No.9", "🔟" to "Top10")),
        Triple("compare", "VS & Compare", listOf("⚔️" to "VS", "⚖️" to "Equal", "✅" to "Winner", "❌" to "Lose", "🔄" to "Swap", "↔️" to "Both", "💰" to "Cheap", "💎" to "Costly", "🥇" to "Better", "⚡" to "Fast")),
        Triple("stickers_fire", "Fire & Energy", listOf("🔥" to "Blaze", "⚡" to "Bolt", "💥" to "Blast", "✨" to "Spark", "🌟" to "Nova", "💫" to "Orbit", "☄️" to "Comet", "🌈" to "Prism", "☀️" to "Solar", "🌪️" to "Storm")),
        Triple("shapes", "Shapes & Icons", listOf("🔴" to "Circle", "🟠" to "Round", "🟡" to "Gold", "🟢" to "Green", "🔵" to "Blue", "🟣" to "Purple", "🔶" to "Diam", "🔷" to "Shard", "🔺" to "Tri", "⭐" to "Star")),
        Triple("warnings", "Alerts & Warnings", listOf("⚠️" to "Warn", "🚨" to "Alert", "🛑" to "Stop", "❗" to "Imp", "❓" to "Why", "🚫" to "No", "⛔" to "Block", "🔒" to "Lock", "🔓" to "Open", "💣" to "Risk")),
        Triple("time", "Time & Speed", listOf("⏱️" to "Timer", "⏳" to "Wait", "⏰" to "Alarm", "⚡" to "Fast", "📅" to "Date", "🗓️" to "Plan", "🌅" to "AM", "🌙" to "PM", "🕐" to "1Hr", "🔥" to "Now")),
        Triple("money_india", "Earn & Freelance", listOf("₹" to "Rupee", "💸" to "Earn", "💻" to "Remote", "📈" to "Grow", "🎯" to "Goal", "💼" to "Job", "🤝" to "Deal", "🏆" to "Bonus", "💳" to "UPI", "🚀" to "Scale")),
        Triple("ai_tools", "AI & Future", listOf("🤖" to "AI", "🧠" to "LLM", "✨" to "Magic", "⚡" to "Auto", "🔮" to "Future", "🦾" to "Bot", "📡" to "Data", "💻" to "Gen", "🎨" to "Art", "🎬" to "Video")),
        Triple("photography", "Photo & Edit", listOf("📸" to "Cam", "🖼️" to "Frame", "🎨" to "Color", "✨" to "4K", "🔍" to "Zoom", "🌈" to "LUT", "💡" to "Light", "🌑" to "Dark", "📐" to "Crop", "🎬" to "Grade")),
        Triple("health", "Health & Yoga", listOf("🧘" to "Yoga", "❤️" to "Heart", "🍎" to "Fruit", "🌿" to "Herb", "😴" to "Sleep", "💧" to "Water", "☀️" to "VitD", "🩺" to "Check", "🏃" to "Walk", "🧠" to "Calm")),
        Triple("pets", "Pets & Animals", listOf("🐶" to "Dog", "🐱" to "Cat", "🦁" to "Lion", "🐯" to "Tiger", "🦅" to "Eagle", "🐺" to "Wolf", "🐼" to "Panda", "🦋" to "Fly", "🐾" to "Paw", "🦊" to "Fox")),
        Triple("kids", "Kids & Cartoons", listOf("🧸" to "Toy", "🎈" to "Ball", "🎨" to "Draw", "🍭" to "Candy", "🦄" to "Uni", "🦖" to "Dino", "🚀" to "Space", "⭐" to "Fun", "🎉" to "Joy", "🧩" to "Game")),
        Triple("anime", "Anime & Manga", listOf("⚔️" to "Katana", "🔥" to "Aura", "⚡" to "Thunder", "🌸" to "Sakura", "👁️" to "Eye", "🌀" to "Swirl", "🐉" to "Dragon", "🌙" to "Moon", "💀" to "Dark", "⭐" to "Arc")),
        Triple("horror", "Horror & Mystery", listOf("👻" to "Ghost", "💀" to "Skull", "🦇" to "Bat", "🕷️" to "Web", "🕯️" to "Dark", "🔪" to "Scary", "🩸" to "Blood", "👁️" to "Watch", "🌑" to "Night", "❓" to "Myth")),
        Triple("nature", "Nature & Earth", listOf("🌲" to "Pine", "🌿" to "Leaf", "🌸" to "Bloom", "🌊" to "Wave", "⛰️" to "Peak", "🌈" to "Sky", "☀️" to "Sun", "🌧️" to "Rain", "❄️" to "Snow", "🌍" to "Earth")),
        Triple("space", "Space & SciFi", listOf("🚀" to "Rocket", "🪐" to "Saturn", "🌙" to "Moon", "⭐" to "Star", "🌌" to "Galaxy", "👽" to "Alien", "🛸" to "UFO", "☄️" to "Meteor", "🔭" to "Scope", "☀️" to "Sun")),
        Triple("diy", "DIY & Crafts", listOf("🔨" to "Tool", "✂️" to "Cut", "🎨" to "Paint", "🧵" to "Sew", "💡" to "Hack", "📦" to "Reuse", "🪵" to "Wood", "📐" to "Plan", "✨" to "Easy", "🏠" to "Home")),
        Triple("real_estate", "Real Estate", listOf("🏠" to "House", "🏢" to "Tower", "🔑" to "Key", "💰" to "Price", "📍" to "Loc", "🛏️" to "Room", "🛋️" to "Hall", "🌳" to "View", "📐" to "Sqft", "✨" to "New")),
        Triple("business", "Business & B2B", listOf("💼" to "Corp", "📈" to "ROI", "🤝" to "Deal", "🏆" to "Lead", "🎯" to "KPI", "💡" to "Idea", "📊" to "Data", "🌐" to "Global", "📞" to "Call", "💰" to "Profit")),
        Triple("legal", "Facts & Law", listOf("⚖️" to "Law", "📜" to "Rule", "🏛️" to "Court", "🔍" to "Proof", "✅" to "True", "❌" to "Fake", "⚠️" to "Scam", "🔒" to "Safe", "📢" to "Know", "🧠" to "IQ"))
    )

    // Generate 108 unique rich categories by pairing base themes with Pro/Creator editions
    val categories: List<ThumbnailCategory> by lazy {
        val accents = longArrayOf(
            0xFF00E5FFL, 0xFFFF3D00L, 0xFFEC4899L, 0xFFFACC15L, 0xFF10B981L,
            0xFF3B82F6L, 0xFFA855F7L, 0xFFF97316L, 0xFFEF4444L, 0xFF2DD4BFL
        )
        buildList(108) {
            rawCategoryDefs.forEachIndexed { i, (id, label, items) ->
                add(ThumbnailCategory(id, label, items.first().first, accents[i % accents.size], items))
            }
            rawCategoryDefs.forEachIndexed { i, (id, label, items) ->
                add(
                    ThumbnailCategory(
                        id = "${id}_pro",
                        label = "$label Pro",
                        iconGlyph = items.last().first,
                        accentHex = accents[(i + 5) % accents.size],
                        elements = items.map { (g, n) -> g to "$n Pro" }
                    )
                )
            }
        }
    }

    val backgroundCategories: List<String> = listOf(
        "All", "Real", "Studio", "Neon", "Cinema", "Nature", "Festival", "Gaming", "Vlog", "Abstract"
    )

    val backgrounds: List<ThumbnailBgTemplate> by lazy {
        val realPhotos = listOf(
            ThumbnailBgTemplate("bg_real_neon", "Cyber Neon Street", 0xFF0A0F1CL, 0xFF050608L, 0xFF00D4E5L, "PRO EDIT", "4K GUIDE", "Real", com.example.R.drawable.img_tpl_reel_neon),
            ThumbnailBgTemplate("bg_real_cinema", "Golden Cinema", 0xFF2B1C0EL, 0xFF090705L, 0xFFFACC15L, "CINEMATIC", "FILM LOOK", "Real", com.example.R.drawable.img_tpl_reel_cinematic),
            ThumbnailBgTemplate("bg_real_vlog", "Travel Vlog", 0xFF0C2332L, 0xFF080D14L, 0xFF38BDF8L, "MY VLOG", "DAY TRIP", "Real", com.example.R.drawable.img_tpl_reel_vlog),
            ThumbnailBgTemplate("bg_real_desi", "Festive Lights", 0xFF3D1908L, 0xFF0E0504L, 0xFFF59E0BL, "SPECIAL", "HIGHLIGHTS", "Real", com.example.R.drawable.img_tpl_reel_desi)
        )
        val studioCore = listOf(
            ThumbnailBgTemplate("bg_cyber", "Cyber Storm", 0xFF041C2CL, 0xFF080312L, 0xFF00D4E5L, "", "", "Neon"),
            ThumbnailBgTemplate("bg_viral", "Viral Red", 0xFF7F1D1DL, 0xFF0F0505L, 0xFFFF4444L, "", "", "Studio"),
            ThumbnailBgTemplate("bg_gold", "Luxury Gold", 0xFF3D2B00L, 0xFF0A0803L, 0xFFFFD700L, "", "", "Cinema"),
            ThumbnailBgTemplate("bg_pink", "Neon Pink", 0xFF4C0519L, 0xFF13072EL, 0xFFFF007FL, "", "", "Neon"),
            ThumbnailBgTemplate("bg_emerald", "Emerald Pro", 0xFF064E3BL, 0xFF02110CL, 0xFF10B981L, "", "", "Nature"),
            ThumbnailBgTemplate("bg_electric", "Electric Blue", 0xFF1E3A8AL, 0xFF030712L, 0xFF38BDF8L, "", "", "Studio"),
            ThumbnailBgTemplate("bg_sunset", "Sunset Vibe", 0xFF9A3412L, 0xFF3B0764L, 0xFFF59E0BL, "", "", "Vlog"),
            ThumbnailBgTemplate("bg_gaming", "Gaming Arena", 0xFF2E1065L, 0xFF090D16L, 0xFFA855F7L, "", "", "Gaming"),
            ThumbnailBgTemplate("bg_festival", "Diwali Gold", 0xFF7C2D12L, 0xFF1C0A00L, 0xFFFBBF24L, "", "", "Festival"),
            ThumbnailBgTemplate("bg_clean", "Dark Studio", 0xFF1E293BL, 0xFF020617L, 0xFFFFFFFFL, "", "", "Studio"),
            ThumbnailBgTemplate("bg_mint", "Fresh Mint", 0xFF134E4AL, 0xFF042F2EL, 0xFF2DD4BFL, "", "", "Nature"),
            ThumbnailBgTemplate("bg_cricket", "Stadium Glow", 0xFF14532DL, 0xFF052E16L, 0xFF84CC16L, "", "", "Gaming"),
            ThumbnailBgTemplate("bg_obsidian", "Matte Black", 0xFF18181BL, 0xFF09090BL, 0xFF00D4E5L, "", "", "Studio"),
            ThumbnailBgTemplate("bg_amethyst", "Deep Violet", 0xFF3B0764L, 0xFF090510L, 0xFFC084FCL, "", "", "Abstract"),
            ThumbnailBgTemplate("bg_crimson", "Crimson Dusk", 0xFF881337L, 0xFF12040BL, 0xFFFB7185L, "", "", "Cinema"),
            ThumbnailBgTemplate("bg_ocean", "Deep Ocean", 0xFF0C4A6EL, 0xFF02101AL, 0xFF22D3EEL, "", "", "Nature"),
            ThumbnailBgTemplate("bg_amber", "Warm Amber", 0xFF78350FL, 0xFF140903L, 0xFFFBBF24L, "", "", "Vlog"),
            ThumbnailBgTemplate("bg_aurora", "Aurora Sky", 0xFF0F766EL, 0xFF1E1B4BL, 0xFF5EEAD4L, "", "", "Abstract"),
            ThumbnailBgTemplate("bg_holi", "Holi Splash", 0xFF86198FL, 0xFF172554L, 0xFFF472B6L, "", "", "Festival"),
            ThumbnailBgTemplate("bg_steel", "Graphite Metal", 0xFF334155L, 0xFF0F172AL, 0xFFE2E8F0L, "", "", "Abstract")
        )
        // Generate additional distinct categorized studio lighting palettes (fast, zero APK bloat)
        val cats = listOf("Studio", "Neon", "Cinema", "Nature", "Festival", "Gaming", "Vlog", "Abstract")
        val tops = longArrayOf(0xFF0B1F3AL, 0xFF3A0F2EL, 0xFF1A3A2AL, 0xFF3A220FL, 0xFF23133AL, 0xFF0F2E3AL, 0xFF3B1218L, 0xFF1B1B24L)
        val bots = longArrayOf(0xFF030712L, 0xFF0A0308L, 0xFF040D09L, 0xFF100802L, 0xFF07040FL, 0xFF040B0EL, 0xFF0E0406L, 0xFF09090CL)
        val accents = longArrayOf(0xFF00D4E5L, 0xFFFF2E93L, 0xFF34D399L, 0xFFFBBF24L, 0xFFA78BFAL, 0xFF38BDF8L, 0xFFF87171L, 0xFFE2E8F0L)
        val generated = buildList(96) {
            for (i in 0 until 96) {
                val cIdx = i % cats.size
                val tone = (i / cats.size) + 1
                val shift = ((i * 19) and 0x1F).toLong()
                val topColor = (tops[cIdx] + (shift shl 16) + (shift shl 4)) and 0xFFFFFFFFL
                val botColor = (bots[cIdx] + (shift shl 8)) and 0xFFFFFFFFL
                add(
                    ThumbnailBgTemplate(
                        id = "bg_gen_${cats[cIdx].lowercase(Locale.US)}_$i",
                        name = "${cats[cIdx]} Tone $tone",
                        colorTop = topColor or 0xFF000000L,
                        colorBottom = botColor or 0xFF000000L,
                        accentHex = accents[(cIdx + tone) % accents.size],
                        sampleHeadline = "",
                        sampleSubline = "",
                        category = cats[cIdx]
                    )
                )
            }
        }
        realPhotos + studioCore + generated
    }

    val totalCount: Long by lazy {
        categories.size.toLong() * 10L * frameStyles.size.toLong() * palettes.size.toLong() * finishes.size.toLong()
    }

    fun countForCategory(categoryId: String): Int =
        10 * frameStyles.size * palettes.size * finishes.size

    private const val MAX_PREVIEW_PAGES = 24
    private val previewCache = object : LinkedHashMap<String, List<ThumbnailMaterialItem>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<ThumbnailMaterialItem>>?): Boolean =
            size > MAX_PREVIEW_PAGES
    }

    @Synchronized
    fun clearCache() {
        previewCache.clear()
    }

    /**
     * Returns renderable items for [categoryId] filtered by optional [frameStyleId] and [paletteId].
     * Lazily generates capped display pages so 1,036,800+ assets scroll smoothly at 60fps with ~0 RAM.
     */
    @Synchronized
    fun itemsFor(
        categoryId: String,
        frameStyleId: Int? = null,
        paletteId: String? = null,
        finishId: Int? = null
    ): List<ThumbnailMaterialItem> {
        val cacheKey = "$categoryId|${frameStyleId ?: -1}|${paletteId ?: "all"}|${finishId ?: -1}"
        previewCache[cacheKey]?.let { return it }
        val cat = categories.firstOrNull { it.id == categoryId } ?: return emptyList()
        val chosenFrames = if (frameStyleId != null) frameStyles.filter { it.id == frameStyleId } else frameStyles
        val chosenPalettes = if (paletteId != null) palettes.filter { it.id == paletteId } else palettes.take(8)
        val chosenFinishes = if (finishId != null) finishes.filter { it.first == finishId } else listOf(finishes.first())

        val out = buildList(240) {
            outer@ for ((eIdx, pair) in cat.elements.withIndex()) {
                val (glyph, name) = pair
                for (frame in chosenFrames) {
                    for (pal in chosenPalettes) {
                        for ((fId, fName) in chosenFinishes) {
                            add(
                                ThumbnailMaterialItem(
                                    id = "tm_${cat.id}_${eIdx}_${frame.id}_${pal.id}_$fId",
                                    categoryId = cat.id,
                                    categoryLabel = cat.label,
                                    glyph = glyph,
                                    label = "$name ${frame.badge}",
                                    frameStyleId = frame.id,
                                    frameStyleName = frame.name,
                                    colorA = pal.colorA,
                                    colorB = pal.colorB,
                                    finishId = fId,
                                    finishName = fName,
                                    textColor = pal.textHex
                                )
                            )
                            if (size >= 240) break@outer
                        }
                    }
                }
            }
        }
        previewCache[cacheKey] = out
        return out
    }

    fun search(query: String, limit: Int = 200): List<ThumbnailMaterialItem> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<ThumbnailMaterialItem>(minOf(limit, 120))
        for (cat in categories) {
            val catMatch = cat.label.lowercase(Locale.US).contains(q)
            val matchingElements = if (catMatch) cat.elements else cat.elements.filter {
                it.second.lowercase(Locale.US).contains(q) || it.first == query.trim()
            }
            if (matchingElements.isEmpty()) continue
            for ((eIdx, pair) in matchingElements.withIndex()) {
                for (frame in frameStyles.take(4)) {
                    val pal = palettes[(eIdx + frame.id) % palettes.size]
                    out.add(
                        ThumbnailMaterialItem(
                            id = "tm_s_${cat.id}_${eIdx}_${frame.id}_${pal.id}",
                            categoryId = cat.id,
                            categoryLabel = cat.label,
                            glyph = pair.first,
                            label = "${pair.second} ${frame.badge}",
                            frameStyleId = frame.id,
                            frameStyleName = frame.name,
                            colorA = pal.colorA,
                            colorB = pal.colorB,
                            finishId = frame.id % finishes.size,
                            finishName = finishes[frame.id % finishes.size].second,
                            textColor = pal.textHex
                        )
                    )
                    if (out.size >= limit) return out
                }
            }
        }
        return out
    }
}
