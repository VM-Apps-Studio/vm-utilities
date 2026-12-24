package com.vm.utilities.feature.habits

object HabitConstants {
    const val POLARITY_DO = "DO"
    const val POLARITY_AVOID = "AVOID"

    const val STATUS_DONE = "DONE"
    const val STATUS_SKIPPED = "SKIPPED"

    const val SLOT_MORNING = "MORNING"
    const val SLOT_AFTERNOON = "AFTERNOON"
    const val SLOT_EVENING = "EVENING"
    const val SLOT_NIGHT = "NIGHT"
    const val SLOT_ANYTIME = "ANYTIME"

    val SLOT_ORDER: List<String> = listOf(
        SLOT_MORNING,
        SLOT_AFTERNOON,
        SLOT_EVENING,
        SLOT_NIGHT,
        SLOT_ANYTIME
    )

    const val ALL_DAYS_CSV = "1,2,3,4,5,6,7"

    fun parseDays(csv: String): Set<Int> {
        if (csv.isBlank()) return (1..7).toSet()
        return csv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
    }

    fun formatDaysCsv(days: Set<Int>): String {
        val clean = if (days.isEmpty()) (1..7).toSet() else days.filter { it in 1..7 }.toSet()
        return clean.sorted().joinToString(",")
    }

    fun isScheduledOn(daysCsv: String, dayOfWeekIso: Int): Boolean {
        return dayOfWeekIso in parseDays(daysCsv)
    }

    fun todayIsoDayOfWeek(): Int {
        return java.time.LocalDate.now().dayOfWeek.value // 1=Mon .. 7=Sun
    }
}

data class HabitTemplate(
    val titleEn: String,
    val titleHi: String,
    val polarity: String,
    val slot: String,
    val targetLabel: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val noteEn: String = "",
    val noteHi: String = ""
)

val DEFAULT_HABIT_TEMPLATES: List<HabitTemplate> = listOf(
    HabitTemplate(
        titleEn = "Early Wake-up",
        titleHi = "सुबह जल्दी जागना",
        polarity = HabitConstants.POLARITY_DO,
        slot = HabitConstants.SLOT_MORNING,
        startTime = "03:00",
        endTime = "03:15",
        noteEn = "Start the day peacefully",
        noteHi = "दिन की शांत शुरुआत"
    ),
    HabitTemplate(
        titleEn = "Meditation",
        titleHi = "ध्यान (मेडिटेशन)",
        polarity = HabitConstants.POLARITY_DO,
        slot = HabitConstants.SLOT_MORNING,
        targetLabel = "30 min",
        startTime = "03:15",
        endTime = "03:45"
    ),
    HabitTemplate(
        titleEn = "Yoga / Exercise",
        titleHi = "योगा / व्यायाम",
        polarity = HabitConstants.POLARITY_DO,
        slot = HabitConstants.SLOT_MORNING,
        targetLabel = "30 min",
        startTime = "03:45",
        endTime = "04:15"
    ),
    HabitTemplate(
        titleEn = "No Evening Meal",
        titleHi = "शाम का भोजन न लेना",
        polarity = HabitConstants.POLARITY_AVOID,
        slot = HabitConstants.SLOT_EVENING,
        noteEn = "Skip dinner to stay light",
        noteHi = "हल्केपन के लिए रात्रि भोजन से परहेज़"
    ),
    HabitTemplate(
        titleEn = "Evening Walk",
        titleHi = "शाम की सैर (टहलना)",
        polarity = HabitConstants.POLARITY_DO,
        slot = HabitConstants.SLOT_EVENING,
        targetLabel = "30 min"
    ),
    HabitTemplate(
        titleEn = "Reading / Study",
        titleHi = "अध्ययन / पठन",
        polarity = HabitConstants.POLARITY_DO,
        slot = HabitConstants.SLOT_NIGHT,
        targetLabel = "20 min"
    )
)
