package com.example.lockstep.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.add
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

class LockstepException(val code: String, message: String, val status: Int) : Exception(message)

/** Talks to the Lockstep session server. Every call is safe to make from the main thread. */
class LockstepApi(
    baseUrl: String,
    private val client: OkHttpClient = OkHttpClient.Builder().pingInterval(25, TimeUnit.SECONDS).build(),
) {
    private val base = baseUrl.trimEnd('/')
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun create(request: CreateRequest): JoinedResponse =
        send("POST", "/sessions", LockstepJson.encodeToString(request), token = null)

    suspend fun join(code: String, you: You): JoinedResponse =
        send("POST", "/sessions/join", LockstepJson.encodeToString(JoinRequest(code, you)), token = null)

    suspend fun session(auth: Auth): Session =
        send<SessionResponse>("GET", "/sessions/${auth.sessionId}", null, auth.token).session

    suspend fun confirmApps(auth: Auth, appCount: Int) = action(auth, "apps", buildJsonObject { put("appCount", appCount) })
    suspend fun leave(auth: Auth) = action(auth, "leave")
    suspend fun lock(auth: Auth) = action(auth, "lock")
    suspend fun release(auth: Auth) = action(auth, "release")
    suspend fun takeBack(auth: Auth) = action(auth, "take-back")
    suspend fun emergencyUnlock(auth: Auth) = action(auth, "emergency-unlock")
    suspend fun reportLock(auth: Auth, on: Boolean) =
        action(auth, "lock-state", buildJsonObject { put("state", if (on) "on" else "off") })
    suspend fun blockedOpen(auth: Auth) = action(auth, "blocked-open")
    suspend fun notYet(auth: Auth, minutes: Int?) = action(auth, "not-yet", buildJsonObject { put("minutes", minutes) })
    suspend fun nudge(auth: Auth, memberIds: List<String>? = null) =
        action(auth, "nudge", buildJsonObject { if (memberIds != null) putJsonArray("memberIds") { memberIds.forEach { add(it) } } })
    suspend fun pushToken(auth: Auth, token: String) = action(auth, "push-token", buildJsonObject { put("pushToken", token) })

    suspend fun recap(auth: Auth): Recap =
        send<RecapResponse>("GET", "/sessions/${auth.sessionId}/recap", null, auth.token).recap

    /**
     * Opens a live connection. [onMessage] gets a full snapshot whenever anything changes;
     * [onClosed] is called once when the connection ends, with the error if it failed.
     */
    fun live(auth: Auth, onMessage: (LiveMessage) -> Unit, onClosed: (Throwable?) -> Unit): WebSocket {
        val request = Request.Builder()
            .url("$base/sessions/${auth.sessionId}/live")
            .header("Authorization", "Bearer ${auth.token}")
            .build()
        return client.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { LockstepJson.decodeFromString<LiveMessage>(text) }.onSuccess(onMessage)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = onClosed(t)

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = onClosed(null)
        })
    }

    private suspend fun action(auth: Auth, name: String, body: JsonObject = JsonObject(emptyMap())): SessionResponse =
        send("POST", "/sessions/${auth.sessionId}/$name", body.toString(), auth.token)

    private suspend inline fun <reified T> send(method: String, path: String, body: String?, token: String?): T {
        val text = withContext(Dispatchers.IO) { execute(method, path, body, token) }
        return LockstepJson.decodeFromString<T>(text)
    }

    private fun execute(method: String, path: String, body: String?, token: String?): String {
        val builder = Request.Builder().url(base + path)
        if (token != null) builder.header("Authorization", "Bearer $token")
        val requestBody = if (method == "POST") (body ?: "{}").toRequestBody(jsonType) else null
        builder.method(method, requestBody)
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val error = runCatching { LockstepJson.decodeFromString<ErrorResponse>(text).error }.getOrNull()
                throw LockstepException(
                    code = error?.code ?: "http_${response.code}",
                    message = error?.message ?: "The server answered ${response.code}.",
                    status = response.code,
                )
            }
            return text
        }
    }
}
