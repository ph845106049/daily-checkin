package com.alive.checkin

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

enum class Language(val tag: String, val title: String) {
    ZH("zh-CN", "简体中文"), JA("ja-JP", "日本語"), EN("en-US", "English");

    val locale: Locale get() = Locale.forLanguageTag(tag)

    companion object {
        fun of(tag: String) = when (Locale.forLanguageTag(tag).language) {
            "zh" -> ZH
            "ja" -> JA
            else -> EN
        }
    }
}

data class Entry(val date: LocalDate, val time: LocalDateTime, val note: String)
data class Guardian(val id: Long, val name: String, val phone: String, val relation: String, val bound: Boolean)
data class Home(
    val name: String, val zone: ZoneId, val today: LocalDate, val checked: Boolean,
    val active: Boolean, val people: List<Guardian>, val entries: List<Entry>,
    val hours: List<Int>, val threshold: Int, val limit: Int, val language: Language
)
data class Session(val server: String, val token: String)
class Problem(val label: Int) : Exception()

fun origin(input: String, debug: Boolean = BuildConfig.DEBUG): String {
    val url = runCatching { URI(input.trim()) }.getOrNull() ?: throw Problem(R.string.bad_server)
    val local = debug && url.scheme == "http" && url.host in setOf("127.0.0.1", "localhost", "10.0.2.2")
    if ((!local && url.scheme != "https") || url.host.isNullOrBlank() || url.rawUserInfo != null ||
        url.rawPath !in listOf("", "/") || url.fragment != null || url.query != null ||
        (url.port != -1 && url.port !in 1..65535)) throw Problem(R.string.bad_server)
    return url.toASCIIString().removeSuffix("/")
}

fun isPhone(number: String) = Regex("[+]?[0-9]{8,15}").matches(number)
fun isPassword(password: String) = password.isNotBlank() && password.length in 6..32 &&
    password.toByteArray(Charsets.UTF_8).size <= 72

private fun errorLabel(code: String) = when (code) {
    "AUTH_002" -> R.string.bad_login
    "USER_002" -> R.string.exists
    "CHECKIN_001" -> R.string.duplicate
    "GUARDIAN_001" -> R.string.full
    "GUARDIAN_002", "GUARDIAN_005" -> R.string.not_found
    "GUARDIAN_003" -> R.string.same
    "GUARDIAN_004" -> R.string.self
    "I18N_001" -> R.string.lang_error
    "I18N_002" -> R.string.timezone_error
    "COMMON_001" -> R.string.invalid
    "AUTH_401", "USER_001" -> R.string.expired
    else -> R.string.failed
}

private fun <T> JSONArray.objects(decode: (JSONObject) -> T) = List(length()) { decode(getJSONObject(it)) }

fun parseHome(json: JSONObject): Home {
    val times = json.optJSONArray("reminderHours")
    return Home(
        json.getString("displayName"), ZoneId.of(json.getString("timezone")),
        LocalDate.parse(json.getString("today")), json.getBoolean("checkedInToday"),
        !json.isNull("activeEventStatus"),
        json.getJSONArray("guardians").objects {
            Guardian(it.getLong("id"), it.getString("guardianName"), it.getString("mobileMasked"),
                it.getString("relationType"), it.getString("status") == "BOUND")
        },
        json.getJSONArray("recentCheckins").objects {
            Entry(LocalDate.parse(it.getString("checkinDate")), LocalDateTime.parse(it.getString("checkinTime")),
                if (it.isNull("messageText")) "" else it.getString("messageText"))
        },
        if (times != null) List(times.length()) { times.getInt(it) }.filter { it in 0..23 }.distinct().sorted()
        else listOf(10, 20),
        json.optInt("missedDaysThreshold", 3), json.optInt("guardianLimit", 3),
        Language.of(json.getString("languageCode"))
    )
}

// Blocking calls are run by the view model on Dispatchers.IO. Never follow redirects with credentials.
class AliveApi(server: String, private val token: String? = null) {
    private val base = origin(server)
    constructor(session: Session) : this(session.server, session.token)

    private fun call(method: String, path: String, body: JSONObject? = null): JSONObject {
        val conn = URL("$base/api/v1/app/$path").openConnection() as HttpURLConnection
        try {
            conn.apply {
                connectTimeout = 10000
                readTimeout = 15000
                instanceFollowRedirects = false
                useCaches = false
                requestMethod = method
                setRequestProperty("Accept", "application/json")
                if (token != null) setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
            }
            val status = conn.responseCode
            if (status == 401 && token != null) throw Problem(R.string.expired)
            val input = if (status in 200..299) conn.inputStream else conn.errorStream
            val text = input?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: throw Problem(R.string.failed)
            val envelope = JSONObject(text)
            val code = envelope.getString("code")
            if (status !in 200..299 || code != "0") throw Problem(errorLabel(code))
            return envelope.optJSONObject("data") ?: JSONObject()
        } catch (_: IOException) {
            throw Problem(R.string.network)
        } finally {
            conn.disconnect()
        }
    }

    fun auth(phone: String, password: String, name: String?, language: Language): Session {
        val body = JSONObject().put("mobile", phone).put("password", password)
        if (name != null) {
            body.put("displayName", name).put("languageCode", language.tag).put("timezone", ZoneId.systemDefault().id)
        }
        val data = call("POST", if (name == null) "auth/login/password" else "auth/register", body)
        return Session(base, data.getString("accessToken"))
    }

    fun home() = parseHome(call("GET", "home"))
    fun language(language: Language) =
        call("PUT", "settings/language", JSONObject().put("languageCode", language.tag))
    fun checkIn(note: String) = call("POST", "checkins", JSONObject().put("messageText", note))
    fun add(name: String, phone: String, relation: String) = call("POST", "guardians",
        JSONObject().put("guardianName", name).put("mobile", phone).put("relationType", relation))
    fun confirm(id: Long) = call("POST", "guardians/$id/confirm", JSONObject())
    fun remove(id: Long) = call("DELETE", "guardians/$id")
}
