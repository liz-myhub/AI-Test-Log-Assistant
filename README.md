# AI Test Log Assistant

A Java command-line project that reads test results from a text file, validates test records, calculates a test summary, and uses the Groq API to explain failed tests.

## Features

- Reads test records from `test-results.txt`.
- Checks whether each test has a valid status.
- Counts passed and failed tests.
- Calculates the pass rate.
- Uses Groq AI to analyse failed test errors.
- Uses rule-based analysis if the API key is unavailable or the AI request fails.

## Project structure

```text
AI-Test-Log-Assistant/
├── .vscode/
│   └── settings.json
├── lib/
│   └── gson-2.15.0.jar
├── src/
│   ├── App.java
│   └── Main.java
├── .gitignore
├── README.md
└── test-results.txt
```

## Requirements

- Java 11 or later.
- Visual Studio Code with the Java extensions, or another Java IDE.
- Gson 2.15.0 JAR in the `lib` folder.
- A Groq API key to enable AI analysis. Rule-based analysis still works without it.

## Set up Gson

Download Gson 2.15.0 and place `gson-2.15.0.jar` inside the `lib` folder.

The VS Code settings file includes `lib/**/*.jar` as a referenced library.

## Configure the Groq API key

Do not put your API key directly in the Java source code or commit it to GitHub.

In Windows PowerShell, run:

```powershell
setx GROQ_API_KEY "your_actual_api_key"
```

Replace the example text with your own key. Open a new terminal after running `setx`.

You can check whether the variable is available without displaying the key:

```powershell
if ($env:GROQ_API_KEY) { "API key is available" } else { "API key is missing" }
```

## Run the project

Open the project root folder in VS Code. Make sure `test-results.txt` is in the root folder.

You can run `Main.java` directly using the VS Code Java Run option.

Alternatively, from PowerShell in the project root, compile and run:

```powershell
javac -cp ".;lib/gson-2.15.0.jar" -d out src/Main.java src/App.java
java -cp ".;out;lib/gson-2.15.0.jar" Main
```

## Test-results file format

Each test record uses these labels:

```text
Test: Example Test
Status: PASSED
Error:
```

For a failed test, include an error description:

```text
Test: Example Failed Test
Status: FAILED
Error: SQL query failed
```

Valid statuses are `PASSED` and `FAILED`.

## Important notes

- The AI's suggestions are possible explanations, not proof of the underlying cause. Check the application and test logs before changing code.
- Groq API use is subject to the provider's availability, rate limits and usage policies.
- Keep API keys private. Do not commit them to the repository.
