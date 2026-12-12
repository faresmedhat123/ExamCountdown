package com.examcountdown.app.data

import org.junit.Assert.*
import org.junit.Test

class AuthStorageRulesTest {
    @Test fun firstAccountKeepsLegacyPrimaryStorage() {
        assertEquals("primary", AuthStorageRules.storageKey("First@Example.com", true))
    }
    @Test fun otherAccountsHaveStableIsolatedKeys() {
        val first = AuthStorageRules.storageKey("User@example.com", false)
        assertEquals(first, AuthStorageRules.storageKey(" user@EXAMPLE.com ", false))
        assertNotEquals(first, AuthStorageRules.storageKey("other@example.com", false))
        assertNotEquals("primary", first)
    }
}
