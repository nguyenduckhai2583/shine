package com.example.shine.core.data.testdoubles

import android.content.Context
import android.net.Uri
import com.example.shine.core.data.source.local.ContentUriResolver
import com.example.shine.core.data.source.local.ResolvedFile
import okio.ByteString
import org.mockito.Mockito.mock

class FakeContentUriResolver(
    var resolvedFile: ResolvedFile = ResolvedFile("test.png", "image/png", ByteString.of(1, 2, 3, 4)),
) : ContentUriResolver(mock(Context::class.java)) {
    override suspend fun resolve(uri: Uri): ResolvedFile = resolvedFile
}
