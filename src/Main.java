import java.io.File;
import java.io.FileNotFoundException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class Main {

    public static void main(String[] args) {

        ArrayList<String> testNames = new ArrayList<>();
        ArrayList<String> validationIssues = new ArrayList<>();

        Map<String, String> testStatuses = new LinkedHashMap<>();
        Map<String, String> failedTestErrors = new LinkedHashMap<>();
        Set<String> seenTestNames = new HashSet<>();

        String currentTest = "";
        String currentStatus = "";
        String currentError = "";
        boolean recordStarted = false;

        // Read and process the test-results.txt file.
        try {
            File file = new File("test-results.txt");
            Scanner scanner = new Scanner(file);

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();

                if (line.startsWith("Test:")) {

                    // Process the previous record, even if its name was blank.
                    if (recordStarted) {
                        processTest(currentTest, currentStatus, currentError,
                                testNames, testStatuses, failedTestErrors,
                                validationIssues, seenTestNames);
                    }

                    currentTest = line.substring(5).trim();
                    currentStatus = "";
                    currentError = "";
                    recordStarted = true;

                } else if (line.startsWith("Status:")) {

                    if (!recordStarted) {
                        validationIssues.add("A Status field appeared before a Test field.");
                    } else {
                        currentStatus = line.substring(7).trim();
                    }

                } else if (line.startsWith("Error:")) {

                    if (!recordStarted) {
                        validationIssues.add("An Error field appeared before a Test field.");
                    } else {
                        currentError = line.substring(6).trim();
                    }

                } else if (!line.isEmpty()) {
                    validationIssues.add("Unrecognised line in test-results.txt: " + line);
                }
            }

            // Process the final record in the file.
            if (recordStarted) {
                processTest(currentTest, currentStatus, currentError,
                        testNames, testStatuses, failedTestErrors,
                        validationIssues, seenTestNames);
            }

            scanner.close();

        } catch (FileNotFoundException e) {
            System.out.println("Error: test-results.txt was not found.");
            System.out.println("Place the file in the project root folder and run again.");
            return;
        }

        // Calculate the test summary.
        int totalTests = testNames.size();
        int passedTests = 0;
        int failedTests = 0;

        for (String testName : testNames) {
            String status = testStatuses.get(testName);

            if ("PASSED".equals(status)) {
                passedTests++;
            } else if ("FAILED".equals(status)) {
                failedTests++;
            }
        }

        double passRate = totalTests == 0
                ? 0.0
                : (double) passedTests / totalTests * 100.0;

        // Display the summary.
        System.out.println("===== AI TEST LOG ASSISTANT =====");
        System.out.println("\n===== TEST SUMMARY =====");
        System.out.println("Total tests: " + totalTests);
        System.out.println("Passed: " + passedTests);
        System.out.println("Failed: " + failedTests);
        System.out.printf(Locale.ROOT, "Pass rate: %.1f%%%n", passRate);

        // Analyse failed tests.
        System.out.println("\n===== FAILED TESTS =====");

        if (failedTestErrors.isEmpty()) {
            System.out.println("No failed tests found.");
        } else {
            for (Map.Entry<String, String> entry : failedTestErrors.entrySet()) {
                System.out.println("\nTest: " + entry.getKey());
                System.out.println(analyseErrorWithAI(entry.getValue()));
            }
        }

        // Display validation problems, if any.
        System.out.println("\n===== VALIDATION RESULTS =====");

        if (validationIssues.isEmpty()) {
            System.out.println("No validation issues found.");
        } else {
            for (String issue : validationIssues) {
                System.out.println("- " + issue);
            }
        }
    }

    public static void processTest(
            String testName,
            String status,
            String error,
            ArrayList<String> testNames,
            Map<String, String> testStatuses,
            Map<String, String> failedTestErrors,
            ArrayList<String> validationIssues,
            Set<String> seenTestNames) {

        if (testName.isBlank()) {
            validationIssues.add("A test record has a missing name.");
            return;
        }

        // Prevent duplicate names from being counted or overwriting earlier results.
        if (!seenTestNames.add(testName)) {
            validationIssues.add("Duplicate test name found: " + testName);
            return;
        }

        testNames.add(testName);

        if (status.isBlank()) {
            validationIssues.add("Missing status for: " + testName);
            return;
        }

        if (!status.equalsIgnoreCase("PASSED")
                && !status.equalsIgnoreCase("FAILED")) {
            validationIssues.add("Invalid status for: " + testName + " (" + status + ")");
            return;
        }

        String normalisedStatus = status.toUpperCase(Locale.ROOT);
        testStatuses.put(testName, normalisedStatus);

        if (normalisedStatus.equals("FAILED")) {
            if (error.isBlank()) {
                error = "No error description provided.";
            }
            failedTestErrors.put(testName, error);
        }
    }

    public static String analyseErrorWithAI(String error) {

        // Retrieve the API key from the Windows environment variable.
        String apiKey = System.getenv("GROQ_API_KEY");

        // If the key is missing, use the local rule-based analyser.
        if (apiKey == null || apiKey.isBlank()) {
            return "AI unavailable because GROQ_API_KEY was not found.\n"
                    + "Using rule-based analysis instead.\n"
                    + analyseError(error);
        }

        try {
            Gson gson = new Gson();

            JsonObject requestBody = new JsonObject();
            requestBody.addProperty("model", "openai/gpt-oss-20b");

            JsonArray messages = new JsonArray();

            JsonObject systemMessage = new JsonObject();
            systemMessage.addProperty("role", "system");
            systemMessage.addProperty(
                    "content",
                    "You are a software testing assistant. Analyse the supplied test error. "
                    + "Use exactly these sections: Error, Category, Possible Causes, "
                    + "and Suggested Fixes. Give no more than two possible causes and "
                    + "two practical fixes. Keep the answer concise and easy to understand. "
                    + "Do not use tables. Do not claim that a possible cause is confirmed."
            );
            messages.add(systemMessage);

            JsonObject userMessage = new JsonObject();
            userMessage.addProperty("role", "user");
            userMessage.addProperty("content", "Analyse this test error: " + error);
            messages.add(userMessage);

            requestBody.add("messages", messages);
            requestBody.addProperty("temperature", 0.3);

            String jsonBody = gson.toJson(requestBody);

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = client.send(
                    request, HttpResponse.BodyHandlers.ofString());

            int statusCode = response.statusCode();

            // Handle common API errors without exposing the API key.
            if (statusCode == 401 || statusCode == 403) {
                return "Groq authentication failed (HTTP " + statusCode + "). "
                        + "Check that your API key is valid.\n"
                        + "Using rule-based analysis instead.\n"
                        + analyseError(error);
            }

            if (statusCode == 429) {
                return "Groq usage limit or rate limit reached (HTTP 429).\n"
                        + "Try again later. Using rule-based analysis instead.\n"
                        + analyseError(error);
            }

            if (statusCode < 200 || statusCode >= 300) {
                return "Groq API request failed (HTTP " + statusCode + ").\n"
                        + "Using rule-based analysis instead.\n"
                        + analyseError(error);
            }

            JsonObject responseJson = JsonParser.parseString(response.body())
                    .getAsJsonObject();

            JsonArray choices = responseJson.getAsJsonArray("choices");

            if (choices == null || choices.isEmpty()) {
                return "Groq returned no analysis.\n"
                        + "Using rule-based analysis instead.\n"
                        + analyseError(error);
            }

            JsonObject firstChoice = choices.get(0).getAsJsonObject();
            JsonObject message = firstChoice.getAsJsonObject("message");
            JsonElement content = message.get("content");

            if (content == null || content.isJsonNull() || !content.isJsonPrimitive()) {
                return "Groq returned an empty or unsupported response.\n"
                        + "Using rule-based analysis instead.\n"
                        + analyseError(error);
            }

            String aiAnswer = content.getAsString();

            if (aiAnswer.isBlank()) {
                return "Groq returned an empty answer.\n"
                        + "Using rule-based analysis instead.\n"
                        + analyseError(error);
            }

            return aiAnswer;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "The AI request was interrupted.\n"
                    + "Using rule-based analysis instead.\n"
                    + analyseError(error);

        } catch (Exception e) {
            // Includes connection failures, timeouts and unexpected response errors.
            return "Could not connect to Groq or read its response.\n"
                    + "Using rule-based analysis instead.\n"
                    + analyseError(error);
        }
    }

    // Local fallback analyser. It does not need an internet connection.
    public static String analyseError(String error) {

        String lowerError = error.toLowerCase(Locale.ROOT);

        if (lowerError.contains("sql")
                || lowerError.contains("database")
                || lowerError.contains("query")) {
            return "Category: Database error.\n"
                    + "Possible causes: Database connection failure or incorrect SQL query.\n"
                    + "Suggested fixes: Check the database connection and SQL syntax.";

        } else if (lowerError.contains("authentication")
                || lowerError.contains("password")
                || lowerError.contains("login")
                || lowerError.contains("credential")) {
            return "Category: Authentication error.\n"
                    + "Possible causes: Invalid login details or an authentication failure.\n"
                    + "Suggested fixes: Check the username, password and authentication process.";

        } else if (lowerError.contains("timeout")
                || lowerError.contains("timed out")) {
            return "Category: Timeout error.\n"
                    + "Possible causes: The operation took too long or the server did not respond.\n"
                    + "Suggested fixes: Check response times and timeout settings.";

        } else if (lowerError.contains("network")
                || lowerError.contains("connection")
                || lowerError.contains("gateway")) {
            return "Category: Network / connectivity error.\n"
                    + "Possible causes: Network connection failure or unavailable server.\n"
                    + "Suggested fixes: Check network connectivity and server availability.";

        } else if (lowerError.contains("permission")
                || lowerError.contains("access denied")) {
            return "Category: Permission error.\n"
                    + "Possible causes: The user does not have sufficient permissions.\n"
                    + "Suggested fixes: Check user roles and access permissions.";

        } else if (lowerError.contains("file")
                || lowerError.contains("upload")) {
            return "Category: File error.\n"
                    + "Possible causes: Invalid file or a file access issue.\n"
                    + "Suggested fixes: Check the file path, format and permissions.";

        } else if (lowerError.contains("email")) {
            return "Category: Email error.\n"
                    + "Possible causes: Invalid email address or an email service issue.\n"
                    + "Suggested fixes: Check the email address and email service.";

        } else if (lowerError.contains("payment")) {
            return "Category: Payment error.\n"
                    + "Possible causes: Payment provider failure or invalid payment details.\n"
                    + "Suggested fixes: Check payment details and the payment provider response.";

        } else {
            return "Category: Unknown error.\n"
                    + "Possible causes: The error does not match a recognised category.\n"
                    + "Suggested fixes: Investigate the error message and application logs.";
        }
    }
}
