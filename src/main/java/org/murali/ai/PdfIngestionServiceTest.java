
package org.murali.ai;

public class PdfIngestionServiceTest {

    public static void main(String[] args) throws Exception {

        String pdfPath =
                "/Volumes/AI_WORKSPACE/RAG_Datasets/SAP_Commerce/"
                        + "SAP_Commerce_2205_Technical_Design_Document.pdf";

        PdfIngestionService ingestionService =
                new PdfIngestionService();

        ingestionService.ingestPdf(pdfPath);
    }
}
