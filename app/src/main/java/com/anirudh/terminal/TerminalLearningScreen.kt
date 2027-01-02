package com.anirudh.terminal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate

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
        "git --version\npython --version","Record the tool versions used by a project. Add tools only when needed.","What helps a project work consistently across machines?",listOf("Documented versions and locked dependencies","More random aliases","Admin mode"),0,"Reproducible versions reduce machine-to-machine surprises."),

    TerminalLesson("17","PRO","File permissions and ownership","Unix-like permissions describe read, write and execute access for owner, group and others. Android app sandboxing adds a separate OS-level boundary; chmod cannot grant access outside that boundary.",
        "ls -l\nstat ./script.sh","Inspect permissions on a file you own. Explain what each permission class can do.","What does execute permission allow for a regular script file?",listOf("Run it when its interpreter and environment permit","Read every file on the device","Bypass Android sandboxing"),0,"Execute permission allows execution; it does not bypass the Android application sandbox."),
    TerminalLesson("18","PRO","Environment variables and configuration","Environment variables pass configuration to child processes. Keep secrets out of command history, screenshots and logs. Prefer scoped variables and documented configuration files.",
        "export APP_MODE=development\nprintf '%s\\n' \"\$APP_MODE\"","Set a temporary non-secret variable and inspect it in the current shell.","What is a primary use of environment variables?",listOf("Pass configuration to processes","Encrypt every file automatically","Grant root privileges"),0,"Environment variables provide process configuration, not encryption or elevated permissions."),
    TerminalLesson("19","PRO","Git foundations and safe commits","Git records project history as commits. A useful workflow checks status, reviews the diff, stages intended files and commits with a clear message. Never commit credentials.",
        "git status\ngit diff\ngit add README.md\ngit commit -m \"Update README\"","Create a practice repository and inspect the diff before staging.","Which command shows unstaged changes?",listOf("git diff","git push","git log --all --oneline"),0,"git diff shows changes not yet staged by default."),
    TerminalLesson("20","PRO","Branches, merges and conflicts","Branches let work progress independently. A merge combines histories; conflicts require a human to choose the intended final content. Test after resolving conflicts.",
        "git switch -c feature/docs\ngit status","Create a branch, change a disposable file and compare it with the main branch.","What causes a merge conflict?",listOf("Overlapping changes Git cannot safely combine","A successful push","A clean working tree"),0,"Conflicting edits need an explicit resolution."),
    TerminalLesson("21","PRO","Package managers and supply chain","Package managers install and update software from configured repositories. Check package names, maintainers, versions and permissions. Prefer pinned, trusted dependencies and review install scripts.",
        "python -m pip --version\n# inspect package metadata before installing","Find the official documentation for a package before adding it to a project.","What is a safer dependency practice?",listOf("Use trusted sources and reviewed versions","Install similarly named packages at random","Run every install script as root"),0,"Trusted sources and reviewed versions reduce dependency supply-chain risk."),
    TerminalLesson("22","PRO","Python environments and reproducibility","Virtual environments isolate project dependencies. A lock or requirements file records versions so another machine can reproduce the environment more reliably.",
        "python -m venv .venv\n. .venv/bin/activate","Create a disposable environment and record the Python version. Android shell paths may differ.","Why use a virtual environment?",listOf("Isolate project dependencies","Make Python code automatically secure","Replace the operating system"),0,"Isolation reduces dependency conflicts between projects."),
    TerminalLesson("23","PRO","Shell scripting and safe inputs","Scripts automate repeated tasks. Validate arguments, quote variable expansions, use predictable paths and handle failures. Never build commands by concatenating untrusted input.",
        "name=\"student notes\"\nprintf 'Folder: %s\\n' \"\$name\"","Write a script that prints a supplied name without evaluating it as shell code.","Why quote variable expansions?",listOf("Preserve arguments and reduce word-splitting/globbing bugs","Make commands run as root","Hide the script from antivirus"),0,"Quoting keeps a value together as an argument and prevents unintended glob expansion."),
    TerminalLesson("24","PRO","Processes, signals and job control","Processes have IDs and lifecycles. Signals request actions; SIGTERM allows cleanup while SIGKILL cannot be caught. Inspect ownership and impact before stopping a process.",
        "ps -o pid,comm\n# inspect before using kill","Start a harmless foreground process and stop it with Ctrl+C.","Which signal gives a process a chance to clean up?",listOf("SIGTERM","SIGKILL","SIGSTOP"),0,"SIGTERM requests termination and can be handled for cleanup."),
    TerminalLesson("25","ADVANCED","Debugging with exit codes and logs","A reliable debugging loop reproduces the issue, captures the exact error, checks exit status, narrows the cause and verifies the fix. Redact tokens and personal data from logs.",
        "command_that_may_fail\nprintf 'exit=%s\\n' \"$?\"","Run a harmless failing command and inspect its exit status.","What should a useful bug report include?",listOf("Reproduction steps and exact redacted error","Only a guess about the cause","Passwords and access tokens"),0,"Reproducible steps and safe diagnostic output make failures actionable."),
    TerminalLesson("26","ADVANCED","Networking fundamentals for developers","IP addresses identify network interfaces, ports identify service endpoints, DNS maps names to addresses and TLS protects connections when correctly configured.",
        "getent hosts example.com\n# availability depends on the shell image","Explain the difference between a hostname, IP address and port.","What does DNS primarily do?",listOf("Resolve names to network records","Encrypt every file on disk","Assign Android app permissions"),0,"DNS resolves domain names to records such as IP addresses."),
    TerminalLesson("27","ADVANCED","SSH and remote access safety","SSH provides encrypted remote login and file transfer. Verify host keys, protect private keys, use passphrases and never paste private keys into chat or repositories.",
        "ssh-keygen -t ed25519","Read the SSH client documentation and learn how known_hosts protects against impersonation.","What should you do when a server host key unexpectedly changes?",listOf("Stop and verify the server identity","Ignore the warning automatically","Upload your private key"),0,"An unexpected host-key change may indicate a rebuilt server or an interception risk."),
    TerminalLesson("28","ADVANCED","Build systems and dependency caches","Build tools transform source into artifacts. Incremental builds reuse valid outputs; stale caches can cause confusing failures. Clean only generated outputs using documented commands.",
        "./gradlew tasks\n./gradlew assembleDebug","Inspect available Gradle tasks before running a build.","What is the purpose of an incremental build?",listOf("Reuse valid work to avoid rebuilding everything","Delete source files after compiling","Disable all tests"),0,"Incremental builds improve efficiency by reusing up-to-date outputs."),
    TerminalLesson("29","ADVANCED","Testing and test design","Unit tests isolate small units; integration tests check component interactions; end-to-end tests exercise complete user flows. Tests should be deterministic and cover failure paths.",
        "./gradlew test\n./gradlew connectedAndroidTest","Write one test for a normal case and one for invalid input.","What do integration tests primarily verify?",listOf("Interactions between components","Only a single pure function","The app icon appearance"),0,"Integration tests check whether connected components work together."),
    TerminalLesson("30","PRO MAX","CI pipelines and release quality","Continuous integration builds and tests each change. Release pipelines should use protected signing secrets, reproducible dependencies, artifact checks and staged rollout. Never store signing keys in source control.",
        "git status\n# inspect CI results before releasing","Design a pipeline that blocks release when tests fail.","Where should production signing secrets live?",listOf("Protected CI secret storage","A public Git repository","A screenshot in project docs"),0,"Protected secret storage limits access and avoids leaking signing material."),
    TerminalLesson("31","PRO MAX","Android sandbox, permissions and storage","Android assigns each app an isolated UID and private storage area. Runtime permissions are capability grants, not a reason to request unrelated data. Prefer the Storage Access Framework for user-selected files.",
        "adb shell dumpsys package com.example.app","Inspect your own app's declared permissions and justify each one.","What is the least-privilege approach?",listOf("Request only capabilities needed for a clear feature","Request every permission at first launch","Use accessibility service for unrelated tasks"),0,"Least privilege reduces exposure and builds user trust."),
    TerminalLesson("32","PRO MAX","Production engineering and incident response","Production readiness includes observability with consent, secure updates, rollback plans, crash triage, data migration and clear user communication. Measure performance on real devices rather than guessing.",
        "Release checklist: tests, signing, permissions, backup, rollback, privacy review","Create a release checklist for a small app and identify one rollback condition.","What is a rollback plan for?",listOf("Recover quickly from a harmful release","Increase app permissions","Hide failed tests"),0,"A rollback plan restores a known-good version when a release causes harm."),
    TerminalLesson("33","FOUNDATION","Programming logic and algorithms","An algorithm is a finite sequence of clear steps. Control flow uses sequence, selection and iteration to solve problems.",
        "if score >= 50: print(\"Pass\")","Write steps to decide whether a number is even or odd before coding.","Which structure repeats a block while a condition holds?",listOf("Loop","Variable","Comment"),0,"A loop repeats instructions while its condition or iteration rule allows."),
    TerminalLesson("34","FOUNDATION","Variables, types and data","Variables name values. Types describe the kind of data, such as integers, floating-point numbers, strings and booleans. Languages differ in how types are checked.",
        "count = 3\nname = \"Anirudh\"\nactive = True","Choose suitable types for a person's age, display name and account-active flag.","Which type represents a true-or-false value?",listOf("Boolean","String","Float"),0,"A Boolean represents one of two truth values."),
    TerminalLesson("35","FOUNDATION","Functions and modular code","Functions package reusable behavior behind a name and optional parameters. Small functions with clear inputs and outputs are easier to test.",
        "def add(a, b):\n    return a + b","Write a function that converts minutes into seconds.","What is a function parameter?",listOf("An input name in a function definition","A folder permission","A compiled app"),0,"Parameters receive values supplied when a function is called."),
    TerminalLesson("36","FOUNDATION","Collections and data structures","Lists, arrays, maps and sets organize values. Choose structures based on access patterns, uniqueness and ordering requirements.",
        "names = [\"Ada\", \"Grace\"]\nuser = {\"name\": \"Ada\"}","Model a shopping list and a lookup from product ID to product name.","Which structure is designed for key-value lookup?",listOf("Map or dictionary","Stack trace","Boolean"),0,"Maps and dictionaries associate keys with values."),
    TerminalLesson("37","FOUNDATION","Errors, exceptions and debugging","Syntax errors prevent parsing; runtime errors occur during execution; logic errors produce incorrect results. Handle expected failures without hiding useful diagnostics.",
        "try:\n    value = int(\"42\")\nexcept ValueError:\n    print(\"Invalid number\")","Describe how you would distinguish a syntax error from a logic error.","Which error produces a wrong result while the program still runs?",listOf("Logic error","Syntax error","Missing compiler"),0,"A logic error is a flaw in the program's reasoning or algorithm."),
    TerminalLesson("38","PROGRAMMING","Object-oriented programming","Objects combine state and behavior. Classes define a structure; instances are objects created from that class. Use composition when it keeps responsibilities clearer.",
        "class Counter:\n    def __init__(self):\n        self.value = 0","Model a simple counter with one state field and an increment operation.","What is an instance?",listOf("An object created from a class","A source-code comment","A package registry"),0,"An instance is a concrete object created from a class."),
    TerminalLesson("39","PROGRAMMING","Java fundamentals and JVM","Java source is compiled to bytecode that runs on a compatible Java Virtual Machine. Types, classes, methods and access modifiers structure Java programs.",
        "javac Main.java\njava Main","Compile and run a minimal Hello World program when a JDK is available.","What executes Java bytecode?",listOf("Java Virtual Machine","CSS engine","Git server"),0,"The JVM executes Java bytecode."),
    TerminalLesson("40","PROGRAMMING","Kotlin fundamentals for Android","Kotlin is statically typed and interoperates with Java. Null safety distinguishes nullable and non-nullable types, reducing many accidental null-reference errors.",
        "val name: String = \"Anirudh\"\nval nickname: String? = null","Explain why a nullable type uses a question mark.","What does String? mean in Kotlin?",listOf("The value may be null","The value is always encrypted","The value is a list"),0,"The question mark marks a nullable type."),
    TerminalLesson("41","WEB","HTML structure and accessibility","HTML gives web content semantic structure. Headings, landmarks, labels and meaningful alternative text improve navigation for people and assistive technology.",
        "<main>\n  <h1>My project</h1>\n  <button>Save</button>\n</main>","Sketch a semantic page with header, main content and footer.","What is HTML primarily responsible for?",listOf("Document structure and meaning","Database transactions","Server encryption"),0,"HTML describes the structure and semantics of web content."),
    TerminalLesson("42","WEB","CSS layout and responsive design","CSS controls presentation. Flexbox and Grid solve common layouts; media queries adapt presentation to screen characteristics. Test narrow screens and text scaling.",
        "display: grid;\ngrid-template-columns: repeat(auto-fit, minmax(220px, 1fr));","Design a card layout that adapts to narrow and wide screens.","Which CSS tool is intended for two-dimensional layouts?",listOf("CSS Grid","HTML form","SQL JOIN"),0,"CSS Grid provides row and column based layout."),
    TerminalLesson("43","WEB","JavaScript and browser events","JavaScript adds behavior to web pages. Events report user actions; event handlers should validate input and update the interface without trusting client-side checks for security.",
        "button.addEventListener(\"click\", () => {\n  console.log(\"Clicked\");\n});","Describe what should happen after a user submits an empty form.","Where should security-critical validation occur?",listOf("On the server as well as useful client checks","Only in CSS","Only in the button label"),0,"Client checks improve usability, but a server must enforce security rules."),
    TerminalLesson("44","WEB","Browser storage and privacy","Cookies, localStorage and sessionStorage have different lifetimes and security properties. Never store passwords, long-lived secrets or sensitive tokens in browser-readable storage.",
        "localStorage.setItem(\"theme\", \"dark\");","Choose a harmless preference that could be stored locally.","Which item should not be stored in localStorage?",listOf("A long-lived authentication secret","A theme preference","A dismissed-tip flag"),0,"JavaScript-readable storage is exposed to script running in the page."),
    TerminalLesson("45","DATABASE","Relational database design","Relational databases organize data into tables with rows and columns. Primary keys identify rows; foreign keys express relationships and help enforce referential integrity.",
        "CREATE TABLE users (\n  id INTEGER PRIMARY KEY,\n  name TEXT NOT NULL\n);","Design a table for products with a unique ID and required name.","What does a primary key provide?",listOf("A unique row identifier","Automatic encryption of all columns","A web page layout"),0,"A primary key uniquely identifies each row in a table."),
    TerminalLesson("46","DATABASE","SQL queries and joins","SQL retrieves and changes relational data. WHERE filters rows; ORDER BY sorts results; JOIN combines related rows using a relationship.",
        "SELECT name FROM products WHERE price > 100 ORDER BY price;","Write a query that returns the names of active users.","What does an INNER JOIN return?",listOf("Rows with matching join values in both inputs","Every possible row combination","Only database passwords"),0,"An INNER JOIN keeps rows that satisfy the join condition on both sides."),
    TerminalLesson("47","DATABASE","Transactions and data integrity","A transaction groups operations into an all-or-nothing unit. ACID describes atomicity, consistency, isolation and durability.",
        "BEGIN;\nUPDATE wallets SET balance = balance - 10 WHERE id = 1;\nCOMMIT;","Explain why a money transfer should update both accounts in one transaction.","What does atomicity mean?",listOf("All transaction operations succeed or none do","Every query runs faster","Data is stored as images"),0,"Atomicity prevents a partial transaction from being committed."),
    TerminalLesson("48","API","HTTP methods and status codes","HTTP methods communicate intent: GET retrieves, POST submits or creates, PUT replaces, PATCH partially updates and DELETE requests removal. Status codes describe outcomes.",
        "GET /api/products\nPOST /api/orders","Choose a method for retrieving a product without changing server state.","Which status class represents a successful response?",listOf("2xx","4xx","5xx"),0,"The 2xx class indicates successful processing."),
    TerminalLesson("49","API","REST API design and JSON","A REST-style API exposes resources through consistent URLs and HTTP semantics. JSON is a common data format; validate shape, types and size at trust boundaries.",
        "{\"id\": 7, \"name\": \"Keyboard\"}","Design a response shape for one product, including ID, name and price.","What is JSON commonly used for in APIs?",listOf("Structured data exchange","Encrypting network traffic by itself","Compiling Kotlin source"),0,"JSON represents structured data; transport security is a separate concern."),
    TerminalLesson("50","SECURITY","Authentication and authorization","Authentication establishes who a user is; authorization decides what that user may do. Apply least privilege and enforce access checks on the server for every protected resource.",
        "User identity != permission to access every record","Explain why changing a client-side role label must not grant admin access.","What is authorization?",listOf("Deciding what an authenticated identity may access","Proving a person's identity","Compressing a database"),0,"Authorization evaluates permissions for a requested action or resource."),
    TerminalLesson("51","SECURITY","Web security and input validation","Treat external input as untrusted. Parameterized SQL prevents input from becoming query syntax; output encoding and context-aware protections reduce injection and script risks.",
        "SELECT * FROM users WHERE id = ?","Explain why string-concatenated SQL is dangerous.","What is a parameterized query designed to prevent?",listOf("Input being interpreted as SQL syntax","All network outages","Slow screen refresh"),0,"Parameters keep supplied values separate from SQL command structure."),
    TerminalLesson("52","SECURITY","Cryptography and secret management","Use established cryptographic libraries and protocols. Hashing is not encryption; passwords should use dedicated password-hashing schemes, while secrets need controlled storage and rotation.",
        "Never invent your own encryption algorithm.","Choose the right high-level tool for password verification rather than reversible storage.","Which is appropriate for storing password verifiers?",listOf("A salted password-hashing scheme","Plaintext in a config file","Base64 encoding"),0,"Password hashing is intentionally costly and designed for password verification."),
    TerminalLesson("53","ENGINEERING","Software architecture and separation of concerns","Architecture separates responsibilities and defines boundaries between UI, domain logic and data access. Prefer clear interfaces and avoid coupling unrelated components.",
        "UI → domain use case → repository interface","Draw a simple flow for saving a user preference.","What is a benefit of separation of concerns?",listOf("Changes remain more localized and testable","Every file must contain all logic","It removes the need for tests"),0,"Clear boundaries reduce coupling and make components easier to test."),
    TerminalLesson("54","ENGINEERING","Code review and maintainability","Code review checks correctness, readability, security and maintainability. Small focused changes and descriptive commits make review and rollback easier.",
        "git diff --check\ngit diff","Review a small change for edge cases and unintended files.","What makes a code review easier?",listOf("Small focused changes with context","One huge unrelated commit","Hidden generated binaries"),0,"Focused changes make intent and risks easier to inspect."),
    TerminalLesson("55","ENGINEERING","Performance profiling and optimization","Measure before optimizing. Profilers help identify CPU, memory, network and rendering bottlenecks. Optimize the measured hot path and rerun the same workload.",
        "Record baseline → profile → change → measure again","Choose one measurable metric for a slow screen.","Why profile before optimizing?",listOf("To locate the actual bottleneck","To make code longer","To avoid testing"),0,"Profiling replaces guesses with evidence about where time or resources are spent."),
    TerminalLesson("56","CLOUD","Containers and reproducible environments","Containers package an application with its user-space dependencies while sharing the host kernel. Images should be minimal, pinned and scanned; containers are not a complete security boundary.",
        "docker build -t sample-app .","Explain why a container image tag alone may not guarantee reproducibility.","What does a container generally share with its host?",listOf("The host operating-system kernel","The host's private files automatically","Every user password"),0,"Containers typically share the host kernel while isolating processes and filesystems."),
    TerminalLesson("57","CLOUD","Cloud fundamentals and deployment","Cloud services provide compute, storage and networking with different responsibility models. Secure deployment requires identity controls, backups, monitoring and cost limits.",
        "Plan: build → test → deploy → monitor → rollback","List the minimum checks before exposing a new service publicly.","Why set cloud budget alerts and limits?",listOf("To detect and constrain unexpected spending","To improve source-code formatting","To replace authentication"),0,"Usage and misconfiguration can create unexpected costs."),
    TerminalLesson("58","DEVOPS","Observability: logs, metrics and traces","Logs record events, metrics summarize measurements over time and traces connect work across services. Avoid logging secrets or unnecessary personal data.",
        "Track request latency, error rate and resource use","Choose a metric that can reveal a rising API failure rate.","What do distributed traces help explain?",listOf("How one request moves across services","The color of a source file","A user's private password"),0,"Traces connect spans across service boundaries to show request flow."),
    TerminalLesson("59","DEVOPS","Release engineering and secure delivery","A release should be reproducible, tested, signed where appropriate and recoverable. Protect signing keys, verify artifacts and roll out gradually with health checks.",
        "Build → test → sign → verify → staged rollout","Describe how you would stop a rollout when crash rates rise.","Why use a staged rollout?",listOf("Limit impact while checking real-world health","Skip all testing","Publish signing keys"),0,"A staged rollout limits exposure while release health is monitored."),
    TerminalLesson("60","CAPSTONE","Capstone: design, build and defend a project","A professional capstone demonstrates a real problem, clear requirements, working implementation, tests, security review, documentation and an honest demonstration of limitations.",
        "Problem → requirements → architecture → implementation → tests → demo","Prepare a project README with setup steps, architecture, tests, screenshots and known limitations.","What makes a capstone technically credible?",listOf("A working demo backed by tests and clear evidence","Only a logo and a large claim","A copied project with no attribution"),0,"Evidence, tests, documentation and honest limitations make a project assessable.")


)

