package com.getcapacitor.community.marketingcloud

import com.google.firebase.messaging.RemoteMessage
import com.salesforce.marketingcloud.pushfeature.PushFeature
import com.salesforce.marketingcloud.pushfeature.push.PushMessageManager

/**
 * For apps that already have their own FirebaseMessagingService: forward
 * messages and tokens from it to these functions.
 */
object MarketingCloudPush {
    /** Returns true when the message belongs to Marketing Cloud. */
    @JvmStatic
    fun handleMessage(message: RemoteMessage): Boolean {
        if (!PushMessageManager.isMarketingCloudPush(message)) return false
        PushFeature.requestSdk { it.getPushMessageManager().handleMessage(message) }
        return true
    }

    @JvmStatic
    fun onNewToken(token: String) {
        PushFeature.requestSdk { it.getPushMessageManager().setPushToken(token) }
    }
}
