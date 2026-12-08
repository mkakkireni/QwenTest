
package org.murali.ai;

import java.util.List;

public class DocumentEmbeddingRepositoryTest {

    public static void main(String[] args) throws Exception {

        String documentName = "java-test.txt";

        String text = """
                Java is an object-oriented programming language.
                It is widely used for enterprise application development.
                SAP Commerce is built using Java and the Spring Framework.
                """;

        // Step 1: Generate embedding using Ollama
        OllamaEmbeddingService embeddingService =
                new OllamaEmbeddingService();

        List<Float> embedding =
                embeddingService.generateEmbedding(text);

        System.out.println(
                "Generated embedding dimensions: " + embedding.size()
        );

        // Step 2: Save chunk and embedding in PostgreSQL
        DocumentEmbeddingRepository repository =
                new DocumentEmbeddingRepository();

        repository.saveChunk(
                documentName,
                1,
                1,
                text,
                embedding
        );

        System.out.println("Test completed successfully!");
    }
}
