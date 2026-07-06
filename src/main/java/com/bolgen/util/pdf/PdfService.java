package com.bolgen.util.pdf;

import com.bolgen.entity.BolTemplate;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Service
public class PdfService {

    @Value("${app.storage.generated-dir}")
    private String generatedDir;

    private static final String[] COPY_LABELS = {
            "SHIPPER COPY",
            "RECEIVER COPY",
            "RECORDS COPY"
    };

    public String generateBolPdf(BolTemplate template, String bolNumber, Long companyId) throws IOException {

        // Load the blank template PDF from disk
        File templateFile = new File(template.getFilePath());
        if (!templateFile.exists()) {
            throw new IOException("Template file not found: " + template.getFilePath());
        }

        // Resolve absolute path — same reason as TemplateService
        Path outputDir = Paths.get(System.getProperty("user.dir"), generatedDir, String.valueOf(companyId));
        Files.createDirectories(outputDir);

        String fileName = bolNumber + ".pdf";
        String outputPath = outputDir.resolve(fileName).toString();

        // Load template and build 3-page output PDF
        try (PDDocument templateDoc = Loader.loadPDF(templateFile);
             PDDocument outputDoc = new PDDocument()) {

            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            for (String label : COPY_LABELS) {
                // Import the template page into the output document
                PDPage templatePage = templateDoc.getPage(0);
                PDPage newPage = outputDoc.importPage(templatePage);

                // Overlay BOL number and copy label on the imported page
                try (PDPageContentStream content = new PDPageContentStream(
                        outputDoc, newPage, PDPageContentStream.AppendMode.APPEND, true, true)) {

                    // Stamp BOL number
                    content.beginText();
                    content.setFont(font, 14);
                    content.newLineAtOffset(template.getBolNumberX(), template.getBolNumberY());
                    content.showText("BOL No. " + bolNumber);
                    content.endText();

                    // Stamp copy label (SHIPPER COPY / RECEIVER COPY / RECORDS COPY)
                    content.beginText();
                    content.setFont(font, 12);
                    content.newLineAtOffset(template.getCopyLabelX(), template.getCopyLabelY());
                    content.showText(label);
                    content.endText();
                }
            }

            outputDoc.save(outputPath);
            log.info("PDF generated: {}", outputPath);
        }

        return outputPath;
    }
}
