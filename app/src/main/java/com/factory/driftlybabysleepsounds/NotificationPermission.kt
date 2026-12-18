package com.factory.driftlybabysleepsounds

/** API level that introduced the POST_NOTIFICATIONS runtime permission (Android 13). */
internal const val NOTIFICATION_PERMISSION_MIN_SDK = 33

/**
 * Whether to show the notification permission dialog now. It is shown at most once, the first
 * time sound starts, and only on Android 13+ when the permission isn't already granted.
 */
internal fun shouldRequestNotificationPermission(
    sdkInt: Int,
    isGranted: Boolean,
    alreadyAsked: Boolean
): Boolean = sdkInt >= NOTIFICATION_PERMISSION_MIN_SDK && !isGranted && !alreadyAsked
