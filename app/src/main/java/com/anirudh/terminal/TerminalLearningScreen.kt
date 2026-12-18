package com.anirudh.terminal

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class TerminalLesson(
    val id: String, val level: String, val title: String, val explanation: String,
    val example: String, val practice: String, val question: String,
    val options: List<String>, val correct: Int, val reason: String
)

private val lessons = listOf(
    TerminalLesson("01","START","Terminal and shell basics","A terminal is the text interface. A shell interprets what you type and starts commands. A quiet command can still have succeeded.",
        "echo Hello, world!","Change the message and run it.","What interprets your command?",listOf("Shell","Wallpaper","Battery"),0,"The shell reads command text and launches programs."),
    TerminalLesson("02","START","Identify your environment","Windows commonly uses PowerShell or CMD; macOS commonly uses Zsh; Linux commonly uses Bash. Android apps often use /system/bin/sh. Syntax and available tools differ.",
        "PowerShell: \$PSVersionTable\nBash/Zsh: echo \$SHELL\nCMD: ver","Identify the shell before copying a tutorial command.","Are all shell commands interchangeable?",listOf("Yes","No, syntax and tools differ","Only at night"),1,"Each shell has its own syntax and built-ins."),
    TerminalLesson("03","BEGINNER","Navigate folders","pwd prints the current folder; ls lists entries; cd changes folder in Bash/Zsh. PowerShell uses Get-Location, Get-ChildItem and Set-Location.",
        "Bash/Zsh: pwd; ls; cd ..\nPowerShell: Get-Location; Get-ChildItem","Move one level up, then print the current location.","Which Bash command prints the current directory?",listOf("cd","pwd","echo"),1,"pwd prints the working directory."),
    TerminalLesson("04","BEGINNER","Paths and spaces","A path identifies a file or folder. Spaces can split one path into several arguments unless quoted. Case sensitivity depends on the filesystem.",
        "cd \"My Projects\"","Try tab completion and quote paths containing spaces.","How do you safely pass a path with spaces?",listOf("Quote the path","Delete spaces from the folder","Use sudo"),0,"Quotes keep the path together as one argument."),
    TerminalLesson("05","BEGINNER","Typos and silent feedback","Commands may produce no output after success. Linux/macOS paths are often case-sensitive; Windows is usually case-insensitive by default. Tab completion reduces mistakes.",
        "mkdir practice\nls","Create a harmless test folder, then verify it exists.","Does no output always mean failure?",listOf("Yes","No, success can be quiet","It means root"),1,"Many commands are silent when they succeed."),
    TerminalLesson("06","FOUNDATION","Stop a running command","Long-running commands such as ping or a server can keep running. Ctrl+C normally sends an interrupt to the foreground process. Ctrl+Z suspends on many Unix shells; it is not the same as stopping.",
        "ping example.com","Start a short ping and stop it with Ctrl+C.","What usually interrupts a foreground command?",listOf("Ctrl+C","Ctrl+V","Caps Lock"),0,"Ctrl+C sends an interrupt signal in common terminal environments."),
    TerminalLesson("07","FOUNDATION","PATH and command not found","A command-not-found error often means the program is not installed or its executable directory is missing from PATH. Windows may say a command is not recognized.",
        "Bash/Zsh: echo \$PATH\nPowerShell: \$env:Path\nCMD: echo %PATH%","Check whether a tool exists before changing PATH.","What should you check first?",listOf("Installation and PATH","Screen brightness","Wallpaper"),0,"Verify the tool is installed and its location is in PATH."),
    TerminalLesson("08","FOUNDATION","Shell syntax differences","PowerShell uses cmdlets and \$variables; Bash/Zsh use Unix commands and shell variables; CMD has older batch syntax. A pipeline or variable expression may not translate directly.",
        "PowerShell: Get-ChildItem\nBash/Zsh: ls -la\nCMD: dir","Use documentation for the shell you actually opened.","What is the safest response to syntax mismatch?",listOf("Use that shell's docs","Paste more commands","Run as admin"),0,"Match the example to the active shell."),
    TerminalLesson("09","INTERMEDIATE","Pipes and text search","A pipe sends one command's output into another command. grep is common on Unix-like systems; PowerShell also has Select-String.",
        "Bash: echo 'alpha beta' | grep beta\nPowerShell: 'alpha beta' | Select-String beta","Search for a different word and compare the results.","What does a pipe connect?",listOf("Output to input","Battery to CPU","Two folders"),0,"A pipe connects standard output to standard input."),
    TerminalLesson("10","INTERMEDIATE","Redirect output carefully","The > operator writes output and can overwrite a file; >> appends in Bash/Zsh. Redirection syntax and behavior can vary in PowerShell and CMD.",
        "printf 'hello\\n' > practice.txt\ncat practice.txt","Use only a disposable test filename and inspect it after writing.","Which Unix redirection appends?",listOf(">",">>","|"),1,">> appends rather than replacing the file."),
    TerminalLesson("11","INTERMEDIATE","Deletion and recovery","rm and Remove-Item can permanently delete files without using Trash or Recycle Bin. Recursive and force options can make mistakes severe.",
        "Preview first: ls ./old-folder","Never practise destructive commands on real data. Back up and verify the exact target.","Why is rm -rf risky?",listOf("It can recursively delete without Trash","It improves speed","It creates backups"),0,"Recursive force deletion can remove a large tree immediately."),
    TerminalLesson("12","INTERMEDIATE","Privileges and sudo","sudo or an Administrator shell can change system-wide resources. Elevated permissions magnify mistakes; they do not make a command trustworthy.",
        "Linux/macOS: whoami\nPowerShell: whoami","Run normal-user commands first. Learn what a task needs before elevating.","What is the default privilege level to prefer?",listOf("Normal user","Administrator always","Root always"),0,"Use least privilege and elevate only for a justified task."),
    TerminalLesson("13","ADVANCED","Inspect unknown scripts safely","A command that downloads and pipes a script into sh executes remote content immediately. Read source, verify its publisher and understand its effects first.",
        "Safer first step: download source for inspection, do not pipe directly to a shell.","Describe what each line would do before executing any script.","Should you blindly run curl URL | sh?",listOf("No, inspect and verify first","Yes, always","Only as root"),0,"Remote scripts can change or exfiltrate data."),
    TerminalLesson("14","ADVANCED","Processes and runaway work","Unbounded loops, servers and repeated builds can consume CPU, memory and battery. Inspect a process before terminating it.",
        "Bash/Zsh/Linux: ps -ef\nPowerShell: Get-Process","Use Ctrl+C for a foreground task; inspect background processes carefully.","What is a sensible first action for a stuck foreground task?",listOf("Ctrl+C","Delete the project","Run as admin"),0,"Interrupt the foreground command and inspect before taking further action."),
    TerminalLesson("15","ADVANCED","Disk usage and cache cleanup","Build tools and package managers keep caches and generated folders such as .gradle, build or node_modules. They can grow, but deleting the wrong folder can remove useful data.",
        "Linux/macOS: df -h\nPowerShell: Get-PSDrive","Check storage first; use documented cache-clean commands and protect source files.","What should you do before clearing caches?",listOf("Check what is safe to remove","Delete every hidden folder","Disable backups"),0,"Know the folder's purpose and use the tool's cleanup workflow."),
    TerminalLesson("16","ADVANCED","Reproducible developer workflow","Different machines have different tool versions and environment variables. Record prerequisites, use lockfiles or project-local environments, and keep configuration simple.",
        "git --version\npython --version","Record the tool versions used by a project. Add tools only when needed.","What helps a project work consistently across machines?",listOf("Documented versions and locked dependencies","More random aliases","Admin mode"),0,"Reproducible versions reduce machine-to-machine surprises.")
)

