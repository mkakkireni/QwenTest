
package org.murali.ai;

public class TextChunk {

    private final int chunkNumber;
    private final int pageNumber;
    private final String content;

    public TextChunk(int chunkNumber, int pageNumber, String content) {
        this.chunkNumber = chunkNumber;
        this.pageNumber = pageNumber;
        this.content = content;
    }

    public int getChunkNumber() {
        return chunkNumber;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public String getContent() {
        return content;
    }
}
