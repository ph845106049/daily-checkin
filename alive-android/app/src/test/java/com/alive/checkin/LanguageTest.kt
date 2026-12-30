package com.alive.checkin

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LanguageTest {
    @Test fun translationsAndPersistence() {
        val app = RuntimeEnvironment.getApplication()
        val words = listOf("今日已签到", "本日のチェックイン完了", "Checked in today")
        for ((i, language) in Language.entries.withIndex()) {
            Device(app).language = language
            assertEquals(language, Device(app).language)
            assertEquals(words[i], app.localized(language).getString(R.string.done))
        }
        assertEquals(Language.ZH, Language.of("zh-Hans-CN"))
        assertEquals(Language.JA, Language.of("ja"))
        assertEquals(Language.EN, Language.of("de-AT"))
    }
}
