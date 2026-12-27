package com.example

import com.example.data.cloud.GlobalAppConfigDoc
import com.example.ui.admin.AdminQuantumCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminQuantumCryptoTest {

    @Test
    fun rolloutBucket_isDeterministicAndBounded() {
        val b1 = AdminQuantumCrypto.rolloutBucket("live_sky", "user_abc_123")
        val b2 = AdminQuantumCrypto.rolloutBucket("live_sky", "user_abc_123")
        assertEquals(b1, b2)
        assertTrue(b1 in 0..99)
        assertFalse(AdminQuantumCrypto.isEnabledForUser("live_sky", "user_abc_123", 0))
        assertTrue(AdminQuantumCrypto.isEnabledForUser("live_sky", "user_abc_123", 100))
    }

    @Test
    fun configDriftSeal_detectsSingleFieldMutationAndMatchesIdenticalState() {
        val base = GlobalAppConfigDoc(maintenanceMode = false, featureAdsEnabled = true)
        val mutated = base.copy(maintenanceMode = true, featureAdsEnabled = false)

        val baseMap = AdminQuantumCrypto.canonicalConfigMap(base, mapOf("live_sky" to 100), 0)
        val sameMap = AdminQuantumCrypto.canonicalConfigMap(base, mapOf("live_sky" to 100), 0)
        val mutatedMap = AdminQuantumCrypto.canonicalConfigMap(mutated, mapOf("live_sky" to 50), 0)

        assertEquals(
            AdminQuantumCrypto.fingerprintConfig(baseMap),
            AdminQuantumCrypto.fingerprintConfig(sameMap)
        )
        assertNotEquals(
            AdminQuantumCrypto.fingerprintConfig(baseMap),
            AdminQuantumCrypto.fingerprintConfig(mutatedMap)
        )

        val diff = AdminQuantumCrypto.computeDriftDiff(baseMap, mutatedMap)
        assertEquals(3, diff.size)
        assertTrue(diff.any { it.first == "maintenanceMode" && it.second == "false" && it.third == "true" })
        assertTrue(diff.any { it.first == "featureAds" && it.second == "true" && it.third == "false" })
        assertTrue(diff.any { it.first == "canary_live_sky" && it.second == "100" && it.third == "50" })
    }
}
