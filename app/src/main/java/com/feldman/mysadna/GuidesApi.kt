package com.feldman.mysadna.data

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable

object GuidesApi {
    private const val BASE_URL = "https://mysadna-server.vercel.app"

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) { json() }
    }

    @Serializable
    data class GuideSummary(val id: Int, val title: String)

    @Serializable
    data class GuideDetail(
        val id: Int,
        val title: String,
        val summary: String,
        val content: String,
        val images: List<String> = emptyList()
    )

    suspend fun getGuides(): List<GuideSummary> {
        return client.get("$BASE_URL/api/guides").body()
    }

    suspend fun getGuide(id: Int): GuideDetail {
        return client.get("$BASE_URL/api/guide/$id").body()
    }
}
