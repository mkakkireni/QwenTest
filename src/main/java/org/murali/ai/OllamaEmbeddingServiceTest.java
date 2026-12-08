
package org.murali.ai;

import java.util.List;

public class OllamaEmbeddingServiceTest {

    public static void main(String[] args) throws Exception {

        OllamaEmbeddingService embeddingService =
                new OllamaEmbeddingService();

        String text = "SAP Commerce is an enterprise e-commerce platform.";

        List<Float> embedding =
                embeddingService.generateEmbedding(text);

        System.out.println("Embedding generated successfully!");
        System.out.println("Vector dimensions: " + embedding.size());

        System.out.println("First 5 values:");

        embedding.stream()
                .limit(5)
                .forEach(System.out::println);
    }
}
