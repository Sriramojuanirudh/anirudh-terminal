package com.anirudh.terminal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
                repeat(6) { tab ->
                    Button(
                        onClick = { selectedTab = tab },
                        modifier = Modifier.fillMaxWidth().testTag("workspace-tab-$tab")
                    ) {
                        Text("Workspace $tab")
                    }
                }

                stateHolder.SaveableStateProvider(selectedTab) {
                    var draft by rememberSaveable { mutableStateOf("") }
                    Button(onClick = { draft = "draft-$selectedTab" }) {
                        Text("Set draft $selectedTab")
                    }
                    Text(
                        text = draft,
                        modifier = Modifier.testTag("workspace-draft-$selectedTab")
                    )
                }
            }
        }

        repeat(6) { tab ->
            composeRule.onNodeWithTag("workspace-tab-$tab").performClick()
            composeRule.onNodeWithText("Set draft $tab").performClick()
            composeRule.onNodeWithTag("workspace-draft-$tab").assertTextEquals("draft-$tab")
        }

        repeat(6) { tab ->
            composeRule.onNodeWithTag("workspace-tab-$tab").performClick()
            composeRule.onNodeWithTag("workspace-draft-$tab").assertTextEquals("draft-$tab")
        }

        restorationTester.emulateSavedInstanceStateRestore()

        repeat(6) { tab ->
            composeRule.onNodeWithTag("workspace-tab-$tab").performClick()
            composeRule.onNodeWithTag("workspace-draft-$tab").assertTextEquals("draft-$tab")
        }
    }
}
