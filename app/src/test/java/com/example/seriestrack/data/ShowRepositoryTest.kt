package com.example.seriestrack.data

import com.example.seriestrack.data.repository.ShowNotFoundException
import com.example.seriestrack.data.repository.ShowRepository
import com.example.seriestrack.fake.FakeEpisodateApi
import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

// tests du repository : surtout les cas bizarres de l'API vus a l'etape 0
class ShowRepositoryTest {

    private val api = FakeEpisodateApi()
    private val repository = ShowRepository(api, Gson())

    @Test
    fun `permalink inconnu - tvShow vide donne ShowNotFoundException`() = runTest {
        // c'est vraiment ce que renvoie show-details?q=nimporte-quoi
        api.detailsJson = """{"tvShow": []}"""

        val result = repository.getDetails("nimporte-quoi")

        assertTrue(result.exceptionOrNull() is ShowNotFoundException)
    }

    @Test
    fun `fiche normale - les nombres sont lus meme en String`() = runTest {
        // rating en String (comme la vraie API), runtime en nombre, rating_count en String
        api.detailsJson = """
            {"tvShow": {"id": 29560, "name": "Arrow", "permalink": "arrow",
              "runtime": 60, "rating": "9.1052", "rating_count": "656",
              "countdown": null, "genres": ["Drama", "Action"],
              "episodes": [{"season": 1, "episode": 1, "name": "Pilot", "air_date": "2012-10-11 00:00:00"}]}}
        """.trimIndent()

        val show = repository.getDetails("arrow").getOrThrow()

        assertEquals("Arrow", show.name)
        assertEquals("60", show.runtime) // Gson transforme le nombre 60 en "60"
        assertEquals(656, show.ratingCount?.toIntOrNull())
        assertEquals("9.1052", show.rating)
        assertNull(show.countdown)
        assertEquals(1, show.episodes?.size)
    }

    @Test
    fun `une exception reseau devient un Result failure`() = runTest {
        api.error = SocketTimeoutException()

        val result = repository.getPopular(1)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SocketTimeoutException)
    }
}
