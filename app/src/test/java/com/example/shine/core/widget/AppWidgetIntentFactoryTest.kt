package com.example.shine.core.widget

import android.app.Application
import android.content.Context
import android.content.Intent
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppWidgetIntentFactoryTest {

    private lateinit var context: Context
    private lateinit var factory: AppWidgetIntentFactory

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        factory = AppWidgetIntentFactory(
            context = context,
            deepLinkConfig = DeepLinkConfig(host = "shine.example.com"),
        )
    }

    @Test
    fun homeIntent_createsPackageScopedHomeDeepLinkIntent() {
        val intent = factory.homeIntent()

        assertNull(intent.component)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(context.packageName, intent.`package`)
        assertEquals("shine://home", intent.data.toString())
        assertEquals(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
            intent.flags,
        )
    }

    @Test
    fun channelIntent_createsPackageScopedChannelDeepLinkIntent() {
        val intent = factory.channelIntent("ch-42")

        assertNull(intent.component)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(context.packageName, intent.`package`)
        assertEquals("https://shine.example.com/chat/channels/ch-42", intent.data.toString())
        assertEquals(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
            intent.flags,
        )
    }
}
