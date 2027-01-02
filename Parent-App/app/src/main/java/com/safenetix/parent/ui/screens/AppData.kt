/*It holds the risk levels, the alert and child models, and the sample data.*/

package com.safenetix.parent.ui.screens

import androidx.compose.ui.graphics.Color

enum class RiskLevel(
    val label: String,
    val bg: Color,
    val text: Color,
    val dot: Color
) {
    Low(
        "Low risk",
        Color(0xFFE6F5EE),
        Color(0xFF1A7A4A),
        Color(0xFF27AE60)
    ),
    Medium(
        "Medium risk",
        Color(0xFFFEF5E7),
        Color(0xFF9A6000),
        Color(0xFFF39C12)
    ),
    High(
        "High risk",
        Color(0xFFFDECEA),
        Color(0xFFB03A2E),
        Color(0xFFE8503A)
    ),
    Severe(
        "Severe risk",
        Color(0xFF5B1835),
        Color(0xFFFFFFFF),
        Color(0xFF8E244D)
    )
}

data class ChatLine(val sender: String, val text: String)

/** Matches PARENT_ALERT + COMMUNICATION_RECORD in your ERD. */
data class AlertItem(
    val id: Int,
    val childId: Int,
    val level: RiskLevel,
    val title: String,
    val summary: String,
    val sourceApp: String,
    val modality: String,
    val language: String,
    val time: String,
    val context: List<ChatLine>,
    val riskScore: Int = 0
)

data class AvatarPalette(val bg: Color, val mark: Color)

val AvatarPalettes = listOf(
    AvatarPalette(Color(0xFFD6E8F7), Color(0xFF2B5EA7)),
    AvatarPalette(Color(0xFFD6EDE4), Color(0xFF1E7A56)),
    AvatarPalette(Color(0xFFEDE0F5), Color(0xFF7B3FA8)),
    AvatarPalette(Color(0xFFFDE8D8), Color(0xFFC0601A)),
    AvatarPalette(Color(0xFFE7F0F8), Color(0xFF142B4A))
)

/** Matches CHILD_PROFILE + CONSENT_SETTING in your ERD. */
data class Child(
    val id: Int,
    val nickname: String,
    val ageRange: String,
    val language: String,
    val platform: String = "roblox",
    val paletteIndex: Int? = null,
    val consentGranted: Boolean = false,
    val monitoringActive: Boolean = false,
    val mediaCaptureAllowed: Boolean = false,
    val deviceLinked: Boolean = false,
    val pairingCode: String = ""
) {
    val avatarIndex: Int
        get() = paletteIndex ?: if (nickname.isNotEmpty()) nickname[0].code % AvatarPalettes.size else 0
}

val AgeRangeOptions = listOf(
    "under-10" to "Under 10",
    "10-12" to "10–12",
    "13-15" to "13–15",
    "16-17" to "16–17"
)

val LanguageOptions = listOf(
    "english" to "English",
    "roman-urdu" to "Roman Urdu",
    "both" to "English + Roman Urdu"
)

val PlatformOptions = listOf("roblox" to "Roblox")

fun labelFor(options: List<Pair<String, String>>, value: String): String =
    options.firstOrNull { it.first == value }?.second ?: value

/** Demo data. Alerts belong to the child with the same id. Only Medium and High create alerts. */
val SampleAlerts = listOf(
    AlertItem(
        id = 1, childId = 1, level = RiskLevel.High,
        title = "Conversation needs prompt review",
        summary = "The other player asked for the child's age and asked them to keep the chat secret and move to another app.",
        sourceApp = "Roblox", modality = "Text", language = "Roman Urdu", time = "Today, 6:30 PM",
        context = listOf(
            ChatLine("Other player", "Aap kitne saal ke ho? (How old are you?)"),
            ChatLine("Your child", "12"),
            ChatLine("Other player", "Kisi ko mat batana, hum Discord par baat karte hain. (Don't tell anyone, let's talk on Discord.)")
        )
    ),
    AlertItem(
        id = 2, childId = 1, level = RiskLevel.Medium,
        title = "Conversation may need attention",
        summary = "The other player asked personal questions about where the child lives and goes to school.",
        sourceApp = "Roblox", modality = "Text", language = "English", time = "Today, 3:10 PM",
        context = listOf(
            ChatLine("Other player", "Where do you live?"),
            ChatLine("Other player", "Do you go to school near the park?")
        )
    ),
    AlertItem(
        id = 3, childId = 2, level = RiskLevel.Medium,
        title = "Conversation may need attention",
        summary = "Messages mixing English and Roman Urdu asked about the child's daily schedule.",
        sourceApp = "Roblox", modality = "Text", language = "English + Roman Urdu", time = "Yesterday",
        context = listOf(
            ChatLine("Other player", "School ke baad kya karte ho? (What do you do after school?)"),
            ChatLine("Other player", "Are you home alone in the evening?")
        )
    )
)