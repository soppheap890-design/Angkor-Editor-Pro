package com.example.crypto

import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Minimal RFC 5280 ASN.1 DER encoder for building self-signed X.509 v3 certificates
 * on Android without relying on internal sun.security.* APIs.
 */
internal object DerEncoder {

    private const val TAG_INTEGER = 0x02
    private const val TAG_BIT_STRING = 0x03
    private const val TAG_NULL = 0x05
    private const val TAG_OID = 0x06
    private const val TAG_UTF8_STRING = 0x0C
    private const val TAG_PRINTABLE_STRING = 0x13
    private const val TAG_UTC_TIME = 0x17
    private const val TAG_GENERALIZED_TIME = 0x18
    private const val TAG_SEQUENCE = 0x30
    private const val TAG_SET = 0x31
    private const val TAG_CONTEXT_0 = 0xA0

    fun sequence(vararg elements: ByteArray): ByteArray = wrapConstructed(TAG_SEQUENCE, *elements)

    fun set(vararg elements: ByteArray): ByteArray = wrapConstructed(TAG_SET, *elements)

    fun explicitContext0(inner: ByteArray): ByteArray = wrapConstructed(TAG_CONTEXT_0, inner)

    fun integer(value: BigInteger): ByteArray {
        val bytes = value.toByteArray()
        return tlv(TAG_INTEGER, bytes)
    }

    fun integer(value: Long): ByteArray = integer(BigInteger.valueOf(value))

    fun nullValue(): ByteArray = byteArrayOf(TAG_NULL.toByte(), 0x00)

    fun bitString(rawBytes: ByteArray): ByteArray {
        val out = ByteArray(rawBytes.size + 1)
        out[0] = 0x00 // 0 unused bits
        System.arraycopy(rawBytes, 0, out, 1, rawBytes.size)
        return tlv(TAG_BIT_STRING, out)
    }

    fun utf8String(value: String): ByteArray =
        tlv(TAG_UTF8_STRING, value.toByteArray(StandardCharsets.UTF_8))

    fun printableString(value: String): ByteArray =
        tlv(TAG_PRINTABLE_STRING, value.toByteArray(StandardCharsets.US_ASCII))

    fun oid(dotted: String): ByteArray {
        val parts = dotted.split(".").map { it.toInt() }
        require(parts.size >= 2) { "Invalid OID: $dotted" }
        val out = ByteArrayOutputStream()
        out.write(parts[0] * 40 + parts[1])
        for (i in 2 until parts.size) {
            writeBase128(out, parts[i])
        }
        return tlv(TAG_OID, out.toByteArray())
    }

    fun time(date: Date): ByteArray {
        val utcFmt = SimpleDateFormat("yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val year = utcFmt.format(date).toInt()
        return if (year in 1950..2049) {
            val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            tlv(TAG_UTC_TIME, fmt.format(date).toByteArray(StandardCharsets.US_ASCII))
        } else {
            val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            tlv(TAG_GENERALIZED_TIME, fmt.format(date).toByteArray(StandardCharsets.US_ASCII))
        }
    }

    fun algorithmIdentifier(oidString: String, includeNullParam: Boolean): ByteArray {
        return if (includeNullParam) {
            sequence(oid(oidString), nullValue())
        } else {
            sequence(oid(oidString))
        }
    }

    fun rdn(oidString: String, value: String, isCountry: Boolean = false): ByteArray {
        val strBytes = if (isCountry) printableString(value) else utf8String(value)
        return set(sequence(oid(oidString), strBytes))
    }

    private fun writeBase128(out: ByteArrayOutputStream, n: Int) {
        if (n < 128) {
            out.write(n)
            return
        }
        val stack = IntArray(6)
        var count = 0
        var rem = n
        while (rem > 0) {
            stack[count++] = rem and 0x7F
            rem = rem ushr 7
        }
        for (i in count - 1 downTo 0) {
            var b = stack[i]
            if (i > 0) b = b or 0x80
            out.write(b)
        }
    }

    private fun wrapConstructed(tag: Int, vararg elements: ByteArray): ByteArray {
        val body = ByteArrayOutputStream()
        for (el in elements) {
            if (el.isNotEmpty()) {
                body.write(el)
            }
        }
        return tlv(tag, body.toByteArray())
    }

    private fun tlv(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        writeLength(out, content.size)
        out.write(content)
        return out.toByteArray()
    }

    private fun writeLength(out: ByteArrayOutputStream, len: Int) {
        if (len < 128) {
            out.write(len)
        } else {
            val bytes = mutableListOf<Int>()
            var temp = len
            while (temp > 0) {
                bytes.add(temp and 0xFF)
                temp = temp ushr 8
            }
            out.write(0x80 or bytes.size)
            for (i in bytes.size - 1 downTo 0) {
                out.write(bytes[i])
            }
        }
    }
}
