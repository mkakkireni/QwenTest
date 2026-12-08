
package org.murali.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public class OllamaEmbeddingService {

    private static final String OLLAMA_URL =
            "http://localhost:11434/api/embed";

    private static final String MODEL =
            "nomic-embed-text";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OllamaEmbeddingService() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    // Generate embedding for document content
    public List<Float> generateEmbedding(String text)
            throws Exception {

        return generateEmbeddingWithPrefix(
                "search_document: ", text
        );
    }

    // Generate embedding for user search queries
    public List<Float> generateQueryEmbedding(String query)
            throws Exception {

        return generateEmbeddingWithPrefix(
                "search_query: ", query
        );
    }

    // Common embedding generation logic
    private List<Float> generateEmbeddingWithPrefix(
            String prefix,
            String text
    ) throws Exception {

        ObjectNode requestBody = objectMapper.createObjectNode();

        requestBody.put("model", MODEL);

        ArrayNode inputArray = requestBody.putArray("input");
        inputArray.add(prefix + text);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(requestBody)))
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "Ollama embedding failed. HTTP status: "
                            + response.statusCode()
                            + ", response: " + response.body()
            );
        }

        JsonNode responseJson =
                objectMapper.readTree(response.body());

        JsonNode embeddingArray =
                responseJson.path("embeddings").get(0);

        if (embeddingArray == null || !embeddingArray.isArray()) {
            throw new RuntimeException(
                    "Invalid embedding response from Ollama"
            );
        }

        List<Float> embedding = new ArrayList<>();

        for (JsonNode value : embeddingArray) {
            embedding.add(value.floatValue());
        }

        return embedding;
    }
}
