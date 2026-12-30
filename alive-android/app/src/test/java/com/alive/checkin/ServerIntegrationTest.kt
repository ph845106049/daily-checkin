package com.alive.checkin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.net.InetAddress
import java.net.URI
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/** Runs against a disposable local H2 backend via the production HTTP client. */
class ServerIntegrationTest {
    private lateinit var server: String
    private lateinit var guest: AliveApi
    private val suffix = Random.nextLong(100_000_000L, 1_000_000_000L)
    private val phone = "15$suffix"
    private val password = "Test-$suffix!"

    @Before
    fun requireLocalServer() {
        val input = System.getenv("ALIVE_TEST_ORIGIN")?.trim().orEmpty()
        assumeTrue("Set ALIVE_TEST_ORIGIN to the local H2 server to run this suite", input.isNotEmpty())
        val uri = runCatching { URI(input) }.getOrNull()
        assumeTrue(
            "Only loopback origins are supported",
            uri != null && uri.host in setOf("127.0.0.1", "localhost") &&
                InetAddress.getAllByName(uri.host).all { it.isLoopbackAddress } &&
                (uri.scheme == "https" || (uri.scheme == "http" && BuildConfig.DEBUG))
        )
        server = origin(input)
        guest = AliveApi(server)
    }

    @Test
    fun registrationAndLanguageChangesPersistAcrossPasswordLogins() {
        val names = mapOf(Language.ZH to "林小满", Language.JA to "あおい", Language.EN to "Alex")
        for ((language, name) in names) {
            val number = phone + language.ordinal
            val session = guest.auth(number, password, name, language)
            assertTrue(session.token.isNotBlank())
            val app = AliveApi(session)
            val first = app.home()
            assertEquals(name, first.name)
            assertEquals(language, first.language)
            assertEquals(ZoneId.systemDefault(), first.zone)
            assertFalse(first.active)
            assertTrue(first.hours.isNotEmpty() && first.hours.all { it in 0..23 })
            assertEquals(first.hours.distinct().sorted(), first.hours)
            assertTrue(first.threshold > 0 && first.limit > 0)

            val next = Language.entries[(language.ordinal + 1) % Language.entries.size]
            assertEquals(next.tag, app.language(next).getString("languageCode"))
            val restored = AliveApi(guest.auth(number, password, null, language)).home()
            assertEquals(next, restored.language)
            assertEquals(first.zone, restored.zone)
            assertEquals(name, restored.name)
        }
    }

    @Test
    fun checkinRoundTripsUnicodeAndMapsServerErrorsToResourceIds() {
        val session = guest.auth(phone, password, "Yuki", Language.JA)
        val app = AliveApi(session)
        expectLabel(R.string.exists) { guest.auth(phone, password, "Yuki", Language.JA) }
        expectLabel(R.string.bad_login) { guest.auth(phone, "incorrect", null, Language.JA) }
        expectLabel(R.string.expired) { AliveApi(server, "invalid-test-session").home() }
        expectLabel(R.string.invalid) { app.checkIn("x".repeat(501)) }
        val before = app.home()
        assertFalse(before.checked)
        assertTrue(before.entries.isEmpty())

        val note = "平安到家。元気です。I'm home! 🌙"
        val saved = app.checkIn(note)
        assertTrue(saved.getLong("checkinId") > 0)
        assertFalse(saved.getBoolean("closedActiveEvent"))
        expectLabel(R.string.duplicate) { app.checkIn("again") }
        val after = AliveApi(guest.auth(phone, password, null, Language.EN)).home()
        assertTrue(after.checked)
        assertEquals(LocalDate.parse(saved.getString("checkinDate")), after.today)
        val entry = after.entries.single()
        assertEquals(after.today, entry.date)
        assertEquals(after.today, entry.time.toLocalDate())
        assertEquals(note, entry.note)
    }

    @Test
    fun guardianLifecycleUsesMaskedNumbersAndRejectsInvalidTransitions() {
        val app = AliveApi(guest.auth(phone, password, "Lin", Language.ZH))
        val contact = "18$suffix"
        val first = app.home()
        assertTrue(first.people.isEmpty())
        expectLabel(R.string.self) { app.add("Self", phone, "家人") }
        val added = app.add("小林", contact, "朋友")
        val id = added.getLong("id")
        assertEquals("PENDING", added.getString("status"))
        val pending = app.home().people.single()
        assertEquals(id, pending.id)
        assertEquals("小林", pending.name)
        assertEquals("朋友", pending.relation)
        assertEquals(contact.take(3) + "****" + contact.takeLast(4), pending.phone)
        assertFalse(pending.bound)
        expectLabel(R.string.same) { app.add("Duplicate", "+" + contact, "Friend") }
        assertEquals("BOUND", app.confirm(id).getString("status"))
        assertTrue(app.home().people.single().bound)
        for (index in 1 until first.limit) {
            app.add("Friend $index", "17$suffix$index", "Friend")
        }
        expectLabel(R.string.full) { app.add("Extra", "19$suffix", "Friend") }
        app.remove(id)
        assertFalse(app.home().people.any { it.id == id })
        expectLabel(R.string.not_found) { app.confirm(id) }
    }

    private fun expectLabel(expected: Int, action: () -> Unit) {
        val problem = assertThrows(Problem::class.java) { action() }
        assertEquals(expected, problem.label)
    }
}
