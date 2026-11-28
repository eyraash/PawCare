package com.example.pawcare.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * API configuration – ambil maklumat baka secara LIVE dari internet.
 *  - Kucing: TheCatAPI  (https://api.thecatapi.com)
 *  - Anjing: TheDogAPI  (https://api.thedogapi.com)
 * Endpoint: GET /v1/breeds/search?q=<nama baka>  → senarai JSON.
 * Panggilan dibuat di background thread (Dispatchers.IO) supaya UI tak tersekat.
 */
object BreedApi {

    private const val CAT_BASE_URL = "https://api.thecatapi.com/v1/"
    private const val DOG_BASE_URL = "https://api.thedogapi.com/v1/"
    private const val TIMEOUT_MS = 10_000
    private const val CAT_API_KEY = "live_un2dVTYvR1fHCJO2P5zlq0368upp2xNRDu6QxdiP1mnnGMT5yji39CDNYl6k8orE"
    private const val DOG_API_KEY = "live_jJPrd8IyRtijvP2eEw4MVwEYT9jyYbWsp72LZebu0EWMGoNmeMDPksQIs2eHUhcx"

    data class BreedInfo(val text: String, val source: String)

    /** Simpan jawapan supaya tak panggil API berulang kali untuk baka yang sama. */
    private val cache = mutableMapOf<String, BreedInfo>()

    fun sourceName(type: String) = if (isCat(type)) "TheCatAPI" else "TheDogAPI"

    private fun isCat(type: String) = type.equals("cat", ignoreCase = true)

    /** Panggil API. Throw IOException kalau tiada internet / server error. */
    suspend fun fetch(type: String, breed: String): BreedInfo = withContext(Dispatchers.IO) {
        val key = "$type|${breed.lowercase()}"
        cache[key]?.let { return@withContext it }

        val base = if (isCat(type)) CAT_BASE_URL else DOG_BASE_URL
        val url = URL(base + "breeds/search?q=" + URLEncoder.encode(breed.trim(), "UTF-8"))
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("x-api-key", if (isCat(type)) CAT_API_KEY else DOG_API_KEY)

            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("HTTP ${conn.responseCode}")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val info = BreedInfo(parse(JSONArray(body), breed), sourceName(type))
            cache[key] = info
            info
        } finally {
            conn.disconnect()
        }
    }

    /** Tukar JSON jadi ayat ringkas: penerangan + perangai + jangka hayat. */
    private fun parse(results: JSONArray, breed: String): String {
        if (results.length() == 0) return "We couldn't find \"$breed\" in the breed database yet."

        // Utamakan nama yang sama tepat, kalau tiada ambil yang pertama
        var obj: JSONObject = results.getJSONObject(0)
        for (i in 0 until results.length()) {
            val o = results.getJSONObject(i)
            if (o.optString("name").equals(breed.trim(), ignoreCase = true)) { obj = o; break }
        }

        val lines = mutableListOf<String>()
        val description = obj.optString("description").ifBlank {
            obj.optString("bred_for").takeIf { it.isNotBlank() }?.let { "Originally bred for: $it." } ?: ""
        }
        if (description.isNotBlank()) lines += description

        val temperament = obj.optString("temperament")
        if (temperament.isNotBlank()) lines += "Temperament: $temperament"

        var life = obj.optString("life_span")
        if (life.isNotBlank()) {
            if (!life.contains("year", ignoreCase = true)) life += " years"
            lines += "Life span: $life"
        }

        val origin = obj.optString("origin")
        if (origin.isNotBlank()) lines += "Origin: $origin"

        return if (lines.isEmpty()) "No extra details for this breed yet." else lines.joinToString("\n")
    }
}
