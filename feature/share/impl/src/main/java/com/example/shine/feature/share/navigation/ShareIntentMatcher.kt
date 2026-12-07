package com.example.shine.feature.share.navigation

import android.content.ClipData
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.os.BundleCompat
import androidx.navigation3.runtime.deeplink.ActionExtrasKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkRequest.Companion.MimeTypeExtrasKey
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import com.example.shine.core.navigation.deeplink.ClipDataExtrasKey
import com.example.shine.feature.share.ShareConstants
import com.example.shine.feature.share.api.ShareNavKey

internal class ShareIntentMatcher :
    DeepLinkMatcher<ShareNavKey, DeepLinkMatcher.MatchResult<ShareNavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<ShareNavKey>? {
        val mimeType = request.extras[MimeTypeExtrasKey] ?: return null
        if (!mimeType.startsWith(ShareConstants.IMAGE_MIME_PREFIX, ignoreCase = true)) return null

        val action = request.extras[DeepLinkRequest.ActionExtrasKey]
        val bundle: Bundle? = request.extras[DeepLinkRequest.IntentExtrasKey]
        val clipData: ClipData? = request.extras[ClipDataExtrasKey]

        val rawUris: List<Uri> = when (action) {
            Intent.ACTION_SEND -> extractSingleImageUris(bundle, clipData)
            Intent.ACTION_SEND_MULTIPLE -> extractMultipleImageUris(bundle, clipData)
            else -> return null
        }

        val validUris = rawUris
            .filter { uri -> uri.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true) }
            .map { it.toString() }
            .filter { it.isNotBlank() }
            .distinct()

        if (validUris.isEmpty()) return null

        return MatchResult(ShareNavKey(imageUris = validUris))
    }

    private fun extractSingleImageUris(bundle: Bundle?, clipData: ClipData?): List<Uri> {
        val streamUri = bundle?.let { BundleCompat.getParcelable(it, Intent.EXTRA_STREAM, Uri::class.java) }
        if (streamUri != null) return listOf(streamUri)
        val clipUri = clipData?.extractUris()?.firstOrNull()
        return listOfNotNull(clipUri)
    }

    private fun extractMultipleImageUris(bundle: Bundle?, clipData: ClipData?): List<Uri> {
        val streamUris = bundle?.let {
            BundleCompat.getParcelableArrayList(it, Intent.EXTRA_STREAM, Uri::class.java)
        }
        if (!streamUris.isNullOrEmpty()) return streamUris
        return clipData?.extractUris().orEmpty()
    }

    private fun ClipData.extractUris(): List<Uri> =
        (0 until itemCount).mapNotNull { index -> getItemAt(index)?.uri }
}
