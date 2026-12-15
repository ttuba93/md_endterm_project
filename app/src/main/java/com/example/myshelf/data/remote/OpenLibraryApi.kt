package com.example.myshelf.data.remote

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenLibraryApi {
    @GET("search.json")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int = 24,
        @Query("fields") fields: String = SEARCH_FIELDS,
        @Query("sort") sort: String? = null
    ): SearchResponseDto

    @GET("trending/daily.json")
    suspend fun trending(@Query("limit") limit: Int = 20): SearchResponseDto

    @GET("works/{id}.json")
    suspend fun work(@Path("id") id: String): WorkDto

    companion object {
        const val SEARCH_FIELDS = "key,title,author_name,cover_i,first_publish_year,number_of_pages_median"
    }
}

data class SearchResponseDto(
    val docs: List<DocDto>?,
    val works: List<DocDto>?
) {
    fun items(): List<DocDto> = docs ?: works ?: emptyList()
}

data class DocDto(
    val key: String?,
    val title: String?,
    @SerializedName("author_name") val authorName: List<String>?,
    @SerializedName("cover_i") val coverId: Long?,
    @SerializedName("first_publish_year") val firstPublishYear: Int?,
    @SerializedName("number_of_pages_median") val numberOfPagesMedian: Int?
)

data class WorkDto(
    val key: String?,
    val title: String?,
    val description: JsonElement?,
    val subjects: List<String>?
) {
    fun descriptionText(): String {
        val element = description ?: return ""
        return when {
            element.isJsonPrimitive -> element.asString
            element.isJsonObject -> element.asJsonObject.get("value")?.asString.orEmpty()
            else -> ""
        }.trim()
    }
}
