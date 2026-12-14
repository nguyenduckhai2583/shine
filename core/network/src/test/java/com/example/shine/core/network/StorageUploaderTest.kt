package com.example.shine.core.network

import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class StorageUploaderTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var storageUploader: StorageUploader

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
        storageUploader = StorageUploader(OkHttpClient())
    }

    @After
    fun tearDown() {
        mockWebServer.close()
    }

    @Test
    fun upload_success_postsMultipartToGivenUrl() = runTest {
        mockWebServer.enqueue(MockResponse(code = 204))

        val storageUrl = mockWebServer.url("/upload").toString()
        val fields = mapOf(
            "key" to "uploads/avatar.png",
            "policy" to "sample_policy",
        )

        storageUploader.upload(
            url = storageUrl,
            fields = fields,
            fileName = "avatar.png",
            mimeType = "image/png",
            bytes = okio.ByteString.of(1, 2, 3),
        )

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("POST", recordedRequest.method)
        assertEquals("/upload", recordedRequest.url.encodedPath)

        val body = recordedRequest.body?.utf8().orEmpty()
        assertNotNull(body)
        assertTrue(body.contains("name=\"key\"\r\n\r\nuploads/avatar.png"))
        assertTrue(body.contains("name=\"policy\"\r\n\r\nsample_policy"))
        assertTrue(body.contains("filename=\"avatar.png\""))
    }

    @Test
    fun upload_clientError_throwsBadRequestAppException() = runTest {
        mockWebServer.enqueue(MockResponse(code = 403))

        val storageUrl = mockWebServer.url("/upload").toString()

        try {
            storageUploader.upload(
                url = storageUrl,
                fields = emptyMap(),
                fileName = "avatar.png",
                mimeType = "image/png",
                bytes = okio.ByteString.of(1, 2, 3),
            )
            fail("Expected AppException")
        } catch (e: AppException) {
            assertEquals(AppErrorEnum.BAD_REQUEST, e.type)
            assertEquals(403, e.statusCode)
        }
    }

    @Test
    fun upload_serverError_throwsServerAppException() = runTest {
        mockWebServer.enqueue(MockResponse(code = 500))

        val storageUrl = mockWebServer.url("/upload").toString()

        try {
            storageUploader.upload(
                url = storageUrl,
                fields = emptyMap(),
                fileName = "avatar.png",
                mimeType = "image/png",
                bytes = okio.ByteString.of(1, 2, 3),
            )
            fail("Expected AppException")
        } catch (e: AppException) {
            assertEquals(AppErrorEnum.SERVER, e.type)
            assertEquals(500, e.statusCode)
        }
    }

    @Test
    fun upload_timeout_throwsTimeoutAppException() = runTest {
        val timeoutUploader = StorageUploader(
            OkHttpClient.Builder().readTimeout(100, TimeUnit.MILLISECONDS).build(),
        )
        mockWebServer.enqueue(
            MockResponse.Builder()
                .code(204)
                .headersDelay(500, TimeUnit.MILLISECONDS)
                .build(),
        )

        val storageUrl = mockWebServer.url("/upload").toString()

        try {
            timeoutUploader.upload(
                url = storageUrl,
                fields = emptyMap(),
                fileName = "avatar.png",
                mimeType = "image/png",
                bytes = okio.ByteString.of(1, 2, 3),
            )
            fail("Expected AppException")
        } catch (e: AppException) {
            assertEquals(AppErrorEnum.TIMEOUT, e.type)
        }
    }
}
