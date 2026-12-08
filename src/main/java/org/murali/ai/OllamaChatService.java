
package org.murali.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

public class OllamaChatService {

    private static final String API_URL =
            "http://localhost:11434/api/chat";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OllamaChatService() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    public String generateResponse(
            String model,
            List<ObjectNode> conversation,
            int maxTokens
    ) throws Exception {

        ObjectNode requestBody =
                objectMapper.createObjectNode();

        requestBody.put("model", model);

        ArrayNode messages = requestBody.putArray("messages");

        for (ObjectNode message : conversation) {
            messages.add(message);
        }

        requestBody.put("stream", false);

        requestBody.put("think", false);

        // Configure maximum generated tokens
        ObjectNode options = requestBody.putObject("options");
        options.put("num_predict", maxTokens);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(requestBody)))
                .build();

        long requestStartTime = System.nanoTime();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        long requestEndTime = System.nanoTime();

        double requestDurationSeconds =
                (requestEndTime - requestStartTime) / 1_000_000_000.0;

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "Ollama returned HTTP status: "
                            + response.statusCode()
                            + ", response: " + response.body()
            );
        }

        JsonNode root =
                objectMapper.readTree(response.body());

        // Extract Ollama performance metrics
        long totalDuration = root.path("total_duration").asLong(0);
        long loadDuration = root.path("load_duration").asLong(0);

        long promptEvalCount = root.path("prompt_eval_count").asLong(0);
        long promptEvalDuration = root.path("prompt_eval_duration").asLong(0);

        long evalCount = root.path("eval_count").asLong(0);
        long evalDuration = root.path("eval_duration").asLong(0);

// Convert nanoseconds to seconds
        double ollamaDurationSeconds =
                totalDuration / 1_000_000_000.0;

        double modelLoadSeconds =
                loadDuration / 1_000_000_000.0;

        double promptEvalSeconds =
                promptEvalDuration / 1_000_000_000.0;

        double generationSeconds =
                evalDuration / 1_000_000_000.0;

// Calculate generation speed
        double tokensPerSecond = evalDuration > 0
                ? (evalCount * 1_000_000_000.0) / evalDuration
                : 0;

        JsonNode assistantMessage =
                root.path("message");

        System.out.println("Thinking field present: "
                + assistantMessage.hasNonNull("thinking"));

        System.out.println("Thinking length: "
                + assistantMessage.path("thinking").asText().length());


        if (!assistantMessage.hasNonNull("content")) {
            throw new RuntimeException(
                    "Ollama returned an empty response."
            );
        }

        System.out.println();
        System.out.println("========== OLLAMA PERFORMANCE ==========");
        System.out.println("Model                  : " + model);
        System.out.println("HTTP Status            : " + response.statusCode());

        System.out.printf(
                "Java Request Duration  : %.2f seconds%n",
                requestDurationSeconds
        );

        System.out.printf(
                "Ollama Total Duration  : %.2f seconds%n",
                ollamaDurationSeconds
        );

        System.out.printf(
                "Model Load Time        : %.2f seconds%n",
                modelLoadSeconds
        );

        System.out.println("Prompt Tokens          : " + promptEvalCount);

        System.out.printf(
                "Prompt Evaluation Time : %.2f seconds%n",
                promptEvalSeconds
        );

        System.out.println("Generated Tokens       : " + evalCount);

        System.out.printf(
                "Generation Time        : %.2f seconds%n",
                generationSeconds
        );

        System.out.printf(
                "Generation Speed       : %.2f tokens/sec%n",
                tokensPerSecond
        );

        System.out.println("========================================");
        System.out.println();

        return assistantMessage.path("content").asText();
    }
}
