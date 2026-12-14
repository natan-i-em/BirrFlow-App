package com.example.network

import com.example.BuildConfig
import com.google.firebase.FirebaseException
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class DinarBackendException(message: String, cause: Throwable? = null) : Exception(message, cause)

object DinarBackendClient {
  private const val MAX_RESPONSE_BYTES = 1L * 1024 * 1024
  private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

  private val httpClient = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(120, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

  suspend fun post(path: String, payload: JSONObject): JSONObject {
    val baseUrl = BuildConfig.DINAR_API_BASE_URL.trimEnd('/')
    if (!baseUrl.startsWith("https://")) {
      throw DinarBackendException("The backend URL must use HTTPS.")
    }

    val user = FirebaseAuth.getInstance().currentUser
      ?: throw DinarBackendException("Sign in to use Dinar's online services.")
    val idToken = try {
      user.getIdToken(false).await().token
    } catch (error: CancellationException) {
      throw error
    } catch (error: FirebaseException) {
      throw DinarBackendException("Could not verify the signed-in user.", error)
    } ?: throw DinarBackendException("Could not verify the signed-in user.")

    val appCheckToken = try {
      FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
    } catch (error: CancellationException) {
      throw error
    } catch (error: FirebaseException) {
      throw DinarBackendException("Could not verify this app installation.", error)
    }

    val request = Request.Builder()
      .url("$baseUrl$path")
      .header("Authorization", "Bearer $idToken")
      .header("X-Firebase-AppCheck", appCheckToken)
      .post(payload.toString().toRequestBody(JSON_MEDIA))
      .build()

    try {
      httpClient.newCall(request).execute().use { response ->
        val source = response.body?.source()
        source?.request(MAX_RESPONSE_BYTES + 1)
        if (source == null || source.buffer.size > MAX_RESPONSE_BYTES) {
          throw DinarBackendException("The backend returned an invalid response.")
        }

        val body = source.readUtf8()
        if (!response.isSuccessful) {
          val message = try {
            JSONObject(body).optString("error").takeIf(String::isNotBlank)
          } catch (_: JSONException) {
            null
          }
          throw DinarBackendException(
            message ?: "Backend request failed with HTTP ${response.code}."
          )
        }

        return try {
          JSONObject(body)
        } catch (error: JSONException) {
          throw DinarBackendException("The backend returned invalid JSON.", error)
        }
      }
    } catch (error: CancellationException) {
      throw error
    } catch (error: DinarBackendException) {
      throw error
    } catch (error: IOException) {
      throw DinarBackendException("Could not reach the Dinar backend.", error)
    }
  }
}
