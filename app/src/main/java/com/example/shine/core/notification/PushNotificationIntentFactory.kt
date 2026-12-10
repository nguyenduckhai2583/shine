package com.example.shine.core.notification

import android.content.Context
import android.content.Intent
import com.example.shine.core.fcm.FcmMessageDataDto
import com.example.shine.core.model.ConversationType
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.channel.api.ChannelIntent
import com.example.shine.feature.dm.api.DmIntent
import com.example.shine.feature.home.api.HomeIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushNotificationIntentFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deepLinkConfig: DeepLinkConfig,
) {

    fun createContentIntent(data: FcmMessageDataDto): Intent {
        val flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        val conversationId = data.conversationId
        if (conversationId.isNullOrBlank()) {
            return HomeIntent.create(context = context, flags = flags)
        }

        val messageId = data.messageId?.ifBlank { null }
        return when (data.type) {
            ConversationType.DIRECT,
            ConversationType.GROUP,
            -> DmIntent.create(
                context = context,
                host = deepLinkConfig.host,
                dmId = conversationId,
                messageId = messageId,
                flags = flags,
            )

            ConversationType.CHANNEL,
            ConversationType.THREAD,
            -> ChannelIntent.create(
                context = context,
                host = deepLinkConfig.host,
                channelId = conversationId,
                messageId = messageId,
                flags = flags,
            )
        }
    }
}
