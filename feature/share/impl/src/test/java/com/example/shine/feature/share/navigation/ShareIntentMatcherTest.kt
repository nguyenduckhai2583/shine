package com.example.shine.feature.share.navigation

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutManagerCompat
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.feature.share.api.ShareNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareIntentMatcherTest {

    private val handler = AppDeepLinkHandler(
        matchers = setOf(ShareIntentMatcher()),
    )

    private fun createSendIntent(
        action: String? = Intent.ACTION_SEND,
        mimeType: String? = "image/jpeg",
        extraStreamUri: Uri? = null,
        extraStreamUris: ArrayList<Uri>? = null,
        clipUris: List<Uri> = emptyList(),
    ): Intent = Intent(action).apply {
        type = mimeType
        if (extraStreamUri != null) putExtra(Intent.EXTRA_STREAM, extraStreamUri)
        if (extraStreamUris != null) putParcelableArrayListExtra(Intent.EXTRA_STREAM, extraStreamUris)
        clipUris.firstOrNull()?.let { firstUri ->
            clipData = ClipData.newRawUri(null, firstUri).apply {
                clipUris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
        }
    }

    @Test
    fun singleImageViaExtraStream_whenMatched_returnsPushShareKey() {
        val uriString = "content://media/external/images/media/101"
        val intent = createSendIntent(
            action = Intent.ACTION_SEND,
            mimeType = "image/jpeg",
            extraStreamUri = Uri.parse(uriString),
        )

        val result = handler.handleIntent(intent)

        assertEquals(
            DeepLinkResult.Push(listOf(ShareNavKey(listOf(uriString)))),
            result,
        )
    }

    @Test
    fun singleImageViaClipData_whenMatched_returnsFirstUri() {
        val uriString = "content://com.google.android.apps.photos.contentprovider/1/image.png"
        val intent = createSendIntent(
            action = Intent.ACTION_SEND,
            mimeType = "image/png",
            extraStreamUri = null,
            clipUris = listOf(Uri.parse(uriString)),
        )

        val result = handler.handleIntent(intent)

        assertEquals(
            DeepLinkResult.Push(listOf(ShareNavKey(listOf(uriString)))),
            result,
        )
    }

    @Test
    fun multipleImagesViaExtraStream_whenMatched_deduplicatesAndPreservesOrder() {
        val uri1 = "content://media/external/images/1"
        val uri2 = "content://media/external/images/2"
        val intent = createSendIntent(
            action = Intent.ACTION_SEND_MULTIPLE,
            mimeType = "image/*",
            extraStreamUris = arrayListOf(
                Uri.parse(uri1),
                Uri.parse(uri2),
                Uri.parse(uri1),
            ),
        )

        val result = handler.handleIntent(intent)

        assertEquals(
            DeepLinkResult.Push(listOf(ShareNavKey(listOf(uri1, uri2)))),
            result,
        )
    }

    @Test
    fun multipleImagesViaClipData_whenMatched_extractsAllContentUris() {
        val uri1 = "content://media/external/images/10"
        val uri2 = "content://media/external/images/11"
        val intent = createSendIntent(
            action = Intent.ACTION_SEND_MULTIPLE,
            mimeType = "image/webp",
            extraStreamUris = null,
            clipUris = listOf(
                Uri.parse(uri1),
                Uri.parse(uri2),
            ),
        )

        val result = handler.handleIntent(intent)

        assertEquals(
            DeepLinkResult.Push(listOf(ShareNavKey(listOf(uri1, uri2)))),
            result,
        )
    }

    @Test
    fun nonImageOrNullMimeType_whenMatched_returnsNull() {
        val uri = Uri.parse("content://media/external/file/1")

        assertNull(handler.handleIntent(createSendIntent(mimeType = "text/plain", extraStreamUri = uri)))
        assertNull(handler.handleIntent(createSendIntent(mimeType = "application/pdf", extraStreamUri = uri)))
        assertNull(handler.handleIntent(createSendIntent(mimeType = null, extraStreamUri = uri)))
    }

    @Test
    fun directShareShortcutIdPresent_whenMatched_returnsNull() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, Uri.parse("content://media/external/images/1"))
            putExtra(ShortcutManagerCompat.EXTRA_SHORTCUT_ID, "share_channel_c1")
        }

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun fileSchemeUri_whenMatched_isRejected() {
        val intent = createSendIntent(
            action = Intent.ACTION_SEND,
            mimeType = "image/png",
            extraStreamUri = Uri.parse("file:///data/user/0/com.example.shine/secret.png"),
        )

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun unsupportedActionOrEmptyStream_whenMatched_returnsNull() {
        val contentUri = Uri.parse("content://media/external/images/1")

        assertNull(handler.handleIntent(createSendIntent(action = Intent.ACTION_VIEW, extraStreamUri = contentUri)))
        assertNull(handler.handleIntent(createSendIntent(action = Intent.ACTION_SEND, extraStreamUri = null)))
        assertNull(
            handler.handleIntent(
                createSendIntent(
                    action = Intent.ACTION_SEND_MULTIPLE,
                    extraStreamUris = arrayListOf(),
                ),
            ),
        )
    }
}
