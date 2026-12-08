package com.example.lockstep.core

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModelsTest {
    // Captured from the real server: Chris broke the stack with an emergency unlock.
    private val fixture = javaClass.getResource("/stack-broken-response.json")!!.readText()

    @Test
    fun `reads a real server response`() {
        val response = LockstepJson.decodeFromString<SessionResponse>(fixture)
        val s = response.session
        assertEquals("Dinner at Maya's", s.name)
        assertEquals(SessionStatus.LOCKED, s.status)
        val chris = s.members.first { it.name == "Chris" }
        assertEquals(MemberStatus.OUT, chris.status)
        assertEquals(Platform.IOS, chris.platform)
        assertNull(chris.lock)
        assertEquals(chris.id, s.game?.brokenBy)
        assertEquals("pays the bill", s.game?.stake)
        assertEquals(listOf("emergency_unlock", "stack_broken"), response.events.map { it.type })
    }
}

class LockPolicyTest {
    private val session = LockstepJson.decodeFromString<SessionResponse>(
        javaClass.getResource("/stack-broken-response.json")!!.readText(),
    ).session
    private val maya = session.members.first { it.name == "Maya" }
    private val chris = session.members.first { it.name == "Chris" }

    @Test
    fun `a member still in a locked session stays locked`() {
        assertTrue(LockPolicy.isLocked(session, maya.id, nowMillis = session.serverTime))
    }

    @Test
    fun `someone who used an emergency unlock is not locked`() {
        assertFalse(LockPolicy.isLocked(session, chris.id, nowMillis = session.serverTime))
    }

    @Test
    fun `the phone unlocks itself at the auto-release time even offline`() {
        val deadline = session.autoReleaseAt!!
        assertTrue(LockPolicy.isLocked(session, maya.id, nowMillis = deadline - 1))
        assertFalse(LockPolicy.isLocked(session, maya.id, nowMillis = deadline))
        // A phone clock running 5 minutes slow is corrected by the offset.
        assertFalse(LockPolicy.isLocked(session, maya.id, nowMillis = deadline - 300_000, clockOffsetMillis = 300_000))
    }

    @Test
    fun `nothing is locked once the session ends`() {
        val ended = session.copy(status = SessionStatus.ENDED)
        assertFalse(LockPolicy.isLocked(ended, maya.id, nowMillis = session.serverTime))
    }

    @Test
    fun `only blocked apps in front are shielded, never Lockstep itself`() {
        val blocked = setOf("com.instagram.android")
        assertTrue(LockPolicy.shouldShield("com.instagram.android", blocked, "com.example.lockstep"))
        assertFalse(LockPolicy.shouldShield("com.google.android.apps.maps", blocked, "com.example.lockstep"))
        assertFalse(LockPolicy.shouldShield(null, blocked, "com.example.lockstep"))
        assertFalse(LockPolicy.shouldShield("com.example.lockstep", blocked + "com.example.lockstep", "com.example.lockstep"))
    }

    @Test
    fun `the shield names the people still in the session`() {
        assertEquals(emptyList(), LockPolicy.othersInSession(session, maya.id), "Chris is out, so nobody else is listed")
    }

    @Test
    fun `the foreground tracker follows app switches`() {
        val t = ForegroundTracker()
        t.onResumed("com.instagram.android")
        t.onPaused("com.instagram.android")
        assertNull(t.current)
        t.onResumed("com.google.android.apps.nexuslauncher")
        t.onPaused("com.instagram.android") // a late pause from an older app changes nothing
        assertEquals("com.google.android.apps.nexuslauncher", t.current)
    }
}

class LockstepApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: LockstepApi

    @BeforeTest
    fun start() {
        server = MockWebServer()
        server.start()
        api = LockstepApi(server.url("/").toString())
    }

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun `joining sends the code and this phone, and keeps the token`() = runBlocking {
        val session = Json.parseToJsonElement(javaClass.getResource("/stack-broken-response.json")!!.readText())
            .jsonObject["session"].toString()
        val you = """{"id":"m1","name":"Jordan","platform":"android","isHost":false,"status":"joined"}"""
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"session":$session,"you":$you,"token":"t0k"}"""))

        val joined = api.join("482917", You("Jordan"))

        val request = server.takeRequest()
        assertEquals("/sessions/join", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("482917", body["code"]!!.jsonPrimitive.content)
        assertEquals("android", body["you"]!!.jsonObject["platform"]!!.jsonPrimitive.content)
        assertFalse("pushToken" in body["you"]!!.jsonObject, "empty values are left out")
        assertEquals("t0k", joined.token)
    }

    @Test
    fun `server errors arrive with their code and message`() {
        server.enqueue(
            MockResponse().setResponseCode(409)
                .setBody("""{"error":{"code":"not_ready","message":"Still choosing apps: Jordan."}}"""),
        )
        val error = assertFailsWith<LockstepException> {
            runBlocking { api.lock(Auth("s1", "m1", "t0k")) }
        }
        assertEquals("not_ready", error.code)
        assertEquals("Still choosing apps: Jordan.", error.message)
        assertEquals("Bearer t0k", server.takeRequest().getHeader("Authorization"))
    }
}

class TicketsTest {
    @Test
    fun `numbers count up from the code's last three digits`() {
        assertEquals("041", Tickets.number("520041", 0))
        assertEquals("042", Tickets.number("520041", 1))
        assertEquals("000", Tickets.number("482999", 1), "wraps past 999")
        assertEquals("485", Tickets.number("000482", 3))
    }

    @Test
    fun `everyone gets a number in the order they joined`() {
        val session = LockstepJson.decodeFromString<SessionResponse>(
            javaClass.getResource("/stack-broken-response.json")!!.readText(),
        ).session
        val numbers = Tickets.numbers(session)
        assertEquals(session.members.size, numbers.values.toSet().size, "no two people share a number")
        val first = session.members.minBy { it.joinedAt }
        assertEquals(Tickets.number(session.code, 0), numbers[first.id])
    }
}
