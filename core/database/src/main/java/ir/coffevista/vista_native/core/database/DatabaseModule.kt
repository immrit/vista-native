package ir.coffevista.vista_native.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideFoundationDatabase(
        @ApplicationContext context: Context,
    ): VistaFoundationDatabase = Room.databaseBuilder(
        context,
        VistaFoundationDatabase::class.java,
        VistaFoundationDatabase.DATABASE_NAME,
    )
        .addMigrations(
            VistaFoundationDatabase.MIGRATION_1_2,
            VistaFoundationDatabase.MIGRATION_2_3,
            VistaFoundationDatabase.MIGRATION_3_4,
            VistaFoundationDatabase.MIGRATION_4_5,
            VistaFoundationDatabase.MIGRATION_5_6,
            VistaFoundationDatabase.MIGRATION_6_7,
            VistaFoundationDatabase.MIGRATION_7_8,
            VistaFoundationDatabase.MIGRATION_8_9,
            VistaFoundationDatabase.MIGRATION_9_10,
            VistaFoundationDatabase.MIGRATION_10_11,
            VistaFoundationDatabase.MIGRATION_11_12,
        )
        .fallbackToDestructiveMigration()
        .fallbackToDestructiveMigrationOnDowngrade()
        .build()

    @Provides
    fun provideVerifiedTlsPolicyDao(
        database: VistaFoundationDatabase,
    ): VerifiedTlsPolicyDao = database.verifiedTlsPolicyDao()

    @Provides
    fun provideOwnProfileDao(
        database: VistaFoundationDatabase,
    ): ir.coffevista.vista_native.core.database.profile.OwnProfileDao = database.ownProfileDao()

    @Provides
    fun provideFeedDao(
        database: VistaFoundationDatabase,
    ): ir.coffevista.vista_native.core.database.feed.FeedDao = database.feedDao()

    @Provides
    fun providePublicProfileDao(
        database: VistaFoundationDatabase,
    ): ir.coffevista.vista_native.core.database.profile.PublicProfileDao =
        database.publicProfileDao()

    @Provides
    fun provideSearchHistoryDao(
        database: VistaFoundationDatabase,
    ): ir.coffevista.vista_native.core.database.search.SearchHistoryDao =
        database.searchHistoryDao()

    @Provides
    fun provideConversationDao(
        database: VistaFoundationDatabase,
    ): ir.coffevista.vista_native.core.database.chat.ConversationDao =
        database.conversationDao()

    @Provides
    @Singleton
    fun provideLocalDatabaseWiper(
        database: VistaFoundationDatabase,
    ): LocalDatabaseWiper = LocalDatabaseWiper(database)
}

/** Exposes local Room table wipe without leaking RoomDatabase onto downstream classpaths. */
class LocalDatabaseWiper internal constructor(
    private val database: VistaFoundationDatabase?,
    private val additionalClearers: java.util.concurrent.CopyOnWriteArrayList<() -> Unit> =
        java.util.concurrent.CopyOnWriteArrayList(),
) {
    /**
     * Registers a secondary database wipe callback (e.g. `ChatDatabase`) so that
     * full wipes clear both `VistaFoundationDatabase` and feature-local databases.
     */
    fun registerAdditionalClearer(clearer: () -> Unit) {
        additionalClearers.addIfAbsent(clearer)
    }

    fun clearAllTables() {
        clearAllTables(userId = null)
    }

    /**
     * Clears `VistaFoundationDatabase` and every registered secondary database (including
     * `ChatDatabase`). Safe to call with null or empty [userId]: secondary databases are
     * wiped unconditionally so prior-user data can never leak across accounts.
     */
    fun clearAllTables(userId: String?) {
        database?.clearAllTables()
        additionalClearers.forEach { clearer ->
            runCatching { clearer() }
        }
    }
}
