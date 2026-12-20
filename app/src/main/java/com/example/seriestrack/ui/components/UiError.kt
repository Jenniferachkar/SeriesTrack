package com.example.seriestrack.ui.components

import androidx.annotation.StringRes
import com.example.seriestrack.R
import com.example.seriestrack.data.repository.ShowNotFoundException
import com.google.gson.JsonParseException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

// types d'erreur affichés a l'utilisateur
// avant on affichait e.message ("Unable to resolve host www.episodate.com...") -> illisible
// pr qqn qui n'est pas dev. Mtn chaque erreur a un msg clair ds strings.xml
// canRetry = false qd reessayer ne sert a rien (série qui n'existe pas)
enum class UiError(@StringRes val messageRes: Int, val canRetry: Boolean = true) {
    NO_CONNECTION(R.string.error_no_connection),
    TIMEOUT(R.string.error_timeout),
    SERVER(R.string.error_server),
    NOT_FOUND(R.string.error_not_found, canRetry = false),
    BAD_DATA(R.string.error_bad_data),
    UNKNOWN(R.string.error_unknown);

    companion object {
        // l'ordre compte : SocketTimeoutException et UnknownHostException sont des IOException
        // donc il faut les tester AVANT IOException
        fun from(throwable: Throwable): UiError = when (throwable) {
            is ShowNotFoundException -> NOT_FOUND
            is SocketTimeoutException -> TIMEOUT
            is UnknownHostException -> NO_CONNECTION // pas de reseau / mode avion
            is IOException -> NO_CONNECTION // connexion coupée en cours de route
            is HttpException -> SERVER // code 4xx / 5xx renvoyé par l'API
            is JsonParseException -> BAD_DATA // JSON pas au format attendu
            else -> UNKNOWN
        }
    }
}
