package com.filepocket.app

import org.junit.Test

class AppUpdatePolicyTest {
    @Test fun newerSameAppAndSignerAccepted() = validateAppUpdate("app", "app", 16, 17, true)
    @Test(expected = IllegalArgumentException::class) fun otherAppRejected() = validateAppUpdate("app", "other", 16, 17, true)
    @Test(expected = IllegalArgumentException::class) fun otherSignerRejected() = validateAppUpdate("app", "app", 16, 17, false)
    @Test(expected = IllegalArgumentException::class) fun downgradeRejected() = validateAppUpdate("app", "app", 16, 15, true)
    @Test(expected = IllegalArgumentException::class) fun sameVersionRejected() = validateAppUpdate("app", "app", 16, 16, true)
    @Test fun longVersionCodeSupported() = validateAppUpdate("app", "app", Int.MAX_VALUE.toLong(), Int.MAX_VALUE.toLong() + 1, true)
}
