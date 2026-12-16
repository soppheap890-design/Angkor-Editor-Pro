package com.example.crypto

import android.util.Base64
import java.io.ByteArrayInputStream
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

data class InspectedKeystoreInfo(
    val format: String,
    val aliases: List<String>,
    val primaryAlias: String,
    val subjectDn: String,
    val issuerDn: String,
    val algorithm: String,
    val validFromMillis: Long,
    val validUntilMillis: Long,
    val sha1Fingerprint: String,
    val sha256Fingerprint: String,
    val md5Fingerprint: String,
    val base64Content: String
)

object KeystoreInspector {

    fun inspect(bytes: ByteArray, password: String): InspectedKeystoreInfo {
        require(bytes.isNotEmpty()) { "Selected file is empty" }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)

        // Try X.509 Certificate (.crt / .cer / .pem) first if no password needed or if PEM header detected
        val textPreview = bytes.take(64).toByteArray().toString(Charsets.UTF_8)
        if (textPreview.contains("BEGIN CERTIFICATE")) {
            val cf = CertificateFactory.getInstance("X.509")
            val cert = cf.generateCertificate(ByteArrayInputStream(bytes)) as X509Certificate
            return buildFromCert("X.509 PEM", listOf("certificate"), "certificate", cert, b64)
        }

        val passChars = password.toCharArray()
        val formats = listOf("PKCS12", "BKS")
        var lastError: Exception? = null
        for (fmt in formats) {
            try {
                val ks = KeyStore.getInstance(fmt)
                ks.load(ByteArrayInputStream(bytes), passChars)
                val aliases = ks.aliases().toList()
                val primary = aliases.firstOrNull()
                    ?: throw IllegalStateException("Keystore contains no aliases")
                val cert = ks.getCertificate(primary) as? X509Certificate
                    ?: throw IllegalStateException("No X.509 certificate for alias '$primary'")
                return buildFromCert(fmt, aliases, primary, cert, b64)
            } catch (e: Exception) {
                lastError = e
            }
        }

        // Fallback: try raw binary DER X.509 certificate
        try {
            val cf = CertificateFactory.getInstance("X.509")
            val cert = cf.generateCertificate(ByteArrayInputStream(bytes)) as X509Certificate
            return buildFromCert("X.509 DER", listOf("certificate"), "certificate", cert, b64)
        } catch (_: Exception) {
        }

        throw IllegalArgumentException(
            lastError?.message ?: "Unsupported keystore format or incorrect password"
        )
    }

    private fun buildFromCert(
        format: String,
        aliases: List<String>,
        primaryAlias: String,
        cert: X509Certificate,
        b64: String
    ): InspectedKeystoreInfo {
        val enc = cert.encoded
        return InspectedKeystoreInfo(
            format = format,
            aliases = aliases,
            primaryAlias = primaryAlias,
            subjectDn = cert.subjectX500Principal.name,
            issuerDn = cert.issuerX500Principal.name,
            algorithm = "${cert.sigAlgName} (${cert.publicKey.algorithm})",
            validFromMillis = cert.notBefore.time,
            validUntilMillis = cert.notAfter.time,
            sha1Fingerprint = KeystoreEngine.digestHex(enc, "SHA-1"),
            sha256Fingerprint = KeystoreEngine.digestHex(enc, "SHA-256"),
            md5Fingerprint = KeystoreEngine.digestHex(enc, "MD5"),
            base64Content = b64
        )
    }
}
