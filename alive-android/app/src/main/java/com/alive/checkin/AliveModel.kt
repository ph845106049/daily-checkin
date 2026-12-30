package com.alive.checkin

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import java.time.*

class AliveModel(application: Application) : AndroidViewModel(application) {
    private val device = Device(application)
    private var api: AliveApi? = null
    var language by mutableStateOf(device.language)
        private set
    // Raw sample input stays in this short-lived session only.
    private val sampleNumbers = mutableMapOf<Long, String>()
    var demo by mutableStateOf(false)
        private set
    var signedIn by mutableStateOf(device.hasSession)
        private set
    var home by mutableStateOf<Home?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
    var reminders by mutableStateOf(device.reminders)
        private set
    var tab by mutableIntStateOf(0)
    var draft by mutableStateOf("")
    val server get() = device.server

    init {
        if (signedIn) launch {
            val saved = try { withContext(Dispatchers.IO) { device.restore() } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { throw Problem(R.string.expired) }
            api = AliveApi(saved)
            fetch()
        }
    }

    private fun launch(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Problem) {
                if (e.label == R.string.expired) logout()
                error = e.label
            } catch (_: Exception) {
                error = R.string.failed
            } finally {
                busy = false
            }
        }
    }

    fun authenticate(server: String, phone: String, password: String, name: String?) = launch {
        if (!isPhone(phone)) throw Problem(R.string.bad_phone)
        if (!isPassword(password)) throw Problem(R.string.bad_pass)
        if (name != null && (name.isBlank() || name.length > 64)) throw Problem(R.string.invalid)
        val session = withContext(Dispatchers.IO) {
            AliveApi(server).auth(phone, password, name, language).also { device.save(it) }
        }
        api = AliveApi(session)
        signedIn = true
        fetch()
    }

    fun preview() {
        if (busy || signedIn || !BuildConfig.DEBUG) return
        val now = LocalDate.now()
        val entries = listOf(1L, 2L, 4L, 5L, 6L).map {
            val day = now.minusDays(it)
            Entry(day, day.atTime(9, 20 + it.toInt()), "")
        }
        demo = true
        sampleNumbers[1L] = "12025550121"
        signedIn = true
        error = null
        home = Home("Mika", ZoneId.systemDefault(), now, false, false,
            listOf(Guardian(1, "Alex", "+12****0121", "", true)), entries,
            listOf(10, 20), 3, 3, language)
    }

    fun logout() {
        if (!demo) device.clear() else language = device.language
        signedIn = false
        home = null
        tab = 0
        api = null
        draft = ""
        sampleNumbers.clear()
        demo = false
        error = null
        reminders = false
    }

    private fun update(data: Home) {
        home = data
        if (data.checked) draft = ""
        language = data.language
        if (!demo) device.language = language
        if (!demo) {
            reminders = device.reminders && device.allowed()
            device.configure(data, reminders)
        }
    }

    private suspend fun fetch() {
        val client = api ?: return
        update(withContext(Dispatchers.IO) { client.home() })
    }

    fun refresh() = launch {
        if (demo) {
            home?.let { update(it.copy(today = LocalDate.now(it.zone), checked = it.entries.any { e -> e.date == LocalDate.now(it.zone) })) }
        } else fetch()
    }

    fun switch(language: Language) = launch {
        if (language == this.language) return@launch
        if (api != null) withContext(Dispatchers.IO) { api?.language(language) }
        if (!demo) device.language = language
        this.language = language
        home = home?.copy(language = language)
    }

    fun enableReminders(enabled: Boolean) {
        if (enabled && !device.allowed()) {
            error = R.string.denied
            return
        }
        if (!demo) home?.let {
            reminders = enabled
            device.configure(it, enabled)
        }
    }

    // Keep the acknowledged change even if a subsequent home refresh fails.
    private suspend fun reloadAfterWrite() {
        try {
            fetch()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is Problem && e.label == R.string.expired) throw e
            throw Problem(R.string.sync_failed)
        }
    }

    fun checkIn() = launch {
        val data = home ?: return@launch
        if (data.checked) return@launch
        val note = draft.trim()
        val entry = if (demo) {
            val now = LocalDateTime.now(data.zone)
            Entry(now.toLocalDate(), now, note)
        } else {
            try {
                val result = withContext(Dispatchers.IO) { requireNotNull(api).checkIn(note) }
                Entry(LocalDate.parse(result.getString("checkinDate")),
                    LocalDateTime.parse(result.getString("checkinTime")), note)
            } catch (e: Problem) {
                if (e.label == R.string.duplicate) fetch()
                throw e
            }
        }
        update(data.copy(checked = true, today = entry.date, active = false, entries = listOf(entry) + data.entries.take(29)))
        if (!demo) reloadAfterWrite()
    }

    fun add(name: String, phone: String, relation: String, done: () -> Unit) = launch {
        val data = home ?: return@launch
        if (!isPhone(phone)) throw Problem(R.string.bad_phone)
        if (name.isBlank() || name.length > 64 || relation.isBlank() || relation.length > 32) throw Problem(R.string.invalid)
        if (data.people.size >= data.limit) throw Problem(R.string.full)
        if (demo) {
            val id = (data.people.maxOfOrNull { it.id } ?: 1L) + 1
            val digits = phone.removePrefix("+")
            if (digits in sampleNumbers.values) throw Problem(R.string.same)
            sampleNumbers[id] = digits
            val person = Guardian(id, name, phone.take(3) + "****" + phone.takeLast(4), relation, false)
            update(data.copy(people = data.people + person))
        } else {
            withContext(Dispatchers.IO) { requireNotNull(api).add(name, phone, relation) }
        }
        done()
        if (!demo) reloadAfterWrite()
    }

    fun changeGuardian(id: Long, remove: Boolean) = launch {
        val data = home ?: return@launch
        if (!demo) withContext(Dispatchers.IO) {
            if (remove) requireNotNull(api).remove(id) else requireNotNull(api).confirm(id)
        }
        if (demo && remove) sampleNumbers.remove(id)
        val people = if (remove) data.people.filterNot { it.id == id }
            else data.people.map { if (it.id == id) it.copy(bound = true) else it }
        update(data.copy(people = people))
        if (!demo) reloadAfterWrite()
    }
}
