package com.alive.checkin

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "zh-rCN-w390dp-h844dp-mdpi")
class ScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun capture(name: String) {
        ui.waitForIdle()
        val folder = File("build/reports/phone").apply { mkdirs() }
        val bitmap = ui.runOnIdle {
            val view = ui.activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h640dp-mdpi")
    fun compactGuardianJourney() {
        ui.onNodeWithTag("pick-language").performClick()
        ui.onNodeWithTag("pick-en-US").performClick()
        capture("compact")
        ui.onNodeWithText("Explore the demo").performScrollTo().performClick()
        ui.onNodeWithTag("tab2").performClick()
        ui.onNodeWithText("Add guardian").performScrollTo().performClick()
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("Sam")
        ui.onAllNodes(hasSetTextAction())[1].performTextInput("13800001111")
        ui.onAllNodes(hasSetTextAction())[2].performTextInput("Friend")
        ui.onNodeWithText("Save").performClick()
        ui.onNodeWithText("138****1111").assertExists()
        ui.onNodeWithText("Simulate approval").performScrollTo().performClick()
        ui.onNodeWithText("Confirm").performClick()
        ui.onAllNodesWithText("Linked").assertCountEquals(2)
        ui.onAllNodesWithText("Remove")[1].performScrollTo().performClick()
        ui.onNodeWithText("Confirm").performClick()
        ui.onNodeWithText("Sam").assertDoesNotExist()
        ui.onNodeWithTag("tab3").performClick()
        ui.onNodeWithText("Sign out").performScrollTo().performClick()
        ui.onNodeWithText("Confirm").performClick()
        ui.onNodeWithText("Explore the demo").assertExists()
    }

    @Test fun checkInAndSwitchAllLanguages() {
        capture("login")
        ui.onNodeWithText("先体验一下").performScrollTo().performClick()
        ui.onNodeWithText("我很平安").assertIsDisplayed()
        capture("today")
        ui.onNodeWithTag("tab3").performClick()
        ui.onNodeWithTag("en-US").performClick()
        ui.onNodeWithTag("tab0").performClick()
        ui.onNodeWithText("I’m safe").assertIsDisplayed()
        capture("en-today")
        ui.onNodeWithTag("tab3").performClick()
        ui.onNodeWithTag("zh-CN").performClick()
        ui.onNodeWithTag("tab0").performClick()
        ui.onNodeWithText("我很平安").performClick()
        ui.onNodeWithText("今日已签到").assertIsDisplayed()
        capture("done")
        ui.onNodeWithTag("tab3").performClick()
        ui.onNodeWithTag("ja-JP").performClick()
        ui.onNodeWithText("表示言語").assertIsDisplayed()
        capture("japanese")
        ui.onNodeWithTag("tab0").performClick()
        ui.onNodeWithText("本日のチェックイン完了").assertIsDisplayed()
        capture("ja-today")
        ui.onNodeWithTag("tab3").performClick()
        ui.onNodeWithTag("en-US").performClick()
        ui.onNodeWithText("Language").assertIsDisplayed()
        ui.onNodeWithTag("tab1").performClick()
        ui.onNodeWithText("6 of 7").assertIsDisplayed()
        capture("history")
        ui.onNodeWithTag("tab2").performClick()
        ui.onNodeWithText("Add guardian").assertIsDisplayed()
        capture("guardians")
        ui.onNodeWithTag("tab3").performClick()
        ui.onNodeWithTag("zh-CN").performClick()
        ui.onNodeWithText("界面语言").assertIsDisplayed()
    }
}
