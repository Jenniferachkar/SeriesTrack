package com.example.seriestrack.ui.components

import com.example.seriestrack.data.repository.ShowNotFoundException
import com.google.gson.JsonSyntaxException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

// chaque exception doit donner le bon message pr l'utilisateur
class UiErrorTest {

    @Test
    fun `chaque exception a le bon type d erreur`() {
        assertEquals(UiError.NO_CONNECTION, UiError.from(UnknownHostException()))
        assertEquals(UiError.NO_CONNECTION, UiError.from(IOException()))
        assertEquals(UiError.TIMEOUT, UiError.from(SocketTimeoutException()))
        assertEquals(UiError.NOT_FOUND, UiError.from(ShowNotFoundException("abc")))
        assertEquals(UiError.BAD_DATA, UiError.from(JsonSyntaxException("Expected BEGIN_OBJECT")))
        assertEquals(UiError.UNKNOWN, UiError.from(IllegalStateException()))

        val http500 = HttpException(Response.error<Any>(500, "".toResponseBody(null)))
        assertEquals(UiError.SERVER, UiError.from(http500))
    }

    @Test
    fun `pas de bouton reessayer pour une serie introuvable`() {
        assertFalse(UiError.NOT_FOUND.canRetry)
    }
}
