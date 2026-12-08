
package org.murali.ai;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PdfTextExtractor {

    public List<TextChunk> extractChunks(String pdfPath)
            throws IOException {

        List<TextChunk> allChunks = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {

            PDFTextStripper pdfStripper = new PDFTextStripper();
            TextChunker textChunker = new TextChunker();

            System.out.println(
                    "Total Pages: " + document.getNumberOfPages()
            );

            for (int page = 1;
                 page <= document.getNumberOfPages();
                 page++) {

                pdfStripper.setStartPage(page);
                pdfStripper.setEndPage(page);

                String pageText = pdfStripper.getText(document);

                List<TextChunk> pageChunks =
                        textChunker.chunkText(pageText, page);

                allChunks.addAll(pageChunks);
            }
        }

        return allChunks;
    }

    public static void main(String[] args) {

        String pdfPath =
                "/Volumes/AI_WORKSPACE/RAG_Datasets/SAP_Commerce/"
                        + "SAP_Commerce_2205_Technical_Design_Document.pdf";

        try {

            PdfTextExtractor extractor = new PdfTextExtractor();

            List<TextChunk> chunks =
                    extractor.extractChunks(pdfPath);

            System.out.println("\n========== CHUNKING SUMMARY ==========");

            for (TextChunk chunk : chunks) {

                System.out.println(
                        "\nChunk Number: " + chunk.getChunkNumber()
                );

                System.out.println(
                        "Page Number: " + chunk.getPageNumber()
                );

                System.out.println(
                        "Content:\n" + chunk.getContent()
                );

                System.out.println(
                        "Character Count: " + chunk.getContent().length()
                );
            }

            System.out.println("\nTotal Chunks: " + chunks.size());

        } catch (IOException e) {

            System.err.println(
                    "Error processing PDF: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }
}
