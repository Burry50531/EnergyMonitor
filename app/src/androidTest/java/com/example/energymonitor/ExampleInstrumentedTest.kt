package com.example.energymonitor

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import org.junit.Rule
import org.junit.Test

import com.example.energymonitor.ui.theme.EnergyMonitorTheme

class ExampleInstrumentedTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun loginScreen_displaysMainElements() {
        composeTestRule.setContent {
            EnergyMonitorTheme {
                LoginScreen(
                    authError = null,
                    onLogin = { _, _ -> },
                    onRegister = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("Energy Monitor")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Система моніторингу енергоспоживання")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Електронна пошта")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Пароль")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Увійти")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Зареєструватися")
            .assertIsDisplayed()
    }

    @Test
    fun loginScreen_emptyEmail_showsValidationError() {
        composeTestRule.setContent {
            EnergyMonitorTheme {
                LoginScreen(
                    authError = null,
                    onLogin = { _, _ -> },
                    onRegister = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("Увійти")
            .performClick()

        composeTestRule
            .onNodeWithText("Введіть коректну електронну пошту")
            .assertIsDisplayed()
    }

    @Test
    fun loginScreen_registerButton_canBeClicked() {
        var registerClicked = false

        composeTestRule.setContent {
            EnergyMonitorTheme {
                LoginScreen(
                    authError = null,
                    onLogin = { _, _ -> },
                    onRegister = {
                        registerClicked = true
                    }
                )
            }
        }

        composeTestRule
            .onNodeWithText("Зареєструватися")
            .performClick()

        assert(registerClicked)
    }
}