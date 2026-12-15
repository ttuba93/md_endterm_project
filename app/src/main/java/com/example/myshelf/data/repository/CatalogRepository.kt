package com.example.myshelf.data.repository

import com.example.myshelf.data.local.CatalogDao
import com.example.myshelf.data.local.toDomain
import com.example.myshelf.data.local.toEntity
import com.example.myshelf.data.remote.OpenLibraryApi
import com.example.myshelf.domain.CatalogBook
import com.example.myshelf.domain.WorkDetails
import com.example.myshelf.util.runCatchingNetwork
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CatalogRepository(
    private val api: OpenLibraryApi,
    private val dao: CatalogDao
) {
    fun observeCategory(category: String): Flow<List<CatalogBook>> =
        dao.observeCategory(category).map { list -> list.map { it.toDomain() } }

    fun observeItem(workKey: String): Flow<CatalogBook?> =
        dao.observeItem(workKey).map { it?.toDomain() }

    fun observeDetails(workKey: String): Flow<WorkDetails?> =
        dao.observeDetails(workKey).map { it?.toDomain() }

    suspend fun refresh(category: String, force: Boolean): Result<Unit> = runCatchingNetwork {
        val now = System.currentTimeMillis()
        val last = dao.lastFetched(category)
        if (!force && last != null && now - last < STALE_MS) return@runCatchingNetwork
        val response = when {
            category == TRENDING -> api.trending()
            category.startsWith(SUBJECT_PREFIX) ->
                api.search("subject:\"${category.removePrefix(SUBJECT_PREFIX)}\"", sort = "rating")
            else -> api.search(category.removePrefix(QUERY_PREFIX))
        }
        val items = response.items().mapIndexedNotNull { index, doc -> doc.toEntity(category, index, now) }
        dao.replace(category, items)
        dao.deleteOlderThan(now - PURGE_MS)
    }

    suspend fun refreshDetails(workKey: String): Result<Unit> = runCatchingNetwork {
        val now = System.currentTimeMillis()
        val cached = dao.getDetails(workKey)
        if (cached != null && now - cached.fetchedAt < STALE_MS) return@runCatchingNetwork
        dao.upsertDetails(api.work(workKey).toEntity(workKey, now))
    }

    companion object {
        const val TRENDING = "trending"
        const val SUBJECT_PREFIX = "subject:"
        const val QUERY_PREFIX = "q:"
        private const val STALE_MS = 6 * 60 * 60 * 1000L
        private const val PURGE_MS = 7 * 24 * 60 * 60 * 1000L
    }
}
