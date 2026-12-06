package com.example.shine.core.testing.rules

import android.content.Intent
import android.net.Uri
import org.junit.rules.ExternalResource
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.nullable
import org.mockito.MockedStatic
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`

/**
 * JUnit rule that mocks Android's [Uri.parse], [Uri.encode], and [Uri.decode] for pure JVM unit tests.
 */
class MockUriRule : ExternalResource() {

    private var mockedUri: MockedStatic<Uri>? = null

    override fun before() {
        val staticMock = mockStatic(Uri::class.java)
        staticMock.`when`<Uri> { Uri.parse(anyString()) }.thenAnswer { invocation ->
            createMockUri(invocation.getArgument(0))
        }
        staticMock.`when`<String> { Uri.decode(anyString()) }.thenAnswer { invocation ->
            invocation.getArgument(0)
        }
        staticMock.`when`<String> { Uri.encode(anyString()) }.thenAnswer { invocation ->
            invocation.getArgument(0)
        }
        staticMock.`when`<String> { Uri.encode(anyString(), nullable(String::class.java)) }.thenAnswer { invocation ->
            invocation.getArgument(0)
        }
        mockedUri = staticMock
    }

    override fun after() {
        mockedUri?.close()
        mockedUri = null
    }

    fun createViewIntent(url: String?): Intent {
        val intent = mock(Intent::class.java)
        `when`(intent.action).thenReturn(Intent.ACTION_VIEW)
        if (url != null) {
            val uri = createMockUri(url)
            `when`(intent.data).thenReturn(uri)
        }
        return intent
    }

    fun createMockUri(url: String): Uri {
        val uriMock = mock(Uri::class.java)
        `when`(uriMock.toString()).thenReturn(url)

        val uriRegex = Regex("^(([^:/?#]+):)?(//([^/?#]*))?([^?#]*)(\\?([^#]*))?(#(.*))?")
        val match = uriRegex.matchEntire(url)
        val scheme = match?.groups?.get(2)?.value
        val authority = match?.groups?.get(4)?.value
        val host = authority?.substringBefore(':')
        val path = match?.groups?.get(5)?.value
        val query = match?.groups?.get(7)?.value
        val fragment = match?.groups?.get(9)?.value
        val segments = path?.split('/')?.filter { it.isNotEmpty() } ?: emptyList()

        `when`(uriMock.scheme).thenReturn(scheme)
        `when`(uriMock.authority).thenReturn(authority)
        `when`(uriMock.host).thenReturn(host)
        `when`(uriMock.path).thenReturn(path)
        `when`(uriMock.pathSegments).thenReturn(segments)
        `when`(uriMock.query).thenReturn(query)
        `when`(uriMock.fragment).thenReturn(fragment)
        `when`(uriMock.isHierarchical).thenReturn(scheme != null)

        val queryParamNames = query?.split('&')
            ?.mapNotNull { it.substringBefore('=').takeIf { name -> name.isNotEmpty() } }
            ?.toSet() ?: emptySet()
        `when`(uriMock.queryParameterNames).thenReturn(queryParamNames)

        val builderMock = mock(Uri.Builder::class.java)
        var currentAuthority = authority
        var currentPath = path
        `when`(uriMock.buildUpon()).thenReturn(builderMock)
        `when`(builderMock.authority(nullable(String::class.java))).thenAnswer { inv ->
            currentAuthority = inv.getArgument(0)
            builderMock
        }
        `when`(builderMock.path(nullable(String::class.java))).thenAnswer { inv ->
            currentPath = inv.getArgument(0)
            builderMock
        }
        `when`(builderMock.build()).thenAnswer {
            val reconstructedUrl = buildString {
                if (scheme != null) append("$scheme://")
                if (currentAuthority != null) append(currentAuthority)
                if (currentPath != null) {
                    if (!currentPath!!.startsWith('/') && isNotEmpty()) append('/')
                    append(currentPath)
                }
                if (query != null) append("?$query")
                if (fragment != null) append("#$fragment")
            }
            createMockUri(reconstructedUrl)
        }
        return uriMock
    }
}
