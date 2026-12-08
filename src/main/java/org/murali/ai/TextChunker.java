
package org.murali.ai;

import java.util.ArrayList;
import java.util.List;

public class TextChunker {

    private static final int CHUNK_SIZE = 2000;
    private static final int CHUNK_OVERLAP = 200;

    public List<TextChunk> chunkText(String text, int pageNumber) {

        List<TextChunk> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }

        int start = 0;
        int chunkNumber = 1;

        while (start < text.length()) {

            int end = Math.min(start + CHUNK_SIZE, text.length());

            String chunkContent = text.substring(start, end).trim();

            if (!chunkContent.isEmpty()) {
                chunks.add(
                        new TextChunk(chunkNumber, pageNumber, chunkContent)
                );
                chunkNumber++;
            }

            if (end == text.length()) {
                break;
            }

            start = end - CHUNK_OVERLAP;
        }

        return chunks;
    }
}
