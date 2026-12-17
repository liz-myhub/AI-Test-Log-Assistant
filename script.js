
const fileInput = document.getElementById("fileInput");
const analyseButton = document.getElementById("analyseButton");
const loadSampleButton = document.getElementById("loadSampleButton");

const fileName = document.getElementById("fileName");
const message = document.getElementById("message");
const resultsSection = document.getElementById("resultsSection");

let logText = "";

// Upload and validate a test log file
fileInput.addEventListener("change", async function () {

    const file = fileInput.files[0];

    if (!file) return;

    // Reset previous file data
    logText = "";
    analyseButton.disabled = true;

    // Check file extension
    if (!file.name.toLowerCase().endsWith(".txt")) {

        message.textContent =
            "Invalid file type. Please select a .txt file.";

        fileInput.value = "";
        return;
    }

    // Check whether the file is empty
    if (file.size === 0) {

        message.textContent = "The selected file is empty.";

        fileInput.value = "";
        return;
    }

    try {

        logText = await file.text();

        // Check whether the file contains readable text
        if (!logText.trim()) {

            message.textContent =
                "The selected file contains no readable text.";

            logText = "";
            fileInput.value = "";
            return;
        }

        fileName.textContent = file.name;

        analyseButton.disabled = false;

        message.textContent = "File ready to analyse.";

    } catch (error) {

        message.textContent = "Unable to read the selected file.";

        logText = "";
        fileInput.value = "";
    }
});

// Load sample test data
loadSampleButton.addEventListener("click", function () {

    logText = `Test: User Registration
Status: PASSED

Test: Database Connection
Status: FAILED
Error: SQL query failed

Test: User Login
Status: FAILED
Error: Invalid login credentials

Test: Payment Processing
Status: FAILED
Error: Payment gateway timeout

Test: File Upload
Status: FAILED
Error: File upload failed`;

    fileName.textContent = "Sample test log loaded";

    analyseButton.disabled = false;

    message.textContent = "Sample data ready.";
});

// Send test log to Java backend
analyseButton.addEventListener("click", async function () {

    if (!logText.trim()) {

        message.textContent = "Please upload a test log first.";
        return;
    }

    analyseButton.disabled = true;

    message.textContent = "Analysing test log...";

    try {

        const response = await fetch("/analyse", {
            method: "POST",
            headers: {
                "Content-Type": "text/plain"
            },
            body: logText
        });

        if (!response.ok) {

            throw new Error(
                `Server error: ${response.status}`
            );
        }

        const result = await response.json();

        displayResults(result);

        resultsSection.hidden = false;

        message.textContent = "Analysis completed successfully.";

    } catch (error) {

        message.textContent =
            "Analysis failed: " + error.message;

    } finally {

        analyseButton.disabled = false;
    }
});

// Display results received from Java
function displayResults(result) {

    // Display summary
    document.getElementById("totalCount").textContent =
        result.totalTests;

    document.getElementById("passedCount").textContent =
        result.passedTests;

    document.getElementById("failedCount").textContent =
        result.failedTests;

    document.getElementById("passRate").textContent =
        result.passRate.toFixed(1) + "%";

    // Display test breakdown
    const testList = document.getElementById("testList");

    testList.replaceChildren();

    if (result.tests.length === 0) {

        testList.textContent = "No test records found.";
    }

    result.tests.forEach(test => {

        const item = document.createElement("div");
        item.className = "test-item";

        const details = document.createElement("div");

        const name = document.createElement("strong");
        name.textContent = test.name;

        details.appendChild(name);

        if (test.error) {

            const error = document.createElement("div");

            error.className = "test-error";
            error.textContent = test.error;

            details.appendChild(error);
        }

        const status = document.createElement("span");

        status.className = `pill ${test.status.toLowerCase()}`;
        status.textContent = test.status;

        item.append(details, status);

        testList.appendChild(item);
    });

    // Display AI error analysis
    const aiAnalysis = document.getElementById("aiAnalysis");

    aiAnalysis.replaceChildren();

    const failedTests = result.tests.filter(
        test => test.status === "FAILED"
    );

    if (failedTests.length === 0) {

        aiAnalysis.textContent =
            "No failed tests require AI analysis.";

    } else {

        failedTests.forEach(test => {

            const section = document.createElement("div");
            section.className = "ai-result";

            const heading = document.createElement("h3");
            heading.textContent = test.name;

            const error = document.createElement("p");

            error.textContent =
                "Error: " + (test.error || "No error provided.");

            section.append(heading, error);

            if (test.analysis) {

                formatAIAnalysis(test.analysis, section);

            } else {

                const unavailable = document.createElement("p");

                unavailable.textContent =
                    "No AI analysis was returned.";

                section.appendChild(unavailable);
            }

            aiAnalysis.appendChild(section);
        });
    }

    // Display validation issues
    const issueList = document.getElementById("issueList");

    issueList.replaceChildren();

    if (result.issues.length === 0) {

        const item = document.createElement("li");

        item.textContent = "No validation issues found.";

        issueList.appendChild(item);

    } else {

        result.issues.forEach(issue => {

            const item = document.createElement("li");

            item.textContent = issue;

            issueList.appendChild(item);
        });
    }
}

// Format AI responses into readable sections
function formatAIAnalysis(text, container) {

    // Remove escaped Markdown characters
    text = text.replace(/\\\*/g, "*");

    const headingPattern =
        /\*\*(Error|Category|Possible Causes|Suggested Fixes)\*\*/gi;

    const parts = text.split(headingPattern);

    // Handle responses without recognised headings
    if (parts.length === 1) {

        const paragraph = document.createElement("p");

        paragraph.textContent = text;

        container.appendChild(paragraph);

        return;
    }

    for (let i = 1; i < parts.length; i += 2) {

        const headingText = parts[i];

        const content = (parts[i + 1] || "").trim();

        const section = document.createElement("div");

        section.className = "ai-analysis-section";

        const heading = document.createElement("h4");

        heading.textContent = headingText;

        section.appendChild(heading);

        if (
            headingText.toLowerCase() === "possible causes" ||
            headingText.toLowerCase() === "suggested fixes"
        ) {

            const list = document.createElement("ol");

            const items = content
                .split(/(?=\d+\.\s)/)
                .map(item => item.replace(/^\d+\.\s*/, "").trim())
                .filter(item => item.length > 0);

            items.forEach(item => {

                const listItem = document.createElement("li");

                listItem.textContent = item;

                list.appendChild(listItem);
            });

            section.appendChild(list);

        } else {

            const paragraph = document.createElement("p");

            paragraph.textContent = content;

            section.appendChild(paragraph);
        }

        container.appendChild(section);
    }
}
