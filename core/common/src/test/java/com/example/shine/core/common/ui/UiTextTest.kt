package com.example.shine.core.common.ui

import com.example.shine.core.common.R
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.common.error.shouldRetry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UiTextTest {

    @Test
    fun raw_constructor_and_invoke() {
        val text = UiText("Direct message")
        assertTrue(text is UiText.Raw)
        assertEquals("Direct message", (text as UiText.Raw).value)
    }

    @Test
    fun resource_constructor_and_invoke_with_args() {
        val text = UiText(R.string.error_unknown, "arg1")
        assertTrue(text is UiText.Resource)
        val res = text as UiText.Resource
        assertEquals(R.string.error_unknown, res.id)
        assertEquals(listOf("arg1"), res.args)
    }

    @Test
    fun throwableToUiText_mapsAppException() {
        val error: Throwable = AppException(AppErrorEnum.SERVER)
        assertEquals(UiText.Resource(R.string.error_server), error.toUiText())
    }

    @Test
    fun throwableToUiText_withMessage_returnsRawUiText() {
        val error: Throwable = IllegalStateException("GPS failed")
        assertEquals(UiText.Raw("GPS failed"), error.toUiText())
    }

    @Test
    fun throwableToUiText_withNullOrBlankMessage_returnsUnknownResource() {
        assertEquals(UiText.Resource(R.string.error_unknown), IllegalStateException().toUiText())
        assertEquals(UiText.Resource(R.string.error_unknown), IllegalStateException("   ").toUiText())
    }

    @Test
    fun appExceptionToUiText_mapsTimeoutAndBadRequest() {
        assertEquals(
            UiText.Resource(R.string.error_timeout),
            AppException(AppErrorEnum.TIMEOUT).toUiText(),
        )
        assertEquals(
            UiText.Raw("Wrong password"),
            AppException(AppErrorEnum.BAD_REQUEST, errorMessage = "Wrong password", statusCode = 400).toUiText(),
        )
        assertEquals(
            UiText.Resource(R.string.error_unknown),
            AppException(AppErrorEnum.BAD_REQUEST, statusCode = 400).toUiText(),
        )
    }

    @Test
    fun throwable_shouldRetry_classifiesRetryableAndPermanentErrors() {
        assertTrue(IOException("Reset").shouldRetry)
        assertTrue(AppException(AppErrorEnum.NO_INTERNET).shouldRetry)
        assertTrue(AppException(AppErrorEnum.TIMEOUT).shouldRetry)
        assertTrue(AppException(AppErrorEnum.SERVER, statusCode = 503).shouldRetry)
        assertTrue(AppException(AppErrorEnum.BAD_REQUEST, statusCode = 429).shouldRetry)
        assertFalse(AppException(AppErrorEnum.BAD_REQUEST, statusCode = 400).shouldRetry)
        assertFalse(AppException(AppErrorEnum.UNKNOWN).shouldRetry)
        assertFalse(IllegalStateException("Bug").shouldRetry)
    }
}