@Composable
internal fun TerminalLearningScreen(profileId: String) {
    val context = LocalContext.current
    val prefs = remember(profileId) {
        context.getSharedPreferences("terminal_learning_$profileId", android.content.Context.MODE_PRIVATE)
    }
    val legacyPrefs = remember {
        context.getSharedPreferences("terminal_learning", android.content.Context.MODE_PRIVATE)
    }
    val completed = remember(profileId) { mutableStateListOf<String>().apply {
        val saved = prefs.getStringSet("completed_lessons", null)
        val initial = saved ?: (legacyPrefs.getStringSet("completed_lessons", emptySet()) ?: emptySet())
        addAll(initial)
        if (saved == null && initial.isNotEmpty()) {
            prefs.edit().putStringSet("completed_lessons", initial.toSet()).apply()
        }
    } }
    val expanded = remember { mutableStateListOf("01") }
    val answers = remember { mutableStateMapOf<String, Int>() }
    val progress = completed.size.toFloat() / lessons.size.toFloat()
    val xp = completed.size * 50
    val learnerLevel = (xp / 150) + 1
    val xpIntoLevel = xp % 150
    val earnedBadges = buildList {
        if (completed.size >= 1) add("FIRST COMMAND")
        if (completed.size >= 4) add("COMMAND EXPLORER")
        if (completed.size >= 8) add("SHELL NAVIGATOR")
        if (completed.size >= 12) add("DEBUG DETECTIVE")
        if (completed.size == lessons.size) add("TERMINAL MASTER")
    }

    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("TERMINAL QUEST", color = Color(0xFF65E6A5), fontSize = 11.sp, letterSpacing = 1.5.sp)
        Text("Learn. Practise. Level up.", color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Text("Build real terminal skills through short missions, safe practice and knowledge checks. Earn XP for mastering each module.",
            color = Color(0xFFB6C4D5), style = MaterialTheme.typography.bodyMedium)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17263A))) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LEVEL $learnerLevel", color = Color(0xFF65E6A5), style = MaterialTheme.typography.titleLarge)
                    Text("$xp XP", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                LinearProgressIndicator(progress = { xpIntoLevel / 150f }, modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFFFC857), trackColor = Color(0xFF26364A))
                Text("$xpIntoLevel / 150 XP to next level • +50 XP per completed module",
                    color = Color(0xFFB6C4D5), fontSize = 11.sp)
                if (earnedBadges.isNotEmpty()) {
                    Text("ACHIEVEMENTS", color = Color(0xFFFFC857), fontSize = 10.sp, letterSpacing = 1.sp)
                    earnedBadges.chunked(2).forEach { rowBadges ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowBadges.forEach { badge ->
                                Surface(color = Color(0xFF26364A), shape = MaterialTheme.shapes.small) {
                                    Text("★ $badge", color = Color(0xFFFFD779), fontSize = 9.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                } else {
                    Text("Your first achievement is waiting. Complete your first mission.",
                        color = Color(0xFFB6C4D5), fontSize = 11.sp)
                }
            }
        }
        Text("TERMINAL LEARNING PATH", color = Color(0xFF65E6A5), fontSize = 11.sp, letterSpacing = 1.5.sp)
        Text("From first command to confident workflows", color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Text("Sixteen guided modules for Windows PowerShell/CMD, macOS Zsh and Linux Bash, with Android shell notes. Learn safely through examples and quizzes.",
            color = Color(0xFFB6C4D5), style = MaterialTheme.typography.bodyMedium)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101A29))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${completed.size} of ${lessons.size} modules passed", color = Color.White)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF65E6A5), trackColor = Color(0xFF26364A))
                Text("Answer correctly to complete a mission. Progress and XP stay on this device.", color = Color(0xFF91A3B8), fontSize = 11.sp)
            }
        }
        lessons.forEach { item ->
            val done = item.id in completed
            val open = item.id in expanded
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101A29))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("MODULE ${item.id} • ${item.level}", color = Color(0xFF65E6A5), fontSize = 10.sp)
                        Text(if (done) "CLEARED ✓  +50 XP" else "MISSION READY", color = if (done) Color(0xFFFFD779) else Color(0xFFB6C4D5), fontSize = 10.sp)
                    }
                    Text(item.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { if (open) expanded.remove(item.id) else expanded.add(item.id) }) {
                        Text(if (open) "Hide module ▲" else "Open module ▼", color = Color(0xFF65E6A5))
                    }
                    if (open) {
                        Text(item.explanation, color = Color(0xFFB6C4D5), style = MaterialTheme.typography.bodyMedium)
                        Text("EXAMPLE PANEL", color = Color(0xFF65E6A5), fontSize = 10.sp)
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17263A))) {
                            Text(item.example, color = Color(0xFFE5EDF7), fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(12.dp))
                        }
                        Text("PRACTICE", color = Color(0xFF65E6A5), fontSize = 10.sp)
                        Text(item.practice, color = Color(0xFFB6C4D5), style = MaterialTheme.typography.bodySmall)
                        Text("KNOWLEDGE CHECK", color = Color(0xFF65E6A5), fontSize = 10.sp)
                        Text(item.question, color = Color.White)
                        item.options.forEachIndexed { index, option ->
                            OutlinedButton(onClick = { answers[item.id] = index }, modifier = Modifier.fillMaxWidth()) {
                                Text((if (answers[item.id] == index) "●  " else "○  ") + option, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        val answer = answers[item.id]
                        if (answer != null) {
                            val correct = answer == item.correct
                            Text(if (correct) "Correct. Module passed." else "Not quite. Review the lesson and try again.",
                                color = if (correct) Color(0xFF65E6A5) else Color(0xFFFFC078))
                            if (correct) Text(item.reason, color = Color(0xFFB6C4D5), style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = {
                            if (answer == item.correct && !done) {
                                completed.add(item.id)
                                prefs.edit().putStringSet("completed_lessons", completed.toSet()).apply()
                            } else if (done) {
                                completed.remove(item.id)
                                prefs.edit().putStringSet("completed_lessons", completed.toSet()).apply()
                            }
                        }, enabled = answer == item.correct || done, modifier = Modifier.fillMaxWidth()) {
                            Text(if (done) "RESET MISSION" else "CLAIM 50 XP")
                        }
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF101A29))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("5 GOLDEN RULES", color = Color(0xFF65E6A5), fontSize = 11.sp)
                listOf(
                    "Know your operating system and active shell.",
                    "Check spelling, paths and quoting before Enter.",
                    "Never run unknown commands or scripts blindly.",
                    "Use normal permissions; elevate only when justified.",
                    "Back up data, inspect processes and clean only known caches."
                ).forEachIndexed { index, rule -> Text("${index + 1}. $rule", color = Color(0xFFD5DFEA), style = MaterialTheme.typography.bodySmall) }
            }
        }
        Text("The examples are educational. The app's Android /system/bin/sh is not PowerShell, CMD, Zsh or Bash; command availability and permissions vary by device.",
            color = Color(0xFF91A3B8), fontSize = 11.sp)
    }
}
