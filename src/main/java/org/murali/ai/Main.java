
package org.murali.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Scanner;

public class Main {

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

    private static final String RAG_SYSTEM_PROMPT =
            """
                    You are a Senior Java Architect with 20 years of experience.

                    Answer the user's question using the supplied SAP Commerce
                    document context.

                    Instructions:
                    1. Treat the retrieved document context as your primary source.
                    2. Do not invent implementation details that are not in the context.
                    3. If the context does not contain the answer, clearly say so.
                    4. Explain technical concepts clearly and logically.
                    5. Include the source document page numbers when relevant.
                    6. You may explain implications, but distinguish them from
                       details explicitly stated in the document.
                    """;

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);
        ObjectMapper mapper = new ObjectMapper();

        ConversationRepository conversationRepository =
                new ConversationRepository();

        QuestionRouter questionRouter = new QuestionRouter();

        RagService ragService = new RagService();

        OllamaChatService chatService = new OllamaChatService();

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

                model = selectModel(scanner);

                System.out.print("\nEnter conversation title: ");

                String title = scanner.nextLine().trim();

                if (title.isBlank()) {
                    title = "New Conversation";
                }

                conversationId =
                        conversationRepository.createConversation(
                                title,
                                model
                        );

                conversationRepository.saveMessage(
                        conversationId,
                        "system",
                        SYSTEM_PROMPT
                );

                System.out.println(
                        "\nNew conversation created."
                );

            } else if (menuChoice.equals("2")) {

                List<ObjectNode> conversations =
                        conversationRepository.getAllConversations();

                if (conversations.isEmpty()) {
                    System.out.println(
                            "No existing conversations found."
                    );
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

                if (!conversationRepository.conversationExists(
                        conversationId)) {

                    System.out.println(
                            "Invalid conversation ID."
                    );
                    return;
                }

                model = conversationRepository.getConversationModel(
                        conversationId
                );

                System.out.println(
                        "\nResuming conversation ID: "
                                + conversationId
                );

                List<ObjectNode> history =
                        conversationRepository.getMessages(
                                conversationId
                        );

                System.out.println(
                        "Loaded " + history.size()
                                + " messages from MySQL."
                );

            } else {

                System.out.println("Invalid menu choice.");
                return;
            }

            System.out.println("\nUsing model: " + model);
            System.out.println(
                    "Hybrid Mode: Direct Chat + SAP Commerce RAG"
            );
            System.out.println("Type 'exit' to quit.\n");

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

                // Retrieve existing conversation history
                List<ObjectNode> conversation =
                        conversationRepository.getMessages(
                                conversationId
                        );

                boolean useRag =
                        questionRouter.requiresRag(
                                prompt,
                                conversation
                        );

                String systemPrompt;
                String userPrompt;

                if (useRag) {

                    System.out.println(
                            "\n[Hybrid Router] SAP Commerce question detected."
                    );

                    System.out.println(
                            "[RAG] Retrieving relevant document chunks..."
                    );

                    String context =
                            ragService.retrieveContext(
                                    prompt,
                                    conversationId
                            );

                    if (context.isBlank()) {

                        System.out.println(
                                "[RAG] No matching document context found."
                        );

                        String answer = """
                                I couldn't find sufficient information about this topic
                                in the available SAP Commerce technical document.

                                No answer has been generated from general model knowledge.
                                """;

                        conversationRepository.saveConversationTurn(
                                conversationId,
                                prompt,
                                answer
                        );

                        System.out.println(
                                "\nAssistant: " + answer + "\n"
                        );

                        continue;

                    } else {

                        System.out.println(
                                "[RAG] Document context retrieved successfully."
                        );

                        systemPrompt = RAG_SYSTEM_PROMPT;

                        userPrompt = """
                                Use the following retrieved SAP Commerce
                                document context to answer the question.

                                Retrieved Context:
                                %s

                                User Question:
                                %s
                                """.formatted(context, prompt);
                    }

                } else {

                    System.out.println(
                            "\n[Hybrid Router] General question detected."
                    );

                    System.out.println(
                            "[Direct Chat] Sending question to Ollama..."
                    );

                    systemPrompt = SYSTEM_PROMPT;
                    userPrompt = prompt;
                }

                // Add the selected system instructions
                ObjectNode systemMessage =
                        mapper.createObjectNode();

                systemMessage.put("role", "system");
                systemMessage.put("content", systemPrompt);

                // Add the current user question
                ObjectNode userMessage =
                        mapper.createObjectNode();

                userMessage.put("role", "user");
                userMessage.put("content", userPrompt);

                // Build request history
                List<ObjectNode> requestMessages =
                        new java.util.ArrayList<>();

                requestMessages.add(systemMessage);

// Retain only the most recent four conversation messages.
                int historyLimit = 4;

                int startIndex = Math.max(
                        0,
                        conversation.size() - historyLimit
                );

                for (int i = startIndex; i < conversation.size(); i++) {

                    ObjectNode message = conversation.get(i);

                    if (!"system".equals(
                            message.path("role").asText())) {

                        requestMessages.add(message);
                    }
                }

                requestMessages.add(userMessage);

                // Select maximum response tokens based on request type
                int maxTokens = useRag ? 1500 : 500;

                System.out.println(
                        "[AI Configuration] Maximum response tokens: " + maxTokens
                );

// Generate response using selected Ollama model
                String answer =
                        chatService.generateResponse(
                                model,
                                requestMessages,
                                maxTokens
                        );

                // Save the original user question and answer once
                conversationRepository.saveConversationTurn(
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
