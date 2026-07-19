package com.bolgen.util.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.awt.*;
import java.io.InputStream;
import java.nio.file.Paths;

/**
 * Generates calibration.pdf in the project root — a copy of the shipping tally
 * template with a coordinate grid drawn on top.
 *
 * Blue horizontal lines + labels every 25 pt  →  read Y for each field row.
 * Red  vertical   lines + labels every 50 pt  →  read X for each column.
 * Fine grey lines every 10 pt for precise reading.
 *
 * PDFBox origin = BOTTOM-LEFT corner.
 *
 * Run from bol-generator-api root:
 *   mvn exec:java -Dexec.mainClass="com.bolgen.util.pdf.PdfCalibrationTool"
 *
 * Output: calibration.pdf  (open in any PDF viewer, zoom to 150%+)
 */
public class PdfCalibrationTool {

    public static void main(String[] args) throws Exception {

        String templatePath = "/templates/shipping_tally.pdf";
        String out = Paths.get(System.getProperty("user.dir"), "calibration.pdf").toString();

        InputStream stream = PdfCalibrationTool.class.getResourceAsStream(templatePath);
        if (stream == null) {
            System.err.println("ERROR: Template not found on classpath: " + templatePath);
            System.exit(1);
        }

        try (PDDocument doc = Loader.loadPDF(stream.readAllBytes())) {

            PDPage page = doc.getPage(0);
            float W = page.getMediaBox().getWidth();   // 595
            float H = page.getMediaBox().getHeight();  // 842

            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream cs = new PDPageContentStream(
                    doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {

                // ── Fine grey grid every 10 pt ────────────────────────────────
                cs.setLineWidth(0.15f);
                for (int y = 0; y <= (int) H; y += 10) {
                    if (y % 25 == 0) continue;
                    cs.setStrokingColor(new Color(180, 180, 180, 60));
                    cs.moveTo(0, y); cs.lineTo(W, y); cs.stroke();
                }
                for (int x = 0; x <= (int) W; x += 10) {
                    if (x % 50 == 0) continue;
                    cs.setStrokingColor(new Color(180, 180, 180, 60));
                    cs.moveTo(x, 0); cs.lineTo(x, H); cs.stroke();
                }

                // ── Blue horizontal lines every 25 pt (Y labels) ──────────────
                cs.setLineWidth(0.4f);
                for (int y = 0; y <= (int) H; y += 25) {
                    cs.setStrokingColor(new Color(0, 0, 200, 100));
                    cs.moveTo(0, y); cs.lineTo(W, y); cs.stroke();

                    cs.setNonStrokingColor(new Color(0, 0, 180));
                    cs.beginText();
                    cs.setFont(font, 5);
                    cs.newLineAtOffset(1, y + 1);
                    cs.showText("y=" + y);
                    cs.endText();

                    // mirror label on right edge
                    cs.beginText();
                    cs.setFont(font, 5);
                    cs.newLineAtOffset(W - 22, y + 1);
                    cs.showText("y=" + y);
                    cs.endText();
                }

                // ── Red vertical lines every 50 pt (X labels) ────────────────
                for (int x = 0; x <= (int) W; x += 50) {
                    cs.setStrokingColor(new Color(200, 0, 0, 100));
                    cs.moveTo(x, 0); cs.lineTo(x, H); cs.stroke();

                    cs.setNonStrokingColor(new Color(180, 0, 0));
                    cs.beginText();
                    cs.setFont(font, 5);
                    cs.newLineAtOffset(x + 1, 2);
                    cs.showText("x=" + x);
                    cs.endText();
                }

                // ── Black dots at (x,y) where current code places each field ──
                // These show WHERE text currently lands so you can compare to
                // where it SHOULD land on the template.
                float[][] currentPoints = {
                    // { x, y, labelOffset }
                    {450, 803},  // BOL number
                    {110, 726},  // shipper
                    {110, 700},  // dest1
                    {110, 686},  // dest2
                    {110, 672},  // dest3
                    {460, 700},  // date
                    {460, 686},  // PO
                    {403, 674},  // FREEZER
                    {403, 662},  // COOLER
                    {403, 650},  // OTHER
                    {136, 628},  // table row 1
                    {136, 412},  // total cases
                    {136, 394},  // time pickup
                    {136, 377},  // time delivery
                };
                cs.setNonStrokingColor(Color.BLACK);
                for (float[] p : currentPoints) {
                    // draw a small filled circle
                    float cx = p[0], cy = p[1], r = 2.5f;
                    cs.addRect(cx - r, cy - r, r * 2, r * 2);
                    cs.fill();
                    // label
                    cs.beginText();
                    cs.setFont(font, 5);
                    cs.newLineAtOffset(cx + 3, cy + 1);
                    cs.showText("(" + (int)cx + "," + (int)cy + ")");
                    cs.endText();
                }
            }

            doc.save(out);
            System.out.println("✓ Saved: " + out);
            System.out.println("Open calibration.pdf, zoom to 150%+, and read off the correct x,y for each field.");
            System.out.println("Blue lines = Y values. Red lines = X values. Black dots = current code positions.");
        }
    }
}
