package com.android.sonokit.bluetooth

import android.annotation.SuppressLint
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * Bluetooth Core Specification cryptography helpers for verifying Apple
 * Resolvable Private Addresses (RPA) and decrypting encrypted Continuity
 * proximity advertisements using IRK and ENC_KEY obtained over AAP 0x31.
 */
object BluetoothCryptography {

    fun verifyRpa(addr: String, irk: ByteArray): Boolean {
        if (irk.size != 16) return false
        val parts = addr.split(":")
        if (parts.size != 6) return false
        return try {
            val rpa = parts.map { it.toInt(16).toByte() }.reversed().toByteArray()
            val prand = rpa.copyOfRange(3, 6)
            val hash = rpa.copyOfRange(0, 3)
            val computedHash = ah(irk, prand)
            hash.contentEquals(computedHash)
        } catch (_: Throwable) {
            false
        }
    }

    @SuppressLint("GetInstance")
    fun e(key: ByteArray, data: ByteArray): ByteArray {
        val swappedKey = key.reversedArray()
        val swappedData = data.reversedArray()
        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        val secretKey = SecretKeySpec(swappedKey, "AES")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        return cipher.doFinal(swappedData).reversedArray()
    }

    fun ah(k: ByteArray, r: ByteArray): ByteArray {
        val rPadded = ByteArray(16)
        r.copyInto(rPadded, 0, 0, 3)
        val encrypted = e(k, rPadded)
        return encrypted.copyOfRange(0, 3)
    }

    @SuppressLint("GetInstance")
    fun decryptLast16Bytes(data: ByteArray, key: ByteArray): ByteArray? {
        if (data.size < 16 || key.size != 16) return null
        return try {
            val block = data.copyOfRange(data.size - 16, data.size)
            val cipher = Cipher.getInstance("AES/ECB/NoPadding")
            val secretKey = SecretKeySpec(key, "AES")
            cipher.init(Cipher.DECRYPT_MODE, secretKey)
            cipher.doFinal(block)
        } catch (_: Throwable) {
            null
        }
    }
}
