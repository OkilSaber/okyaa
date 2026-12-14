package com.okyaa.client.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * One shared creation, as returned by the server. List results carry the base fields;
 * the detail route adds uploader, information and infohash.
 */
@Serializable
data class Creation(
    val title: String,
    val link: String? = null,
    val category: String? = null,
    val size: String? = null,
    val time: String? = null,
    val seeders: Int? = null,
    val leechers: Int? = null,
    val downloads: Int? = null,
    val magnet: String? = null,
    val torrent: String? = null,
    val uploader: String? = null,
    val information: String? = null,
    val infohash: String? = null,
    /** Long description in Markdown (may embed images and HTML). Detail route only. */
    val description: String? = null,
) {
    /** The server has no id field: it is the last segment of `link` (…/view/2196764). */
    val id: String
        get() = link?.trimEnd('/')?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: infohash ?: title
}

@Serializable
data class SearchPage(
    val count: Int = 0,
    val data: List<Creation> = emptyList(),
)

@Serializable
private data class DetailResponse(val data: Creation)

data class Query(
    val text: String = "",
    val category: String? = null,
    val subCategory: String? = null,
    val sort: String = "id",
    val order: String = "desc",
    val user: String? = null,
)

class ApiException(message: String, val code: Int? = null) : Exception(message)

/**
 * Client for the server's routes:
 *  GET /nyaa?q&category&sort&order&page
 *  GET /nyaa/user/{user}?q&category&sort&order&page
 *  GET /nyaa/id/{id}
 */
class Api(private val baseUrl: String) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }

    suspend fun search(query: Query, page: Int): SearchPage {
        val url = base().newBuilder()
            .addPathSegment(ROOT)
            .apply { query.user?.let { addPathSegment("user").addPathSegment(it) } }
            .apply {
                if (query.text.isNotBlank()) addQueryParameter("q", query.text.trim())
                if (query.category != null && query.subCategory != null) {
                    addQueryParameter("category", query.category)
                    addQueryParameter("sub_category", query.subCategory)
                }
                addQueryParameter("sort", query.sort)
                addQueryParameter("order", query.order)
                addQueryParameter("page", page.toString())
            }
            .build()
        val body = try {
            get(url)
        } catch (e: ApiException) {
            // The user route answers 404 "Invalid username." for an unknown creator.
            if (query.user != null && e.code == 404) throw ApiException("Aucun créateur nommé @${query.user}.", 404)
            throw e
        }
        return json.decodeFromString(SearchPage.serializer(), body)
    }

    suspend fun creation(id: String): Creation {
        val url = base().newBuilder().addPathSegment(ROOT).addPathSegment("id").addPathSegment(id).build()
        return json.decodeFromString(DetailResponse.serializer(), get(url)).data
    }

    /** Downloads a .torrent file (at most 10 Mo) and reads its file list. */
    suspend fun torrentInfo(torrentUrl: String): TorrentInfo {
        val url = torrentUrl.toHttpUrlOrNull()
            ?: base().resolve(torrentUrl)
            ?: throw ApiException("Lien .torrent invalide.")
        val bytes = withContext(Dispatchers.IO) {
            try {
                client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                    if (!r.isSuccessful) throw ApiException("Le .torrent n'a pas pu être récupéré (${r.code}).")
                    val body = r.body ?: throw ApiException("Le .torrent est vide.")
                    if (body.contentLength() > MAX_TORRENT) throw ApiException("Le .torrent est trop gros pour être lu.")
                    val source = body.source()
                    // request() returns false once the whole body fits under the limit.
                    if (source.request(MAX_TORRENT + 1L)) throw ApiException("Le .torrent est trop gros pour être lu.")
                    source.buffer.readByteArray()
                }
            } catch (e: IOException) {
                throw ApiException("Impossible de récupérer le .torrent. Réessayez.")
            }
        }
        return withContext(Dispatchers.Default) {
            try {
                TorrentInfo.parse(bytes)
            } catch (e: Exception) {
                throw ApiException("Ce fichier n'est pas un .torrent lisible.")
            }
        }
    }

    private fun base(): HttpUrl {
        return baseUrl.trimEnd('/').toHttpUrlOrNull()
            ?: throw ApiException("L'adresse du serveur ($baseUrl) n'est pas valide.")
    }

    private suspend fun get(url: HttpUrl): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).header("Accept", "application/json").build()
        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw ApiException(serverMessage(body) ?: "Le serveur a répondu ${response.code}. Réessayez dans un instant.", response.code)
                }
                body.ifEmpty { throw ApiException("Le serveur a renvoyé une réponse vide.") }
            }
        } catch (e: IOException) {
            throw ApiException("Impossible de joindre le serveur (${url.host}:${url.port}). Vérifiez qu'il tourne, puis réessayez.")
        }
    }

    /** FastAPI errors look like {"detail": "Invalid torrent ID."}. */
    private fun serverMessage(body: String): String? = runCatching {
        (json.parseToJsonElement(body).jsonObject["detail"] as? JsonPrimitive)?.contentOrNull
    }.getOrNull()

    private companion object {
        const val ROOT = "nyaa"
        const val MAX_TORRENT = 10 * 1024 * 1024
    }
}
