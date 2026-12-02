package Sprint1.demo.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

@Service
public class CoverLetterPdfService {

    // Turns the cover letter text into the bytes of a PDF file
    public byte[] createPdf(String letterText) {
        if (letterText == null || letterText.isBlank()) {
            throw new IllegalArgumentException("The cover letter is empty.");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, 72, 72, 72, 72);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font font = FontFactory.getFont(FontFactory.HELVETICA, 11);

            // A blank line in the text starts a new paragraph in the PDF
            for (String block : letterText.trim().split("\\R\\R")) {
                Paragraph paragraph = new Paragraph(block.trim(), font);
                paragraph.setSpacingAfter(10);
                document.add(paragraph);
            }
        } catch (DocumentException exception) {
            throw new IllegalStateException("Could not create the PDF.", exception);
        } finally {
            document.close();
        }

        return out.toByteArray();
    }
}