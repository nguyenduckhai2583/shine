package com.example.shine.feature.share.navigation

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.pm.ShortcutManagerCompat
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.testing.rules.MockUriRule
import com.example.shine.feature.share.api.ShareNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class ShareIntentMatcherTest {

    @get:Rule
    val mockUriRule = MockUriRule()

    private val handler = AppDeepLinkHandler(
        matchers = setOf(ShareIntentMatcher()),
    )

    @Suppress("DEPRECATION")
    private fun createSendIntent(
        action: String? = Intent.ACTION_SEND,
        mimeType: String? = "image/jpeg",
        extraStreamUri: Uri? = null,
        extraStreamUris: ArrayList<Uri>? = null,
        clipUris: List<Uri> = emptyList(),
    ): Intent {
        val bundle = if (extraStreamUri != null || extraStreamUris != null) {
            mock(Bundle::class.java).apply {
                `when`(getParcelable<Uri>(Intent.EXTRA_STREAM)).thenReturn(extraStreamUri)
                `when`(getParcelableArrayList<Uri>(Intent.EXTRA_STREAM)).thenReturn(extraStreamUris)
            }
        } else {
            null
        }

        val clipData = if (clipUris.isNotEmpty()) {
            val items = clipUris.map { uri ->
                mock(ClipData.Item::class.java).apply {
                    `when`(this.uri).thenReturn(uri)
                }
            }
            mock(ClipData::class.java).apply {
                `when`(itemCount).thenReturn(items.size)
                items.forEachIndexed { index, item ->
                    `when`(getItemAt(index)).thenReturn(item)
                }
            }
        } else {
            null
        }

        return mock(Intent::class.java).apply {
            `when`(this.action).thenReturn(action)
            `when`(this.type).thenReturn(mimeType)
            `when`(this.extras).thenReturn(bundle)
            `when`(this.clipData).thenReturn(clipData)
        }
    }

    @Test
    fun singleImageViaExtraStream_whenMatched_returnsPushShareKey() {
        val uriString = "content://media/external/images/media/101"
        val intent = createSendIntent(
            action = Intent.ACTION_SEND,
            mimeType = "image/jpeg",
            extraStreamUri = mockUriRule.createMockUri(uriString),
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
            clipUris = listOf(mockUriRule.createMockUri(uriString)),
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
                mockUriRule.createMockUri(uri1),
                mockUriRule.createMockUri(uri2),
                mockUriRule.createMockUri(uri1),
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
                mockUriRule.createMockUri(uri1),
                mockUriRule.createMockUri(uri2),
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
        val uri = mockUriRule.createMockUri("content://media/external/file/1")

        assertNull(handler.handleIntent(createSendIntent(mimeType = "text/plain", extraStreamUri = uri)))
        assertNull(handler.handleIntent(createSendIntent(mimeType = "application/pdf", extraStreamUri = uri)))
        assertNull(handler.handleIntent(createSendIntent(mimeType = null, extraStreamUri = uri)))
    }

    @Test
    fun directShareShortcutIdPresent_whenMatched_returnsNull() {
        val uri = mockUriRule.createMockUri("content://media/external/images/1")
        val bundle = mock(Bundle::class.java).apply {
            `when`(getParcelable<Uri>(Intent.EXTRA_STREAM)).thenReturn(uri)
            `when`(getString(ShortcutManagerCompat.EXTRA_SHORTCUT_ID)).thenReturn("share_channel_c1")
        }
        val intent = mock(Intent::class.java).apply {
            `when`(action).thenReturn(Intent.ACTION_SEND)
            `when`(type).thenReturn("image/jpeg")
            `when`(extras).thenReturn(bundle)
        }

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun fileSchemeUri_whenMatched_isRejected() {
        val fileUri = mockUriRule.createMockUri("file:///data/user/0/com.example.shine/secret.png")
        val intent = createSendIntent(
            action = Intent.ACTION_SEND,
            mimeType = "image/png",
            extraStreamUri = fileUri,
        )

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun unsupportedActionOrEmptyStream_whenMatched_returnsNull() {
        val contentUri = mockUriRule.createMockUri("content://media/external/images/1")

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
