package com.noor.quran.core.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlPolicyTest {
    private val policy = UrlPolicy(cleartextHosts = setOf("10.0.2.2"))

    @Test fun allowsHttps() = assertTrue(policy.isAllowed("https://learnquranwithai.org/quran/arabic/1.json"))

    @Test fun refusesPlainHttp() = assertFalse(policy.isAllowed("http://learnquranwithai.org/quran/arabic/1.json"))

    @Test fun allowsListedDebugHost() = assertTrue(policy.isAllowed("http://10.0.2.2:3000/quran/arabic/1.json"))

    @Test fun refusesOtherSchemesAndGarbage() {
        assertFalse(policy.isAllowed("file:///etc/passwd"))
        assertFalse(policy.isAllowed("javascript:alert(1)"))
        assertFalse(policy.isAllowed("not a url"))
    }
}
