package com.example.seriestrack.ui.detail

import com.example.seriestrack.data.model.Episode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

// tests des petites fonctions de la fiche (dates, compte a rebours, episodes, youtube)
class DetailUtilsTest {

    private lateinit var oldTimeZone: TimeZone

    // on force le fuseau en GMT pr que le resultat soit le meme sur tous les PC
    @Before
    fun setUp() {
        oldTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("GMT"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(oldTimeZone)
    }

    private fun gmtMillis(date: String): Long =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT")
        }.parse(date)!!.time

    @Test
    fun `formatAirDate convertit au format francais`() {
        assertEquals("11/10/2012", formatAirDate("2012-10-11 00:00:00"))
        assertEquals("21/12/2026 01:00", formatAirDate("2026-12-21 01:00:00", withTime = true))
    }

    @Test
    fun `formatAirDate garde la valeur si le format est inconnu`() {
        assertEquals("Sep/22/1977", formatAirDate("Sep/22/1977"))
        assertNull(formatAirDate(null))
        assertNull(formatAirDate(""))
    }

    @Test
    fun `timeUntil en jours et en heures`() {
        val now = gmtMillis("2026-12-18 01:00:00")
        assertEquals(TimeLeft(3, inDays = true), timeUntil("2026-12-21 01:00:00", now))

        val in30min = gmtMillis("2026-12-21 00:30:00")
        assertEquals(TimeLeft(1, inDays = false), timeUntil("2026-12-21 01:00:00", in30min))
    }

    @Test
    fun `timeUntil null si date passee ou illisible`() {
        val now = gmtMillis("2026-12-22 00:00:00")
        assertNull(timeUntil("2026-12-21 01:00:00", now))
        assertNull(timeUntil("pas une date", now))
        assertNull(timeUntil(null, now))
    }

    @Test
    fun `episodes tries par saison sans doublon`() {
        val episodes = listOf(
            Episode(2, 1, "S2E1", null),
            Episode(1, 2, "S1E2", null),
            Episode(1, 1, "S1E1", null),
            Episode(1, 1, "S1E1 en double", null)
        )

        val grouped = groupEpisodesBySeason(episodes)

        assertEquals(listOf(1, 2), grouped.keys.toList())
        assertEquals(listOf(1, 2), grouped.getValue(1).map { it.episode })
        assertEquals(1, grouped.getValue(2).size)
    }

    @Test
    fun `youtubeUrl construit l url a partir de l id`() {
        assertEquals("https://www.youtube.com/watch?v=abc123", youtubeUrl("abc123"))
        assertEquals("https://youtu.be/abc123", youtubeUrl("https://youtu.be/abc123"))
        assertNull(youtubeUrl(null))
        assertNull(youtubeUrl("  "))
    }
}
