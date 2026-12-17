
import java.io.File;
import java.io.FileNotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        File file = new File("test-results.txt");

        int totalTests = 0;
        int passedTests = 0;
        int failedTests = 0;

        String currentTest = null;

        Map<String, String> failedTestErrors = new LinkedHashMap<>();

        try (Scanner scanner = new Scanner(file)) {

            while (scanner.hasNextLine()) {

                String line = scanner.nextLine().trim();

                // Identify a new test
                if (line.startsWith("Test:")) {

                    totalTests++;
                    currentTest = line.substring(5).trim();
                }

                // Count passed tests
                else if (line.equals("Status: PASSED")) {

                    passedTests++;
                }

                // Count failed tests and store their names
                else if (line.equals("Status: FAILED")) {

                    failedTests++;

                    if (currentTest != null) {
                        failedTestErrors.put(
                            currentTest,
                            "No error message provided."
                        );
                    }
                }

                // Capture error messages
                else if (line.startsWith("Error:")) {

                    if (currentTest != null
                            && failedTestErrors.containsKey(currentTest)) {

                        String error = line.substring(6).trim();

                        failedTestErrors.put(currentTest, error);
                    }
                }
            }

            // Display the report
            System.out.println("===== AI TEST LOG ASSISTANT =====");

            System.out.println("\n===== TEST SUMMARY =====");
            System.out.println("Total tests: " + totalTests);
            System.out.println("Passed: " + passedTests);
            System.out.println("Failed: " + failedTests);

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

        } catch (FileNotFoundException e) {

            System.out.println("Error: Test results file not found.");
        }
    }
}
