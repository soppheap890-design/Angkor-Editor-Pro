package com.example.crypto

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.ECGenParameterSpec
import java.util.Locale
import java.util.UUID
import javax.crypto.KeyGenerator
import kotlin.math.log2

enum class SymmetricType(val label: String, val jcaAlg: String, val keyBits: Int) {
    AES_256("AES-256", "AES", 256),
    AES_128("AES-128", "AES", 128),
    HMAC_SHA256("HMAC-SHA256", "HmacSHA256", 256)
}

enum class OutputEncoding(val label: String) {
    HEX("Hex"),
    BASE64("Base64"),
    BASE64_URL("Base64URL")
}

data class GeneratedSecret(
    val title: String,
    val value: String,
    val entropyBits: Int,
    val envSnippet: String
)

data class GeneratedKeyPairResult(
    val algorithmLabel: String,
    val publicPem: String,
    val privatePem: String,
    val openSshPublic: String,
    val sha256Fingerprint: String
)

object CryptoKeyGenerator {

    private val random = SecureRandom()

    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijkmnopqrstuvwxyz"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#$%^&*_-+=~"
    private const val URL_SAFE = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-"

    fun generateApiKey(
        prefix: String,
        tokenLength: Int,
        includeUpper: Boolean,
        includeLower: Boolean,
        includeDigits: Boolean,
        includeSymbols: Boolean
    ): GeneratedSecret {
        val pool = buildString {
            if (includeUpper) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (includeLower) append("abcdefghijklmnopqrstuvwxyz")
            if (includeDigits) append("0123456789")
            if (includeSymbols) append("_-.")
        }.ifEmpty { URL_SAFE }

        val safeLen = tokenLength.coerceIn(12, 96)
        val body = buildString(safeLen) {
            repeat(safeLen) {
                append(pool[random.nextInt(pool.length)])
            }
        }
        val cleanPrefix = prefix.trim()
        val fullKey = if (cleanPrefix.isEmpty()) body else "$cleanPrefix$body"
        val entropy = (safeLen * log2(pool.length.toDouble())).toInt()
        val envKey = if (cleanPrefix.isEmpty()) "API_KEY" else cleanPrefix
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "API" } + "_KEY"

