package com.injuv.voluntariado.data.api

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal object CifradoSesion {
    private const val ALIAS = "injuv_sesion"
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val PREFIX = "v1:"

    private fun llave(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        return store.getKey(ALIAS, null) as? SecretKey ?: KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply {
                init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build())
            }.generateKey()
    }

    fun cifrar(campo: String, valor: String): String {
        val cipher = Cipher.getInstance(ALGORITHM)
        // El proveedor genera un IV nuevo en cada escritura. El campo impide intercambiar valores.
        cipher.init(Cipher.ENCRYPT_MODE, llave())
        cipher.updateAAD(campo.toByteArray())
        check(cipher.iv.size == IV_BYTES)
        return PREFIX + Base64.encodeToString(cipher.iv + cipher.doFinal(valor.toByteArray()), Base64.NO_WRAP)
    }

    fun descifrar(campo: String, valor: String): String {
        require(valor.startsWith(PREFIX))
        val bytes = Base64.decode(valor.removePrefix(PREFIX), Base64.NO_WRAP)
        require(bytes.size >= IV_BYTES + TAG_BITS / 8)
        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, llave(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        cipher.updateAAD(campo.toByteArray())
        return cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES).decodeToString()
    }
}
