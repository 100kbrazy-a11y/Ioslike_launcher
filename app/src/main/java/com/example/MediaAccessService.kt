package com.example

import android.service.notification.NotificationListenerService

/**
 * Empty on purpose. Android only lets an app see which media is playing (for the Now Playing widget) if it is an enabled
 * "notification listener"; this service is what the user switches on under Notification access. It reads nothing itself.
 */
class MediaAccessService : NotificationListenerService()
