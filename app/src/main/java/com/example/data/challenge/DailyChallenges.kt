package com.example.data.challenge

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyChallengePrompt(
    val dayKey: String,
    val title: String,
    val description: String,
    val suggestedFilterId: String,
    val tag: String
)

object DailyChallengeCatalog {
    private val prompts = listOf(
        Triple("Golden Window", "Catch warm afternoon sunlight hitting a quiet corner or wall.", "kodak_gold"),
        Triple("Morning Ritual", "Frame your coffee, tea, notebook, or first calm moment today.", "cafe"),
        Triple("Long Shadows", "Look for dramatic diagonal shadows across pavement or stairs.", "noir"),
        Triple("Something Pastel", "Capture a soft sky, flower, pastry, or gentle pastel texture.", "pastel"),
        Triple("Rain & Reflections", "Shoot reflections on glass, puddles, mirrors, or glossy tables.", "rainy_day"),
        Triple("Minimal Still Life", "Arrange 1–2 everyday objects with generous calm negative space.", "classic_bw"),
        Triple("Colors of Dusk", "Step out at twilight and photograph glowing lamps or deep blues.", "night"),
        Triple("Texture Close-Up", "Move close to fabric, bark, ceramic, brick, or vintage paper.", "retro_film"),
        Triple("Unnoticed Details", "Find a charming sign, doorknob, bookmark, or street detail.", "fuji_400"),
        Triple("Soft Portrait", "Photograph someone you love — or a peaceful self-portrait — in window light.", "portra"),
        Triple("Green Escape", "Capture leaves, houseplants, a park bench, or quiet foliage.", "travel"),
        Triple("Warm Nostalgia", "Shoot something that feels like a memory from a decade ago.", "vintage_70s")
    )

    fun todayChallenge(now: Date = Date()): DailyChallengePrompt {
        val cal = Calendar.getInstance().apply { time = now }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val idx = dayOfYear % prompts.size
        val (title, desc, filterId) = prompts[idx]
        val key = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        return DailyChallengePrompt(
            dayKey = key,
            title = title,
            description = desc,
            suggestedFilterId = filterId,
            tag = "Day #${dayOfYear}"
        )
    }
}
