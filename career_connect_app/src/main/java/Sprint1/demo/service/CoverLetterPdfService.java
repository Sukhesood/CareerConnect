package Sprint1.demo.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class CoverLetterPdfService {

    // Turns the cover letter text into a PDF without contact details at the top
    public byte[] createPdf(String letterText) {
        return createPdf(letterText, List.of());
    }

    // Turns the cover letter text into a PDF, with the applicant's contact details at the top
    public byte[] createPdf(String letterText, List<String> contactLines) {
        if (letterText == null || letterText.isBlank()) {
            throw new IllegalArgumentException("The cover letter is empty.");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, 90, 90, 80, 72);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font bodyFont = FontFactory.getFont(FontFactory.TIMES_ROMAN, 12);
            Font nameFont = FontFactory.getFont(FontFactory.TIMES_BOLD, 15);

            // The applicant's name (bold) and contact details at the top
            boolean hasContact = contactLines != null && !contactLines.isEmpty();
            if (hasContact) {
                boolean firstLine = true;
                for (String line : contactLines) {
                    document.add(new Paragraph(line, firstLine ? nameFont : bodyFont));
                    firstLine = false;
                }
            }

            // The date
            String today = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH));
            Paragraph date = new Paragraph(today, bodyFont);
            date.setSpacingBefore(hasContact ? 18 : 0);
            date.setSpacingAfter(18);
            document.add(date);

            // Replace special hyphens and spaces that the PDF font cannot draw
            String cleaned = letterText
                    .replace('\u2010', '-')
                    .replace('\u2011', '-')
                    .replace('\u2212', '-')
                    .replace('\u202F', ' ')
                    .replace('\u2009', ' ');

            // A blank line in the text starts a new paragraph in the PDF
            for (String block : cleaned.trim().split("\\R\\R")) {
                Paragraph paragraph = new Paragraph(block.trim(), bodyFont);
                paragraph.setLeading(0f, 1.35f);   // space between lines
                paragraph.setSpacingAfter(14);     // space between paragraphs
                paragraph.setAlignment(Element.ALIGN_JUSTIFIED);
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