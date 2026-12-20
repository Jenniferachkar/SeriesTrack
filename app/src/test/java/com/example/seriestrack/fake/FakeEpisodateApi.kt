package com.example.seriestrack.fake

import com.example.seriestrack.data.model.ShowDetailsResponse
import com.example.seriestrack.data.model.ShowListResponse
import com.example.seriestrack.data.model.TvShow
import com.example.seriestrack.data.remote.EpisodateApi
import com.google.gson.Gson
import kotlinx.coroutines.delay

// fausse API pr les tests : pas de reseau, on choisit ce qu'elle renvoie
// calls = la liste de tous les appels faits -> on verifie qu'il n'y a pas d'appel en double
class FakeEpisodateApi : EpisodateApi {

    val calls = mutableListOf<String>()

    var totalPages = 3
    var delayMs = 0L // pr simuler un reseau lent
    var error: Throwable? = null // si != null, le prochain appel plante avec
    var detailsJson = """{"tvShow": []}"""

    // page de 20 series. id = page*100 + i -> facile de savoir d'ou vient une serie
    // duplicateFromPreviousPage : la 1ere serie est la meme que ds la page d'avant
    // (ca arrive avec most-popular qd le classement bouge)
    var duplicateFromPreviousPage = false

    override suspend fun getPopular(page: Int): ShowListResponse {
        calls += "popular:$page"
        return answer(page, "pop")
    }

    override suspend fun search(query: String, page: Int): ShowListResponse {
        calls += "search:$query:$page"
        return answer(page, query)
    }

    override suspend fun getDetails(permalink: String): ShowDetailsResponse {
        calls += "details:$permalink"
        if (delayMs > 0) delay(delayMs)
        error?.let { error = null; throw it }
        return Gson().fromJson(detailsJson, ShowDetailsResponse::class.java)
    }

    private suspend fun answer(page: Int, prefix: String): ShowListResponse {
        if (delayMs > 0) delay(delayMs)
        error?.let { error = null; throw it }
        val shows = (1..20).map { i -> show(page * 100 + i, "$prefix-$page-$i") }.toMutableList()
        if (duplicateFromPreviousPage && page > 1) {
            shows[0] = show((page - 1) * 100 + 1, "$prefix-${page - 1}-1")
        }
        return ShowListResponse(
            total = (totalPages * 20).toString(),
            page = page,
            pages = totalPages,
            tvShows = shows
        )
    }

    private fun show(id: Int, name: String) = TvShow(
        id = id,
        name = name,
        permalink = name,
        startDate = null,
        endDate = null,
        country = "US",
        network = "The CW",
        status = "Running",
        imageThumbnailPath = null
    )
}
