package com.example.shine.core.network

import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.network.di.Unauthenticated
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class StorageUploader @Inject constructor(
    @Unauthenticated private val unauthenticatedClient: OkHttpClient,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    open suspend fun upload(
        url: String,
        fields: Map<String, String>,
        fileName: String,
        mimeType: String,
        bytes: ByteString,
    ) = withContext(ioDispatcher) {
        val multipartBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)

        fields.forEach { (key, value) ->
            multipartBuilder.addFormDataPart(key, value)
        }

        val fileBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
        multipartBuilder.addFormDataPart("file", fileName, fileBody)

        val request = Request.Builder()
            .url(url)
            .post(multipartBuilder.build())
            .build()

        val response = try {
            unauthenticatedClient.newCall(request).execute()
        } catch (e: SocketTimeoutException) {
            throw AppException(AppErrorEnum.TIMEOUT, cause = e)
        } catch (e: IOException) {
            throw AppException(AppErrorEnum.NO_INTERNET, cause = e)
        }

        response.use {
            if (!it.isSuccessful) {
                val errorType = if (it.code in 400..499) AppErrorEnum.BAD_REQUEST else AppErrorEnum.SERVER
                throw AppException(type = errorType, statusCode = it.code)
            }
        }
    }
}
