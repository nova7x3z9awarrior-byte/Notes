package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Security
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Hardware-backed AndroidKeyStore AES-256-GCM encryption for local note data & media at rest,
 * PBKDF2 + AES-256-GCM encryption for portable device-to-device backups,
 * and salted SHA-256 hashing for the offline App Lock PIN.
 */
object CryptoManager {

  private const val ANDROID_KEYSTORE = "AndroidKeyStore"
  private const val KEY_ALIAS = "my_notes_master_aes_v1"
  private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
  private const val GCM_TAG_LENGTH_BITS = 128
  private const val GCM_IV_LENGTH_BYTES = 12
  private const val PREFIX_V1 = "enc_v1:"
  private val MEDIA_MAGIC_V1 = "MYN_ENC1".toByteArray(Charsets.US_ASCII)
  private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
  private const val PBKDF2_ITERATIONS = 100_000

  private val secureRandom = SecureRandom()
  @Volatile private var fallbackTestKey: SecretKey? = null

  private fun isJvmTestEnvironment(): Boolean {
    return runCatching { Security.getProvider(ANDROID_KEYSTORE) == null }.getOrDefault(false)
  }

  private fun getOrCreateMasterKey(): SecretKey {
    if (isJvmTestEnvironment()) {
      return fallbackTestKey ?: synchronized(this) {
        fallbackTestKey ?: KeyGenerator.getInstance("AES").apply { init(256) }.generateKey().also {
          fallbackTestKey = it
        }
      }
    }

    return try {
      val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
      val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
      if (existing != null) return existing

      val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
      val spec = KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .setRandomizedEncryptionRequired(true)
        .build()
      keyGenerator.init(spec)
      keyGenerator.generateKey()
    } catch (t: Throwable) {
      throw GeneralSecurityException("AndroidKeyStore master key unavailable", t)
    }
  }

  fun encryptLocal(plainText: String): String {
    if (plainText.isEmpty()) return ""
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
    val iv = cipher.iv
    val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
    val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
    val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
    return "$PREFIX_V1$ivB64:$dataB64"
  }

  fun decryptLocalResult(stored: String): Result<String> {
    if (stored.isEmpty()) return Result.success("")
    if (!stored.startsWith(PREFIX_V1)) return Result.success(stored)
    return runCatching {
      val payload = stored.removePrefix(PREFIX_V1)
      val splitIndex = payload.indexOf(':')
      require(splitIndex > 0) { "Malformed encrypted payload" }
      val iv = Base64.decode(payload.substring(0, splitIndex), Base64.NO_WRAP)
      val cipherBytes = Base64.decode(payload.substring(splitIndex + 1), Base64.NO_WRAP)
      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
      String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }
  }

  fun decryptLocal(stored: String): String = decryptLocalResult(stored).getOrDefault("")

  fun isEncryptedMediaBytes(bytes: ByteArray): Boolean {
    if (bytes.size < MEDIA_MAGIC_V1.size + GCM_IV_LENGTH_BYTES + 16) return false
    for (i in MEDIA_MAGIC_V1.indices) {
      if (bytes[i] != MEDIA_MAGIC_V1[i]) return false
    }
    return true
  }

  fun isEncryptedMediaFile(file: File): Boolean {
    if (!file.exists() || !file.isFile || file.length() < MEDIA_MAGIC_V1.size + GCM_IV_LENGTH_BYTES + 16) {
      return false
    }
    return runCatching {
      val header = ByteArray(MEDIA_MAGIC_V1.size)
      file.inputStream().use { input ->
        val read = input.read(header)
        read == MEDIA_MAGIC_V1.size && header.contentEquals(MEDIA_MAGIC_V1)
      }
    }.getOrDefault(false)
  }

  fun encryptBytesLocal(plainBytes: ByteArray): ByteArray {
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
    val iv = cipher.iv
    val encrypted = cipher.doFinal(plainBytes)
    val out = ByteArray(MEDIA_MAGIC_V1.size + iv.size + encrypted.size)
    System.arraycopy(MEDIA_MAGIC_V1, 0, out, 0, MEDIA_MAGIC_V1.size)
    System.arraycopy(iv, 0, out, MEDIA_MAGIC_V1.size, iv.size)
    System.arraycopy(encrypted, 0, out, MEDIA_MAGIC_V1.size + iv.size, encrypted.size)
    return out
  }

  fun decryptBytesLocal(storedBytes: ByteArray): ByteArray {
    if (!isEncryptedMediaBytes(storedBytes)) return storedBytes
    val ivStart = MEDIA_MAGIC_V1.size
    val cipherStart = ivStart + GCM_IV_LENGTH_BYTES
    val iv = storedBytes.copyOfRange(ivStart, cipherStart)
    val cipherBytes = storedBytes.copyOfRange(cipherStart, storedBytes.size)
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    return cipher.doFinal(cipherBytes)
  }

  fun readDecryptedMediaBytes(file: File): ByteArray? {
    if (!file.exists() || !file.isFile) return null
    return runCatching {
      decryptBytesLocal(file.readBytes())
    }.getOrNull()
  }

  fun writeEncryptedMediaFile(file: File, plainBytes: ByteArray) {
    val encrypted = encryptBytesLocal(plainBytes)
    file.parentFile?.mkdirs()
    file.outputStream().use { it.write(encrypted) }
  }

  fun generateSaltHex(): String {
    val bytes = ByteArray(16)
    secureRandom.nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun hashPin(pin: String, saltHex: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val salted = "$saltHex:$pin:my_notes_offline_pin_v1".toByteArray(Charsets.UTF_8)
    val hash = digest.digest(salted)
    return hash.joinToString("") { "%02x".format(it) }
  }

  fun verifyPin(pin: String, saltHex: String, expectedHash: String): Boolean {
    if (saltHex.isBlank() || expectedHash.isBlank()) return false
    val candidate = hashPin(pin, saltHex)
    return MessageDigest.isEqual(
      candidate.toByteArray(Charsets.UTF_8),
      expectedHash.toByteArray(Charsets.UTF_8)
    )
  }

  fun encryptBackupWithPassword(plainJson: String, password: String): Pair<String, String> {
    val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
    val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
    val key = derivePasswordKey(password, salt)
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    val encrypted = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
    val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
    val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
    val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
    return "$saltB64:$ivB64" to dataB64
  }

  fun decryptBackupWithPassword(saltAndIv: String, cipherB64: String, password: String): String {
    val parts = saltAndIv.split(':')
    require(parts.size == 2) { "Invalid encrypted backup header" }
    val salt = Base64.decode(parts[0], Base64.NO_WRAP)
    val iv = Base64.decode(parts[1], Base64.NO_WRAP)
    val cipherBytes = Base64.decode(cipherB64, Base64.NO_WRAP)
    val key = derivePasswordKey(password, salt)
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
  }

  private fun derivePasswordKey(password: String, salt: ByteArray): SecretKeySpec {
    val factory = SecretKeyFactory.getInstance(PBKDF2_ALGO)
    val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
    val bytes = factory.generateSecret(spec).encoded
    spec.clearPassword()
    return SecretKeySpec(bytes, "AES")
  }
}
