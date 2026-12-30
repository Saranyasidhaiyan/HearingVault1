package com.hearingvault.app.data.repository

import com.google.gson.Gson
import com.hearingvault.app.data.model.ApiErrorResponse
import retrofit2.HttpException
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
}

private val errorGson = Gson()

suspend fun <T> safeApiCall(block: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(block())
    } catch (e: HttpException) {
        val raw = e.response()?.errorBody()?.string()
        val parsedMessage = parseErrorMessage(raw)
        val fallbackMessage = when (e.code()) {
            401 -> "Invalid email or password."
            429 -> "Too many attempts. Please wait a minute and try again."
            else -> "Server error (${e.code()})"
        }
        ApiResult.Error(
            message = parsedMessage ?: fallbackMessage,
            code = e.code(),
        )
    } catch (_: IOException) {
        ApiResult.Error("Cannot reach server. Check your network and Server URL in Settings.")
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Unexpected error occurred.")
    }
}

private fun parseErrorMessage(rawJson: String?): String? {
    if (rawJson.isNullOrBlank()) return null
    return try {
        val err = errorGson.fromJson(rawJson, ApiErrorResponse::class.java)
        err.message ?: err.detail
    } catch (_: Exception) {
        null
    }
}
