package com.example.lockstep.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** JSON settings shared by every call to the Lockstep server. */
val LockstepJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

@Serializable
enum class Platform {
    @SerialName("ios") IOS,
    @SerialName("android") ANDROID,
}

@Serializable
enum class SessionStatus {
    @SerialName("lobby") LOBBY,
    @SerialName("locked") LOCKED,
    @SerialName("ended") ENDED,
}

@Serializable
enum class MemberStatus {
    @SerialName("joined") JOINED,
    @SerialName("ready") READY,
    @SerialName("locked") LOCKED,
    @SerialName("released") RELEASED,

    /** Left the session with an emergency unlock. */
    @SerialName("out") OUT,
}

@Serializable
enum class LockState {
    @SerialName("pending") PENDING,
    @SerialName("on") ON,
    @SerialName("off") OFF,
}

@Serializable
data class Member(
    val id: String,
    val name: String,
    val platform: Platform,
    val isHost: Boolean,
    val status: MemberStatus,
    val appCount: Int? = null,
    val lock: LockState? = null,
    val releasedAt: Long? = null,
    val outAt: Long? = null,
    val blockedOpens: Int = 0,
    val joinedAt: Long = 0,
)

@Serializable
data class StackGame(
    /** What the loser does, written to follow a name: "pays the bill". */
    val stake: String,
    val brokenBy: String? = null,
    val brokenAt: Long? = null,
    val brokenHow: String? = null,
)

@Serializable
data class Session(
    val id: String,
    val code: String,
    val name: String,
    val mode: String = "social",
    val autoReleaseMinutes: Int? = null,
    val emergencyUnlock: Boolean = true,
    val game: StackGame? = null,
    val status: SessionStatus,
    val members: List<Member>,
    val createdAt: Long,
    val lockedAt: Long? = null,
    val endedAt: Long? = null,
    val endReason: String? = null,
    val version: Int = 0,
    /** When the safety auto-release ends the session, in server time. */
    val autoReleaseAt: Long? = null,
    /** The server's clock when it sent this, used to correct for a phone clock that is off. */
    val serverTime: Long = 0,
) {
    fun member(id: String): Member? = members.firstOrNull { it.id == id }
}

@Serializable
data class SessionEvent(
    val type: String,
    val memberId: String? = null,
    val reason: String? = null,
    val targetIds: List<String> = emptyList(),
    val minutes: Int? = null,
)

@Serializable
data class SessionResponse(val session: Session, val events: List<SessionEvent> = emptyList())

@Serializable
data class JoinedResponse(val session: Session, val you: Member, val token: String)

@Serializable
data class LiveMessage(val type: String, val session: Session, val events: List<SessionEvent> = emptyList())

@Serializable
data class Recap(
    val name: String,
    val durationMs: Long,
    val people: Int,
    val lastedToEnd: Int,
    val blockedOpens: Int,
    val endReason: String? = null,
    val mostTries: TopTrier? = null,
    val zeroTries: List<String> = emptyList(),
    val stack: StackResult? = null,
) {
    @Serializable
    data class TopTrier(val id: String, val name: String, val count: Int)

    @Serializable
    data class StackResult(val stake: String, val loserId: String, val loserName: String, val at: Long, val how: String)
}

@Serializable
internal data class RecapResponse(val recap: Recap)

@Serializable
internal data class ErrorResponse(val error: ApiError) {
    @Serializable
    data class ApiError(val code: String, val message: String)
}

@Serializable
data class You(val name: String, val platform: Platform = Platform.ANDROID, val pushToken: String? = null)

@Serializable
data class GameSettings(val stake: String)

@Serializable
data class CreateRequest(
    val name: String,
    val you: You,
    val game: GameSettings? = null,
    val mode: String = "social",
    val autoReleaseMinutes: Int = 360,
    val emergencyUnlock: Boolean = true,
)

@Serializable
internal data class JoinRequest(val code: String, val you: You)

/** Who this phone is in a session. Keep the token private: it acts for this member. */
@Serializable
data class Auth(val sessionId: String, val memberId: String, val token: String)
