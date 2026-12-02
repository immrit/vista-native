package ir.coffevista.vista_native.features.search.data

import ir.coffevista.vista_native.core.database.search.SearchHistoryDao
import ir.coffevista.vista_native.core.database.search.SearchHistoryEntity
import ir.coffevista.vista_native.core.database.security.DatabaseFieldCipher
import ir.coffevista.vista_native.core.network.BackendErrorParser
import ir.coffevista.vista_native.core.network.RemoteFailure
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.Response
import javax.inject.Singleton

@Singleton
class DefaultSearchRepository(
    private val api: SearchApi,
    private val historyDao: SearchHistoryDao,
    private val nowEpochMillis: () -> Long = System::currentTimeMillis,
) : SearchRepository {
    override suspend fun searchUsers(query: String, offset: Int): UserSearchPage {
        val normalized = normalizeUserQuery(query)
        if (normalized.isEmpty()) return UserSearchPage(emptyList(), 0)

        val response = api.searchProfiles(
            query = normalized,
            limit = SearchRepository.USER_LIMIT,
            offset = offset.coerceAtLeast(0),
        ).bodyOrThrow("search_profiles_empty")
        val page = response.profiles
            .mapNotNull(SearchUserDto::toDomainOrNull)
            .distinctBy(SearchUser::id)

        val exact = if (
            offset == 0 &&
            USERNAME_PATTERN.matches(normalized)
        ) {
            runCatching {
                api.profileByUsername(normalized.lowercase())
                    .bodyOrThrow("exact_profile_empty")
                    .toDomainOrNull()
            }.getOrNull()
        } else {
            null
        }
        val merged = buildList {
            exact?.let(::add)
            addAll(page.filterNot { it.id == exact?.id })
        }
        return UserSearchPage(
            users = merged,
            rawCount = response.profiles.size,
        )
    }

    override suspend fun searchPostsByHashtag(query: String): PostSearchPage =
        searchPostsByHashtag(query, 0)

    override suspend fun searchPostsByHashtag(query: String, offset: Int): PostSearchPage {
        val tag = normalizeHashtag(query)
        if (tag.isEmpty()) return PostSearchPage(emptyList(), false, null)
        val response = api.searchPostsByHashtag(
            tag = tag,
            limit = SearchRepository.POST_LIMIT,
            offset = offset,
        ).bodyOrThrow("search_posts_empty")
        return PostSearchPage(
            posts = response.posts
                .mapNotNull(SearchPostDto::toDomainOrNull)
                .distinctBy(SearchPost::id),
            hasMore = response.hasMore,
            nextCursor = response.nextCursor?.trim()?.takeIf(String::isNotEmpty),
        )
    }

    override suspend fun searchHashtags(query: String): List<HashtagSuggestion> {
        val keyword = normalizeHashtagSuggestion(query)
        if (keyword.isEmpty()) return emptyList()
        return api.searchHashtags(
            keyword = keyword,
            limit = SearchRepository.HASHTAG_SUGGESTION_LIMIT,
        ).bodyOrThrow("search_hashtags_empty")
            .hashtags
            .mapNotNull(HashtagSuggestionDto::toDomainOrNull)
            .distinctBy { it.tag.lowercase() }
    }

    override suspend fun trendingHashtags(): List<HashtagSuggestion> =
        api.trendingHashtags(
            limit = SearchRepository.TRENDING_LIMIT,
            days = SearchRepository.TRENDING_DAYS,
        ).bodyOrThrow("trending_hashtags_empty")
            .hashtags
            .mapNotNull(HashtagSuggestionDto::toDomainOrNull)
            .distinctBy { it.tag.lowercase() }

    override suspend fun getExploreGrid(limit: Int, offset: Int): List<SearchPost> =
        getExploreGridByTopic(limit = limit, offset = offset, topic = null)

    override suspend fun getExploreGridByTopic(limit: Int, offset: Int, topic: String?): List<SearchPost> {
        val cleanTopic = topic?.trim()?.takeIf(String::isNotEmpty)
        val response = runCatching {
            api.getExploreGrid(limit, offset.coerceAtLeast(0), topic = cleanTopic)
        }.getOrNull()?.bodyOrThrow("explore_grid_empty") ?: return emptyList()
        return response.posts.mapNotNull { it.toDomainOrNull() }
    }

    override suspend fun getExploreTopics(): List<SearchExploreTopic> {
        val response = runCatching {
            api.getExploreTopics()
        }.getOrNull()?.bodyOrThrow("explore_topics_empty") ?: return emptyList()
        return response.topics.mapNotNull { it.toExploreDomainOrNull() }
    }

    override fun observeHistory(accountId: String): Flow<List<SearchHistoryItem>> =
        historyDao.observeRecent(accountId).map { entities ->
            val scope = "search|$accountId"
            entities.mapNotNull { entity ->
                val clearQuery = DatabaseFieldCipher.decrypt(entity.query, scope).trim()
                if (clearQuery.isEmpty()) {
                    null
                } else {
                    SearchHistoryItem(
                        query = clearQuery,
                        type = SearchHistoryType.fromWireName(entity.searchType),
                        timestampEpochMillis = entity.timestampEpochMillis,
                    )
                }
            }
        }

    override suspend fun addHistory(
        accountId: String,
        query: String,
        type: SearchHistoryType,
    ) {
        val normalized = query.trim()
        if (accountId.isBlank() || normalized.isBlank()) return
        val scope = "search|$accountId"
        historyDao.getAllForAccount(accountId).forEach { existing ->
            val existingClear = DatabaseFieldCipher.decrypt(existing.query, scope)
            if (existingClear == normalized || existing.query == normalized) {
                historyDao.delete(accountId, existing.query)
            }
        }
        val encryptedQuery = DatabaseFieldCipher.encrypt(normalized, scope)
        historyDao.addAndTrim(
            SearchHistoryEntity(
                accountId = accountId,
                query = encryptedQuery,
                searchType = type.wireName,
                timestampEpochMillis = nowEpochMillis(),
            ),
        )
    }

    override suspend fun deleteHistory(accountId: String, query: String) {
        if (accountId.isBlank()) return
        val target = query.trim()
        val scope = "search|$accountId"
        historyDao.getAllForAccount(accountId).forEach { existing ->
            val clear = DatabaseFieldCipher.decrypt(existing.query, scope)
            if (clear == target || existing.query == target) {
                historyDao.delete(accountId, existing.query)
            }
        }
    }

    override suspend fun clearHistory(accountId: String) {
        if (accountId.isBlank()) return
        historyDao.clearAccount(accountId)
    }

    override suspend fun clearAccount(accountId: String) = clearHistory(accountId)

    override suspend fun trackSearchBehavior(
        eventType: String,
        targetType: String?,
        targetId: String?,
        queryText: String?,
        tags: List<String>,
    ) {
        if (eventType.isBlank()) return
        runCatching {
            api.trackBehaviorEvents(
                SearchBehaviorBatchRequestDto(
                    events = listOf(
                        SearchBehaviorEventDto(
                            eventType = eventType,
                            targetType = targetType,
                            targetId = targetId,
                            queryText = queryText?.trim()?.takeIf(String::isNotEmpty),
                            tags = tags,
                            sourceSurface = "search",
                        ),
                    ),
                ),
            )
        }
    }

    private fun <T> Response<T>.bodyOrThrow(emptyCode: String): T {
        if (isSuccessful) {
            return body() ?: throw RemoteFailure(
                statusCode = code(),
                code = emptyCode,
                message = "پاسخ سرور خالی بود",
            )
        }
        val parsed = BackendErrorParser.parse(
            rawBody = errorBody()?.string().orEmpty(),
            retryAfterHeader = headers()["Retry-After"],
        )
        throw RemoteFailure(
            statusCode = code(),
            code = parsed.code,
            message = parsed.message,
            retryAfterSeconds = parsed.retryAfterSeconds,
        )
    }

    companion object {
        private val USERNAME_PATTERN = Regex("^[A-Za-z0-9_.]{2,32}$")
    }
}

internal fun normalizeUserQuery(value: String): String =
    value.trim().replaceFirst(Regex("^@+"), "")

internal fun normalizeHashtag(value: String): String =
    value.trim()
        .replaceFirst(Regex("^#+"), "")
        .replace(Regex("\\s+"), "")
        .lowercase()

internal fun normalizeHashtagSuggestion(value: String): String =
    value.trim().replace("#", "").trim()

internal fun canSearchAsTag(value: String): Boolean {
    val normalized = value.trim()
    if (normalized.isEmpty()) return false
    if (normalized.startsWith("#")) return true
    if (normalized.contains(' ')) return false
    return Regex("^[\\u0600-\\u06FFA-Za-z0-9_]+$").matches(normalized)
}
