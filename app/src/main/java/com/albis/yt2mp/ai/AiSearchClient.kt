package com.albis.yt2mp.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Turns a phrase into a link by asking our own endpoint.
 *
 * No provider key lives here or anywhere else in the APK — an APK is a zip, so
 * anything embedded is public. The endpoint holds the credentials and this
 * only ever sends the user's words.
 */
class AiSearchClient(private val endpointProvider: () -> String) {

    sealed interface Result {
        data class Found(val url: String) : Result

        /** No endpoint set yet — the tab says so instead of failing. */
        data object Unconfigured : Result

        data class Error(val message: String) : Result
    }

    suspend fun search(query: String): Result = withContext(Dispatchers.IO) {
        val endpoint = endpointProvider().trim().trimEnd('/')
        if (endpoint.isEmpty()) return@withContext Result.Unconfigured

        try {
            val connection = (URL("$endpoint/ai-search").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }

            connection.outputStream.use {
                it.write(JSONObject().put("query", query).toString().toByteArray())
            }

            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            connection.disconnect()

            if (code !in 200..299) {
                return@withContext Result.Error(readError(body))
            }

            val url = JSONObject(body).optString("url").takeIf { it.isNotBlank() }
                ?: return@withContext Result.Error("Couldn't find anything for that. Try different words.")

            Result.Found(url)
        } catch (e: Exception) {
            Result.Error("Couldn't reach the search service. Are you online?")
        }
    }

    private fun readError(body: String): String = runCatching {
        JSONObject(body).optString("error").takeIf { it.isNotBlank() }
    }.getOrNull() ?: "Search isn't working right now. Try again in a bit."
}
