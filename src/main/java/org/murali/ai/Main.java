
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

        // Stores the complete conversation
        List<ObjectNode> conversation = new ArrayList<>();

        System.out.println("Select a model:");
        System.out.println("1. Qwen 3.5 9B");
        System.out.println("2. Llama 3.2");
        System.out.print("Enter choice: ");

        String choice = scanner.nextLine();

        String model = choice.equals("2")
                ? "llama3.2"
                : "qwen3.5:9b";

        System.out.println("\nUsing model: " + model);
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

            // Add user message to conversation history
            ObjectNode userMessage = mapper.createObjectNode();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);

            conversation.add(userMessage);

            try {
                // Build Ollama chat request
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

                // Add assistant response to conversation history
                conversation.add(
                        (ObjectNode) assistantMessage.deepCopy()
                );

            } catch (Exception e) {

                // Remove failed user message from history
                conversation.remove(conversation.size() - 1);

                System.out.println("Error: " + e.getMessage());
            }
        }

        scanner.close();
        System.out.println("\nChat ended.");
    }
}
