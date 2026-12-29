package com.lockit.core.model

data class AppRule(
    val packageName: String,
    val locked: Boolean,
    val customLockType: LockType? = null,
    val customTimeout: Timeout? = null,
    val customCredentialId: String? = null,
)
