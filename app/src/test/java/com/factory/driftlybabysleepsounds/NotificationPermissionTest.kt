package com.factory.driftlybabysleepsounds

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionTest {

    @Test
    fun requestsOnAndroid13WhenNotGrantedAndNotAsked() {
        assertTrue(shouldRequestNotificationPermission(33, isGranted = false, alreadyAsked = false))
        assertTrue(shouldRequestNotificationPermission(35, isGranted = false, alreadyAsked = false))
    }

    @Test
    fun skipsBelowAndroid13() {
        assertFalse(shouldRequestNotificationPermission(32, isGranted = false, alreadyAsked = false))
    }

    @Test
    fun skipsWhenAlreadyGranted() {
        assertFalse(shouldRequestNotificationPermission(33, isGranted = true, alreadyAsked = false))
    }

    @Test
    fun skipsWhenAlreadyAskedEvenIfDenied() {
        assertFalse(shouldRequestNotificationPermission(33, isGranted = false, alreadyAsked = true))
    }
}
