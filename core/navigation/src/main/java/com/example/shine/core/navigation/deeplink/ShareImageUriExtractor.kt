package com.example.shine.core.navigation.deeplink

import android.content.ClipData
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.os.BundleCompat
import androidx.navigation3.runtime.deeplink.ActionExtrasKey
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkRequest.Companion.MimeTypeExtrasKey
import androidx.navigation3.runtime.deeplink.IntentExtrasKey

object ShareImageUriExtractor {

    private const val IMAGE_MIME_PREFIX = "image/"

    fun isImageShareRequest(request: DeepLinkRequest): Boolean {
        val action = request.extras[DeepLinkRequest.ActionExtrasKey]
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return false
        val mimeType = request.extras[MimeTypeExtrasKey] ?: return false
        return mimeType.startsWith(IMAGE_MIME_PREFIX, ignoreCase = true)
    }

    fun extractContentImageUris(request: DeepLinkRequest): List<String> {
        if (!isImageShareRequest(request)) return emptyList()
        val action = request.extras[DeepLinkRequest.ActionExtrasKey] ?: return emptyList()
        val bundle = request.extras[DeepLinkRequest.IntentExtrasKey]
        val clipData = request.extras[ClipDataExtrasKey]

        val rawUris: List<Uri> = when (action) {
            Intent.ACTION_SEND -> extractSingleImageUris(bundle, clipData)
            Intent.ACTION_SEND_MULTIPLE -> extractMultipleImageUris(bundle, clipData)
            else -> emptyList()
        }

        return rawUris
            .asSequence()
            .filter { uri -> uri.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true) }
            .map { it.toString() }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()
    }

    private fun extractSingleImageUris(bundle: Bundle?, clipData: ClipData?): List<Uri> {
        val streamUri = bundle?.let {
            BundleCompat.getParcelable(it, Intent.EXTRA_STREAM, Uri::class.java)
        }
        return if (streamUri != null) {
            listOf(streamUri)
        } else {
            listOfNotNull(clipData?.extractUris()?.firstOrNull())
        }
    }

    private fun extractMultipleImageUris(bundle: Bundle?, clipData: ClipData?): List<Uri> {
        val streamUris = bundle?.let {
            BundleCompat.getParcelableArrayList(it, Intent.EXTRA_STREAM, Uri::class.java)
        }
        return if (!streamUris.isNullOrEmpty()) {
            streamUris
        } else {
            clipData?.extractUris().orEmpty()
        }
    }

    private fun ClipData.extractUris(): List<Uri> =
        (0 until itemCount).mapNotNull { index -> getItemAt(index)?.uri }
}
