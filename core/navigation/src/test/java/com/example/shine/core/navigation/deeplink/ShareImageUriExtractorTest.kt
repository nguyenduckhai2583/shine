package com.example.shine.core.navigation.deeplink

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.emptyRequestExtras
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.deeplink.requestExtras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareImageUriExtractorTest {

    private fun createRequest(
        action: String? = Intent.ACTION_SEND,
        mimeType: String? = "image/jpeg",
        extraStreamUri: Uri? = null,
        extraStreamUris: ArrayList<Uri>? = null,
        clipUris: List<Uri> = emptyList(),
    ): DeepLinkRequest {
        val clipData = clipUris.firstOrNull()?.let { firstUri ->
            ClipData.newRawUri(null, firstUri).apply {
                clipUris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
        }
        val intent = Intent(action).apply {
            type = mimeType
            if (extraStreamUri != null) putExtra(Intent.EXTRA_STREAM, extraStreamUri)
            if (extraStreamUris != null) putParcelableArrayListExtra(Intent.EXTRA_STREAM, extraStreamUris)
            this.clipData = clipData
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
        val request = createRequest(extraStreamUri = Uri.parse(uri))

        assertEquals(listOf(uri), ShareImageUriExtractor.extractContentImageUris(request))
    }

    @Test
    fun extractContentImageUris_fallbackToClipData_andRejectsFileScheme() {
        val contentUri = "content://media/external/images/2"
        val fileUri = "file:///data/user/0/secret.png"

        assertEquals(
            listOf(contentUri),
            ShareImageUriExtractor.extractContentImageUris(
                createRequest(clipUris = listOf(Uri.parse(contentUri))),
            ),
        )
        assertEquals(
            emptyList<String>(),
            ShareImageUriExtractor.extractContentImageUris(
                createRequest(extraStreamUri = Uri.parse(fileUri)),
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
                Uri.parse(uri1),
                Uri.parse(fileUri),
                Uri.parse(uri2),
                Uri.parse(uri1),
            ),
        )

        assertEquals(listOf(uri1, uri2), ShareImageUriExtractor.extractContentImageUris(request))
    }
}
