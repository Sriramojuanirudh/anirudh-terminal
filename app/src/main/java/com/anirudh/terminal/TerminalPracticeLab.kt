package com.anirudh.terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class TerminalPracticeChallenge(
    val lessonId: String,
    val title: String,
    val prompt: String,
    val acceptedAnswers: Set<String>,
    val hint: String,
    val explanation: String
)

internal object TerminalPracticeCatalog {
    val challenges = listOf(
        TerminalPracticeChallenge("01", "Print a greeting", "Write a command that prints Hello, world! to the terminal.",
            setOf("echo Hello, world!", "echo \"Hello, world!\""), "Use the echo command followed by the message.",
            "echo prints the text that follows it. Quotes are useful when a message contains spaces or shell-sensitive characters."),
        TerminalPracticeChallenge("02", "Identify the shell", "Write a command that prints the SHELL environment variable.",
            setOf("echo \"\$SHELL\"", "printf '%s\\n' \"\$SHELL\""), "Read the SHELL variable using echo or printf.",
            "Environment variables are expanded by the shell when the dollar sign is not single-quoted."),
        TerminalPracticeChallenge("03", "Move to the parent folder", "Write the command that moves one directory level up.",
            setOf("cd .."), "Use cd with two dots.",
            "The special path .. refers to the parent directory."),
        TerminalPracticeChallenge("04", "Navigate to a spaced path", "Write a command to enter a folder named My Projects.",
            setOf("cd \"My Projects\"", "cd 'My Projects'"), "Put the folder name in matching quotes.",
            "Quoting keeps a path containing spaces together as one argument."),
        TerminalPracticeChallenge("05", "Create a practice folder", "Write a command to create a folder named practice.",
            setOf("mkdir practice"), "Use the make-directory command.",
            "mkdir creates a directory. Check the result with ls before using it."),
        TerminalPracticeChallenge("06", "Interrupt a foreground command", "Type the keyboard shortcut normally used to interrupt a foreground process.",
            setOf("Ctrl+C", "ctrl+c", "^C", "^c"), "Hold Ctrl and press the letter C.",
            "Ctrl+C sends an interrupt to the foreground process. It is not the same as closing the whole app."),
        TerminalPracticeChallenge("07", "Inspect PATH", "Write a command that prints the PATH environment variable.",
            setOf("echo \"\$PATH\"", "printf '%s\\n' \"\$PATH\""), "Use echo with the variable name prefixed by a dollar sign.",
            "PATH is a list of directories the shell searches when resolving executable names."),
        TerminalPracticeChallenge("08", "List hidden entries", "Write a command that lists files including hidden entries in a Unix-like shell.",
            setOf("ls -la", "ls -al"), "Use ls with the long-list and all-entries options.",
            "The -a option includes dotfiles; -l requests a detailed listing."),
        TerminalPracticeChallenge("09", "Filter piped text", "Write a command that sends the text alpha beta into grep and selects the line containing beta.",
            setOf("echo 'alpha beta' | grep beta", "printf 'alpha beta\\n' | grep beta"), "Connect echo or printf to grep using the pipe symbol.",
            "A pipe connects one process's standard output to the next process's standard input."),
        TerminalPracticeChallenge("10", "Redirect output to a file", "Write a command that writes the word hello into practice.txt, replacing that file's previous contents.",
            setOf("printf 'hello\\n' > practice.txt", "echo hello > practice.txt"), "Use the greater-than redirection operator with a disposable filename.",
            "The > operator creates or replaces the destination file. Never test it against important files."),
        TerminalPracticeChallenge("11", "Preview before deleting", "Write a harmless command that lists the contents of ./old-folder before any deletion is considered.",
            setOf("ls ./old-folder"), "Use ls. Do not use rm or a force option.",
            "Inspecting a target before changing it is a safer workflow than immediately deleting it."),
        TerminalPracticeChallenge("12", "Identify the current account", "Write a command that prints the current shell account name.",
            setOf("whoami"), "The command is a single word.",
            "whoami reports the effective user identity of the current process."),
        TerminalPracticeChallenge("13", "Inspect a script safely", "Write a read-only command that prints lines 1 through 120 of script.sh.",
            setOf("sed -n '1,120p' script.sh"), "Use sed with -n and a line range ending in p.",
            "This sed command prints a selected range without executing the script."),
        TerminalPracticeChallenge("14", "List visible processes", "Write a command that lists processes visible to the Android app's shell.",
            setOf("ps -A"), "Use ps with the all-processes option.",
            "Android may restrict process visibility. This command does not grant access to other apps."),
        TerminalPracticeChallenge("15", "Check filesystem space", "Write a command that displays filesystem space in human-readable units.",
            setOf("df -h"), "Use df with its human-readable option.",
            "df reports filesystem capacity and available space. It does not measure only this app's private files."),
        TerminalPracticeChallenge("16", "Check a Git installation", "Write a command that prints the installed Git version.",
            setOf("git --version"), "Use git followed by the version option.",
            "Version checks help confirm which tool is available before following a workflow."),
        TerminalPracticeChallenge("17", "Inspect file permissions", "Write a command that shows a detailed listing including Unix permission bits.",
            setOf("ls -l"), "Use the long-list option for ls.",
            "The long listing commonly shows permissions, ownership, size and modification time."),
        TerminalPracticeChallenge("18", "Set a temporary variable", "Write a shell command that sets APP_MODE to development for the current shell session.",
            setOf("export APP_MODE=development"), "Use export and an equals sign without spaces around it.",
            "Exported environment variables are passed to child processes started by that shell."),
        TerminalPracticeChallenge("19", "Review unstaged Git changes", "Write the Git command that displays unstaged changes in tracked files.",
            setOf("git diff"), "Use the diff subcommand without extra arguments.",
            "git diff shows changes not yet staged by default."),
        TerminalPracticeChallenge("20", "Create a feature branch", "Write a Git command that creates and switches to a branch named feature/docs.",
            setOf("git switch -c feature/docs"), "Use switch with -c followed by the new branch name.",
            "git switch -c creates a branch and checks it out. Run it inside a Git repository.")
    )

