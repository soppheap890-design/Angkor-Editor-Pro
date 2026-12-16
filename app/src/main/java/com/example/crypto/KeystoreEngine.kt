package com.example.crypto

import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class KeystoreAlgorithm(
    val label: String,
    val keyAlgorithm: String,
    val keySize: Int,
    val sigAlg: String,
    val sigOid: String,
    val includeNullParam: Boolean
) {
    RSA_2048("RSA 2048", "RSA", 2048, "SHA256withRSA", "1.2.840.113549.1.1.11", true),
    RSA_4096("RSA 4096", "RSA", 4096, "SHA256withRSA", "1.2.840.113549.1.1.11", true),
    EC_P256("EC P-256", "EC", 256, "SHA256withECDSA", "1.2.840.10045.4.3.2", false)
}

data class KeystoreRequest(
    val alias: String,
    val storePassword: String,
    val keyPassword: String,
    val algorithm: KeystoreAlgorithm,
    val validityYears: Int,
    val commonName: String,
    val orgUnit: String,
    val organization: String,
    val locality: String,
    val state: String,
    val countryCode: String
)

data class GeneratedKeystoreResult(
    val alias: String,
    val algorithmLabel: String,
    val subjectDn: String,
    val validFromMillis: Long,
    val validUntilMillis: Long,
    val sha1Fingerprint: String,
    val sha256Fingerprint: String,
    val md5Fingerprint: String,
    val keystoreBytes: ByteArray,
    val keystoreBase64: String,
    val certificatePem: String
)

object KeystoreEngine {

    private val random = SecureRandom()

    fun generateKeystore(request: KeystoreRequest): GeneratedKeystoreResult {
        val cleanAlias = request.alias.trim().ifBlank { "upload" }
        require(request.storePassword.length >= 6) {
            "Keystore password must be at least 6 characters"
        }
        val cleanKeyPassword = request.keyPassword.ifBlank { request.storePassword }
        require(cleanKeyPassword.length >= 6) {
            "Key password must be at least 6 characters"
        }

        val keyPair = generateKeyPair(request.algorithm)

        val now = Date()
        val cal = Calendar.getInstance().apply {
            time = now
            add(Calendar.YEAR, request.validityYears.coerceIn(1, 50))
        }
        val expiry = cal.time

        val rdns = buildList {
            request.commonName.trim().takeIf { it.isNotEmpty() }?.let {
                add(DerEncoder.rdn("2.5.4.3", it))
            }
            request.orgUnit.trim().takeIf { it.isNotEmpty() }?.let {
                add(DerEncoder.rdn("2.5.4.11", it))
            }
            request.organization.trim().takeIf { it.isNotEmpty() }?.let {
                add(DerEncoder.rdn("2.5.4.10", it))
            }
            request.locality.trim().takeIf { it.isNotEmpty() }?.let {
                add(DerEncoder.rdn("2.5.4.7", it))
            }
            request.state.trim().takeIf { it.isNotEmpty() }?.let {
                add(DerEncoder.rdn("2.5.4.8", it))
            }
            request.countryCode.trim().uppercase(Locale.US).take(2).takeIf { it.length == 2 }?.let {
                add(DerEncoder.rdn("2.5.4.6", it, isCountry = true))
            }
        }.ifEmpty {
            listOf(DerEncoder.rdn("2.5.4.3", "Key Builder Release"))
        }

        val nameSequence = DerEncoder.sequence(*rdns.toTypedArray())
        val sigAlgId = DerEncoder.algorithmIdentifier(
            request.algorithm.sigOid,
            request.algorithm.includeNullParam
        )

        val serialBytes = ByteArray(8)
        random.nextBytes(serialBytes)
        serialBytes[0] = (serialBytes[0].toInt() and 0x7F).toByte()
        if (serialBytes.all { it == 0.toByte() }) {
            serialBytes[7] = 1
        }
        val serial = BigInteger(1, serialBytes)

        val tbsCert = DerEncoder.sequence(
            DerEncoder.explicitContext0(DerEncoder.integer(2L)), // X.509 v3
            DerEncoder.integer(serial),
            sigAlgId,
            nameSequence, // Issuer
            DerEncoder.sequence(DerEncoder.time(now), DerEncoder.time(expiry)),
            nameSequence, // Subject
            keyPair.public.encoded // SubjectPublicKeyInfo (already valid DER)
        )

        val signer = Signature.getInstance(request.algorithm.sigAlg)
        signer.initSign(keyPair.private, random)
        signer.update(tbsCert)
        val signatureBytes = signer.sign()

        val fullCertDer = DerEncoder.sequence(
            tbsCert,
            sigAlgId,
            DerEncoder.bitString(signatureBytes)
        )

        val certFactory = CertificateFactory.getInstance("X.509")
        val x509Cert = certFactory.generateCertificate(
            ByteArrayInputStream(fullCertDer)
        ) as X509Certificate

        val keyStore = KeyStore.getInstance("PKCS12")
        val storeChars = request.storePassword.toCharArray()
        val keyChars = cleanKeyPassword.toCharArray()
        keyStore.load(null, storeChars)
        keyStore.setKeyEntry(cleanAlias, keyPair.private, keyChars, arrayOf(x509Cert))

        val outStream = ByteArrayOutputStream()
        keyStore.store(outStream, storeChars)
        val ksBytes = outStream.toByteArray()

        val encodedCert = x509Cert.encoded
        val sha1 = digestHex(encodedCert, "SHA-1")
        val sha256 = digestHex(encodedCert, "SHA-256")
        val md5 = digestHex(encodedCert, "MD5")
        val ksBase64 = Base64.encodeToString(ksBytes, Base64.NO_WRAP)
        val certPem = wrapPem("CERTIFICATE", encodedCert)

        return GeneratedKeystoreResult(
            alias = cleanAlias,
            algorithmLabel = request.algorithm.label,
            subjectDn = x509Cert.subjectX500Principal.name,
            validFromMillis = x509Cert.notBefore.time,
            validUntilMillis = x509Cert.notAfter.time,
            sha1Fingerprint = sha1,
            sha256Fingerprint = sha256,
            md5Fingerprint = md5,
            keystoreBytes = ksBytes,
            keystoreBase64 = ksBase64,
            certificatePem = certPem
        )
    }

    private fun generateKeyPair(algorithm: KeystoreAlgorithm): KeyPair {
        val kpg = KeyPairGenerator.getInstance(algorithm.keyAlgorithm)
        if (algorithm == KeystoreAlgorithm.EC_P256) {
            kpg.initialize(ECGenParameterSpec("secp256r1"), random)
        } else {
            kpg.initialize(algorithm.keySize, random)
        }
        return kpg.generateKeyPair()
    }

    fun digestHex(data: ByteArray, algorithm: String): String {
        val md = MessageDigest.getInstance(algorithm)
        val digest = md.digest(data)
        return digest.joinToString(":") { String.format(Locale.US, "%02X", it.toInt() and 0xFF) }
    }

    fun wrapPem(label: String, der: ByteArray): String {
        val b64 = Base64.encodeToString(der, Base64.NO_WRAP)
        val chunked = b64.chunked(64).joinToString("\n")
        return "-----BEGIN $label-----\n$chunked\n-----END $label-----"
    }
}
