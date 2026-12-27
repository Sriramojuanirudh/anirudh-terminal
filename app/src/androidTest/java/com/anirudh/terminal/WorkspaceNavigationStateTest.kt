package com.anirudh.terminal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkspaceNavigationStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sixWorkspaceDraftsSurviveTabSwitchesAndSavedStateRestore() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            val stateHolder = rememberSaveableStateHolder()
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }

            Column {
                Row {
                    repeat(6) { tab ->
                        Button(onClick = { selectedTab = tab }) {
                            Text("Workspace $tab")
                        }
                    }
                }

                stateHolder.SaveableStateProvider(selectedTab) {
                    var draft by rememberSaveable { mutableStateOf("") }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth().testTag("workspace-input-$selectedTab"),
                        label = { Text("Workspace $selectedTab draft") }
                    )
                }
            }
        }

        repeat(6) { tab ->
            composeRule.onNodeWithText("Workspace $tab").performClick()
            composeRule.onNodeWithTag("workspace-input-$tab").performTextInput("draft-$tab")
        }

        // Visit every tab again before simulating saved-state recreation.
        repeat(6) { tab ->
            composeRule.onNodeWithText("Workspace $tab").performClick()
            composeRule.onNodeWithTag("workspace-input-$tab").assertTextEquals("draft-$tab")
        }

        restorationTester.emulateSaveRestore()

        repeat(6) { tab ->
            composeRule.onNodeWithText("Workspace $tab").performClick()
            composeRule.onNodeWithTag("workspace-input-$tab").assertTextEquals("draft-$tab")
        }
    }
}
