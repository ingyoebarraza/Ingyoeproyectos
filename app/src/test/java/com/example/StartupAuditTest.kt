package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.BiometricHelper
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.PinLockManager
import com.example.data.UiState
import com.example.data.createCredentialManagerSafely
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ConfigErrorScreen
import com.example.ui.theme.Lovex2Theme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class StartupAuditTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `mainActivity launches gracefully when firebase is uninitialized`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Clear any pre-initialized Firebase apps to simulate APK built without google-services.json
        FirebaseApp.getApps(context).toList().forEach { app -> app.delete() }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertFalse("Activity should not finish on missing Firebase config", activity.isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun `mainActivity launches auth screen cleanly when firebase is initialized`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:abcdef1234567890")
                    .setApiKey("test-api-key-placeholder")
                    .setProjectId("test-project-id")
                    .build(),
            )
        }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertFalse("Activity should launch cleanly with Firebase initialized", activity.isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun `authScreen renders sign in button and creator credit`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            Lovex2Theme {
                AuthScreen(onAuthSuccess = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.created_by_credit)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `configErrorScreen displays recovery actions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            Lovex2Theme {
                ConfigErrorScreen(
                    bodyText = context.getString(R.string.config_error_firebase_body),
                    primaryButtonLabel = context.getString(R.string.config_error_retry),
                    onPrimaryClick = {},
                    secondaryButtonLabel = context.getString(R.string.config_error_close),
                    onSecondaryClick = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("config_error_primary_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("config_error_secondary_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `chatScreen handles multiple pending messages without duplicate key crash`() {
        val room = ChatRoom(
            id = "room_1",
            creatorUid = "user_a",
            inviteCode = "ABC123",
            title = "Nosotros",
            memberUids = listOf("user_a", "user_b"),
        )
        val pendingMessages = listOf(
            ChatMessage(id = "", senderUid = "user_a", senderName = "Ana", text = "Hola", createdAt = null),
            ChatMessage(id = "", senderUid = "user_a", senderName = "Ana", text = "Cómo estás?", createdAt = null),
        )
        composeTestRule.setContent {
            Lovex2Theme {
                ChatScreen(
                    room = room,
                    currentUserId = "user_a",
                    messagesState = UiState.Success(pendingMessages),
                    replyTarget = null,
                    onBack = {},
                    onSendMessage = { _, _ -> },
                    onSetReply = {},
                    onToggleReaction = { _, _ -> },
                    onUnsendMessage = {},
                    onUpdateRoomSettings = { _, _, _ -> },
                    onDeleteRoom = {},
                    onSyncPreJoinMessages = {},
                    onMarkRead = {},
                    onShowMessage = {},
                    onSuppressNextLock = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Hola").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cómo estás?").assertIsDisplayed()
    }

    @Test
    fun `pinLockManager and helpers operate safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = PinLockManager(context)
        manager.clearPin()
        assertFalse(manager.isPinEnabled())
        assertTrue(manager.setPin("2580"))
        assertTrue(manager.verifyPin("2580"))
        assertFalse(manager.verifyPin("0000"))
        assertEquals(false, manager.setPin("12"))
        manager.clearPin()

        // Must never throw on JVM or missing GMS/biometric hardware
        BiometricHelper.getStatus(context)
        createCredentialManagerSafely(context)
    }
}
