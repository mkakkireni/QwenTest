package org.murali.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);
        ObjectMapper mapper = new ObjectMapper();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();

        System.out.println("=================================");
        System.out.println("       LOCAL AI CHATBOT");
        System.out.println("=================================");

        System.out.println("Select your LLM model:");
        System.out.println("1. Qwen 3.5 9B");
        System.out.println("2. Llama 3.2");

        System.out.print("Enter your choice (1 or 2): ");
        String choice = scanner.nextLine().trim();

        String model;

        switch (choice) {
            case "1":
                model = "qwen3.5:9b";
                break;
            case "2":
                model = "llama3.2";
                break;
            default:
                System.out.println("Invalid selection. Exiting.");
                scanner.close();
                return;
        }

        System.out.println("\nSelected model: " + model);
        System.out.println("Type 'exit' to quit the chatbot.");

        while (true) {

            System.out.print("\nYou: ");
            String prompt = scanner.nextLine().trim();

            if (prompt.equalsIgnoreCase("exit")) {
                System.out.println("Chatbot closed.");
                break;
            }

            if (prompt.isEmpty()) {
                System.out.println("Please enter a question.");
                continue;
            }

            ObjectNode requestBody = mapper.createObjectNode();
            requestBody.put("model", model);
            requestBody.put("prompt", prompt);
            requestBody.put("stream", false);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:11434/api/generate"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(requestBody)
                    ))
                    .timeout(Duration.ofMinutes(3))
                    .build();

            try {
                HttpResponse<String> response = client.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                if (response.statusCode() != 200) {
                    System.out.println(
                            "Ollama request failed: " + response.body()
                    );
                    continue;
                }

                JsonNode root = mapper.readTree(response.body());
                String answer = root.path("response").asText();

                System.out.println("\nAI: ");
                System.out.println(answer);

            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        scanner.close();
    }
}