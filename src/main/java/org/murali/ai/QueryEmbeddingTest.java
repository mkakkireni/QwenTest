
package org.murali.ai;

import java.util.List;

public class QueryEmbeddingTest {

    public static void main(String[] args) throws Exception {

        OllamaEmbeddingService embeddingService =
                new OllamaEmbeddingService();

        String query =
                "How is the warranty fee calculated in SAP Commerce?";

        List<Float> embedding =
                embeddingService.generateQueryEmbedding(query);

        System.out.println("Query: " + query);

        System.out.println(
                "Query embedding dimensions: " + embedding.size()
        );

        System.out.println("First 5 vector values:");

        embedding.stream()
                .limit(5)
                .forEach(System.out::println);
    }
}
