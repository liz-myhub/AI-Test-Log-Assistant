
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class ApiServer {

    private static final Gson gson = new Gson();

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

        // Serve the website
        server.createContext("/", exchange -> {
            if (!exchange.getRequestMethod().equals("GET")) {
                sendResponse(exchange, 405, "Method not allowed");
                return;
            }

            String requestedPath = exchange.getRequestURI().getPath();

            if (requestedPath.equals("/")) {
                requestedPath = "/index.html";
            }

            Path root = Path.of(".").toAbsolutePath().normalize();
            Path file = root.resolve(requestedPath.substring(1)).normalize();

            if (!file.startsWith(root) || !Files.exists(file)
                    || Files.isDirectory(file)) {
                sendResponse(exchange, 404, "File not found");
                return;
            }

            String contentType = "text/plain";

            if (requestedPath.endsWith(".html")) {
                contentType = "text/html";
            } else if (requestedPath.endsWith(".css")) {
                contentType = "text/css";
            } else if (requestedPath.endsWith(".js")) {
                contentType = "application/javascript";
            }

            byte[] content = Files.readAllBytes(file);

            exchange.getResponseHeaders().set(
                "Content-Type", contentType + "; charset=UTF-8"
            );

            exchange.sendResponseHeaders(200, content.length);
            exchange.getResponseBody().write(content);
            exchange.close();
        });

        // Receive test logs from the website
        server.createContext("/analyse", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                sendResponse(exchange, 405, "POST required");
                return;
            }

            String logText = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
            );

            JsonObject result = analyseLog(logText);

            exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8"
            );

            byte[] response = gson.toJson(result)
                .getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });

        server.start();

        System.out.println("AI Test Log Assistant server started.");
        System.out.println("Open http://localhost:8080 in your browser.");
    }

    private static JsonObject analyseLog(String logText) {

        ArrayList<String> testNames = new ArrayList<>();
        ArrayList<String> validationIssues = new ArrayList<>();

        Map<String, String> testStatuses = new LinkedHashMap<>();
        Map<String, String> failedTestErrors = new LinkedHashMap<>();

        Set<String> seenTestNames = new HashSet<>();

        String currentTest = null;
        String currentStatus = null;
        String currentError = null;

        String[] lines = logText.split("\\R");

        for (String line : lines) {

            line = line.trim();

            if (line.startsWith("Test:")) {

                if (currentTest != null) {
                    Main.processTest(
                        currentTest, currentStatus, currentError,
                        testNames, testStatuses, failedTestErrors,
                        validationIssues, seenTestNames
                    );
                }

                currentTest = line.substring(5).trim();
                currentStatus = null;
                currentError = null;

            } else if (line.startsWith("Status:")) {

                currentStatus = line.substring(7).trim();

            } else if (line.startsWith("Error:")) {

                currentError = line.substring(6).trim();

            } else if (!line.isEmpty()) {

                validationIssues.add(
                    "Unrecognised log line: " + line
                );
            }
        }

        if (currentTest != null) {
            Main.processTest(
                currentTest, currentStatus, currentError,
                testNames, testStatuses, failedTestErrors,
                validationIssues, seenTestNames
            );
        }

        int totalTests = testNames.size();
        int passedTests = 0;
        int failedTests = 0;

        JsonArray tests = new JsonArray();

        for (String name : testNames) {

            String status = testStatuses.get(name);
            String error = failedTestErrors.get(name);

            if ("PASSED".equals(status)) {
                passedTests++;
            } else if ("FAILED".equals(status)) {
                failedTests++;
            }

            JsonObject test = new JsonObject();
            test.addProperty("name", name);
            test.addProperty("status", status == null ? "INVALID" : status);

            if (error != null) {
                test.addProperty("error", error);
                test.addProperty(
                    "analysis", Main.analyseErrorWithAI(error)
                );
            }

            tests.add(test);
        }

        double passRate = totalTests == 0
            ? 0
            : (passedTests * 100.0) / totalTests;

        JsonArray issues = new JsonArray();

        for (String issue : validationIssues) {
            issues.add(issue);
        }

        JsonObject result = new JsonObject();

        result.addProperty("totalTests", totalTests);
        result.addProperty("passedTests", passedTests);
        result.addProperty("failedTests", failedTests);
        result.addProperty("passRate", passRate);

        result.add("tests", tests);
        result.add("issues", issues);

        return result;
    }

    private static void sendResponse(
        HttpExchange exchange, int status, String message
    ) throws IOException {

        byte[] response = message.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, response.length);
        exchange.getResponseBody().write(response);
        exchange.close();
    }
}
