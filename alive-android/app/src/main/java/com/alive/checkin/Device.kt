package com.alive.checkin

import android.app.*
import android.content.*
import android.content.res.Configuration
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import java.time.*
import androidx.core.content.edit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

fun Context.localized(language: Language): Context = createConfigurationContext(
    Configuration(resources.configuration).apply { setLocale(language.locale) }
)

class Device(private val context: Context) {
    private val prefs = context.getSharedPreferences("alive", Context.MODE_PRIVATE)
    private val alias = "alive.session.v1"

    var language: Language
        get() = prefs.getString("language", null)?.let(Language::of) ?: run {
            val locales = context.resources.configuration.locales
            (0 until locales.size()).map { locales[it] }
                .firstOrNull { it.language in listOf("zh", "ja", "en") }
                ?.let { Language.of(it.toLanguageTag()) } ?: Language.EN
        }
        set(value) { prefs.edit { putString("language", value.tag) } }

    val server get() = prefs.getString("origin", null) ?: if (BuildConfig.DEBUG) "http://10.0.2.2:8080" else ""
    val reminders get() = prefs.getBoolean("reminders", false)
    val hasSession get() = prefs.contains("session")

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance("AES", "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }

    // Bind the token to its original server. A subsequent login cannot redirect a saved token.
    fun save(session: Session) {
        val data = JSONObject().put("origin", session.server).put("token", session.token).toString()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val bytes = cipher.iv + cipher.doFinal(data.toByteArray(Charsets.UTF_8))
        prefs.edit {
            putString("session", Base64.encodeToString(bytes, Base64.NO_WRAP))
            putString("origin", session.server)
        }
    }

    fun restore(): Session {
        val bytes = Base64.decode(prefs.getString("session", ""), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        val data = JSONObject(String(cipher.doFinal(bytes, 12, bytes.size - 12), Charsets.UTF_8))
        return Session(origin(data.getString("origin")), data.getString("token"))
    }

    fun clear() {
        prefs.edit { remove("session").remove("reminders").remove("hours").remove("date").remove("zone") }
        reschedule()
    }

    private val alarm get() = requireNotNull(context.getSystemService(AlarmManager::class.java))
    private val notifications get() = requireNotNull(context.getSystemService(NotificationManager::class.java))
    fun allowed() = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    fun configure(home: Home, enabled: Boolean) {
        prefs.edit {
            putBoolean("reminders", enabled)
            putString("hours", home.hours.joinToString(","))
            putString("zone", home.zone.id)
            putString("date", if (home.checked) home.today.toString() else null)
        }
        if (home.checked) notifications.cancel(ID)
        reschedule()
    }

    private fun intent(due: Long) = PendingIntent.getBroadcast(context, ID,
        Intent(context, ReminderReceiver::class.java).setAction(REMIND).putExtra("due", due),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun reschedule() {
        alarm.cancel(intent(0))
        if (!hasSession || !reminders || !allowed()) {
            notifications.cancel(ID)
            return
        }
        val now = ZonedDateTime.now(ZoneId.of(prefs.getString("zone", "UTC")))
        val hours = prefs.getString("hours", "").orEmpty().split(',').mapNotNull(String::toIntOrNull)
        val next = nextReminder(now, hours, prefs.getString("date", null)) ?: return
        val due = next.toInstant().toEpochMilli()
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, intent(due))
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun receive(event: Intent) {
        val due = event.getLongExtra("due", 0)
        val zone = ZoneId.of(prefs.getString("zone", "UTC"))
        val date = Instant.ofEpochMilli(due).atZone(zone).toLocalDate().toString()
        if (event.action == REMIND && reminders && hasSession && allowed() &&
            System.currentTimeMillis() - due in 0..3_600_000L && date == LocalDate.now(zone).toString() &&
            prefs.getString("date", null) != date) {
            val ctx = context.localized(language)
            val channel = NotificationChannel(CHANNEL, ctx.getString(R.string.remind), NotificationManager.IMPORTANCE_DEFAULT)
            notifications.createNotificationChannel(channel)
            val action = PendingIntent.getActivity(ctx, ID, Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
            val notification = Notification.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_whale).setContentTitle(ctx.getString(R.string.remind))
                .setContentText(ctx.getString(R.string.remind_body)).setContentIntent(action)
                .setAutoCancel(true).build()
            notifications.notify(ID, notification)
        }
        reschedule()
    }

    private companion object {
        const val ID = 2401
        const val CHANNEL = "daily"
    }
}

private const val REMIND = "com.alive.checkin.REMIND"

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            REMIND, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> Device(context).receive(intent)
        }
    }
}

fun nextReminder(now: ZonedDateTime, hours: List<Int>, checkedDate: String?): ZonedDateTime? =
    (0L..1L).map { now.toLocalDate().plusDays(it) }
        .filterNot { it.toString() == checkedDate }
        .flatMap { date ->
            hours.mapNotNull { hour ->
                date.atTime(hour, 0).atZone(now.zone).takeIf { it.hour == hour && it.toLocalDate() == date }
            }
        }
        .filter { it > now }.minOrNull()
