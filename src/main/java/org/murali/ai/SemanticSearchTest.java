
package org.murali.ai;

import java.util.List;

public class SemanticSearchTest {

    public static void main(String[] args) throws Exception {

        String query =
                "How is the warranty fee calculated in SAP Commerce?";

        String documentName =
                "SAP_Commerce_2205_Technical_Design_Document.pdf";

        OllamaEmbeddingService embeddingService =
                new OllamaEmbeddingService();

        List<Float> queryEmbedding =
                embeddingService.generateQueryEmbedding(query);

        DocumentEmbeddingRepository repository =
                new DocumentEmbeddingRepository();

        List<SearchResult> results =
                repository.searchSimilarChunks(
                        queryEmbedding,
                        5,
                        documentName
                );

        System.out.println("\n========== SIMILARITY SEARCH ==========");
        System.out.println("Query: " + query);

        for (SearchResult result : results) {

            System.out.println("\nDocument: "
                    + result.getDocumentName());

            System.out.println("Page: "
                    + result.getPageNumber());

            System.out.println("Cosine Distance: "
                    + result.getCosineDistance());

            System.out.println("-----------------------------------");
        }

        System.out.println("\nTotal matching chunks: " + results.size());
    }
}
