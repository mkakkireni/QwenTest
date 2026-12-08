
package org.murali.ai;

import java.util.List;

public class TextChunkerTest {

    public static void main(String[] args) {

        TextChunker chunker = new TextChunker();

        String testText = "A".repeat(5000);

        List<TextChunk> chunks = chunker.chunkText(testText, 1);

        System.out.println("Original Text Length: " + testText.length());
        System.out.println("Total Chunks: " + chunks.size());

        for (TextChunk chunk : chunks) {

            System.out.println(
                    "Chunk: " + chunk.getChunkNumber()
                            + " | Page: " + chunk.getPageNumber()
                            + " | Characters: " + chunk.getContent().length()
            );
        }
    }
}
