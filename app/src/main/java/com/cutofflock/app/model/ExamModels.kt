package com.cutofflock.app.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ExamType(
    val displayName: String,
    val shortCode: String,
    val defaultTargetMinutes: Int,
    val subjects: List<String>,
    val defaultExamDate: LocalDate
) {
    NEET_UG(
        displayName = "NEET UG",
        shortCode = "NEET",
        defaultTargetMinutes = 360,
        subjects = listOf("Biology", "Physics", "Chemistry", "Mock Test"),
        defaultExamDate = LocalDate.of(2027, 5, 2)
    ),
    JEE_MAIN(
        displayName = "JEE Main",
        shortCode = "JEE",
        defaultTargetMinutes = 360,
        subjects = listOf("Maths", "Physics", "Chemistry", "PYQs"),
        defaultExamDate = LocalDate.of(2027, 1, 22)
    ),
    SSC_CGL(
        displayName = "SSC CGL",
        shortCode = "SSC",
        defaultTargetMinutes = 240,
        subjects = listOf("Quant", "Reasoning", "English", "GS / GA"),
        defaultExamDate = LocalDate.of(2027, 6, 15)
    ),
    SBI_PO(
        displayName = "SBI PO",
        shortCode = "SBI",
        defaultTargetMinutes = 240,
        subjects = listOf("Quant", "Reasoning", "English", "Banking GA"),
        defaultExamDate = LocalDate.of(2027, 3, 10)
    ),
    OTHER(
        displayName = "Other Exam",
        shortCode = "EXAM",
        defaultTargetMinutes = 180,
        subjects = listOf("Core Subject", "Revision", "Mock", "Current Affairs"),
        defaultExamDate = LocalDate.now().plusDays(90)
    );

    companion object {
        fun fromName(raw: String): ExamType = entries.firstOrNull { it.name == raw } ?: NEET_UG
    }
}

data class MockSection(
    val title: String,
    val durationMinutes: Int
)

data class MockPreset(
    val id: String,
    val exam: ExamType,
    val title: String,
    val subtitle: String,
    val sections: List<MockSection>,
    val isProOnly: Boolean = false
) {
    val totalMinutes: Int get() = sections.sumOf { it.durationMinutes }
}

val defaultMockPresets = listOf(
    MockPreset(
        id = "neet_180",
        exam = ExamType.NEET_UG,
        title = "NEET UG Full Mock",
        subtitle = "180 min • Phy 45 • Chem 45 • Bio 90",
        sections = listOf(MockSection("NEET UG Paper", 180)),
        isProOnly = false
    ),
    MockPreset(
        id = "neet_195",
        exam = ExamType.NEET_UG,
        title = "NEET Extended Sprint",
        subtitle = "195 min • Full paper + OMR review buffer",
        sections = listOf(MockSection("Full Paper + Buffer", 195)),
        isProOnly = true
    ),
    MockPreset(
        id = "jee_180",
        exam = ExamType.JEE_MAIN,
        title = "JEE Main Paper 1",
        subtitle = "180 min • 75 Questions (PCM)",
        sections = listOf(MockSection("JEE Main Paper 1", 180)),
        isProOnly = false
    ),
    MockPreset(
        id = "ssc_cgl_t1",
        exam = ExamType.SSC_CGL,
        title = "SSC CGL Tier-I Sectional",
        subtitle = "4 × 15 min auto-advance sections (60 min)",
        sections = listOf(
            MockSection("Reasoning (25 Q)", 15),
            MockSection("General Awareness (25 Q)", 15),
            MockSection("Quant Aptitude (25 Q)", 15),
            MockSection("English Comp. (25 Q)", 15)
        ),
        isProOnly = true
    ),
    MockPreset(
        id = "sbi_po_prelims",
        exam = ExamType.SBI_PO,
        title = "SBI PO Prelims",
        subtitle = "20 + 20 + 20 min auto-locked sections (60 min)",
        sections = listOf(
            MockSection("English Language", 20),
            MockSection("Quantitative Aptitude", 20),
            MockSection("Reasoning Ability", 20)
        ),
        isProOnly = false
    ),
    MockPreset(
        id = "sbi_po_mains",
        exam = ExamType.SBI_PO,
        title = "SBI PO Mains",
        subtitle = "3 hr objective + 30 min descriptive (210 min)",
        sections = listOf(
            MockSection("Objective Paper", 180),
            MockSection("Descriptive Writing", 30)
        ),
        isProOnly = true
    )
)

data class PassPlan(
    val id: String,
    val title: String,
    val priceLabel: String,
    val subLabel: String,
    val badge: String? = null,
    val ctaLabel: String
)

val cutoffPassPlans = listOf(
    PassPlan(
        id = "yearly",
        title = "Yearly Pass",
        priceLabel = "₹199 / year",
        subLabel = "₹16.58 / mo • Intro ₹129 first year",
        badge = "BEST VALUE • Save ~43%",
        ctaLabel = "Continue at ₹199 / year"
    ),
    PassPlan(
        id = "monthly",
        title = "Monthly Pass",
        priceLabel = "₹29 / month",
        subLabel = "Less than ₹1 / day • Intro ₹19 first month",
        badge = null,
        ctaLabel = "Continue at ₹29 / month"
    ),
    PassPlan(
        id = "weekly",
        title = "Weekly Sprint",
        priceLabel = "₹15 / week",
        subLabel = "Short exam-week focus pack",
        badge = null,
        ctaLabel = "Continue at ₹15 / week"
    )
)

data class AppBlockOption(
    val key: String,
    val label: String,
    val packageName: String,
    val category: String
)

val distractingAppOptions = listOf(
    AppBlockOption("block_instagram", "Instagram (Full App)", "com.instagram.android", "Social"),
    AppBlockOption("block_youtube", "YouTube (Full App)", "com.google.android.youtube", "Video"),
    AppBlockOption("block_snapchat", "Snapchat (Full App)", "com.snapchat.android", "Social"),
    AppBlockOption("block_facebook", "Facebook (Full App)", "com.facebook.katana", "Social"),
    AppBlockOption("block_x", "X / Twitter", "com.twitter.android", "Social")
)

fun daysUntil(dateIso: String): Long {
    val target = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: LocalDate.now().plusDays(90)
    return ChronoUnit.DAYS.between(LocalDate.now(), target).coerceAtLeast(0L)
}
