package com.example.seriestrack.ui.detail

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val HOUR_MS = 60 * 60 * 1000L
private const val DAY_MS = 24 * HOUR_MS

// l'API donne les dates des episodes en GMT au format "2012-10-11 00:00:00"
// (SimpleDateFormat et pas java.time car java.time demande API 26 et on est en minSdk 24)
private fun parseGmt(raw: String?): Date? {
    if (raw.isNullOrBlank()) return null
    return try {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT")
        }.parse(raw)
    } catch (e: ParseException) {
        null
    }
}

// -> on les convertit en heure locale du tel pr l'affichage
fun formatAirDate(raw: String?, withTime: Boolean = false): String? {
    if (raw.isNullOrBlank()) return null
    val date = parseGmt(raw) ?: return raw // format inattendu -> on affiche tel quel plutot que de planter
    val pattern = if (withTime) "dd/MM/yyyy HH:mm" else "dd/MM/yyyy"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

// temps restant avant la diffusion du prochain episode
// inDays = false -> value est en heures (qd il reste moins d'1 jour)
data class TimeLeft(val value: Int, val inDays: Boolean)

// null si la date est passée ou illisible (on n'affiche alors pas le compte a rebours)
// nowMillis en parametre -> ds les tests on choisit "maintenant"
fun timeUntil(raw: String?, nowMillis: Long = System.currentTimeMillis()): TimeLeft? {
    val date = parseGmt(raw) ?: return null
    val diff = date.time - nowMillis
    if (diff <= 0) return null
    return if (diff < DAY_MS) {
        // arrondi au dessus : il reste 20 min -> "dans 1 heure" et pas "dans 0 heure"
        TimeLeft(((diff + HOUR_MS - 1) / HOUR_MS).toInt(), inDays = false)
    } else {
        TimeLeft((diff / DAY_MS).toInt(), inDays = true)
    }
}

// youtube_link de l'API = l'id de la video, pas une url complete
// rq etape 0 : il vaut null pr ttes les series qu'on a testées (arrow, the-flash, simpsons...)
// -> le bouton n'apparait que qd il y en a un. Si un jour c'est deja une url on la garde
fun youtubeUrl(link: String?): String? {
    val id = link?.trim()
    if (id.isNullOrEmpty()) return null
    return if (id.startsWith("http")) id else "https://www.youtube.com/watch?v=$id"
}
