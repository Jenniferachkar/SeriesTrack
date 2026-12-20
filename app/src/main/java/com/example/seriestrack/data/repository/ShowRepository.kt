package com.example.seriestrack.data.repository

import com.example.seriestrack.data.model.ShowDetails
import com.example.seriestrack.data.model.ShowListResponse
import com.example.seriestrack.data.remote.EpisodateApi
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

// seul endroit de l'app qui appelle l'API (les ViewModels passent par ici)
// tout renvoie un Result<T> -> pas de try/catch ds les ViewModels (cf slide 87)
// api et gson en parametres -> ds les tests on passe une fausse API
// bonus Hilt : @Inject constructor = Hilt sait créer le repository tt seul
// (il prend api et gson ds NetworkModule), @Singleton = un seul repository pr tte l'app
@Singleton
class ShowRepository @Inject constructor(
    private val api: EpisodateApi,
    private val gson: Gson
) {

    suspend fun getPopular(page: Int): Result<ShowListResponse> =
        safeApiCall { api.getPopular(page) }

    suspend fun search(query: String, page: Int): Result<ShowListResponse> =
        safeApiCall { api.search(query, page) }

    // on renvoie direct la fiche (on enleve l'enveloppe tvShow)
    suspend fun getDetails(permalink: String): Result<ShowDetails> =
        safeApiCall {
            val json = api.getDetails(permalink).tvShow
            // serie inconnue -> l'API renvoie [] au lieu d'un objet
            if (json == null || !json.isJsonObject) {
                throw ShowNotFoundException(permalink)
            }
            gson.fromJson(json, ShowDetails::class.java)
        }

    // equivalent de runCatching { } du cours, MAIS runCatching attrape aussi
    // la CancellationException qd on annule une coroutine (ex : nouvelle recherche
    // pdt qu'une autre charge) -> l'ancienne requete affichait une erreur par dessus
    // la nouvelle. Donc on la relance pr que l'annulation marche normalement.
    private suspend fun <T> safeApiCall(call: suspend () -> T): Result<T> {
        return try {
            Result.success(call())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// notre propre erreur pr le cas {"tvShow": []} -> l'ecran affiche "série introuvable"
class ShowNotFoundException(permalink: String) : Exception("Série introuvable : $permalink")
