package com.example.model.vault

import java.util.Locale

data class StickerVaultCategory(
    val id: String,
    val label: String,
    val iconGlyph: String,
    val accentHex: Long,
    val glyphs: List<Pair<String, String>> // (glyph/emoji, human label)
)

data class StickerVaultStyle(
    val id: Int,
    val key: String,
    val label: String,
    val badge: String,
    val colorA: Long,
    val colorB: Long
)

data class StickerVaultItem(
    val id: String,
    val categoryId: String,
    val categoryLabel: String,
    val glyph: String,
    val name: String,
    val styleId: Int,
    val styleLabel: String,
    val colorA: Long,
    val colorB: Long
) {
    fun toVaultUri(): String = MegaStickerCatalog.encodeVaultUri(
        glyph = glyph,
        label = name,
        colorA = colorA,
        colorB = colorB,
        styleId = styleId
    )
}

data class ParsedVaultSticker(
    val glyph: String,
    val label: String,
    val colorA: Long,
    val colorB: Long,
    val styleId: Int
)

data class StickerPalette(
    val id: Int,
    val key: String,
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long
)

/**
 * Mega Sticker Vault: 52 rich creator categories × 52 curated emojis/symbols × 12 real
 * rendered sticker styles × 16 color palettes = 519,168 distinct, renderable stickers
 * (9,984 per category). Built lazily per category/palette so startup RAM/time stay near
 * zero and scrolling stays 60fps.
 */
object MegaStickerCatalog {

    const val VAULT_URI_PREFIX = "vault:"

    val palettes: List<StickerPalette> = listOf(
        StickerPalette(0, "orig", "Original", 0xFF00E5FFL, 0xFF0F172AL),
        StickerPalette(1, "neon_pink", "Neon Pink", 0xFFFF007FL, 0xFF3B0764L),
        StickerPalette(2, "cyber_lime", "Cyber Lime", 0xFF84CC16L, 0xFF064E3BL),
        StickerPalette(3, "gold_vip", "Gold VIP", 0xFFFFD700L, 0xFF78350FL),
        StickerPalette(4, "flame", "Solar Fire", 0xFFFF6B35L, 0xFF7F1D1DL),
        StickerPalette(5, "arctic", "Arctic Ice", 0xFF7DD3FCL, 0xFF0C4A6EL),
        StickerPalette(6, "violet", "Royal Purple", 0xFFA855F7L, 0xFF2E1065L),
        StickerPalette(7, "emerald", "Emerald", 0xFF10B981L, 0xFF022C22L),
        StickerPalette(8, "crimson", "Crimson", 0xFFEF4444L, 0xFF450A0AL),
        StickerPalette(9, "sakura", "Sakura", 0xFFF9A8D4L, 0xFF831843L),
        StickerPalette(10, "amber", "Sunset Amber", 0xFFFBBF24L, 0xFF451A03L),
        StickerPalette(11, "cobalt", "Electric Blue", 0xFF3B82F6L, 0xFF172554L),
        StickerPalette(12, "teal", "Teal Wave", 0xFF2DD4BFL, 0xFF134E4AL),
        StickerPalette(13, "pearl", "Snow Pearl", 0xFFF8FAFCL, 0xFF334155L),
        StickerPalette(14, "obsidian", "Obsidian", 0xFF94A3B8L, 0xFF020617L),
        StickerPalette(15, "indigo", "Cosmic Indigo", 0xFF818CF8L, 0xFF1E1B4BL)
    )

    val styles: List<StickerVaultStyle> = listOf(
        StickerVaultStyle(0, "raw", "Clean", "RAW", 0xFF00E5FFL, 0xFF0F172AL),
        StickerVaultStyle(1, "neon", "Neon Ring", "NEON", 0xFF00F5FFL, 0xFF7C3AEDL),
        StickerVaultStyle(2, "glass", "Glass Tag", "GLASS", 0xFFE0F2FEL, 0xFF1E293BL),
        StickerVaultStyle(3, "grad", "Grad Pill", "POP", 0xFFEC4899L, 0xFFF59E0BL),
        StickerVaultStyle(4, "stamp", "Stamp", "SEAL", 0xFFF59E0BL, 0xFF78350FL),
        StickerVaultStyle(5, "comic", "Comic Burst", "BOOM", 0xFFFACC15L, 0xFFEF4444L),
        StickerVaultStyle(6, "gold", "Gold Crest", "VIP", 0xFFFFE58FL, 0xFF7A4B00L),
        StickerVaultStyle(7, "diecut", "Die-Cut", "CUT", 0xFFFFFFFFL, 0xFF334155L),
        StickerVaultStyle(8, "hud", "Cyber HUD", "HUD", 0xFF22D3EEL, 0xFF090D16L),
        StickerVaultStyle(9, "bubble", "Bubble Tag", "TALK", 0xFF38BDF8L, 0xFF0C4A6EL),
        StickerVaultStyle(10, "banner", "Banner", "TAG", 0xFFA855F7L, 0xFF3B0764L),
        StickerVaultStyle(11, "pastel", "Cloud", "SOFT", 0xFFFBCFE8L, 0xFF831843L)
    )

