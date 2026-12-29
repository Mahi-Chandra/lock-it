package com.lockit.core.security

import java.io.File
import java.security.MessageDigest

interface CredentialStore {
    fun put(id: String, encryptedBytes: ByteArray)

    fun get(id: String): ByteArray?

    fun delete(id: String)

    fun contains(id: String): Boolean
}

class FileCredentialStore(private val directory: File) : CredentialStore {
    override fun put(id: String, encryptedBytes: ByteArray) {
        if (!directory.exists()) {
            directory.mkdirs()
        }
        val target = fileFor(id)
        val temp = File(directory, "${target.name}.tmp")
        temp.writeBytes(encryptedBytes)
        if (!temp.renameTo(target)) {
            target.writeBytes(encryptedBytes)
            temp.delete()
        }
    }

    override fun get(id: String): ByteArray? {
        val target = fileFor(id)
        return if (target.exists() && target.isFile) target.readBytes() else null
    }

    override fun delete(id: String) {
        val target = fileFor(id)
        if (target.exists()) {
            target.delete()
        }
    }

    override fun contains(id: String): Boolean = fileFor(id).exists()

    private fun fileFor(id: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(id.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString(separator = "") { "%02x".format(it) }
        return File(directory, "$hex.cred")
    }
}
