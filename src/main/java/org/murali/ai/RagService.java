
package org.murali.ai;

import java.util.List;

public class RagService {

    private static final String DOCUMENT_NAME =
            "SAP_Commerce_2205_Technical_Design_Document.pdf";

    private static final double MAX_COSINE_DISTANCE = 0.32;

    private static final int MAX_RESULTS = 5;

    private final OllamaEmbeddingService embeddingService;
    private final DocumentEmbeddingRepository repository;
    private final ConversationRepository conversationRepository;

    public RagService() {
        this.embeddingService = new OllamaEmbeddingService();
        this.repository = new DocumentEmbeddingRepository();
        this.conversationRepository = new ConversationRepository();
    }

    public String retrieveContext(
            String question,
            long conversationId) throws Exception {

        // Retrieve the previous successful RAG topic from MySQL.
        String previousRagContext =
                conversationRepository.getRagContext(conversationId);

        // Build a contextual search query.
        String contextualQuery;

        boolean isFollowUp =
                question.toLowerCase().matches(
                        "^(what about|how about|what are|which are|where is|how does it|how is it|explain that|explain more|tell me more|why is that|what is its|what are its|and the|also explain).*"
                );

        if (previousRagContext == null ||
                previousRagContext.isBlank() ||
                !isFollowUp) {

            contextualQuery = question;

        } else {

            contextualQuery =
                    previousRagContext + " " + question;
        }

        System.out.println(
                "[RAG] Contextual search query: " + contextualQuery
        );

        // Generate query embedding.
        List<Float> queryEmbedding =
                embeddingService.generateQueryEmbedding(contextualQuery);

        // Search only the SAP Commerce PDF.
        List<SearchResult> results =
                repository.searchSimilarChunks(
                        queryEmbedding,
                        MAX_RESULTS,
                        DOCUMENT_NAME
                );

        if (results.isEmpty()) {
            return "";
        }

        StringBuilder context = new StringBuilder();

        for (SearchResult result : results) {

            double distance = result.getCosineDistance();

            if (distance > MAX_COSINE_DISTANCE) {

                System.out.println(
                        "[RAG] Rejected chunk - Page: "
                                + result.getPageNumber()
                                + ", Distance: " + distance
                );

                continue;
            }

            System.out.println(
                    "[RAG] Accepted chunk - Page: "
                            + result.getPageNumber()
                            + ", Distance: " + distance
            );

            context.append("\n--- Retrieved Document Chunk ---\n");

            context.append("Document: ")
                    .append(result.getDocumentName())
                    .append("\n");

            context.append("Page: ")
                    .append(result.getPageNumber())
                    .append("\n\n");

            context.append(result.getChunkText())
                    .append("\n");
        }

        String retrievedContext = context.toString();

        // Update the saved RAG topic only for a new explicit topic.
// Follow-up questions must not keep extending the stored context.
        if (!retrievedContext.isBlank()) {

            if (previousRagContext == null ||
                    previousRagContext.isBlank()) {

                conversationRepository.saveRagContext(
                        conversationId,
                        question
                );

                System.out.println(
                        "[RAG] Initial topic saved as persistent context."
                );

            } else {

                System.out.println(
                        "[RAG] Existing persistent topic retained."
                );
            }
        }

        return retrievedContext;
    }
}