    val categories: List<StickerVaultCategory> = listOf(
        StickerVaultCategory(
            "emotions", "Smileys", "😂", 0xFFFACC15L,
            listOf(
                "😀" to "Grin", "😁" to "Beam", "😂" to "LOL", "🤣" to "ROFL", "😃" to "Happy",
                "😄" to "Smile", "😅" to "Sweat", "😆" to "XD", "😉" to "Wink", "😊" to "Blush",
                "😋" to "Yum", "😎" to "Cool", "😍" to "Heart Eyes", "😘" to "Kiss", "🥰" to "Adore",
                "😗" to "Smooch", "😙" to "Sweet", "😚" to "Cute", "🤩" to "Starstruck", "🥳" to "Party",
                "😏" to "Smirk", "😒" to "Unamused", "🙄" to "Eye Roll", "😬" to "Grimace", "😌" to "Relief",
                "😔" to "Pensive", " sleepy" to "Sleep", "🤤" to "Drool", "😴" to "Zzz", "😷" to "Mask",
                "🤒" to "Sick", "🤕" to "Hurt", "🤢" to "Yuck", "🤮" to "Barf", "🤧" to "Sneeze",
                "🥵" to "Hot", "🥶" to "Cold", "🥴" to "Woozy", "😵" to "Dizzy", "🤯" to "Mind Blown",
                "🤠" to "Cowboy", "🥸" to "Disguise", "🤓" to "Nerd", "🧐" to "Monocle", "😕" to "Confused",
                "😮" to "Whoa", "😲" to "Shock", "😳" to "Flushed", "🥺" to "Please", "😭" to "Cry",
                "😱" to "Scream", "😤" to "Fume"
            ).map { (g, n) -> if (g.startsWith(" ")) "😪" to n else g to n }
        ),
        StickerVaultCategory(
            "love", "Love", "❤️", 0xFFF43F5EL,
            listOf(
                "❤️" to "Red Heart", "🧡" to "Orange", "💛" to "Yellow", "💚" to "Green", "💙" to "Blue",
                "💜" to "Purple", "🖤" to "Black", "🤍" to "White", "🤎" to "Brown", "💔" to "Broken",
                "❣️" to "Exclaim", "💕" to "Two Hearts", "💞" to "Revolve", "💓" to "Beat", "💗" to "Grow",
                "💖" to "Sparkle", "💘" to "Cupid", "💝" to "Gift", "💟" to "Deco", "❤️‍🔥" to "Fire Heart",
                "❤️‍🩹" to "Mend", "💌" to "Letter", "💋" to "Lips", "🌹" to "Rose", "🥀" to "Wilted",
                "💐" to "Bouquet", "🌷" to "Tulip", "🌸" to "Blossom", "🌺" to "Hibiscus", "💍" to "Ring",
                "💎" to "Diamond", "🫶" to "Heart Hand", "🤗" to "Hug", "💑" to "Couple", "💏" to "Kiss Duo",
                "🧸" to "Teddy", "🎀" to "Ribbon", "🎁" to "Present", "🕊️" to "Dove", "🦢" to "Swan",
                "🌙" to "Moon Love", "✨" to "Magic", "💫" to "Dizzy Star", "🌟" to "Glow Star", "🎶" to "Love Song",
                "🍫" to "Chocolate", "🍓" to "Berry", "🥂" to "Toast", "🔐" to "Locked", "♾️" to "Forever",
                "👑" to "Queen", "🦋" to "Butterfly"
            )
        ),
        StickerVaultCategory(
            "indian_fest", "Festivals", "🪔", 0xFFF97316L,
            listOf(
                "🪔" to "Diwali Diya", "🎆" to "Fireworks", "🎇" to "Sparkler", "✨" to "Glitter", "🧨" to "Cracker",
                "🕉️" to "Om", "🙏" to "Namaste", "🪷" to "Lotus", "🌺" to "Marigold", "🌼" to "Phool",
                "🎉" to "Utsav", "🎊" to "Confetti", "🎨" to "Holi", "🌈" to "Gulal", "💦" to "Pichkari",
                "🥁" to "Dhol", "🪈" to "Flute", "🪘" to "Tabla", "🔔" to "Ghanti", "🕯️" to "Candle",
                "🌙" to "Eid Moon", "⭐" to "Star", "🕌" to "Mosque", "🛕" to "Temple", "🎄" to "Xmas",
                "🎅" to "Santa", "🎁" to "Gift", "🇮🇳" to "India", "🪁" to "Kite", "🦚" to "Peacock",
                "🐘" to "Royal", "👑" to "Maharaja", "💫" to "Shubh", "🌟" to "Aarti", "🍬" to "Mithai",
                "🍯" to "Sweet", "🫖" to "Chai", "🥥" to "Coconut", "🍌" to "Prasad", "🌾" to "Harvest",
                "☀️" to "Surya", "🔥" to "Havan", "💃" to "Garba", "🕺" to "Bhangra", "🎭" to "Drama",
                "🧿" to "Nazar", "🦚" to "Mor", "🧡" to "Bhagwa", "💚" to "Hara", "🤍" to "Shanti",
                "🪄" to "Wish", "🏵️" to "Rosette"
            )
        ),
        StickerVaultCategory(
            "wedding", "Wedding", "💍", 0xFFEAB308L,
            listOf(
                "💍" to "Ring", "💎" to "Solitaire", "👰" to "Bride", "🤵" to "Groom", "💐" to "Garland",
                "🌹" to "Red Rose", "🌸" to "Jasmine", "🌺" to "Phool", "🪷" to "Lotus", "👑" to "Crown",
                "🪔" to "Lamp", "🕯️" to "Glow", "🥂" to "Cheers", "🍾" to "Pop", "🎂" to "Cake",
                "🍰" to "Slice", "🧁" to "Treat", "🎉" to "Baraat", "🎊" to "Petal", "🎆" to "Night Sky",
                "🎇" to "Sparkle", "🥁" to "Dholki", "🎻" to "Violin", "🎶" to "Sangeet", "💃" to "Dance",
                "🕺" to "Groove", "✨" to "Shagun", "💖" to "Forever", "❤️" to "Vivah", "💕" to "Soulmate",
                "🫶" to "Promise", "💌" to "Invite", "📜" to "Card", "🎀" to "Bow", "🎁" to "Blessing",
                "🦢" to "Grace", "🕊️" to "Peace", "🎠" to "Royal", "🏰" to "Palace", "🕌" to "Arch",
                "🚗" to "Doli Car", " horse" to "Ghodi", "🧿" to "Bless", "🌟" to "Star", "📸" to "Snap",
                "🎥" to "Cinema", "🌙" to "Mehndi", "🌿" to "Henna", "💛" to "Haldi", "❤️‍🔥" to "Passion",
                "👗" to "Lehenga", "🤵‍♂️" to "Sherwani"
            ).map { (g, n) -> if (g.startsWith(" ")) "🐎" to n else g to n }
        ),
        StickerVaultCategory(
            "cricket_sports", "Sports", "🏏", 0xFF22C55EL,
            listOf(
                "🏏" to "Cricket", "🏆" to "Trophy", "🥇" to "Gold", "🥈" to "Silver", "🥉" to "Bronze",
                "⚽" to "Football", "🏀" to "Basket", "🏈" to "Rugby", "⚾" to "Baseball", "🎾" to "Tennis",
                "🏐" to "Volley", "🏉" to "Ball", "🎱" to "Pool", "🏓" to "PingPong", "🏸" to "Badminton",
                "🥊" to "Boxing", "🥋" to "Karate", "🎯" to "Target", "⛳" to "Golf", "🏹" to "Archery",
                "🎣" to "Fish", "🏊" to "Swim", "🚴" to "Cycle", "🏃" to "Sprint", "🏋️" to "Lift",
                "🤸" to "Flip", "⛷️" to "Ski", "🏂" to "Board", "🛹" to "Skate", "🏄" to "Surf",
                "🚣" to "Row", "🧗" to "Climb", "🏇" to "Race", "🏎️" to "F1 Car", "🏍️" to "Moto",
                "🥇" to "Winner", "🎖️" to "Medal", "🎗️" to "Ribbon", "📣" to "Cheer", "📯" to "Horn",
                "🔥" to "Sixer", "💥" to "Smash", "⚡" to "Fast", "💪" to "Power", "🙌" to "Victory",
                "🏟️" to "Stadium", "⏱️" to "Timer", "🚩" to "Flag", "👟" to "Cleat", "🥅" to "Goal",
                "🏑" to "Hockey", "🎳" to "Strike"
            )
        ),
        StickerVaultCategory(
            "gaming", "Gaming", "🎮", 0xFF00E5FFL,
            listOf(
                "🎮" to "Gamepad", "🕹️" to "Joystick", "👾" to "Alien", "🤖" to "Bot", "🎯" to "Headshot",
                "💥" to "Boom", "🔥" to "Clutch", "⚡" to "Volt", "💀" to "Elim", "☠️" to "Skull",
                "💣" to "Bomb", "🧨" to "TNT", "⚔️" to "Sword", "🗡️" to "Blade", "🛡️" to "Shield",
                "🏹" to "Bow", "🔫" to "Blaster", "🪖" to "Helmet", "👑" to "MVP", "🏆" to "Booyah",
                "💎" to "Gem", "🪙" to "Coin", "💰" to "Loot", "📦" to "Drop", "🔑" to "Key",
                "🧪" to "Potion", "❤️" to "HP", "💙" to "Shield+", "⭐" to "XP", "🌟" to "Rank",
                "🚀" to "Boost", "🛸" to "UFO", "🎲" to "Dice", "🃏" to "Joker", "♟️" to "Chess",
                "🖥️" to "PC Rig", "⌨️" to "Keys", "🖱️" to "Mouse", "🎧" to "Headset", "🎙️" to "Mic",
                "📡" to "Ping", "🔋" to "Battery", "🔌" to "Plug", "⚙️" to "Settings", "🧬" to "Mutate",
                "☄️" to "Meteor", "🌀" to "Portal", "🔮" to "Mana", "🥷" to "Ninja", "🧙" to "Mage",
                "🐉" to "Dragon", "🐺" to "Wolf"
            )
        ),
        StickerVaultCategory(
            "social", "Social", "📲", 0xFFEC4899L,
            listOf(
                "👍" to "Like", "❤️" to "Heart", "🔔" to "Bell", "📲" to "Follow", "📤" to "Share",
                "💬" to "Comment", "🔖" to "Save", "▶️" to "Play", "⏸️" to "Pause", "🔁" to "Repost",
                "➕" to "Add", "✅" to "Verified", "☑️" to "Check", "🔥" to "Viral", "📈" to "Trending",
                "💯" to "100%", "🚀" to "Boost", "⭐" to "Rate", "🌟" to "Top", "📣" to "Shout",
                "📢" to "Announce", "🔗" to "Link", "📌" to "Pin", "📍" to "Tag", "🆕" to "NEW",
                "UP!" to "UP", "🔥" to "HOT", "LIVE" to "LIVE", "SUB" to "SUB", "VIP" to "VIP",
                "PRO" to "PRO", "HD" to "HD", "4K" to "4K", "OG" to "OG", "OP" to "OP",
                "POV" to "POV", "DM" to "DM", "FYI" to "FYI", "OMG" to "OMG", "WOW" to "WOW",
                "YES" to "YES", "NO" to "NO", "1M+" to "1M+", "10K" to "10K", "TOP" to "TOP",
                "👑" to "King", "🎬" to "Reel", "📸" to "Post", "🎙️" to "Cast", "💌" to "Inbox",
                "👀" to "Look", "🫵" to "You"
            )
        ),
        StickerVaultCategory(
            "hands", "Hands", "🙌", 0xFFF59E0BL,
            listOf(
                "👍" to "Thumbs Up", "👎" to "Down", "👏" to "Clap", "🙌" to "Praise", "👐" to "Open",
                "🤲" to "Palms", "🤝" to "Deal", "🙏" to "Namaste", "✌️" to "Peace", "🤞" to "Luck",
                "🤟" to "Love You", "🤘" to "Rock On", "👌" to "OK", "🤌" to "Perfect", "🤏" to "Pinch",
                "👈" to "Left", "👉" to "Right", "👆" to "Up", "👇" to "Down Ptr", "☝️" to "One",
                "✋" to "Stop", "🤚" to "Back", "🖐️" to "Five", "🖖" to "Vulcan", "👋" to "Wave",
                "🤙" to "Call Me", "💪" to "Flex", "🦾" to "Bionic", "🖕" to "Nope", "✍️" to "Write",
                "🤳" to "Selfie", "💅" to "Slay", "👊" to "Fist", "✊" to "Power", "🤛" to "Bump L",
                "🤜" to "Bump R", "🫶" to "Heart", "🫰" to "Snap", "🫱" to "Offer", "🫲" to "Hold",
                "🫳" to "Drop", "🫴" to "Lift", "🫵" to "Point You", "🥹" to "Moved", "🙏" to "Thanks",
                "👏" to "Bravo", "🤝" to "Team", "✊" to "Unity", "✌️" to "Victory", "💪" to "Strong",
                "👍" to "Nice", "👌" to "Clean"
            )
        ),
        StickerVaultCategory(
            "vfx_elements", "VFX", "⚡", 0xFF38BDF8L,
            listOf(
                "⚡" to "Zap", "🔥" to "Flame", "💥" to "Blast", "✨" to "Sparkle", "🌟" to "Star",
                "💫" to "Swirl", "☄️" to "Comet", "🌈" to "Rainbow", "💨" to "Wind", "💦" to "Splash",
                "💧" to "Drop", "❄️" to "Snow", "🌊" to "Wave", "🌪️" to "Tornado", "🌫️" to "Fog",
                "☁️" to "Cloud", "⛈️" to "Storm", "🌩️" to "Thunder", "☀️" to "Sun", "🌙" to "Moon",
                "⭐" to "Twinkle", "🔮" to "Orb", "💠" to "Prism", "🔷" to "Shard", "🔶" to "Amber",
                "🔹" to "Dot", "🔸" to "Flare", "⭕" to "Ring", "✴️" to "Burst", "✳️" to "Beam",
                "❇️" to "Pulse", "🎆" to "Boom", "🎇" to "Spark", "🧨" to "Pop", "☢️" to "Nuke",
                "☣️" to "Bio", "⚛️" to "Atom", "🌀" to "Vortex", "🫧" to "Bubble", "🪽" to "Wing",
                "🕊️" to "Feather", "🦋" to "Flutter", "🧊" to "Ice", "🌋" to "Lava", "🌞" to "Flare",
                "🌠" to "Meteor", "🪄" to "Magic", "💎" to "Crystal", "🔋" to "Charge", "🪩" to "Disco",
                "🎇" to "Glow", "💢" to "Impact"
            )
        ),
        StickerVaultCategory(
            "food", "Food", "🍕", 0xFFEA580CL,
            listOf(
                "🍕" to "Pizza", "🍔" to "Burger", "🍟" to "Fries", "🌭" to "Hotdog", "🌮" to "Taco",
                "🌯" to "Wrap", "🍿" to "Popcorn", "🧁" to "Cupcake", "🍩" to "Donut", "🍪" to "Cookie",
                "🎂" to "Cake", "🍰" to "Pastry", "🍫" to "Choco", "🍬" to "Candy", "🍭" to "Lolli",
                "🍦" to "Cone", "🍧" to "Ice", "🍨" to "Sundae", "☕" to "Coffee", "🫖" to "Chai",
                "🍵" to "Matcha", "🥤" to "Soda", "🧋" to "Boba", "🧃" to "Juice", "🥛" to "Milk",
                "🍹" to "Mocktail", "🥂" to "Toast", "🍾" to "Fizz", "🍎" to "Apple", "🍊" to "Orange",
                "🍋" to "Lemon", "🍌" to "Banana", "🍉" to "Melon", "🍇" to "Grape", "🍓" to "Berry",
                "🥭" to "Mango", "🍍" to "Pine", "🥥" to "Coco", "🍑" to "Peach", "🍒" to "Cherry",
                "🥑" to "Avo", "🌶️" to "Chili", "🍛" to "Curry", "🍜" to "Noodles", "🍲" to "Thali",
                "🍱" to "Bento", "🍣" to "Sushi", "🥟" to "Momo", "🫓" to "Roti", "🥞" to "Pancake",
                "🧇" to "Waffle", "🍯" to "Honey"
            )
        ),
        StickerVaultCategory(
            "travel", "Travel", "✈️", 0xFF0EA5E9L,
            listOf(
                "✈️" to "Flight", "🛫" to "Takeoff", "🛬" to "Land", "🚀" to "Rocket", "🚁" to "Chopper",
                "🚂" to "Train", "🚆" to "Express", "🚌" to "Bus", "🚐" to "Van", "🚕" to "Cab",
                "🚗" to "Roadtrip", "SUV" to "SUV", "🛵" to "Scooty", "🏍️" to "Tour", "🚲" to "Bike",
                "⛵" to "Sail", "🚢" to "Cruise", "🚤" to "Boat", "🗺️" to "Map", "🧭" to "Compass",
                "📍" to "Pin", "🌍" to "Earth", "🌎" to "Globe", "🌏" to "Asia", "🏔️" to "Alps",
                "⛰️" to "Hill", "🌋" to "Volcano", "🏕️" to "Camp", "🏖️" to "Beach", "🏜️" to "Desert",
                "🏝️" to "Island", "🌅" to "Sunrise", "🌄" to "Dawn", "🌆" to "City", "🌇" to "Sunset",
                "🌃" to "Night", "🌉" to "Bridge", "🗼" to "Tower", "🗽" to "Statue", "🏰" to "Fort",
                "🕌" to "Taj", "🛕" to "Temple", "⛩️" to "Gate", "🎡" to "Wheel", "🎢" to "Coaster",
                "🧳" to "Bag", "🎒" to "Pack", "📸" to "Camera", "🛂" to "Visa", "🎫" to "Ticket",
                "⛽" to "Fuel", "🛣️" to "Highway"
            ).map { (g, n) -> if (g == "SUV") "🚙" to n else g to n }
        ),
        StickerVaultCategory(
            "cars_bikes", "Auto", "🏎️", 0xFFEF4444L,
            listOf(
                "🏎️" to "F1", "🚗" to "Car", "🚙" to "SUV", "🚕" to "Taxi", "🚓" to "Police",
                "🚑" to "Med", "🚒" to "Fire", "🚚" to "Truck", "🚛" to "Lorry", "🚜" to "Tractor",
                "🏍️" to "Superbike", "🛵" to "Scooter", "🚲" to "Cycle", "🛴" to "Kick", "🛺" to "Auto",
                "🛞" to "Wheel", "⚙️" to "Gear", "🔧" to "Wrench", "🔨" to "Tool", "🔩" to "Bolt",
                "⛽" to "Fuel", "🔋" to "EV", "🔌" to "Charge", "⚡" to "Turbo", "🔥" to "Exhaust",
                "💨" to "Drift", "💥" to "Rev", "🏁" to "Finish", "🚦" to "Signal", "🚧" to "Cone",
                "🛣️" to "Road", "🛑" to "Brake", "🚨" to "Siren", "🗝️" to "Key", "🧭" to "GPS",
                "⏱️" to "0-100", "🏆" to "Race", "👑" to "King", "💀" to "Phonk", "😈" to "Beast",
                "🕶️" to "Shade", "🔊" to "Bass", "🎵" to "Vibe", "📸" to "Roll", "🌙" to "Night",
                "🌉" to "Bridge", "🏙️" to "Street", "💯" to "Clean", "🚀" to "Launch", "🎯" to "Apex",
                "🛡️" to "Armor", "💎" to "Wrap"
            )
        ),
        StickerVaultCategory(
            "music_dance", "Music", "🎵", 0xFFA855F7L,
            listOf(
                "🎵" to "Note", "🎶" to "Melody", "🎼" to "Score", "🎧" to "Phones", "🎤" to "Vocal",
                "🎙️" to "Studio", "📻" to "Radio", "🔊" to "Loud", "🔉" to "Sound", "🔔" to "Ding",
                "🎸" to "Guitar", "🎹" to "Piano", "🥁" to "Drums", "🪘" to "Dhol", "🎷" to "Sax",
                "🎺" to "Horn", "🎻" to "Violin", "🪕" to "Sitar", "🪈" to "Flute", "🪗" to "Keys",
                "🎚️" to "Fader", "🎛️" to "Mixer", "📀" to "DVD", "💿" to "Disc", "📼" to "Tape",
                "🪩" to "Disco", "💃" to "Dance", "🕺" to "Groove", "👯" to "Squad", "🎭" to "Stage",
                "🎪" to "Show", "🎉" to "Club", "🔥" to "Banger", "⚡" to "Drop", "💥" to "Bass",
                "❤️" to "Vibe", "💜" to "Lofi", "💙" to "Chill", "🌙" to "Night", "✨" to "Synth",
                "🤖" to "EDM", "👑" to "DJ", "🏆" to "Hit", "💯" to "Beat", "🔁" to "Loop",
                "▶️" to "Play", "⏭️" to "Next", "🔀" to "Mix", "🎶" to "BGM", "🗣️" to "Rap",
                "⭐" to "Star", "🎬" to "MV"
            )
        ),
        StickerVaultCategory(
            "fashion", "Fashion", "👗", 0xFFE879F9L,
            listOf(
                "👗" to "Dress", "👠" to "Heels", "👟" to "Sneaker", "👢" to "Boot", "👜" to "Bag",
                "👛" to "Purse", "🕶️" to "Shades", "👓" to "Frame", "👒" to "Hat", "🧢" to "Cap",
                "👑" to "Crown", "💍" to "Ring", "💎" to "Ice", "📿" to "Beads", "🧣" to "Scarf",
                "🧥" to "Coat", "👕" to "Tee", "👖" to "Denim", "🩳" to "Short", "🥼" to "Blazer",
                "👔" to "Tie", "💄" to "Lip", "💅" to "Nails", "💋" to "Gloss", "🪞" to "Mirror",
                "🧴" to "Glow", "🎀" to "Bow", "🪭" to "Fan", "🌸" to "Floral", "✨" to "Slay",
                "🌟" to "Chic", "💖" to "Glam", "🔥" to "Drip", "💯" to "Fit", "📸" to "OOTD",
                "🛍️" to "Shop", "🏷️" to "Sale", "💳" to "Card", "🎁" to "Haul", "🦋" to "Trend",
                "🌈" to "Color", "🤍" to "Clean", "🖤" to "Dark", "💜" to "Lilac", "🧡" to "Amber",
                "🎨" to "Style", "✂️" to "Cut", "🧵" to "Sew", "💃" to "Walk", "🥰" to "Cute",
                "😍" to "Fab", "⭐" to "Icon"
            )
        ),
        StickerVaultCategory(
            "fitness", "Fitness", "💪", 0xFF10B981L,
            listOf(
                "💪" to "Bicep", "🏋️" to "Lift", "🤸" to "Core", "🏃" to "Run", "🚴" to "Bike",
                "🏊" to "Swim", "🥊" to "Box", "🧘" to "Yoga", "🔥" to "Burn", "⚡" to "Energy",
                "💥" to "Pump", "🏆" to "Goal", "🥇" to "PR", "⏱️" to "HIIT", "⏰" to "Alarm",
                "❤️" to "Cardio", "🫀" to "Heart", "🫁" to "Breath", "🧠" to "Focus", "🦴" to "Strong",
                "🦵" to "LegDay", "🦶" to "Step", "👟" to "Shoe", "🥤" to "Shake", "💧" to "Water",
                "🍌" to "Fuel", "🥗" to "Clean", "🥚" to "Protein", "🥑" to "Macros", "🥦" to "Green",
                "😴" to "Rest", "📈" to "Gains", "🎯" to "Target", "✅" to "Done", "💯" to "100%",
                "🦁" to "Beast", "🐺" to "Grind", "👑" to "Champ", "⚔️" to "Fight", "🛡️" to "Armor",
                "🌡️" to "Heat", "❄️" to "IceBath", "☀️" to "Morning", "🌙" to "Night", "📅" to "Streak",
                "🔔" to "Gym", "🎶" to "Playlist", "📸" to "Flex", "🚀" to "LevelUp", "🙌" to "Proud",
                "✊" to "Hustle", "⭐" to "Star"
            )
        ),
        StickerVaultCategory(
            "tech_ai", "Tech & AI", "🤖", 0xFF06B6D4L,
            listOf(
                "🤖" to "AI Bot", "💻" to "Laptop", "🖥️" to "Setup", "📱" to "Phone", "📲" to "App",
                "⌨️" to "Code", "🖱️" to "Mouse", "🎧" to "Audio", "🎙️" to "Mic", "📷" to "Cam",
                "📹" to "Video", "🧠" to "Neural", "⚡" to "Fast", "🔋" to "Power", "🔌" to "Plug",
                "📡" to "5G", "📶" to "Signal", "🌐" to "Web", "☁️" to "Cloud", "💾" to "Save",
                "💿" to "Data", "📁" to "File", "🔐" to "Secure", "🛡️" to "Safe", "🔑" to "Key",
                "⚙️" to "CPU", "🛠️" to "Build", "🔧" to "Fix", "🧪" to "Beta", "🔬" to "Lab",
                "📊" to "Stats", "📈" to "Grow", "💡" to "Idea", "🚀" to "Launch", "🛰️" to "Sat",
                "🛸" to "Future", "🧬" to "Bio", "🔮" to "Smart", "✨" to "Magic", "💎" to "Pro",
                "🎯" to "Pixel", "⏱️" to "60fps", "🔥" to "Hot", "🧩" to "Plugin", "📦" to "SDK",
                "🔗" to "API", "🏷️" to "Version", "⚠️" to "Bug", "✅" to "Fixed", "💬" to "Chat",
                "🎮" to "GPU", "📺" to "4K TV"
            )
        ),
        StickerVaultCategory(
            "money_biz", "Money", "💰", 0xFF22C55EL,
            listOf(
                "💰" to "Bag", "💵" to "Cash", "💸" to "Flow", "💳" to "Card", "🪙" to "Coin",
                "🏦" to "Bank", "📈" to "Profit", "📊" to "Chart", "📉" to "Dip", "💹" to "Trade",
                "💼" to "Brief", "👔" to "Boss", "🏢" to "HQ", "🚀" to "Scale", "🎯" to "Goal",
                "💎" to "Rich", "👑" to "King", "🏆" to "Win", "🤝" to "Deal", "✍️" to "Sign",
                "📝" to "Plan", "📅" to "Q1", "⏰" to "Time", "💡" to "Pitch", "🔑" to "Asset",
                "🛡️" to "Hedge", "🌐" to "Global", "🛒" to "Sales", "🛍️" to "Shop", "📦" to "Order",
                "🚚" to "Ship", "🏷️" to "Price", "💯" to "ROI", "🔥" to "Boom", "⚡" to "Fast",
                "✅" to "Paid", "📣" to "Ads", "📱" to "Ecom", "💻" to "SaaS", "🧠" to "Mind",
                "☕" to "Grind", "🌟" to "Brand", "🥇" to "Top 1", "🎉" to "Launch", "📢" to "Offer",
                "🔔" to "Sale", "🎁" to "Bonus", "🔒" to "Vault", "🧾" to "Bill", "📌" to "Focus",
                "🧲" to "Leads", "🦁" to "Alpha"
            )
        ),
        StickerVaultCategory(
            "memes", "Memes", "🤪", 0xFFF43F5EL,
            listOf(
                "🤪" to "Crazy", "🤡" to "Clown", "💀" to "Dead", "🗿" to "Sigma", "👀" to "Sus",
                "🤨" to "Rock", "🙃" to "Fine", "🫡" to "Salute", "🫠" to "Melt", "🫣" to "Peek",
                "🤭" to "Oops", "🤫" to "Shh", "🤥" to "Cap", "😈" to "Evil", "👻" to "Ghost",
                "💩" to "Bruh", "🙄" to "Sure", "😤" to "Mad", "😭" to "Ded", "😱" to "OMG",
                "🤯" to "Wait", "🤔" to "Hmm", "😴" to "Bored", "🍿" to "Drama", "☕" to "Tea",
                "🧢" to "No Cap", "💯" to "Fax", "🔥" to "Lit", "❄️" to "Cold", "🐐" to "GOAT",
                "🐍" to "Snake", "🐸" to "Pepe", "🐕" to "Doge", "🦍" to "Ape", "🦆" to "Quack",
                "🐢" to "Slow", "🚨" to "Alert", "⚠️" to "Warn", "🛑" to "Stop", "💢" to "Bonk",
                "💤" to "AFK", "🤡" to "Joke", "🎭" to "Act", "📢" to "Meme", "⚡" to "Plot",
                "💥" to "Yeet", "😂" to "XD", "🤣" to "LMAO", "😎" to "Chad", "🧠" to "BigBrain",
                "💸" to "Broke", "👑" to "W"
            )
        ),
        StickerVaultCategory(
            "cinema_hud", "Cinema", "🎬", 0xFF94A3B8L,
            listOf(
                "🎬" to "Clapper", "🎥" to "Cam", "📹" to "REC", "🎞️" to "Reel", "📽️" to "Proj",
                "📺" to "CRT", "📻" to "VHS", "🎭" to "Drama", "🎟️" to "Pass", "🎫" to "Ticket",
                "🍿" to "Snack", "🎤" to "Mic", "🎧" to "Mix", "💡" to "Key", "🔦" to "Spot",
                "📸" to "Flash", "🔍" to "Zoom", "⏱️" to "TC", "⏰" to "Cue", "🎯" to "Focus",
                "📐" to "Frame", "📏" to "Grid", "✂️" to "Cut", "🔁" to "Loop", "▶️" to "Play",
                "⏸️" to "Hold", "⏹️" to "Stop", "⏺️" to "Dot", "⏩" to "FF", "⏪" to "RW",
                "🔊" to "SFX", "🔇" to "Mute", "⭐" to "Star", "🌟" to "Oscar", "🏆" to "Award",
                "👑" to "Best", "🔴" to "Live", "🟢" to "On Air", "🟡" to "Warn", "⚫" to "Fade",
                "⚪" to "Flash", "🟥" to "Bar", "🟦" to "Safe", "🟩" to "Key", "✨" to "Grade",
                "🌈" to "LUT", "🖼️" to "Still", "📌" to "Mark", "🔔" to "Take", "🗣️" to "Action",
                "💯" to "Wrap", "🚀" to "Export"
            )
        ),
        StickerVaultCategory(
            "animals", "Animals", "🦁", 0xFFF97316L,
            listOf(
                "🐶" to "Dog", "🐱" to "Cat", "🐭" to "Mouse", "🐹" to "Ham", "🐰" to "Bunny",
                "🦊" to "Fox", "🐻" to "Bear", "🐼" to "Panda", "🐨" to "Koala", "🐯" to "Tiger",
                "🦁" to "Lion", "🐮" to "Cow", "🐷" to "Pig", "🐸" to "Frog", "🐵" to "Monkey",
                "🐔" to "Hen", "🐧" to "Pengu", "🐦" to "Bird", "🐤" to "Chick", "🦆" to "Duck",
                "🦅" to "Eagle", "🦉" to "Owl", "🦇" to "Bat", "🐺" to "Wolf", "🐗" to "Boar",
                "🐴" to "Horse", "🦄" to "Uni", "🐝" to "Bee", "🦋" to "Fly", "🐌" to "Snail",
                "🐞" to "Bug", "🐢" to "Turtle", "🐍" to "Snake", "🦎" to "Gecko", "🦖" to "Dino",
                "🐙" to "Octo", "🦑" to "Squid", "🦀" to "Crab", "🐬" to "Dolph", "🐳" to "Whale",
                "🦈" to "Shark", "🐊" to "Croc", "🐆" to "Cheeta", "🐘" to "Ele", "🦒" to "Giraf",
                "🦘" to "Roo", "🦌" to "Deer", "🦚" to "Peac", "🦜" to "Parrot", "🦩" to "Flam",
                "🐾" to "Paw", "🐐" to "GOAT"
            )
        ),
        StickerVaultCategory(
            "nature", "Nature", "🌿", 0xFF22C55EL,
            listOf(
                "🌿" to "Leaf", "🍃" to "Breeze", "🍀" to "Clover", "☘️" to "Luck", "🌱" to "Sprout",
                "🌲" to "Pine", "🌳" to "Oak", "🌴" to "Palm", "🌵" to "Cactus", "🌾" to "Wheat",
                "🌷" to "Tulip", "🌹" to "Rose", "🥀" to "Dry", "🌺" to "Bloom", "🌸" to "Sakura",
                "🌼" to "Daisy", "🌻" to "Sunfl", "🪷" to "Lotus", "🍄" to "Shroom", "🍁" to "Maple",
                "🍂" to "Autumn", "🪨" to "Stone", "🏔️" to "Peak", "⛰️" to "Mount", "🌋" to "Lava",
                "🌊" to "Ocean", "💧" to "Dew", "🌈" to "Arc", "☀️" to "Sun", "🌙" to "Moon",
                "⭐" to "Star", "🔥" to "Camp", "💨" to "Wind", "❄️" to "Frost", "🌍" to "Globe",
                "🦋" to "Wing", "🐝" to "Honey", "🐚" to "Shell", "🪸" to "Coral", "🪶" to "Plume",
                "🌾" to "Field", "🌳" to "Forest", "🏞️" to "Park", "🌅" to "Dawn", "🌇" to "Dusk",
                "🌌" to "Milky", "🌠" to "Wish", "🪴" to "Plant", "💐" to "Bunch", "🌰" to "Acorn",
                "🍇" to "Vine", "✨" to "Pure"
            )
        ),
        StickerVaultCategory(
            "weather", "Sky", "🌈", 0xFF38BDF8L,
            listOf(
                "☀️" to "Sunny", "🌤️" to "Partly", "⛅" to "Cloud", "🌥️" to "Over", "🌦️" to "Shower",
                "🌧️" to "Rain", "⛈️" to "Storm", "🌩️" to "Light", "🌨️" to "Snow", "❄️" to "Flake",
                "☃️" to "Frosty", "🌬️" to "Gust", "💨" to "Breeze", "🌪️" to "Twist", "🌫️" to "Mist",
                "🌈" to "Rainb", "☔" to "Umbr", "⚡" to "Bolt", "🔥" to "Heat", "🧊" to "Ice",
                "🌙" to "Cresc", "🌛" to "Moon1", "🌜" to "Moon2", "🌕" to "Full", "🌖" to "Gibb",
                "🌗" to "Half", "🌘" to "Wane", "🌑" to "New", "🌒" to "Wax", "🌓" to "Quart",
                "🌞" to "Solar", "⭐" to "Star", "🌟" to "Shine", "✨" to "Twink", "💫" to "Orbit",
                "☄️" to "Comet", "🌠" to "Shoot", "🌌" to "Galax", "🪐" to "Saturn", "🌍" to "Earth",
                "🚀" to "Space", "🛸" to "Alien", "🔭" to "Scope", "☀️" to "Noon", "🌅" to "Rise",
                "🌇" to "Set", "🌃" to "CityN", "🌉" to "Night", "💧" to "Drop", "💦" to "Wet",
                "🌡️" to "Temp", "🧭" to "North"
            )
        ),
        StickerVaultCategory(
            "arrows_shapes", "Shapes", "➡️", 0xFF00E5FFL,
            listOf(
                "➡️" to "Right", "⬅️" to "Left", "⬆️" to "Up", "⬇️" to "Down", "↗️" to "Up R",
                "↘️" to "Dn R", "↙️" to "Dn L", "↖️" to "Up L", "↔️" to "Horiz", "↕️" to "Vert",
                "↩️" to "Undo", "↪️" to "Redo", "🔄" to "Sync", "🔁" to "Loop", "🔀" to "Shuf",
                "⭕" to "Circle", "🔴" to "Red", "🟠" to "Orng", "🟡" to "Yell", "🟢" to "Grn",
                "🔵" to "Blue", "🟣" to "Purp", "⚫" to "Blk", "⚪" to "Wht", "🔶" to "DiamO",
                "🔷" to "DiamB", "🔸" to "MiniO", "🔹" to "MiniB", "🔺" to "TriU", "🔻" to "TriD",
                "🟥" to "SqR", "🟧" to "SqO", "🟨" to "SqY", "🟩" to "SqG", "🟦" to "SqB",
                "🟪" to "SqP", "⬛" to "SqK", "⬜" to "SqW", "⭐" to "Star", "✨" to "Plus",
                "➕" to "Add", "➖" to "Sub", "✖️" to "Cross", "➗" to "Div", "❗" to "Alert",
                "❓" to "Ask", "‼️" to "Wow", "⁉️" to "Huh", "💯" to "100", "✅" to "Check",
                "❌" to "Wrong", "✳️" to "Burst"
            )
        ),
        StickerVaultCategory(
            "study", "Study", "📚", 0xFF6366F1L,
            listOf(
                "📚" to "Books", "📖" to "Read", "📘" to "Blue", "📕" to "Red", "📗" to "Green",
                "📙" to "Notes", "📓" to "Diary", "📒" to "Pad", "📝" to "Write", "✏️" to "Pencil",
                "🖊️" to "Pen", "🖍️" to "Color", "📏" to "Ruler", "📐" to "Angle", "✂️" to "Cut",
                "📌" to "Pin", "📍" to "Point", "📎" to "Clip", "🗂️" to "Index", "📅" to "Exam",
                "⏰" to "Focus", "⏱️" to "Timer", "🎓" to "Grad", "🏫" to "School", "🧠" to "Brain",
                "💡" to "Tip", "🔬" to "Sci", "🔭" to "Astro", "🧪" to "Chem", "⚗️" to "Lab",
                "🧬" to "Bio", "🧮" to "Math", "📊" to "Graph", "💻" to "Study", "🎧" to "Lofi",
                "☕" to "Break", "✅" to "Done", "⭐" to "A+", "💯" to "Full", "🏆" to "Top",
                "🔥" to "Streak", "🚀" to "Goal", "🎯" to "Aim", "🙌" to "Yay", "💪" to "Push",
                "🙏" to "Focus", "🌟" to "Shine", "📣" to "Facts", "🔎" to "Find", "❓" to "Quiz",
                "💬" to "Note", "⚡" to "Hacks"
            )
        ),
        StickerVaultCategory(
            "party", "Party", "🎉", 0xFFEC4899L,
            listOf(
                "🎉" to "Party", "🎊" to "Pop", "🥳" to "Bday", "🎂" to "Cake", "🍰" to "Slice",
                "🧁" to "Cup", "🎈" to "Balln", "🎁" to "Gift", "🎀" to "Bow", "🎆" to "Fire",
                "🎇" to "Spark", "✨" to "Glitz", "🥂" to "Cheer", "🍾" to "Champ", "🍹" to "Drink",
                "🍿" to "Popc", "🍕" to "Pizza", "🎵" to "Beat", "🎶" to "Song", "🎤" to "Sing",
                "💃" to "Dance", "🕺" to "Move", "🪩" to "Disco", "👑" to "Star", "🌟" to "VIP",
                "🔥" to "Lit", "💯" to "Best", "❤️" to "Love", "💖" to "Glow", "🎭" to "Fun",
                "🎪" to "Fair", "🎡" to "Ride", "🎠" to "Spin", "📸" to "Snap", "🎥" to "Clip",
                "🙌" to "Hands", "👏" to "Clap", "🤩" to "Hype", "😎" to "Cool", "🌈" to "Vibe",
                "💫" to "Magic", "🔔" to "Ding", "📣" to "Woo", "🪄" to "Wish", "💌" to "Inv",
                "📅" to "Date", "🕯️" to "Make", "🍬" to "Sweet", "🍭" to "Treat", "🍩" to "Ring",
                "🎃" to "Spook", "🎄" to "Xmas"
            )
        ),
        // 27 Additional Pro / Animated / Cartoon / Creator / Regional Categories (52 total!)
        StickerVaultCategory("cartoon_pop", "Cartoon", "💥", 0xFFFACC15L, listOf("💥","💣","💢","💫","💦","💨","⚡","🔥","⭐","🌟","✨","🌈","🎉","🎊","🎈","🎁","🍭","🍬","🍩","🧁","🍿","🍕","🍔","🍟","🦖","🦄","🐲","🐙","🐸","🐵","🐶","🐱","🐰","🐻","🐼","🐯","🦁","🦊","🐺","🦝","🤖","👾","👻","🤡","😈","🤪","🤩","😎","😱","🤯","🥳","😍").map { it to "Pop" }),
        StickerVaultCategory("anime_fx", "Anime FX", "⚔️", 0xFFEC4899L, listOf("⚔️","🗡️","🛡️","🔥","⚡","💥","💢","💨","💦","🌀","🌸","🌺","🌙","⭐","🌟","✨","💫","☄️","🐉","🦊","🐺","🦅","👁️","💀","👻","🥷","🧙","🧛","🧚","🧜","🎭","🧿","🔮","📿","⛩️","🗾","🎌","🏮","🎋","🎍","🍜","🍙","🍣","🍡","🍵","🎴","🎵","🎶","❤️‍🔥","💔","😭","😤").map { it to "Anime" }),
        StickerVaultCategory("cyberpunk", "Cyberpunk", "🦾", 0xFF00F5FFL, listOf("🦾","🦿","🤖","👾","⚡","🔌","🔋","📡","🛰️","🛸","💻","🖥️","⌨️","🖱️","🎮","🕹️","🧬","🔬","🧪","🔭","⚙️","🔧","🔩","🛡️","🔐","🔑","💎","🔷","🔹","🔶","🔸","💠","⭕","✴️","✳️","❇️","🌀","☄️","🌌","🌃","🌆","🌉","🚨","⚠️","☢️","☣️","⚛️","📈","📊","⏱️","🎯","🔥").map { it to "Cyber" }),
        StickerVaultCategory("desimemes", "Desi Fun", "🤣", 0xFFF97316L, listOf("🤣","😂","😎","🤩","🥳","🤪","🤡","💀","🗿","👀","🫡","🙏","🫶","👏","🔥","💯","⚡","💥","🏏","🫖","🍛","🫓","🥟","🍬","🥭","🪔","🎉","🎊","🥁","🪘","🦚","🐘","🛺","🛵","🏍️","🚗","👑","💰","💸","📣","📢","🎬","📸","🎙️","🎧","🎶","💃","🕺","❤️","💔","😱","🤯").map { it to "Desi" }),
        StickerVaultCategory("bollywood", "Bollywood", "🎭", 0xFFE11D48L, listOf("🎭","🎬","🎥","🎞️","📽️","🌟","⭐","✨","💫","🔥","❤️","💖","💘","💋","🌹","💐","💍","👑","💎","💃","🕺","🎶","🎵","🎤","🥁","🪘","🎺","🎷","🎻","🎉","🎊","🎆","🎇","🥂","🍾","🕶️","💄","👠","👗","🚗","🏍️","🏰","🕌","🌙","☀️","🌈","📸","🏆","🥇","💯","😍","🥹").map { it to "Filmy" }),
        StickerVaultCategory("podcast", "Podcast", "🎙️", 0xFF38BDF8L, listOf("🎙️","🎤","🎧","🔊","🔉","📻","🎚️","🎛️","🎵","🎶","💬","💭","🗯️","📢","📣","🗣️","👂","🧠","💡","⚡","🔥","📈","📊","⭐","🌟","✨","✅","✔️","❌","❓","❗","‼️","⁉️","📌","📍","🔖","📝","✏️","🖊️","📚","📖","☕","🫖","⏰","⏱️","🎥","📹","🔴","🟢","💯","👑","🏆").map { it to "Cast" }),
        StickerVaultCategory("youtube_kit", "YouTube", "▶️", 0xFFEF4444L, listOf("▶️","⏸️","⏹️","⏺️","⏩","⏪","⏭️","⏮️","🔁","🔀","🔔","🔕","👍","👎","💬","📤","📲","🔗","📌","📍","✅","🆕","🔥","⚡","💥","💯","📈","📊","🎯","🏆","🥇","👑","💎","💰","💵","🚀","⭐","🌟","✨","🎬","🎥","📹","📸","💡","🧠","⚠️","🚨","👀","🫵","😱","🤯","😍").map { it to "YT" }),
        StickerVaultCategory("reels_kit", "Reels Kit", "📱", 0xFFD946EFL, listOf("📱","📲","🎬","🎥","📸","✨","🌟","💫","🔥","💖","💗","💓","💕","❤️‍🔥","🌈","🦋","🌸","🌺","💄","👗","👠","🕶️","👜","💍","👑","🎵","🎶","🎧","💃","🕺","☕","🧋","🍰","🍕","✈️","🏖️","🌅","🌆","🌃","🎉","🎊","💯","📈","🚀","✅","📌","💬","👍","🔔","🫶","😍","🤩").map { it to "Reel" }),
        StickerVaultCategory("vlog_life", "Vlog Life", "📸", 0xFF0EA5E9L, listOf("📸","📷","🎥","📹","🎬","🧳","🎒","✈️","🛫","🛬","🚗","🚙","🛵","🚲","🗺️","🧭","📍","🏔️","🏖️","🏝️","🏕️","🌅","🌄","🌇","🌃","🌆","🌉","☕","🫖","🍕","🍔","🍜","🍦","🍩","🥐","🏨","🏠","🛏️","🛁","☀️","🌙","🌈","✨","💛","😊","😎","🥳","🙌","✌️","🎵","🎶","❤️").map { it to "Vlog" }),
        StickerVaultCategory("retro_80s", "Retro 80s", "📼", 0xFFB084FFL, listOf("📼","📀","💿","📻","📺","🕹️","🎮","👾","🕶️","🎧","🎤","🎸","🎹","🎷","🪩","🌈","⚡","✨","🌟","💫","🔥","💖","💜","💙","💗","🌴","🌅","🌇","🌃","🏙️","🚗","🏎️","🚀","🛸","👽","🤖","💎","🔶","🔷","🔺","🔻","⭕","⭐","☀️","🌙","🪐","☄️","💯","🎉","🎊","💥","😎").map { it to "Retro" }),
        StickerVaultCategory("neon_signs", "Neon Sign", "💡", 0xFF00E5FFL, listOf("💡","⚡","🔥","💥","✨","🌟","💫","⭐","❤️","💙","💜","💖","💗","⭕","🔴","🔵","🟣","🟢","🟡","🟠","🔷","🔶","🔹","🔸","💠","✴️","✳️","❇️","➡️","⬅️","⬆️","⬇️","↗️","↘️","✅","❌","❗","❓","💯","🎵","🎶","🎮","🎧","👑","💎","🚀","🌙","☀️","🌈","🦋","💀","😎").map { it to "Neon" }),
        StickerVaultCategory("luxury_vip", "Luxury", "👑", 0xFFFFD700L, listOf("👑","💎","💍","💰","💵","💳","🪙","🏦","🏆","🥇","🎖️","⭐","🌟","✨","💫","🥂","🍾","🍸","🍷","⌚","🕶️","👜","👛","👠","👗","👔","🤵","🏰","🛥️","✈️","🚁","🏎️","🚗","🌹","🌺","🦢","🦚","🦁","🐆","🖤","🤍","💛","🔥","💯","✅","🔐","🗝️","📜","🎭","🎶","📸","😍").map { it to "VIP" }),
        StickerVaultCategory("horror_dark", "Dark FX", "💀", 0xFFDC2626L, listOf("💀","☠️","👻","🎃","😈","👿","👹","👺","🧛","🧟","🦇","🕷️","🕸️","🐍","🦂","🐺","🦉","🐈‍⬛","🌑","🌘","🌒","🌙","⚡","🌩️","⛈️","🌪️","🌫️","🔥","🌋","🩸","💔","🥀","⚰️","🪦","🗡️","⚔️","🪓","⛓️","🔐","🔑","👁️","👀","😱","😨","😰","🥶","🤫","⚠️","🚨","🚫","❌","💢").map { it to "Dark" }),
        StickerVaultCategory("motivational", "Mindset", "🚀", 0xFF22C55EL, listOf("🚀","🔥","⚡","💪","🧠","🎯","🏆","🥇","👑","💎","📈","📊","💡","🌟","⭐","✨","☀️","🌅","🏔️","🦁","🦅","🐺","⚔️","🛡️","🔑","🔐","✅","💯","🙌","👏","✊","👊","🤝","🙏","⏰","⏱️","📅","📝","📚","🎓","💰","💵","🌍","❤️","❤️‍🔥","🎉","🥳","😎","🫡","➡️","⬆️","↗️").map { it to "Goal" }),
        StickerVaultCategory("kids_cute", "Cute Kids", "🧸", 0xFFF472B6L, listOf("🧸","🎀","🎈","🎁","🎂","🧁","🍭","🍬","🍪","🍩","🍦","🌈","☀️","🌙","⭐","🌟","✨","☁️","🦋","🐝","🐞","🌸","🌼","🌻","🐶","🐱","🐰","🐹","🐼","🐨","🐻","🦊","🦁","🐯","🦄","🦖","🦕","🐬","🐧","🐤","🐣","🦆","🚂","🚗","✈️","🚀","🎨","🖍️","📚","🎵","🥳","😊").map { it to "Cute" }),
        StickerVaultCategory("love_quotes", "Romance", "💘", 0xFFFB7185L, listOf("💘","💖","💗","💓","💞","💕","❤️","🧡","💛","💚","💙","💜","🤍","❤️‍🔥","❤️‍🩹","❣️","💟","💌","💋","🌹","🌷","🌸","🌺","💐","💍","💎","🫶","🤗","🥰","😍","😘","😗","😙","😚","🥺","🥹","🌙","⭐","🌟","✨","💫","🕊️","🦢","🦋","🎀","🎁","🧸","🥂","🍫","🍓","♾️","🎶").map { it to "Love" }),
        StickerVaultCategory("cricket_ipl", "T20 Pro", "🏏", 0xFF16A34AL, listOf("🏏","🏆","🥇","🥈","🥉","🎖️","🔥","💥","⚡","💪","🎯","⏱️","📣","📢","📯","🙌","👏","👊","✊","🦁","🐯","🦅","👑","💎","💰","⭐","🌟","✨","💯","📈","🚀","🇮🇳","🏟️","🚩","🏁","🎉","🎊","🎆","🎇","🥳","😎","🤩","😱","🤯","❤️","💙","💛","💜","🧡","💚","✅","▶️").map { it to "T20" }),
        StickerVaultCategory("football", "Football", "⚽", 0xFF10B981L, listOf("⚽","🥅","🏆","🥇","🥈","🥉","🎖️","👟","🏟️","⏱️","📣","📢","📯","🙌","👏","💪","🔥","⚡","💥","🎯","🚀","📈","💯","⭐","🌟","✨","👑","💎","🚩","🏁","🎉","🎊","🎆","🎇","🥳","😎","🤩","😱","🤯","❤️","💙","💛","💜","🤍","🖤","🟢","🔴","🔵","🟡","✅","▶️","🏃").map { it to "Goal" }),
        StickerVaultCategory("bgmi_ff", "Esports", "🎯", 0xFF06B6D4L, listOf("🎯","🎮","🕹️","🔫","💣","🧨","⚔️","🗡️","🛡️","🏹","🪖","💀","☠️","🔥","⚡","💥","👑","🏆","🥇","💎","🪙","💰","📦","🔑","🧪","❤️","💙","⭐","🌟","🚀","🛸","🤖","👾","🥷","🐺","🐉","🦅","🦁","🎧","🎙️","🖥️","⌨️","🖱️","📡","🔋","⏱️","💯","📈","🚨","⚠️","😎","🤩").map { it to "Pro" }),
        StickerVaultCategory("aesthetic", "Aesthetic", "🦋", 0xFFC084FCL, listOf("🦋","🌸","🌺","🌷","🌹","🪷","🌼","🌻","🌿","🍃","🍀","🌙","Cres","⭐","🌟","✨","💫","☁️","🌈","🌊","🐚","🪸","🕊️","🦢","🪶","🎀","🧸","💌","🕯️","🪞","🧴","🫧","☕","🍵","🧋","🍓","🍑","🍒","🍇","🥐","🧁","🎧","📷","🎞️","📀","🎨","🖌️","🤍","💜","🩷","🩵","🤎").map { (if (it == "Cres") "Crescent" else it) }.map { (if (it == "Crescent") "🌛" else it) to "Vibe" }),
        StickerVaultCategory("space_sci", "Space", "🪐", 0xFF818CF8L, listOf("🪐","🌍","🌎","🌏","🌕","🌖","🌗","🌘","🌑","🌒","🌓","🌔","🌙","🌛","🌜","🌞","☀️","⭐","🌟","✨","💫","☄️","🌠","🌌","🚀","🛸","🛰️","👽","🤖","🔭","🔬","🧪","🧬","⚛️","🔮","💠","🔷","🔶","🌀","⚡","🔥","💥","❄️","🧊","🌫️","🌪️","🌋","🌈","📡","🔋","🔌","🎯").map { it to "Space" }),
        StickerVaultCategory("cooking", "Kitchen", "👨‍🍳", 0xFFF59E0BL, listOf("👨‍🍳","🍳","🥘","🍲","🍛","🍜","🍝","🍕","🍔","🍟","🌭","🌮","🌯","🥗","🥪","🍱","🍣","🥟","🫓","🥞","🧇","🥐","🥖","🍞","🧁","🍰","🎂","🍪","🍩","🍫","🍬","🍭","🍦","🍧","🍨","🍎","🍊","🍋","🍌","🍉","🍇","🍓","🥭","🍍","🥑","🌶️","Garlic","☕","🫖","🍹","🍯","🔥").map { (if (it == "Garlic") "🧄" else it) to "Chef" }),
        StickerVaultCategory("health_yoga", "Wellness", "🧘", 0xFF2DD4BFL, listOf("🧘","🌿","🍃","🍀","🌱","🌸","🪷","🌺","☀️","🌅","🌙","💧","🌊","💨","🔥","❤️","💚","🤍","🫁","🫀","🧠","💪","🏃","🚴","🏊","🤸","🥗","🥑","🥦","🍎","🍊","🍋","🍌","🍓","🍇","🍵","🫖","🍯","😴","🛌","🛁","🕯️","🧴","🪞","🕊️","🦋","✨","🌟","⭐","✅","📅","⏰").map { it to "Calm" }),
        StickerVaultCategory("badges_pro", "Badges", "🏷️", 0xFFF97316L, listOf("🏷️","🔖","📌","📍","✅","☑️","✔️","❌","✖️","❗","❓","‼️","⁉️","⚠️","🚨","🔴","🟠","🟡","🟢","🔵","🟣","⚫","⚪","🔶","🔷","🔸","🔹","🔺","🔻","⭕","💯","🔥","⚡","💥","⭐","🌟","✨","👑","💎","🏆","🥇","🥈","🥉","🎖️","🎗️","🚀","📈","🎯","🔑","🔐","🛡️","🆕").map { it to "Tag" }),
        StickerVaultCategory("callouts", "Arrows", "➡️", 0xFF38BDF8L, listOf("➡️","⬅️","⬆️","⬇️","↗️","↘️","↙️","↖️","↔️","↕️","↩️","↪️","🔄","🔁","🔀","▶️","◀️","🔼","🔽","⏩","⏪","⏫","⏬","👉","👈","👆","👇","☝️","🫵","🔍","🔎","👁️","👀","🎯","📌","📍","⭕","✅","❌","❗","❓","‼️","⁉️","💢","💥","⚡","🔥","✨","🌟","⭐","💡","📢").map { it to "Call" }),
        StickerVaultCategory("seasonal", "Seasons", "🎄", 0xFF10B981L, listOf("🎄","🎅","🤶","🦌","⛄","❄️","🌨️","🎁","🎀","🔔","🕯️","🎃","👻","🦇","🕷️","🍁","🍂","🌾","🌸","🌺","🌷","🌼","🌻","☀️","🏖️","🏝️","🌊","🍉","🍦","🕶️","☔","🌧️","⛈️","🌈","🪔","🎆","🎇","🧨","🎉","🎊","🥳","🎈","🎂","🍰","🌙","⭐","🌟","✨","❤️","💖","🇮🇳","🌍").map { it to "Fest" }),
        StickerVaultCategory("ecommerce", "Shop Pro", "🛍️", 0xFFF59E0BL, listOf("🛍️","🛒","📦","🚚","✈️","🏷️","💰","💵","💸","💳","🪙","🧾","🏦","📈","📊","💯","🔥","⚡","💥","⭐","🌟","✨","✅","✔️","🎁","🎀","🎉","🎊","📣","📢","🔔","📲","📱","💻","🖥️","🎧","📷","⌚","🕶️","👟","👗","👜","💍","💎","💄","🧴","👑","🏆","🥇","🔑","🔐","🛡️").map { it to "Shop" })
    )