@Composable
internal fun TerminalLearningScreen(
    profileId: String,
    modifier: Modifier = Modifier,
    onEnableNotifications: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val submitting = remember { mutableStateMapOf<String, Boolean>() }
    val assessmentSaveErrors = remember { mutableStateMapOf<String, String>() }
    val prefs = remember(profileId) {
        context.getSharedPreferences("terminal_learning_$profileId", android.content.Context.MODE_PRIVATE)
    }
    val practicePrefs = remember(profileId) {
        context.getSharedPreferences("terminal_practice_$profileId", android.content.Context.MODE_PRIVATE)
    }
    var practiceCompletedCount by rememberSaveable(profileId) {
        mutableIntStateOf(TerminalPracticeCatalog.completedCount(
            practicePrefs.getStringSet("completed", emptySet()) ?: emptySet()
        ))
    }
    var practiceLabExpanded by rememberSaveable(profileId) { mutableStateOf(false) }
    var practiceIndex by rememberSaveable(profileId) { mutableIntStateOf(0) }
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
    var expanded by rememberSaveable { mutableStateOf(listOf("01")) }
    var answers by rememberSaveable { mutableStateOf(emptyMap<String, Int>()) }
    var submitted by rememberSaveable { mutableStateOf(emptyMap<String, Boolean>()) }
    val assessmentStore = remember(profileId) { LessonAssessmentStore(context, profileId) }
    val badgeStore = remember(profileId) { AchievementBadgeStore(context, profileId) }
    var stageProgress by remember(profileId) { mutableStateOf(emptyList<LearningStageProgress>()) }
    var courseCompletion by remember(profileId) {
        mutableStateOf(LearningStageProgress(AchievementBadgeStore.COURSE_COMPLETION, 0, null))
    }
    LaunchedEffect(profileId, completed.toList()) {
        val completedSnapshot = completed.toSet()
        val badgeSnapshot = withContext(Dispatchers.IO) {
            val newlyEarned = badgeStore.sync(completedSnapshot)
            Triple(newlyEarned, badgeStore.progress(completedSnapshot), badgeStore.courseProgress(completedSnapshot))
        }
        badgeSnapshot.first.forEach { TerminalNotifications.showBadge(context, it) }
        stageProgress = badgeSnapshot.second
        courseCompletion = badgeSnapshot.third
    }
    val assessmentStats = remember(profileId) { mutableStateMapOf<String, LessonAssessmentStats>() }
    LaunchedEffect(profileId) {
        val loaded = withContext(Dispatchers.IO) { assessmentStore.allStats(lessons.map { it.id }) }
        assessmentStats.clear()
        assessmentStats.putAll(loaded)
    }
    val completedSnapshot = completed.toSet()
    val statsSnapshot = assessmentStats.toMap()
    val moduleSnapshots = remember(completedSnapshot, statsSnapshot) {
        lessons.mapIndexed { index, lesson ->
            val stats = statsSnapshot[lesson.id] ?: LessonAssessmentStats()
            LearningModuleSnapshot(
                id = lesson.id,
                title = lesson.title,
                order = index,
                completed = lesson.id in completedSnapshot,
                attempts = stats.attempts,
                correctAnswers = stats.correctAnswers,
                correctStreak = stats.streak,
                nextReviewAt = stats.nextReviewAt
            )
        }
    }
    val recommendation = remember(moduleSnapshots) {
        LearningEngine.recommend(moduleSnapshots, System.currentTimeMillis())
    }
    val nextMission = recommendation?.let { target ->
        lessons.firstOrNull { it.id == target.moduleId }
    }
    val dueReview = recommendation?.kind == RecommendationKind.REVIEW_DUE
    val progress = completed.size.toFloat() / lessons.size.toFloat()
    val xp = completed.size * 50
    val learnerLevel = (xp / 150) + 1
    val xpIntoLevel = xp % 150

    val currentWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).toEpochDay()
    val weeklyStore = remember(profileId) { WeeklyCheckpointStore(context, profileId) }
    val initialWeeklyHistory = remember(profileId) { runCatching { weeklyStore.history() } }
    var weeklyHistory by remember(profileId) {
        mutableStateOf(initialWeeklyHistory.getOrDefault(emptyList()))
    }
    var weeklyCheckpointError by rememberSaveable(profileId, currentWeekStart) {
        mutableStateOf(initialWeeklyHistory.exceptionOrNull()?.message)
    }
    var weeklyStarted by rememberSaveable(profileId, currentWeekStart) { mutableStateOf(false) }
    var weeklyQuestionIdsEncoded by rememberSaveable(profileId, currentWeekStart) { mutableStateOf("") }
    var weeklyIndex by rememberSaveable(profileId, currentWeekStart) { mutableIntStateOf(0) }
    var weeklyCorrectCount by rememberSaveable(profileId, currentWeekStart) { mutableIntStateOf(0) }
    var weeklySelectedOption by rememberSaveable(profileId, currentWeekStart, weeklyIndex) {
        mutableIntStateOf(-1)
    }
    var weeklyAnswerSubmitted by rememberSaveable(profileId, currentWeekStart, weeklyIndex) {
        mutableStateOf(false)
    }
    val weeklyCandidates = remember(completedSnapshot, currentWeekStart) {
        WeeklyCheckpointEngine.selectModuleIds(
            completedModuleIds = completedSnapshot,
            availableModuleIds = lessons.map { it.id },
            weekStartEpochDay = currentWeekStart
        )
    }
    val weeklyQuestionIds = remember(weeklyQuestionIdsEncoded, weeklyCandidates) {
        if (weeklyQuestionIdsEncoded.isNotBlank()) {
            weeklyQuestionIdsEncoded.split(',').filter { it.isNotBlank() }
        } else {
            weeklyCandidates
        }
    }
    val weeklyQuestions = remember(weeklyQuestionIds) {
        weeklyQuestionIds.mapNotNull { id -> lessons.firstOrNull { it.id == id } }
    }
    val weeklyResult = weeklyHistory.firstOrNull { it.weekStartEpochDay == currentWeekStart }

    LazyColumn(modifier.fillMaxSize().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("YOUR LEARNING JOURNEY", color = Color(0xFFD8B56D), fontSize = 11.sp, letterSpacing = 1.5.sp)
        Text("Build skills. Prove your progress.", color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Text("A guided 60-module path from your first command to advanced developer workflows. Learn a concept, practise safely and check what you understand.",
            color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodyMedium)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("YOUR NEXT RECOMMENDED STEP • OFFLINE", color = Color(0xFFFFD779), fontSize = 10.sp, letterSpacing = 1.sp)
                Text(
                    if (nextMission != null) (if (dueReview) "Review due: ${nextMission.title}" else "Recommended: ${nextMission.title}") else "All current missions completed. Revise and practise again.",
                    color = Color.White, style = MaterialTheme.typography.titleMedium
                )
                Text(
                    when {
                        completed.isEmpty() -> "Start with the first command. The coach will unlock harder topics as you complete each mission."
                        completed.size < 4 -> "Build consistency: finish the foundation missions before moving into advanced workflows."
                        completed.size < 16 -> "Good progress. Mix new missions with revision so earlier concepts stay available when you need them."
                        completed.size < lessons.size -> recommendation?.reason ?: "Continue with the next module."
                        else -> recommendation?.reason ?: "You have completed this curriculum. Revisit difficult topics and practise on real projects."
                    },
                    color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall
                )
                Text("Coach recommendations are calculated on-device from completed missions. No learning history is uploaded.",
                    color = Color(0xFFA5ADBA), fontSize = 10.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LEVEL $learnerLevel", color = Color(0xFFD8B56D), style = MaterialTheme.typography.titleLarge)
                    Text("$xp XP", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                LinearProgressIndicator(progress = { xpIntoLevel / 150f }, modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFFFC857), trackColor = Color(0xFF343B49))
                Text("$xpIntoLevel / 150 XP to next level • +50 XP per completed module",
                    color = Color(0xFFC8CFD9), fontSize = 11.sp)
                Text("12 STAGE MEDALS + 1 FINAL COURSE MEDAL", color = Color(0xFFFFC857), fontSize = 10.sp, letterSpacing = 1.sp)
                Text("Pass all five checks in each stage to earn its medal. Pass all 60 modules to earn the final Terminal Master medal.", color = Color(0xFFC8CFD9), fontSize = 11.sp)
                OutlinedButton(onClick = onEnableNotifications, modifier = Modifier.fillMaxWidth()) {
                    Text("ENABLE ACHIEVEMENT & WEEKLY TEST ALERTS", color = Color(0xFFD8B56D))
                }
                AchievementGallery(profileId = profileId, stages = stageProgress, courseCompletion = courseCompletion)
            }
        }
                 Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
             Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                 Text("WEEKLY KNOWLEDGE CHECKPOINT", color = Color(0xFFD8B56D), fontSize = 10.sp, letterSpacing = 1.2.sp)
                 Text("A five-question review from modules you have already passed.", color = Color.White, style = MaterialTheme.typography.titleMedium)
                 Text("A fresh set is selected each Monday. Your score is saved locally with your learning progress.", color = Color(0xFFC8CFD9), fontSize = 11.sp)
                 when {
                     weeklyResult != null -> {
                         Text(
                         val weeklyStatusLabel = if (weeklyResult.score >= 4) "STRONG MASTERY" else "REVIEW RECOMMENDED"
                         Text(
                             "THIS WEEK: " + weeklyResult.score + "/5 • " + weeklyStatusLabel,
                             color = Color(0xFFFFD779),
                             style = MaterialTheme.typography.titleMedium
                         )
                             color = Color(0xFFFFD779),
                             style = MaterialTheme.typography.titleMedium
                         )
                         Text("Your next checkpoint unlocks on Monday. Keep practising the modules you found difficult.", color = Color(0xFFC8CFD9), fontSize = 11.sp)
                     }
                     weeklyCheckpointError != null && !weeklyStarted -> {
                         Text(weeklyCheckpointError ?: "Weekly checkpoint history is unavailable.", color = Color(0xFFFF9B8F), fontSize = 11.sp)
                     }
                     weeklyCandidates.size < 5 -> {
                         Text(
                             "Complete five modules to unlock the weekly checkpoint. Current progress: ${weeklyCandidates.size}/5.",
                             color = Color(0xFFC8CFD9),
                             fontSize = 11.sp
                         )
                     }
                     !weeklyStarted -> {
                         Button(
                             onClick = {
                                 weeklyQuestionIdsEncoded = weeklyCandidates.joinToString(",")
                                 weeklyStarted = true
                                 weeklyIndex = 0
                                 weeklyCorrectCount = 0
                                 weeklyCheckpointError = null
                             },
                             enabled = weeklyCheckpointError == null,
                             modifier = Modifier.fillMaxWidth()
                         ) { Text("START WEEKLY CHECKPOINT") }
                     }
                     else -> {
                         weeklyCheckpointError?.let {
                             Text(it, color = Color(0xFFFF9B8F), fontSize = 11.sp)
                         }
                         val question = weeklyQuestions.getOrNull(weeklyIndex)
                         if (question != null) {
                             Text("QUESTION ${weeklyIndex + 1} OF ${weeklyQuestions.size}", color = Color(0xFFFFD779), fontSize = 10.sp)
                             Text("MODULE ${question.id} • ${question.title}", color = Color.White, style = MaterialTheme.typography.titleSmall)
                             Text(question.question, color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodyMedium)
                             question.options.forEachIndexed { optionIndex, option ->
                                 Row(
                                     modifier = Modifier
                                         .fillMaxWidth()
                                         .clickable(enabled = !weeklyAnswerSubmitted) {
                                             weeklySelectedOption = optionIndex
                                         },
                                     verticalAlignment = Alignment.CenterVertically
                                 ) {
                                     RadioButton(
                                         selected = weeklySelectedOption == optionIndex,
                                         onClick = { if (!weeklyAnswerSubmitted) weeklySelectedOption = optionIndex },
                                         enabled = !weeklyAnswerSubmitted
                                     )
                                     Text(option, color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                                 }
                             }
                             if (!weeklyAnswerSubmitted) {
                                 Button(
                                     onClick = {
                                         if (weeklySelectedOption >= 0) {
                                             if (weeklySelectedOption == question.correct) weeklyCorrectCount++
                                             weeklyAnswerSubmitted = true
                                         }
                                     },
                                     enabled = weeklySelectedOption >= 0,
                                     modifier = Modifier.fillMaxWidth()
                                 ) { Text("CHECK ANSWER") }
                             } else {
                                 Text(
                                     if (weeklySelectedOption == question.correct) "CORRECT" else "NOT QUITE",
                                     color = if (weeklySelectedOption == question.correct) Color(0xFF8FE0A2) else Color(0xFFFF9B8F),
                                     fontSize = 11.sp
                                 )
                                 Text(question.reason, color = Color(0xFFC8CFD9), fontSize = 11.sp)
                                 if (weeklyIndex < weeklyQuestions.lastIndex) {
                                     Button(
                                         onClick = { weeklyIndex++ },
                                         modifier = Modifier.fillMaxWidth()
                                     ) { Text("NEXT QUESTION") }
                                 } else {
                                     Button(
                                         onClick = {
                                             val finalScore = weeklyCorrectCount
                                             scope.launch {
                                                 runCatching {
                                                     withContext(Dispatchers.IO) {
                                                         val saved = weeklyStore.completeWeek(currentWeekStart, finalScore)
                                                         check(saved) { "Could not save weekly checkpoint." }
                                                         weeklyStore.history()
                                                     }
                                                 }.onSuccess { history ->
                                                     weeklyHistory = history
                                                     weeklyStarted = false
                                                     weeklyCheckpointError = null
                                                 }.onFailure { error ->
                                                     weeklyCheckpointError = error.message ?: "Could not save weekly checkpoint."
                                                 }
                                             }
                                         },
                                         modifier = Modifier.fillMaxWidth()
                                     ) { Text("SAVE WEEKLY RESULT") }
                                 }
                             }
                         } else {
                             Text("The selected checkpoint questions are unavailable. Restart the checkpoint.", color = Color(0xFFFF9B8F), fontSize = 11.sp)
                             TextButton(onClick = {
                                 weeklyStarted = false
                                 weeklyQuestionIdsEncoded = ""
                                 weeklyIndex = 0
                                 weeklyCorrectCount = 0
                             }) { Text("RESET CHECKPOINT") }
                         }
                     }
                 }
             }
         }
