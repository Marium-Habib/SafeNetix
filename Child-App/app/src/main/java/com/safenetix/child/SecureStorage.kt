
package com.safenetix.child

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureStorage(context: Context) {

    private val preferences = context.getSharedPreferences(
        "safenetix_secure_storage",
        Context.MODE_PRIVATE
    )

    private val keyAlias = "safenetix_device_key"

    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        val existingKey = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or
                        KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setRandomizedEncryptionRequired(true)
                .build()
        )

        return keyGenerator.generateKey()
    }

    fun saveCredentials(deviceId: String, deviceToken: String) {
        val editor = preferences.edit()
        editor.putString("device_id", encrypt(deviceId))
        editor.putString("device_token", encrypt(deviceToken))
        editor.apply()
    }

    fun getDeviceId(): String? =
        preferences.getString("device_id", null)?.let { decrypt(it) }

    fun getDeviceToken(): String? =
        preferences.getString("device_token", null)?.let { decrypt(it) }

    fun hasCredentials(): Boolean =
        getDeviceId() != null && getDeviceToken() != null

    fun saveChildId(childId: Int) {
        preferences.edit()
            .putInt("child_id", childId)
            .apply()
    }

    fun getChildId(): Int {
        return preferences.getInt("child_id", -1)
    }

    fun clearCredentials() {
        preferences.edit().clear().apply()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())

        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv

        return Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val combined = Base64.decode(value, Base64.NO_WRAP)

        require(combined.size > 12) { "Invalid encrypted data" }

        val iv = combined.copyOfRange(0, 12)
        val encrypted = combined.copyOfRange(12, combined.size)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            getSecretKey(),
            GCMParameterSpec(128, iv)
        )

        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }
}
