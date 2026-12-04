package com.wiserebuild.app.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Seals the archive password before it reaches the resume journal.
 *
 * The journal has to survive a process kill mid-truncation, which means the password has to be
 * on disk to resume without asking again. Storing it in the clear made `.ckpt.bin` the most
 * sensitive file the app wrote — readable by any root shell, any adb backup on a debuggable
 * build, and any file manager the user pointed at `files/rebuild_journals`.
 *
 * The key lives in the Android Keystore: generated on first use, bound to this app's UID, and
 * non-exportable — the bytes never exist outside the TEE/StrongBox on devices that have one.
 * A stolen journal file is useless without the key, and the key dies with the app's data, so a
 * journal copied to another device cannot be opened either. That is deliberate: the fail-closed
 * outcome is a resume that asks for the password again.
 *
 * AES-256-GCM, 96-bit random IV per seal, 128-bit tag. The stored token is
 * `v1:<base64 iv>:<base64 ciphertext||tag>`. [open] returns null for anything it cannot
 * authenticate, so a truncated or tampered token degrades to "no password" rather than to
 * garbage plaintext.
 */
internal object JournalSecretBox {

    private const val KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "wise_rebuild_journal_secret"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_SIZE_BITS = 256
    private const val TAG_BITS = 128
    private const val PREFIX = "v1"

    /** Cached so the keystore is not re-opened on every checkpoint write. */
    @Volatile
    private var cachedKey: SecretKey? = null

    @Synchronized
    private fun key(): SecretKey {
        cachedKey?.let { return it }
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null as KeyStore.LoadStoreParameter?) }
        val existing = (store.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        val key = existing ?: run {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_SIZE_BITS)
                    // No user-authentication gate: a resume can happen while the screen is off,
                    // driven by a foreground service, and a biometric prompt there would strand
                    // an archive that is already half-truncated.
                    .setUserAuthenticationRequired(false)
                    .build()
            )
            generator.generateKey()
        }
        cachedKey = key
        return key
    }

    /** Returns the sealed token, or null when the keystore is unavailable. */
    fun seal(plain: String?): String? {
        if (plain.isNullOrEmpty()) return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            "$PREFIX:${b64(cipher.iv)}:${b64(ciphertext)}"
        } catch (_: Throwable) {
            // No key (or no keystore at all, as under Robolectric): drop the password rather
            // than fall back to plaintext. Resume asks again instead of leaking it.
            null
        }
    }

    /** Returns the plaintext, or null when the token is absent, malformed, or fails its tag. */
    fun open(token: String?): String? {
        if (token.isNullOrEmpty()) return null
        val parts = token.split(':')
        if (parts.size != 3 || parts[0] != PREFIX) return null
        return try {
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[2], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }

    private fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
}
