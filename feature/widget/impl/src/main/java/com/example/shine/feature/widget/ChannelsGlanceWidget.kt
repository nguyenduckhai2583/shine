package com.example.shine.feature.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.shine.core.model.Channel
import com.example.shine.core.model.isSignedIn
import com.example.shine.feature.channel.api.ChannelIntent
import com.example.shine.feature.home.api.HomeIntent
import com.example.shine.feature.widget.utils.WidgetConstants
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

class ChannelsGlanceWidget : GlanceAppWidget() {

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ChannelsWidgetEntryPoint::class.java,
        )

        val sessionManager = entryPoint.sessionManager()
        val channelRepository = entryPoint.channelRepository()
        val deepLinkHost = entryPoint.deepLinkConfig().host

        val (initialSession, initialChannels) = withContext(Dispatchers.IO) {
            val session = sessionManager.getSession()
            val workspaceId = session?.workspaceId
            val channels = if ((session.isSignedIn) && (workspaceId != null)) {
                channelRepository.getRecentChannels(workspaceId = workspaceId, limit = WidgetConstants.MAX_WIDGET_CHANNELS)
            } else {
                emptyList()
            }
            session to channels
        }

        val channelsFlow = sessionManager.workspaceId
            .flatMapLatest { workspaceId ->
                if (workspaceId != null) {
                    channelRepository.getChannelsFlow(workspaceId = workspaceId, limit = WidgetConstants.MAX_WIDGET_CHANNELS)
                } else {
                    flowOf(emptyList())
                }
            }

        provideContent {
            val session by sessionManager.session.collectAsState(initial = initialSession)
            val channels by channelsFlow.collectAsState(initial = initialChannels)
            val isSignedIn = session.isSignedIn

            GlanceTheme {
                WidgetRoot(
                    context = context,
                    deepLinkHost = deepLinkHost,
                    isSignedIn = isSignedIn,
                    channels = if (isSignedIn) channels else emptyList(),
                )
            }
        }
    }

    @Composable
    private fun WidgetRoot(
        context: Context,
        deepLinkHost: String,
        isSignedIn: Boolean,
        channels: List<Channel>,
    ) {
        if (!isSignedIn) {
            UnauthenticatedContent(context = context)
        } else {
            ChannelsListContent(
                context = context,
                deepLinkHost = deepLinkHost,
                channels = channels,
            )
        }
    }

    @Composable
    private fun UnauthenticatedContent(context: Context) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(16.dp)
                .padding(16.dp)
                .clickable(actionStartActivity(HomeIntent.create(context))),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = context.getString(R.string.widget_welcome_shine),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = context.getString(R.string.widget_tap_to_sign_in),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp,
                    ),
                )
            }
        }
    }

    @Composable
    private fun ChannelsListContent(
        context: Context,
        deepLinkHost: String,
        channels: List<Channel>,
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(16.dp)
                .padding(12.dp),
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Channels",
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(HomeIntent.create(context))),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = "↻",
                    modifier = GlanceModifier
                        .clickable(actionRunCallback<RefreshChannelsActionCallback>())
                        .padding(horizontal = 4.dp),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            if (channels.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .clickable(actionStartActivity(HomeIntent.create(context))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = context.getString(R.string.widget_no_channels),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp,
                        ),
                    )
                }
            } else {
                Column(
                    modifier = GlanceModifier.fillMaxWidth(),
                ) {
                    channels.forEach { channel ->
                        ChannelItemRow(
                            context = context,
                            deepLinkHost = deepLinkHost,
                            channel = channel,
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                    }
                }
            }
        }
    }

    @Composable
    private fun ChannelItemRow(
        context: Context,
        deepLinkHost: String,
        channel: Channel,
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.surfaceVariant)
                .cornerRadius(8.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .clickable(
                    actionStartActivity(
                        ChannelIntent.create(
                            context = context,
                            host = deepLinkHost,
                            channelId = channel.id,
                        ),
                    ),
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (channel.isPrivate) "🔒" else "#",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = channel.name,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }

}
