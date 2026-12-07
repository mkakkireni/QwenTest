
package org.murali.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static final String API_URL =
            "http://localhost:11434/api/chat";

    private static final String SYSTEM_PROMPT =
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
            """;

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);
        ObjectMapper mapper = new ObjectMapper();
        HttpClient client = HttpClient.newHttpClient();

        ConversationRepository repository =
                new ConversationRepository();

        long conversationId;
        String model;

        System.out.println("\n================================");
        System.out.println("       Welcome to QwenTest");
        System.out.println("================================\n");

        System.out.println("1. Start New Conversation");
        System.out.println("2. Resume Existing Conversation");
        System.out.print("\nEnter choice: ");

        String menuChoice = scanner.nextLine();

        try {

            if (menuChoice.equals("1")) {

                // Start a new conversation
                model = selectModel(scanner);

                System.out.print("\nEnter conversation title: ");
                String title = scanner.nextLine().trim();

                if (title.isBlank()) {
                    title = "New Conversation";
                }

                conversationId = repository.createConversation(
                        title,
                        model
                );

                repository.saveMessage(
                        conversationId,
                        "system",
                        SYSTEM_PROMPT
                );

                System.out.println(
                        "\nNew conversation created."
                );

            } else if (menuChoice.equals("2")) {

                // List existing conversations
                List<ObjectNode> conversations =
                        repository.getAllConversations();

                if (conversations.isEmpty()) {
                    System.out.println(
                            "No existing conversations found."
                    );
                    scanner.close();
                    return;
                }

                System.out.println("\nAvailable Conversations:");

                for (ObjectNode conversation : conversations) {

                    System.out.println(
                            "ID: " + conversation.get("id").asLong()
                                    + " | Title: "
                                    + conversation.get("title").asText()
                                    + " | Model: "
                                    + conversation.get("model").asText()
                    );
                }

                System.out.print(
                        "\nEnter Conversation ID to resume: "
                );

                conversationId =
                        Long.parseLong(scanner.nextLine());

                if (!repository.conversationExists(
                        conversationId)) {

                    System.out.println(
                            "Invalid conversation ID."
                    );

                    scanner.close();
                    return;
                }

                // Retrieve the original model
                model = repository.getConversationModel(
                        conversationId
                );

                System.out.println(
                        "\nResuming conversation ID: "
                                + conversationId
                );

                // Load stored conversation history
                List<ObjectNode> history =
                        repository.getMessages(conversationId);

                System.out.println(
                        "Loaded " + history.size()
                                + " messages from MySQL."
                );

            } else {

                System.out.println("Invalid menu choice.");
                scanner.close();
                return;
            }

            System.out.println("\nUsing model: " + model);
            System.out.println(
                    "AI Persona: Senior Java Architect"
            );
            System.out.println("Type 'exit' to quit.\n");

            // Start interactive chat
            while (true) {

                System.out.print("You: ");

                String prompt = scanner.nextLine();

                if (prompt.equalsIgnoreCase("exit")) {
                    break;
                }

                if (prompt.isBlank()) {
                    System.out.println(
                            "Please enter a question.\n"
                    );
                    continue;
                }

                // Always retrieve the latest history from MySQL
                List<ObjectNode> conversation =
                        repository.getMessages(conversationId);

                ObjectNode userMessage =
                        mapper.createObjectNode();

                userMessage.put("role", "user");
                userMessage.put("content", prompt);

                conversation.add(userMessage);

                ObjectNode requestBody =
                        mapper.createObjectNode();

                requestBody.put("model", model);

                requestBody.set(
                        "messages",
                        mapper.valueToTree(conversation)
                );

                requestBody.put("stream", false);

                HttpRequest request =
                        HttpRequest.newBuilder()
                                .uri(URI.create(API_URL))
                                .header(
                                        "Content-Type",
                                        "application/json"
                                )
                                .POST(
                                        HttpRequest.BodyPublishers.ofString(
                                                mapper.writeValueAsString(
                                                        requestBody
                                                )
                                        )
                                )
                                .build();

                HttpResponse<String> response =
                        client.send(
                                request,
                                HttpResponse.BodyHandlers.ofString()
                        );

                if (response.statusCode() != 200) {
                    throw new RuntimeException(
                            "Ollama returned HTTP status: "
                                    + response.statusCode()
                    );
                }

                JsonNode root =
                        mapper.readTree(response.body());

                JsonNode assistantMessage =
                        root.path("message");

                if (!assistantMessage.hasNonNull("content")) {
                    throw new RuntimeException(
                            "Ollama returned an empty response."
                    );
                }

                String answer =
                        assistantMessage.path("content").asText();

                // Save successful conversation turn
                repository.saveConversationTurn(
                        conversationId,
                        prompt,
                        answer
                );

                repository.saveConversationTurn(
                        conversationId,
                        prompt,
                        answer
                );

                System.out.println(
                        "\nAssistant: " + answer + "\n"
                );
            }

        } catch (Exception e) {

            System.err.println(
                    "\nApplication error: " + e.getMessage()
            );

            e.printStackTrace();

        } finally {

            scanner.close();
        }

        System.out.println("\nChat ended.");
    }

    private static String selectModel(Scanner scanner) {

        System.out.println("\nSelect a model:");
        System.out.println("1. Qwen 3.5 9B");
        System.out.println("2. Llama 3.2");
        System.out.print("Enter choice: ");

        String choice = scanner.nextLine();

        return choice.equals("2")
                ? "llama3.2"
                : "qwen3.5:9b";
    }
}
