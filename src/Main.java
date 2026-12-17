
import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        File file = new File("test-results.txt");

        ArrayList<String> testNames = new ArrayList<>();
        ArrayList<String> validationIssues = new ArrayList<>();

        Map<String, String> testStatuses = new LinkedHashMap<>();
        Map<String, String> failedTestErrors = new LinkedHashMap<>();

        String currentTest = null;

        try (Scanner scanner = new Scanner(file)) {

            while (scanner.hasNextLine()) {

                String line = scanner.nextLine().trim();

                if (line.isEmpty()) {
                    continue;
                }

                // Identify a new test
                if (line.startsWith("Test:")) {

                    currentTest = line.substring(5).trim();

                    if (currentTest.isEmpty()) {
                        validationIssues.add(
                            "A test has an empty name."
                        );
                        currentTest = null;
                    } else {
                        testNames.add(currentTest);
                    }
                }

                // Identify test status
                else if (line.startsWith("Status:")) {

                    if (currentTest == null) {

                        validationIssues.add(
                            "Status found without a test name: " + line
                        );

                    } else if (line.equals("Status: PASSED")) {

                        testStatuses.put(currentTest, "PASSED");

                    } else if (line.equals("Status: FAILED")) {

                        testStatuses.put(currentTest, "FAILED");

                    } else {

                        validationIssues.add(
                            "Invalid status for " + currentTest + ": " + line
                        );
                    }
                }

                // Identify error messages
                else if (line.startsWith("Error:")) {

                    if (currentTest == null) {

                        validationIssues.add(
                            "Error found without a test name: " + line
                        );

                    } else if (!"FAILED".equals(
                            testStatuses.get(currentTest))) {

                        validationIssues.add(
                            "Error found for a test that is not marked FAILED: "
                            + currentTest
                        );

                    } else {

                        String error = line.substring(6).trim();

                        if (error.isEmpty()) {
                            validationIssues.add(
                                "Empty error message for: " + currentTest
                            );
                        } else {
                            failedTestErrors.put(currentTest, error);
                        }
                    }
                }

                // Identify unrecognised lines
                else {

                    validationIssues.add(
                        "Unrecognised line: " + line
                    );
                }
            }

            // Calculate test totals
            int totalTests = testNames.size();
            int passedTests = 0;
            int failedTests = 0;

            for (String testName : testNames) {

                String status = testStatuses.get(testName);

                if ("PASSED".equals(status)) {
                    passedTests++;

                } else if ("FAILED".equals(status)) {
                    failedTests++;

                    if (!failedTestErrors.containsKey(testName)) {
                        failedTestErrors.put(
                            testName,
                            "No error message provided."
                        );

                        validationIssues.add(
                            "Missing error message for: " + testName
                        );
                    }

                } else {
                    validationIssues.add(
                        "Missing or invalid status for: " + testName
                    );
                }
            }

            // Display test summary
            System.out.println("===== AI TEST LOG ASSISTANT =====");

            System.out.println("\n===== TEST SUMMARY =====");
            System.out.println("Total tests: " + totalTests);
            System.out.println("Passed: " + passedTests);
            System.out.println("Failed: " + failedTests);

            // Display failed tests
            System.out.println("\n===== FAILED TESTS =====");

            if (failedTestErrors.isEmpty()) {

                System.out.println("No failed tests found.");

            } else {

                for (Map.Entry<String, String> entry
                        : failedTestErrors.entrySet()) {

                    System.out.println("\n" + entry.getKey());
                    System.out.println("Error: " + entry.getValue());
                }
            }

            // Display validation issues
            System.out.println("\n===== LOG VALIDATION =====");

            if (validationIssues.isEmpty()) {

                System.out.println("No log issues detected.");

            } else {

                for (String issue : validationIssues) {
                    System.out.println("- " + issue);
                }
            }

        } catch (FileNotFoundException e) {

            System.out.println(
                "Error: Test results file not found."
            );
        }
    }
}
