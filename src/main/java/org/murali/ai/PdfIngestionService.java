
package org.murali.ai;

import java.io.File;
import java.util.List;

public class PdfIngestionService {

    private final PdfTextExtractor pdfTextExtractor;
    private final OllamaEmbeddingService embeddingService;
    private final DocumentEmbeddingRepository repository;

    public PdfIngestionService() {

        this.pdfTextExtractor = new PdfTextExtractor();
        this.embeddingService = new OllamaEmbeddingService();
        this.repository = new DocumentEmbeddingRepository();
    }

    public void ingestPdf(String pdfPath) throws Exception {

        System.out.println("\n========== PDF INGESTION STARTED ==========");

        String documentName = new File(pdfPath).getName();

        // Step 1: Extract PDF text and create chunks
        List<TextChunk> chunks =
                pdfTextExtractor.extractChunks(pdfPath);

        System.out.println("Total chunks found: " + chunks.size());

        // Step 2: Generate embeddings and store in PostgreSQL
        int processed = 0;

        for (TextChunk chunk : chunks) {

            System.out.println(
                    "\nProcessing Page: " + chunk.getPageNumber()
                            + ", Chunk: " + chunk.getChunkNumber()
            );

            List<Float> embedding =
                    embeddingService.generateEmbedding(
                            chunk.getContent()
                    );

            repository.saveChunk(
                    documentName,
                    chunk.getPageNumber(),
                    chunk.getChunkNumber(),
                    chunk.getContent(),
                    embedding
            );

            processed++;

            System.out.println(
                    "Ingestion progress: "
                            + processed + "/" + chunks.size()
            );
        }

        System.out.println("\n========== INGESTION COMPLETED ==========");
        System.out.println("Document: " + documentName);
        System.out.println("Total chunks stored: " + processed);
    }
}
