
package org.murali.ai;

public class SearchResult {

    private final String documentName;
    private final int pageNumber;
    private final int chunkNumber;
    private final String chunkText;
    private final double cosineDistance;

    public SearchResult(
            String documentName,
            int pageNumber,
            int chunkNumber,
            String chunkText,
            double cosineDistance
    ) {
        this.documentName = documentName;
        this.pageNumber = pageNumber;
        this.chunkNumber = chunkNumber;
        this.chunkText = chunkText;
        this.cosineDistance = cosineDistance;
    }

    public String getDocumentName() {
        return documentName;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public int getChunkNumber() {
        return chunkNumber;
    }

    public String getChunkText() {
        return chunkText;
    }

    public double getCosineDistance() {
        return cosineDistance;
    }
}
