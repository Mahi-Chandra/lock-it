package com.lockit.app.lock

import android.content.Context
import android.content.Intent
import com.lockit.engine.LockLauncher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TempLockLauncher
@Inject
constructor(@ApplicationContext private val context: Context) : LockLauncher {
    override fun launchLockScreen(packageName: String) {
        val intent =
            Intent(context, TempLockActivity::class.java).apply {
                putExtra(TempLockActivity.EXTRA_PACKAGE_NAME, packageName)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                )
            }
        context.startActivity(intent)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class EngineBindingModule {
    @Binds
    @Singleton
    abstract fun bindLockLauncher(impl: TempLockLauncher): LockLauncher
}
