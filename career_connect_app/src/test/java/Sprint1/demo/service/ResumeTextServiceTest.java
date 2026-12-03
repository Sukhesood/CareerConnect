package Sprint1.demo.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResumeTextServiceTest {

    private final ResumeTextService reader = new ResumeTextService();
    private final CoverLetterPdfService pdfMaker = new CoverLetterPdfService();

    @Test
    void readsTheTextOfAPdf() {
        byte[] pdf = pdfMaker.createPdf("Java developer with Spring Boot experience");

        String text = reader.extractText(pdf);

        assertTrue(text.contains("Spring Boot"));
    }

    @Test
    void returnsNullWhenTheFileIsNotAPdf() {
        assertNull(reader.extractText("this is not a pdf".getBytes()));
    }

    @Test
    void returnsNullWhenThereIsNoData() {
        assertNull(reader.extractText(null));
    }
}