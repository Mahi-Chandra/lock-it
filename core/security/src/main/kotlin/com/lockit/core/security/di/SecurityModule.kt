package com.lockit.core.security.di

import android.content.Context
import com.lockit.core.security.AndroidKeystoreSecretCipher
import com.lockit.core.security.CredentialHasher
import com.lockit.core.security.CredentialManager
import com.lockit.core.security.CredentialStore
import com.lockit.core.security.FileCredentialStore
import com.lockit.core.security.SecretCipher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

private const val CREDENTIALS_DIR_NAME = "credentials"

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {
    @Provides
    @Singleton
    fun provideCredentialStore(@ApplicationContext context: Context): CredentialStore =
        FileCredentialStore(File(context.noBackupFilesDir, CREDENTIALS_DIR_NAME))

    @Provides
    @Singleton
    fun provideSecretCipher(): SecretCipher = AndroidKeystoreSecretCipher()

    @Provides
    @Singleton
    fun provideCredentialHasher(): CredentialHasher = CredentialHasher()

    @Provides
    @Singleton
    fun provideCredentialManager(
        store: CredentialStore,
        cipher: SecretCipher,
        hasher: CredentialHasher,
    ): CredentialManager = CredentialManager(
        store = store,
        cipher = cipher,
        hasher = hasher,
    )
}
