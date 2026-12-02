package ir.coffevista.vista_native.features.profile.data

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

/**
 * Debug/androidTest extension point. Release contributes no implementation.
 */
interface PublicProfileApiFixture {
    fun configure(rawScenario: String?)
    suspend fun profileOrNull(userId: String): PublicProfileDto?
    suspend fun followOrNull(targetUserId: String): FollowActionResponseDto?
    suspend fun unfollowOrNull(targetUserId: String): UnfollowResponseDto?
    suspend fun profileAnalysisOrNull(userId: String, mode: String): SocialProfileAnalysisDto? = null
    suspend fun ownNoteOrNull(): Result<ProfileNoteDto?>? = null
    suspend fun upsertNoteOrNull(content: String): ProfileNoteDto? = null
    suspend fun deleteNoteHandled(): Boolean = false
}

@Module
@InstallIn(SingletonComponent::class)
interface PublicProfileApiFixtureMultibindings {
    @Multibinds
    fun fixtures(): Set<PublicProfileApiFixture>
}