        return GeneratedSecret(
            title = "API Key ($safeLen chars)",
            value = fullKey,
            entropyBits = entropy,
            envSnippet = "$envKey=$fullKey"
        )
    }

    fun generateStrongPassword(
        length: Int,
        includeUpper: Boolean = true,
        includeLower: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true
    ): GeneratedSecret {
        val safeLen = length.coerceIn(8, 64)
        val groups = mutableListOf<String>()
        if (includeUpper) groups.add(UPPER)
        if (includeLower) groups.add(LOWER)
        if (includeDigits) groups.add(DIGITS)
        if (includeSymbols) groups.add(SYMBOLS)
        if (groups.isEmpty()) groups.add(LOWER + DIGITS)

        val fullPool = groups.joinToString("")
        val chars = CharArray(safeLen)
        // Guarantee at least one character from each enabled set
        groups.forEachIndexed { idx, group ->
            if (idx < safeLen) {
                chars[idx] = group[random.nextInt(group.length)]
            }
        }
        for (i in groups.size until safeLen) {
            chars[i] = fullPool[random.nextInt(fullPool.length)]
        }
        // Fisher-Yates shuffle
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        val pw = String(chars)
        val entropy = (safeLen * log2(fullPool.length.toDouble())).toInt()
        return GeneratedSecret(
            title = "Password ($safeLen chars)",
            value = pw,
            entropyBits = entropy,
            envSnippet = "KEY_PASSWORD=$pw"
        )
    }

    fun generateSymmetricKey(type: SymmetricType, encoding: OutputEncoding): GeneratedSecret {
        val rawBytes: ByteArray = try {
            val kg = KeyGenerator.getInstance(type.jcaAlg)
            kg.init(type.keyBits, random)
            kg.generateKey().encoded
        } catch (_: Exception) {
            ByteArray(type.keyBits / 8).also { random.nextBytes(it) }
        }
        val formatted = when (encoding) {
            OutputEncoding.HEX -> rawBytes.joinToString("") {
                String.format(Locale.US, "%02x", it.toInt() and 0xFF)
            }
            OutputEncoding.BASE64 -> Base64.encodeToString(rawBytes, Base64.NO_WRAP)
            OutputEncoding.BASE64_URL -> Base64.encodeToString(
                rawBytes,
                Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING
            )
        }
        return GeneratedSecret(
            title = "${type.label} (${encoding.label})",
            value = formatted,
            entropyBits = type.keyBits,
            envSnippet = "${type.name}_SECRET=$formatted"
        )
    }

    fun generateUuidBatch(count: Int): List<String> =
        List(count.coerceIn(1, 20)) { UUID.randomUUID().toString() }

    fun generateAsymmetricKeyPair(algorithm: KeystoreAlgorithm): GeneratedKeyPairResult {
        val kpg = KeyPairGenerator.getInstance(algorithm.keyAlgorithm)
        if (algorithm == KeystoreAlgorithm.EC_P256) {
            kpg.initialize(ECGenParameterSpec("secp256r1"), random)
        } else {
            kpg.initialize(algorithm.keySize, random)
        }
        val pair = kpg.generateKeyPair()
        val publicPem = KeystoreEngine.wrapPem("PUBLIC KEY", pair.public.encoded)
        val privatePem = KeystoreEngine.wrapPem("PRIVATE KEY", pair.private.encoded)
        val openSsh = encodeOpenSshPublicKey(pair.public)
        val fpBytes = MessageDigest.getInstance("SHA-256").digest(pair.public.encoded)
        val fp = "SHA256:" + Base64.encodeToString(fpBytes, Base64.NO_WRAP or Base64.NO_PADDING)
        return GeneratedKeyPairResult(
            algorithmLabel = algorithm.label,
            publicPem = publicPem,
            privatePem = privatePem,
            openSshPublic = openSsh,
            sha256Fingerprint = fp
        )
    }

    private fun encodeOpenSshPublicKey(pubKey: java.security.PublicKey): String {
        val out = ByteArrayOutputStream()
        return when (pubKey) {
            is RSAPublicKey -> {
                writeSshString(out, "ssh-rsa".toByteArray(StandardCharsets.US_ASCII))
                writeSshString(out, pubKey.publicExponent.toByteArray())
                writeSshString(out, pubKey.modulus.toByteArray())
                "ssh-rsa ${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)} keybuilder@android"
            }
            is ECPublicKey -> {
                writeSshString(out, "ecdsa-sha2-nistp256".toByteArray(StandardCharsets.US_ASCII))
                writeSshString(out, "nistp256".toByteArray(StandardCharsets.US_ASCII))
                val x = toFixed32(pubKey.w.affineX.toByteArray())
                val y = toFixed32(pubKey.w.affineY.toByteArray())
                val q = ByteArray(65).apply {
                    this[0] = 0x04
                    System.arraycopy(x, 0, this, 1, 32)
                    System.arraycopy(y, 0, this, 33, 32)
                }
                writeSshString(out, q)
                "ecdsa-sha2-nistp256 ${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)} keybuilder@android"
            }
            else -> Base64.encodeToString(pubKey.encoded, Base64.NO_WRAP)
        }
    }

    private fun toFixed32(src: ByteArray): ByteArray {
        val out = ByteArray(32)
        if (src.size >= 32) {
            System.arraycopy(src, src.size - 32, out, 0, 32)
        } else {
            System.arraycopy(src, 0, out, 32 - src.size, src.size)
        }
        return out
    }

    private fun writeSshString(out: ByteArrayOutputStream, data: ByteArray) {
        val len = ByteBuffer.allocate(4).putInt(data.size).array()
        out.write(len)
        out.write(data)
    }
}
