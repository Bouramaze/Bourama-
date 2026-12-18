package com.example

import com.example.data.repository.SecurityHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BenkanCoreTest {

    @Test
    fun adminDecoder_acceptsOwnerCode_andRejectsInvalidCodes() {
        assertTrue(SecurityHelper.verifyAdminDecoder("TIMIDE2026#"))
        assertTrue(SecurityHelper.verifyAdminDecoder("  TIMIDE2026# "))
        assertFalse(SecurityHelper.verifyAdminDecoder("timide2026#"))
        assertFalse(SecurityHelper.verifyAdminDecoder("WRONG2026#"))
        assertFalse(SecurityHelper.verifyAdminDecoder(""))
    }

    @Test
    fun auditLogHashChain_isDeterministicAndDetectsTampering() {
        val h1 = SecurityHelper.computeAuditHash(
            previousHash = SecurityHelper.GENESIS_HASH,
            actorId = "OWNER_ADMIN",
            actionType = "SELLER_APPROVED",
            targetType = "SELLER_APP",
            targetId = "app_1",
            timestamp = 1700000000000L,
            details = "Validation boutique Bamako"
        )
        val h1Repeat = SecurityHelper.computeAuditHash(
            previousHash = SecurityHelper.GENESIS_HASH,
            actorId = "OWNER_ADMIN",
            actionType = "SELLER_APPROVED",
            targetType = "SELLER_APP",
            targetId = "app_1",
            timestamp = 1700000000000L,
            details = "Validation boutique Bamako"
        )
        val hTampered = SecurityHelper.computeAuditHash(
            previousHash = SecurityHelper.GENESIS_HASH,
            actorId = "OWNER_ADMIN",
            actionType = "SELLER_APPROVED",
            targetType = "SELLER_APP",
            targetId = "app_1",
            timestamp = 1700000000000L,
            details = "Validation boutique modifiée"
        )

        assertEquals(64, h1.length)
        assertEquals(h1, h1Repeat)
        assertNotEquals(h1, hTampered)
    }
}
