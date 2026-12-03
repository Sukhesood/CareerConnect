package Sprint1.demo.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class ResumeTextService {

    // Reads the words out of a PDF resume. Returns null if it cannot be read.
    public String extractText(byte[] pdfData) {
        if (pdfData == null || pdfData.length == 0) {
            return null;
        }

        try (PDDocument document = Loader.loadPDF(pdfData)) {
            String text = new PDFTextStripper().getText(document).trim();
            return text.isEmpty() ? null : text;
        } catch (IOException exception) {
            return null;
        }
    }
}