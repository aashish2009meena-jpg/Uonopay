package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `main activity launches and renders auth screen with firebase initialized`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val googleAppIdRes = context.resources.getIdentifier(
            "google_app_id",
            "string",
            context.packageName,
        )
        assertTrue("google_app_id resource should be generated from google-services.json", googleAppIdRes != 0)
        val webClientIdRes = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        assertTrue("default_web_client_id should be generated for Google Sign-In", webClientIdRes != 0)
        assertTrue("default_web_client_id should not be blank", context.getString(webClientIdRes).isNotBlank())
        assertNotNull("FirebaseApp should initialize cleanly", FirebaseApp.initializeApp(context))

        composeRule.waitForIdle()
        composeRule.onNodeWithText("UONO PAY").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_gmail_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_password_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_forgot_password_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_submit_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_google_button").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("auth_forgot_password_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("forgot_gmail_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_submit_button").performScrollTo().assertIsDisplayed()
    }
}