    private val byLesson = challenges.associateBy { it.lessonId }

    fun forLesson(lessonId: String): TerminalPracticeChallenge? = byLesson[lessonId]

    fun completedCount(completedIds: Set<String>): Int =
        challenges.count { it.lessonId in completedIds }
}

internal object TerminalPracticeEvaluator {
    fun normalize(answer: String): String = answer.trim().replace(Regex("\\s+"), " ")

    fun isCorrect(challenge: TerminalPracticeChallenge, answer: String): Boolean {
        if (answer.isBlank()) return false
        val submitted = normalize(answer)
        return challenge.acceptedAnswers.any { normalize(it) == submitted }
    }
}

@Composable
internal fun TerminalPracticePanel(
    profileId: String,
    challenge: TerminalPracticeChallenge,
    onProgressChanged: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(profileId) {
        context.getSharedPreferences("terminal_practice_$profileId", android.content.Context.MODE_PRIVATE)
    }
    var answer by rememberSaveable(profileId, challenge.lessonId) { mutableStateOf("") }
    var hintVisible by rememberSaveable(profileId, challenge.lessonId) { mutableStateOf(false) }
    var result by rememberSaveable(profileId, challenge.lessonId) { mutableStateOf<Boolean?>(null) }
    var attempts by remember(profileId, challenge.lessonId) {
        mutableIntStateOf(prefs.getInt("attempt_" + challenge.lessonId, 0))
    }
    var completed by remember(profileId, challenge.lessonId) {
        mutableStateOf(prefs.getStringSet("completed", emptySet())?.contains(challenge.lessonId) == true)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17263A)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("HANDS-ON PRACTICE", color = Color(0xFF65E6A5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(if (completed) "PASSED ✓" else "NOT YET PASSED",
                    color = if (completed) Color(0xFF65E6A5) else Color(0xFFB6C4D5), fontSize = 9.sp)
            }
            Text(challenge.title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(challenge.prompt, color = Color(0xFFD5DFEA), fontSize = 12.sp)
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it; result = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Type your command or answer") },
                minLines = 1,
                maxLines = 3,
                singleLine = false
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { hintVisible = !hintVisible }) {
                    Text(if (hintVisible) "HIDE HINT" else "SHOW HINT", color = Color(0xFFFFD779))
                }
                Text("ATTEMPTS: $attempts", color = Color(0xFF91A3B8), fontSize = 10.sp,
                    modifier = Modifier.padding(top = 12.dp))
            }
            if (hintVisible) {
                Text("HINT: " + challenge.hint, color = Color(0xFFFFD779), fontSize = 11.sp)
            }
            Button(
                onClick = {
                    attempts += 1
                    prefs.edit().putInt("attempt_" + challenge.lessonId, attempts).apply()
                    val passed = TerminalPracticeEvaluator.isCorrect(challenge, answer)
                    result = passed
                    if (passed) {
                        val done = prefs.getStringSet("completed", emptySet())?.toMutableSet() ?: mutableSetOf()
                        done.add(challenge.lessonId)
                        prefs.edit().putStringSet("completed", done).apply()
                        completed = true
                        onProgressChanged()
                    }
                },
                enabled = answer.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("CHECK MY ANSWER") }
            when (result) {
                true -> {
                    Text("Correct. You completed this practice drill.", color = Color(0xFF65E6A5), fontSize = 12.sp)
                    Text(challenge.explanation, color = Color(0xFFD5DFEA), fontSize = 11.sp)
                    Text("Accepted example: " + challenge.acceptedAnswers.first(),
                        color = Color(0xFFFFD779), fontSize = 10.sp)
                }
                false -> Text("Not quite. Re-read the task, use the hint if needed, and try again.",
                    color = Color(0xFFFFC078), fontSize = 11.sp)
                null -> Unit
            }
            Text(
                "Checked on this device only. This exercise does not execute commands or upload your answer.",
                color = Color(0xFF91A3B8), fontSize = 10.sp
            )
        }
    }
}
