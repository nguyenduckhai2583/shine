package com.example.shine.core.navigation.deeplink

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.emptyRequestExtras
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.deeplink.requestExtras
import com.example.shine.core.testing.rules.MockUriRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class ShareImageUriExtractorTest {

    @get:Rule
    val mockUriRule = MockUriRule()

    @Suppress("DEPRECATION")
    private fun createRequest(
        action: String? = Intent.ACTION_SEND,
        mimeType: String? = "image/jpeg",
        extraStreamUri: Uri? = null,
        extraStreamUris: ArrayList<Uri>? = null,
        clipUris: List<Uri> = emptyList(),
    ): DeepLinkRequest {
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

        val intent = mock(Intent::class.java).apply {
            `when`(this.action).thenReturn(action)
            `when`(this.type).thenReturn(mimeType)
            `when`(this.extras).thenReturn(bundle)
            `when`(this.clipData).thenReturn(clipData)
        }

        val extras = clipData?.let { clip ->
            requestExtras { put(ClipDataExtrasKey, clip) }
        } ?: emptyRequestExtras()

        return DeepLinkRequest(intent, extras)
    }

    @Test
    fun isImageShareRequest_acceptsImageSendAndSendMultipleOnly() {
        assertTrue(ShareImageUriExtractor.isImageShareRequest(createRequest(action = Intent.ACTION_SEND, mimeType = "image/png")))
        assertTrue(ShareImageUriExtractor.isImageShareRequest(createRequest(action = Intent.ACTION_SEND_MULTIPLE, mimeType = "image/*")))
        assertFalse(ShareImageUriExtractor.isImageShareRequest(createRequest(action = Intent.ACTION_VIEW, mimeType = "image/jpeg")))
        assertFalse(ShareImageUriExtractor.isImageShareRequest(createRequest(action = Intent.ACTION_SEND, mimeType = "text/plain")))
        assertFalse(ShareImageUriExtractor.isImageShareRequest(createRequest(action = Intent.ACTION_SEND, mimeType = null)))
    }

    @Test
    fun extractContentImageUris_singleExtraStream_returnsContentUri() {
        val uri = "content://media/external/images/1"
        val request = createRequest(extraStreamUri = mockUriRule.createMockUri(uri))

        assertEquals(listOf(uri), ShareImageUriExtractor.extractContentImageUris(request))
    }

    @Test
    fun extractContentImageUris_fallbackToClipData_andRejectsFileScheme() {
        val contentUri = "content://media/external/images/2"
        val fileUri = "file:///data/user/0/secret.png"

        assertEquals(
            listOf(contentUri),
            ShareImageUriExtractor.extractContentImageUris(
                createRequest(clipUris = listOf(mockUriRule.createMockUri(contentUri))),
            ),
        )
        assertEquals(
            emptyList<String>(),
            ShareImageUriExtractor.extractContentImageUris(
                createRequest(extraStreamUri = mockUriRule.createMockUri(fileUri)),
            ),
        )
    }

    @Test
    fun extractContentImageUris_multipleExtraStream_deduplicatesAndFiltersNonContent() {
        val uri1 = "content://media/external/images/1"
        val uri2 = "content://media/external/images/2"
        val fileUri = "file:///tmp/secret.jpg"
        val request = createRequest(
            action = Intent.ACTION_SEND_MULTIPLE,
            mimeType = "image/*",
            extraStreamUris = arrayListOf(
                mockUriRule.createMockUri(uri1),
                mockUriRule.createMockUri(fileUri),
                mockUriRule.createMockUri(uri2),
                mockUriRule.createMockUri(uri1),
            ),
        )

        assertEquals(listOf(uri1, uri2), ShareImageUriExtractor.extractContentImageUris(request))
    }
}
