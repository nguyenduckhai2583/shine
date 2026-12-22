package com.example.shine.feature.shortcut

import android.app.Application
import android.content.Intent
import com.example.shine.feature.shortcut.api.ShortcutConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ShortcutTrampolineActivityTest {

    @Test
    fun onCreate_forwardsAllowedShortcutActionAndDropsUnknownExtras() {
        val incoming = Intent().apply {
            putExtra(ShortcutConstants.EXTRA_SHORTCUT_ACTION, ShortcutConstants.ACTION_OPEN_PROFILE)
            putExtra("untrusted_key", "malicious_value")
        }

        val controller = Robolectric.buildActivity(ShortcutTrampolineActivity::class.java, incoming).create()
        val activity = controller.get()
        val forwarded = shadowOf(activity).nextStartedActivity

        assertEquals(
            ShortcutConstants.ACTION_OPEN_PROFILE,
            forwarded.getStringExtra(ShortcutConstants.EXTRA_SHORTCUT_ACTION),
        )
        assertFalse(forwarded.hasExtra("untrusted_key"))
        assertTrue(activity.isFinishing)
    }

    @Test
    fun onCreate_dropsDisallowedShortcutAction() {
        val incoming = Intent().apply {
            putExtra(ShortcutConstants.EXTRA_SHORTCUT_ACTION, "unexpected_action")
        }

        val controller = Robolectric.buildActivity(ShortcutTrampolineActivity::class.java, incoming).create()
        val activity = controller.get()
        val forwarded = shadowOf(activity).nextStartedActivity

        assertNull(forwarded.getStringExtra(ShortcutConstants.EXTRA_SHORTCUT_ACTION))
        assertTrue(activity.isFinishing)
    }
}
