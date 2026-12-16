package com.example

import com.example.crypto.DerEncoder
import com.example.crypto.KeystoreAlgorithm
import com.example.crypto.KeystoreEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.util.Calendar
import java.util.Date

class KeyBuilderCryptoUnitTest {

    @Test
    fun derEncoder_buildsValidRsaAndEcX509CertificatesInPkcs12() {
        for (alg in listOf(KeystoreAlgorithm.RSA_2048, KeystoreAlgorithm.EC_P256)) {
            val kpg = KeyPairGenerator.getInstance(alg.keyAlgorithm)
            if (alg == KeystoreAlgorithm.EC_P256) {
                kpg.initialize(ECGenParameterSpec("secp256r1"))
            } else {
                kpg.initialize(alg.keySize)
            }
            val kp = kpg.generateKeyPair()

            val now = Date()
            val expiry = Calendar.getInstance().apply {
                time = now
                add(Calendar.YEAR, 30) // Tests GeneralizedTime (>= 2050)
            }.time

            val dn = DerEncoder.sequence(
                DerEncoder.rdn("2.5.4.3", "Key Builder Test"),
                DerEncoder.rdn("2.5.4.10", "Key Builder Studio"),
                DerEncoder.rdn("2.5.4.6", "US", isCountry = true)
            )
            val sigAlgId = DerEncoder.algorithmIdentifier(alg.sigOid, alg.includeNullParam)
            val tbsCert = DerEncoder.sequence(
                DerEncoder.explicitContext0(DerEncoder.integer(2L)),
                DerEncoder.integer(BigInteger.valueOf(123456789L)),
                sigAlgId,
                dn,
                DerEncoder.sequence(DerEncoder.time(now), DerEncoder.time(expiry)),
                dn,
                kp.public.encoded
            )

            val sig = Signature.getInstance(alg.sigAlg).apply {
                initSign(kp.private)
                update(tbsCert)
            }.sign()

            val certDer = DerEncoder.sequence(tbsCert, sigAlgId, DerEncoder.bitString(sig))
            val cert = CertificateFactory.getInstance("X.509")
                .generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate

            cert.verify(kp.public)
            assertEquals(3, cert.version)
            assertTrue(cert.subjectX500Principal.name.contains("Key Builder Test"))

            val ks = KeyStore.getInstance("PKCS12").apply {
                load(null, "testpass123".toCharArray())
                setKeyEntry("upload", kp.private, "testpass123".toCharArray(), arrayOf(cert))
            }
            val out = ByteArrayOutputStream()
            ks.store(out, "testpass123".toCharArray())

            val reloaded = KeyStore.getInstance("PKCS12").apply {
                load(ByteArrayInputStream(out.toByteArray()), "testpass123".toCharArray())
            }
            val reloadedCert = reloaded.getCertificate("upload") as? X509Certificate
            assertNotNull(reloadedCert)

            val sha256 = KeystoreEngine.digestHex(reloadedCert!!.encoded, "SHA-256")
            val sha1 = KeystoreEngine.digestHex(reloadedCert.encoded, "SHA-1")
            assertEquals(95, sha256.length) // 32 bytes * 2 hex + 31 colons
            assertEquals(59, sha1.length)   // 20 bytes * 2 hex + 19 colons
        }
    }
}
