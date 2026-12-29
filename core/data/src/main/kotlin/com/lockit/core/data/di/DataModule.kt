package com.lockit.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.lockit.core.data.datastore.DataStoreSettingsRepository
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.data.db.AppRuleDao
import com.lockit.core.data.db.LockItDatabase
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.data.repository.RoomAppRuleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val DATASTORE_NAME = "lock_it_settings"
private const val DATABASE_NAME = "lock_it.db"

private val Context.lockItDataStore: DataStore<Preferences> by preferencesDataStore(name = DATASTORE_NAME)

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {
    @Provides
    @Singleton
    fun provideDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.lockItDataStore

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): LockItDatabase = Room
        .databaseBuilder(
            context,
            LockItDatabase::class.java,
            DATABASE_NAME,
        ).build()

    @Provides
    fun provideAppRuleDao(database: LockItDatabase): AppRuleDao = database.appRuleDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindsModule {
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindAppRuleRepository(impl: RoomAppRuleRepository): AppRuleRepository
}