    val totalCount: Int by lazy {
        categories.sumOf { it.glyphs.size * styles.size * palettes.size }
    }

    fun countForCategory(categoryId: String): Int {
        val cat = categories.firstOrNull { it.id == categoryId } ?: return 0
        return cat.glyphs.size * styles.size * palettes.size
    }

    private const val MAX_CACHED_PAGES = 24
    private val pageCache = object : LinkedHashMap<String, List<StickerVaultItem>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<StickerVaultItem>>?): Boolean =
            size > MAX_CACHED_PAGES
    }

    @Synchronized
    fun clearCache() {
        pageCache.clear()
    }

    @Synchronized
    fun itemsFor(
        categoryId: String,
        styleFilterId: Int? = null,
        paletteId: Int = 0
    ): List<StickerVaultItem> {
        val safePalette = palettes.firstOrNull { it.id == paletteId } ?: palettes.first()
        val cacheKey = "${categoryId}_p${safePalette.id}"
        val base = pageCache.getOrPut(cacheKey) {
            val cat = categories.firstOrNull { it.id == categoryId } ?: return@getOrPut emptyList()
            buildList(cat.glyphs.size * styles.size) {
                cat.glyphs.forEachIndexed { gIdx, (glyph, label) ->
                    styles.forEach { st ->
                        val cA = if (safePalette.id == 0) {
                            if (st.id in listOf(0, 1, 2, 8)) cat.accentHex else st.colorA
                        } else {
                            safePalette.primaryHex
                        }
                        val cB = if (safePalette.id == 0) st.colorB else safePalette.secondaryHex
                        val baseName = if (safePalette.id == 0) label else "$label ${safePalette.label}"
                        add(
                            StickerVaultItem(
                                id = "sv_${cat.id}_${gIdx}_${st.id}_p${safePalette.id}",
                                categoryId = cat.id,
                                categoryLabel = cat.label,
                                glyph = glyph,
                                name = if (st.id == 0) baseName else "$baseName ${st.label}",
                                styleId = st.id,
                                styleLabel = st.label,
                                colorA = cA,
                                colorB = cB
                            )
                        )
                    }
                }
            }
        }
        return if (styleFilterId == null) base else base.filter { it.styleId == styleFilterId }
    }

    fun search(query: String, limit: Int = 600, paletteId: Int = 0): List<StickerVaultItem> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<StickerVaultItem>(minOf(limit, 240))
        for (cat in categories) {
            val catMatch = cat.label.lowercase(Locale.US).contains(q)
            for (item in itemsFor(cat.id, paletteId = paletteId)) {
                if (catMatch ||
                    item.name.lowercase(Locale.US).contains(q) ||
                    item.glyph == query.trim() ||
                    item.styleLabel.lowercase(Locale.US).contains(q)
                ) {
                    out.add(item)
                    if (out.size >= limit) return out
                }
            }
        }
        return out
    }

    fun encodeVaultUri(glyph: String, label: String, colorA: Long, colorB: Long, styleId: Int): String {
        val safeLabel = label.replace("|", " ").take(24)
        val safeGlyph = glyph.replace("|", " ")
        return "$VAULT_URI_PREFIX$safeGlyph|$safeLabel|${colorA.toString(16)}|${colorB.toString(16)}|$styleId"
    }

    fun isVaultUri(uriString: String?): Boolean =
        uriString != null && uriString.startsWith(VAULT_URI_PREFIX)

    fun parseVaultUri(uriString: String?): ParsedVaultSticker? {
        if (!isVaultUri(uriString) || uriString == null) return null
        val raw = uriString.removePrefix(VAULT_URI_PREFIX)
        val parts = raw.split("|")
        if (parts.size < 5) return null
        return ParsedVaultSticker(
            glyph = parts[0].ifEmpty { "⭐" },
            label = parts[1].ifEmpty { "Sticker" },
            colorA = parts[2].toLongOrNull(16) ?: 0xFF00E5FFL,
            colorB = parts[3].toLongOrNull(16) ?: 0xFF0F172AL,
            styleId = parts[4].toIntOrNull()?.coerceIn(0, 11) ?: 0
        )
    }
}