Text("THE LEARNING PATH", color = Color(0xFFD8B56D), fontSize = 11.sp, letterSpacing = 1.5.sp)
        Text("60 focused modules. 12 skill stages.", color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Text("A 60-module developer programme across 12 stages: terminal skills, programming, web, databases, APIs, security, engineering, cloud and DevOps. Includes Android shell notes, examples and knowledge checks.",
            color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodyMedium)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151B26))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${completed.size} of ${lessons.size} modules passed", color = Color.White)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFD8B56D), trackColor = Color(0xFF343B49))
                Text("Answer correctly to complete a mission. Progress and XP stay on this device.", color = Color(0xFFA5ADBA), fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151B26))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("PRACTICE PROGRESS", color = Color(0xFFD8B56D), fontSize = 10.sp, letterSpacing = 1.sp)
                Text("$practiceCompletedCount of ${TerminalPracticeCatalog.challenges.size} drills passed",
                    color = Color.White, style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(
                    progress = { practiceCompletedCount.toFloat() / TerminalPracticeCatalog.challenges.size.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFD8B56D),
                    trackColor = Color(0xFF343B49)
                )
                Text("Complete the hands-on challenge inside each of the first 20 modules. Answers are checked locally; commands are never executed.",
                    color = Color(0xFFA5ADBA), fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PRACTICE STUDIO", color = Color(0xFFD8B56D), fontSize = 11.sp, letterSpacing = 1.2.sp)
                Text("20 short, hands-on command drills", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text("Practise commands here without running them on your device. Submit an answer, reveal a hint and learn why it works.",
                    color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall)
                Button(onClick = { practiceLabExpanded = !practiceLabExpanded }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (practiceLabExpanded) "CLOSE PRACTICE STUDIO" else "START PRACTISING")
                }
                if (practiceLabExpanded) {
                    val challenges = TerminalPracticeCatalog.challenges
                    val challenge = challenges[practiceIndex.coerceIn(0, challenges.lastIndex)]
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { practiceIndex = (practiceIndex - 1).coerceAtLeast(0) }, enabled = practiceIndex > 0) {
                            Text("PREVIOUS", color = Color(0xFFD8B56D))
                        }
                        Text("${practiceIndex + 1} / ${challenges.size}", color = Color(0xFFC8CFD9), modifier = Modifier.padding(top = 12.dp))
                        TextButton(onClick = { practiceIndex = (practiceIndex + 1).coerceAtMost(challenges.lastIndex) }, enabled = practiceIndex < challenges.lastIndex) {
                            Text("NEXT", color = Color(0xFFD8B56D))
                        }
                    }
                    TerminalPracticePanel(
                        profileId = profileId,
                        challenge = challenge,
                        onProgressChanged = {
                            practiceCompletedCount = TerminalPracticeCatalog.completedCount(
                                practicePrefs.getStringSet("completed", emptySet()) ?: emptySet()
                            )
                        }
                    )
                }
            }
        }
        } }
        items(lessons, key = { it.id }) { item ->
            val done = item.id in completed
            val open = item.id in expanded
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151B26))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("MODULE ${item.id} • ${item.level}", color = Color(0xFFD8B56D), fontSize = 10.sp)
                        Text(if (done) "CLEARED ✓  +50 XP" else "MISSION READY", color = if (done) Color(0xFFFFD779) else Color(0xFFC8CFD9), fontSize = 10.sp)
                    }
                    Text(item.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { expanded = if (open) expanded - item.id else expanded + item.id }) {
                        Text(if (open) "Hide module ▲" else "Open module ▼", color = Color(0xFFD8B56D))
                    }
                    if (open) {
                        Text(item.explanation, color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodyMedium)
                        Text("EXAMPLE PANEL", color = Color(0xFFD8B56D), fontSize = 10.sp)
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                            Text(item.example, color = Color(0xFFF4F0E8), fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(12.dp))
                        }
                        Text("PRACTICE", color = Color(0xFFD8B56D), fontSize = 10.sp)
                        Text(item.practice, color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall)
                        Text("KNOWLEDGE CHECK", color = Color(0xFFD8B56D), fontSize = 10.sp)
                        Text(item.question, color = Color.White)
                        item.options.forEachIndexed { index, option ->
                            OutlinedButton(
                                onClick = {
                                    answers = answers + (item.id to index)
                                    submitted = submitted + (item.id to false)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text((if (answers[item.id] == index) "●  " else "○  ") + option,
                                    modifier = Modifier.fillMaxWidth())
                            }
                        }
                        val answer = answers[item.id]
                        val wasSubmitted = submitted[item.id] == true
                        val stats = assessmentStats[item.id] ?: LessonAssessmentStats()
                        if (wasSubmitted && answer != null) {
                            val correct = answer == item.correct
                            Text(
                                if (correct) "Correct. ${if (done) "Knowledge check passed again." else "Mission completed."}"
                                else "Not quite. Review the explanation, choose again and resubmit.",
                                color = if (correct) Color(0xFFD8B56D) else Color(0xFFFFC078)
                            )
                            Text(item.reason, color = Color(0xFFC8CFD9), style = MaterialTheme.typography.bodySmall)
                        }
                        if (stats.attempts > 0) {
                            val mastery = moduleSnapshots.firstOrNull { it.id == item.id }
                            Text(
                                "Attempts: ${stats.attempts} • Accuracy: ${stats.accuracyPercent}% • Streak: ${stats.streak} • ${mastery?.masteryLabel ?: "BUILDING EVIDENCE"}",
                                color = Color(0xFFA5ADBA), fontSize = 10.sp
                            )
                        }
                        Button(
                            onClick = {
                                val selectedAnswer = answer
                                if (selectedAnswer != null && submitting[item.id] != true) {
                                    val correct = selectedAnswer == item.correct
                                    submitting[item.id] = true
                                    assessmentSaveErrors.remove(item.id)
                                    scope.launch {
                                        try {
                                            val updatedStats = withContext(Dispatchers.IO) {
                                                assessmentStore.recordAnswer(item.id, correct)
                                            }
                                            assessmentStats[item.id] = updatedStats
                                            if (correct && !done) {
                                                val updatedCompleted = completed.toSet() + item.id
                                                withContext(Dispatchers.IO) {
                                                    prefs.edit().putStringSet("completed_lessons", updatedCompleted).apply()
                                                }
                                                completed.add(item.id)
                                            }
                                            submitted = submitted + (item.id to true)
                                        } catch (error: Exception) {
                                            assessmentSaveErrors[item.id] = error.message ?: "Could not save this assessment. Try again."
                                        } finally {
                                            submitting[item.id] = false
                                        }
                                    }
                                }
                            },
                            enabled = answer != null && !wasSubmitted && submitting[item.id] != true,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(if (submitting[item.id] == true) "SAVING…" else if (done) "CHECK KNOWLEDGE AGAIN" else "SUBMIT ANSWER")
                        }
                        assessmentSaveErrors[item.id]?.let { Text(it, color = Color(0xFFFFC078), fontSize = 11.sp) }
                    }
                }
            }
        }
        item { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151B26))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("5 GOLDEN RULES", color = Color(0xFFD8B56D), fontSize = 11.sp)
                listOf(
                    "Know your operating system and active shell.",
                    "Check spelling, paths and quoting before Enter.",
                    "Never run unknown commands or scripts blindly.",
                    "Use normal permissions; elevate only when justified.",
                    "Back up data, inspect processes and clean only known caches."
                ).forEachIndexed { index, rule -> Text("${index + 1}. $rule", color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodySmall) }
            }
        }
        Text("The examples are educational. The app's Android /system/bin/sh is not PowerShell, CMD, Zsh or Bash; command availability and permissions vary by device.",
            color = Color(0xFFA5ADBA), fontSize = 11.sp)
        } }
    }
}
