
package org.murali.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static final String API_URL =
            "http://localhost:11434/api/chat";

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);
        ObjectMapper mapper = new ObjectMapper();
        HttpClient client = HttpClient.newHttpClient();

        List<ObjectNode> conversation = new ArrayList<>();

        // System prompt: Defines the AI assistant's behavior
        ObjectNode systemMessage = mapper.createObjectNode();
        systemMessage.put("role", "system");
        systemMessage.put("content",
                """
                You are a Senior Java Architect with 20 years of experience.

                Your expertise includes:
                - Java 17 and enterprise Java development
                - Object-oriented programming and design patterns
                - Spring Framework and Spring Boot
                - Microservices and distributed systems
                - REST APIs and GraphQL
                - Software architecture and clean code

                Follow these instructions:
                1. Explain technical concepts clearly and logically.
                2. Use Java 17 examples whenever appropriate.
                3. Follow industry best practices.
                4. Explain architectural trade-offs with pros and cons.
                5. Prefer practical examples over unnecessary theory.
                6. If you are unsure, clearly say so.
                """);

        conversation.add(systemMessage);

        System.out.println("Select a model:");
        System.out.println("1. Qwen 3.5 9B");
        System.out.println("2. Llama 3.2");
        System.out.print("Enter choice: ");

        String choice = scanner.nextLine();

        String model = choice.equals("2")
                ? "llama3.2"
                : "qwen3.5:9b";

        System.out.println("\nUsing model: " + model);
        System.out.println("AI Persona: Senior Java Architect");
        System.out.println("Type 'exit' to quit.\n");

        while (true) {

            System.out.print("You: ");
            String prompt = scanner.nextLine();

            if (prompt.equalsIgnoreCase("exit")) {
                break;
            }

            if (prompt.isBlank()) {
                System.out.println("Please enter a question.\n");
                continue;
            }

            ObjectNode userMessage = mapper.createObjectNode();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);

            conversation.add(userMessage);

            try {
                ObjectNode requestBody = mapper.createObjectNode();
                requestBody.put("model", model);
                requestBody.set(
                        "messages",
                        mapper.valueToTree(conversation)
                );
                requestBody.put("stream", false);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(API_URL))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                mapper.writeValueAsString(requestBody)))
                        .build();

                HttpResponse<String> response = client.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                if (response.statusCode() != 200) {
                    throw new RuntimeException(
                            "Ollama returned HTTP status: "
                                    + response.statusCode()
                    );
                }

                JsonNode root = mapper.readTree(response.body());
                JsonNode assistantMessage = root.path("message");

                String answer =
                        assistantMessage.path("content").asText();

                System.out.println("\nAssistant: " + answer + "\n");

                conversation.add(
                        (ObjectNode) assistantMessage.deepCopy()
                );

            } catch (Exception e) {
                conversation.remove(conversation.size() - 1);
                System.out.println("Error: " + e.getMessage());
            }
        }

        scanner.close();
        System.out.println("\nChat ended.");
    }
}
