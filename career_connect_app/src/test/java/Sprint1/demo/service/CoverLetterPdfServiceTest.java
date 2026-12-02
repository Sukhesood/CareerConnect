package Sprint1.demo.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverLetterPdfServiceTest {

    private final CoverLetterPdfService service = new CoverLetterPdfService();

    @Test
    void createsARealPdfFromTheLetterText() {
        String letter = "Dear Hiring Manager,\n\nI am excited to apply.\n\nSincerely,\nAlex";

        byte[] pdf = service.createPdf(letter);

        // Every PDF file starts with the characters %PDF
        String start = new String(pdf, 0, 4, StandardCharsets.US_ASCII);
        assertEquals("%PDF", start);
        assertTrue(pdf.length > 500);
    }

    @Test
    void refusesAnEmptyLetter() {
        assertThrows(IllegalArgumentException.class, () -> service.createPdf("   "));
    }

    @Test
    void refusesAMissingLetter() {
        assertThrows(IllegalArgumentException.class, () -> service.createPdf(null));
    }
}