package com.wiserebuild.app.data

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

/**
 * Remembers archive passwords between sessions, sealed with [JournalSecretBox] so the keystore
 * holds the key and the preference file holds only ciphertext.
 *
 * Entries are keyed by archive name plus byte size. Name alone would hand a saved password to a
 * different archive that happens to share a filename; size pins the identity without reading the
 * archive. A re-zipped file gets a different size and therefore asks again, which is the safe
 * direction to be wrong in.
 */
internal object ArchivePasswordVault {

    private const val PREFS_NAME = "archive_password_vault"
    private const val PASSWORD_PREFIX = "pw:"
    private const val TIMESTAMP_PREFIX = "ts:"

    /** Beyond this the oldest entries go. Passwords are small; the list should stay scannable. */
    private const val MAX_ENTRIES = 50

    /** A password longer than this is not a password, it is a malformed archive header. */
    private const val MAX_PASSWORD_LENGTH = 256

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun identityOf(archiveName: String, sizeBytes: Long): String =
        "${archiveName.lowercase(Locale.ROOT)}#$sizeBytes"

    fun recall(context: Context, archiveName: String, sizeBytes: Long): String? {
        val id = identityOf(archiveName, sizeBytes)
        val sealed = prefs(context).getString(PASSWORD_PREFIX + id, null) ?: return null
        val plain = JournalSecretBox.open(sealed)
        if (plain == null) {
            // Keystore rotated or the value failed its tag: the entry is useless now.
            forget(context, archiveName, sizeBytes)
            return null
        }
        return plain
    }

    fun remember(context: Context, archiveName: String, sizeBytes: Long, password: String) {
        if (password.isEmpty() || password.length > MAX_PASSWORD_LENGTH) return
        val sealed = JournalSecretBox.seal(password) ?: return
        val id = identityOf(archiveName, sizeBytes)
        val editor = prefs(context).edit()
        editor.putString(PASSWORD_PREFIX + id, sealed)
        editor.putLong(TIMESTAMP_PREFIX + id, System.currentTimeMillis())
        editor.apply()
        prune(context)
    }

    fun forget(context: Context, archiveName: String, sizeBytes: Long) {
        val id = identityOf(archiveName, sizeBytes)
        prefs(context).edit()
            .remove(PASSWORD_PREFIX + id)
            .remove(TIMESTAMP_PREFIX + id)
            .apply()
    }

    fun count(context: Context): Int =
        prefs(context).all.keys.count { it.startsWith(PASSWORD_PREFIX) }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
    }

    /**
     * Drops the oldest entries once the vault passes [MAX_ENTRIES]. Ordering comes from the
     * timestamp written alongside each password; an entry without one (interrupted write) sorts
     * as oldest so it is the first to go.
     */
    private fun prune(context: Context) {
        val store = prefs(context)
        val ids = store.all.keys
            .filter { it.startsWith(PASSWORD_PREFIX) }
            .map { it.removePrefix(PASSWORD_PREFIX) }
        if (ids.size <= MAX_ENTRIES) return

        val victims = ids
            .sortedBy { id -> store.getLong(TIMESTAMP_PREFIX + id, 0L) }
            .take(ids.size - MAX_ENTRIES)
        val editor = store.edit()
        for (id in victims) {
            editor.remove(PASSWORD_PREFIX + id)
            editor.remove(TIMESTAMP_PREFIX + id)
        }
        editor.apply()
    }
}
