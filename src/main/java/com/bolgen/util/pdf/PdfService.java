package com.bolgen.util.pdf;

import com.bolgen.dto.BolGenerateRequest;
import com.bolgen.dto.LineItem;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Generates a filled Shipping Tally PDF by overlaying form values onto the
 * new_sample.pdf template (A4: 595 × 842 pt, PDFBox origin = bottom-left).
 *
 * COORDINATE TUNING: all x/y constants are centralised as private static finals
 * at the top of this class so they can be adjusted after visual inspection.
 */
@Slf4j
@Service
public class PdfService {

    // ── Classpath template ────────────────────────────────────────────────────
    private static final String TEMPLATE_PATH = "/templates/shipping_tally.pdf";

    // ── Copy labels (3 pages generated per BOL) ───────────────────────────────
    private static final String[] COPY_LABELS = {"SHIPPER COPY", "RECEIVER COPY", "RECORDS COPY"};

    // ── Fonts ─────────────────────────────────────────────────────────────────
    // (instantiated per document to avoid cross-document sharing issues)

    // ── BOL number (top-right, replaces pre-printed "No 44,310") ────────────────
    // White rect covers the entire "No 44,310" text; our BOL ID drawn in its place.
    // The "SHIPPING TALLY  No 44,310" title line sits at y≈782 (PDFBox bottom-left).
    private static final float BOL_COVER_X  = 444f;
    private static final float BOL_COVER_Y  = 776f;
    private static final float BOL_COVER_W  = 100f;
    private static final float BOL_COVER_H  = 16f;
    private static final float BOL_NUM_X    = 446f;
    private static final float BOL_NUM_Y    = 781f;

    // ── Header fields ─────────────────────────────────────────────────────────
    // Logo section (Southside + Coldfish) ends at y≈683.
    // SHIPPER row is immediately below the logo divider.
    private static final float SHIPPER_X    = 110f;
    private static final float SHIPPER_Y    = 655f;

    // DESTINATION label + DATE are on the same horizontal band (~y=621).
    // The three address fill-lines descend below that label.
    private static final float DEST1_X      = 110f;
    private static final float DEST1_Y      = 604f;
    private static final float DEST2_X      = 110f;
    private static final float DEST2_Y      = 589f;
    private static final float DEST3_X      = 110f;
    private static final float DEST3_Y      = 574f;

    private static final float DATE_X       = 460f;
    private static final float DATE_Y       = 621f;
    private static final float PO_X         = 460f;
    private static final float PO_Y         = 604f;

    // Checkbox marks for storage type (draws "X" inside the printed square)
    private static final float FREEZER_X    = 403f;
    private static final float FREEZER_Y    = 571f;
    private static final float COOLER_X     = 403f;
    private static final float COOLER_Y     = 557f;
    private static final float OTHER_X      = 403f;
    private static final float OTHER_Y      = 543f;

    // ── Table ─────────────────────────────────────────────────────────────────
    // Column X positions
    private static final float COL_LOT      = 16f;
    private static final float COL_QTY      = 136f;
    private static final float COL_PACKED   = 182f;
    private static final float COL_NET_WT   = 234f;
    private static final float COL_TOTAL    = 302f;
    private static final float COL_SIZE     = 370f;
    private static final float COL_DESC     = 424f;

    // First data row Y; each subsequent row is TABLE_ROW_H lower
    private static final float TABLE_ROW_START_Y = 510f;
    private static final float TABLE_ROW_H       = 17f;
    private static final int   TABLE_MAX_ROWS     = 12;

    // ── Summary row (Total Cases/Totes) ───────────────────────────────────────
    private static final float TOTAL_CASES_X  = 136f;
    private static final float TOTAL_CASES_Y  = 274f;
    private static final float TOTAL_WT_X     = 302f;
    private static final float TOTAL_WT_Y     = 274f;

    // ── Time fields ───────────────────────────────────────────────────────────
    private static final float TIME_PICKUP_X   = 136f;
    private static final float TIME_PICKUP_Y   = 240f;
    private static final float TIME_DELIVERY_X = 136f;
    private static final float TIME_DELIVERY_Y = 222f;

    // ── Checklist OK marks ────────────────────────────────────────────────────
    private static final float CHK_PACKING_X      = 225f;
    private static final float CHK_PACKING_Y      = 210f;
    private static final float CHK_LABELS_X        = 400f;
    private static final float CHK_LABELS_Y        = 210f;
    private static final float CHK_TEMP_X          = 225f;
    private static final float CHK_TEMP_Y          = 196f;
    private static final float CHK_COUNT_X         = 400f;
    private static final float CHK_COUNT_Y         = 196f;
    private static final float CHK_PACKAGING_X     = 225f;
    private static final float CHK_PACKAGING_Y     = 182f;
    private static final float CHK_MSC_X           = 400f;
    private static final float CHK_MSC_Y           = 182f;
    private static final float CHK_RECEIVED_X      = 18f;
    private static final float CHK_RECEIVED_Y      = 168f;

    // ── Carrier / Signature area ──────────────────────────────────────────────
    private static final float PCP_X           = 342f;
    private static final float PCP_Y           = 240f;
    private static final float SIGNATURE_X     = 342f;
    private static final float SIGNATURE_Y     = 215f;
    private static final float CARRIER_X       = 482f;
    private static final float CARRIER_Y       = 232f;
    private static final float DRIVER_X        = 482f;
    private static final float DRIVER_Y        = 199f;
    private static final float CONSIGNEE_X     = 482f;
    private static final float CONSIGNEE_Y     = 161f;

    // ── Truck temperature ─────────────────────────────────────────────────────
    private static final float TRUCK_TEMP_X    = 370f;
    private static final float TRUCK_TEMP_Y    = 152f;

    // ── Copy label (bottom of each page) ──────────────────────────────────────
    private static final float COPY_LABEL_X    = 240f;
    private static final float COPY_LABEL_Y    = 8f;

    @Value("${app.storage.generated-dir}")
    private String generatedDir;

    // ─────────────────────────────────────────────────────────────────────────

    public String generateBolPdf(BolGenerateRequest form, String bolNumber, Long companyId)
            throws IOException {

        InputStream templateStream = getClass().getResourceAsStream(TEMPLATE_PATH);
        if (templateStream == null) {
            throw new IOException("Shipping tally template not found on classpath: " + TEMPLATE_PATH);
        }

        Path outputDir = Paths.get(System.getProperty("user.dir"), generatedDir, String.valueOf(companyId));
        Files.createDirectories(outputDir);

        String fileName  = bolNumber + ".pdf";
        String outputPath = outputDir.resolve(fileName).toString();

        // ── Resolve formatting from request (with safe defaults) ─────────────
        int headerFontSize = (form.getFontSize() != null && form.getFontSize() >= 6)
                ? form.getFontSize() : 10;
        int tableFontSize  = Math.max(6, headerFontSize - 1);

        Color textColor = Color.BLACK;
        if (form.getTextColor() != null && form.getTextColor().matches("#[0-9a-fA-F]{6}")) {
            int rgb = Integer.parseInt(form.getTextColor().substring(1), 16);
            textColor = new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
        }

        try (PDDocument templateDoc = Loader.loadPDF(templateStream.readAllBytes());
             PDDocument outputDoc   = new PDDocument()) {

            for (String copyLabel : COPY_LABELS) {

                PDPage templatePage = templateDoc.getPage(0);
                PDPage page = outputDoc.importPage(templatePage);

                try (PDPageContentStream cs = new PDPageContentStream(
                        outputDoc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {

                    PDType1Font fontBold  = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
                    PDType1Font fontReg   = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

                    // ── BOL Number ──────────────────────────────────────────
                    // 1. White rectangle to cover pre-printed serial number
                    cs.setNonStrokingColor(Color.WHITE);
                    cs.addRect(BOL_COVER_X, BOL_COVER_Y, BOL_COVER_W, BOL_COVER_H);
                    cs.fill();
                    // 2. Our BOL number (always in user's chosen color)
                    cs.setNonStrokingColor(textColor);
                    drawText(cs, fontBold, 12, BOL_NUM_X, BOL_NUM_Y, bolNumber);

                    // ── Header ──────────────────────────────────────────────
                    drawText(cs, fontReg, headerFontSize, SHIPPER_X,  SHIPPER_Y,  safe(form.getShipper()));
                    drawText(cs, fontReg, headerFontSize, DEST1_X,    DEST1_Y,    safe(form.getDestinationLine1()));
                    drawText(cs, fontReg, headerFontSize, DEST2_X,    DEST2_Y,    safe(form.getDestinationLine2()));
                    drawText(cs, fontReg, headerFontSize, DEST3_X,    DEST3_Y,    safe(form.getDestinationLine3()));
                    drawText(cs, fontReg, headerFontSize, DATE_X,     DATE_Y,     safe(form.getDate()));
                    drawText(cs, fontReg, headerFontSize, PO_X,       PO_Y,       safe(form.getPo()));

                    // Storage type checkbox
                    if ("FREEZER".equalsIgnoreCase(form.getStorageType())) {
                        drawText(cs, fontBold, headerFontSize, FREEZER_X, FREEZER_Y, "X");
                    } else if ("COOLER".equalsIgnoreCase(form.getStorageType())) {
                        drawText(cs, fontBold, headerFontSize, COOLER_X, COOLER_Y, "X");
                    } else if ("OTHER".equalsIgnoreCase(form.getStorageType())) {
                        drawText(cs, fontBold, headerFontSize, OTHER_X, OTHER_Y, "X");
                    }

                    // ── Table rows ──────────────────────────────────────────
                    List<LineItem> items = form.getLineItems();
                    int rowCount = Math.min(items.size(), TABLE_MAX_ROWS);
                    for (int i = 0; i < rowCount; i++) {
                        LineItem item = items.get(i);
                        float rowY = TABLE_ROW_START_Y - (i * TABLE_ROW_H);

                        drawText(cs, fontReg, tableFontSize, COL_LOT,    rowY, safe(item.getLotNoMarking()));
                        drawText(cs, fontReg, tableFontSize, COL_QTY,    rowY, numStr(item.getQuantity()));
                        drawText(cs, fontReg, tableFontSize, COL_PACKED,  rowY, numStr(item.getPacked()));
                        drawText(cs, fontReg, tableFontSize, COL_NET_WT,  rowY, decStr(item.getNetWeightPerCase()));
                        drawText(cs, fontReg, tableFontSize, COL_TOTAL,   rowY, decStr(item.getTotalLb()));
                        drawText(cs, fontReg, tableFontSize, COL_SIZE,    rowY, safe(item.getSize()));
                        drawText(cs, fontReg, tableFontSize, COL_DESC,    rowY, safe(item.getDescription()));
                    }

                    // ── Summary row ─────────────────────────────────────────
                    drawText(cs, fontBold, tableFontSize, TOTAL_CASES_X, TOTAL_CASES_Y, numStr(form.getTotalCases()));
                    drawText(cs, fontBold, tableFontSize, TOTAL_WT_X,    TOTAL_WT_Y,    decStr(form.getTotalWeightLb()));

                    // ── Time fields ─────────────────────────────────────────
                    drawText(cs, fontReg, headerFontSize, TIME_PICKUP_X,   TIME_PICKUP_Y,   safe(form.getTimeOfPickUp()));
                    drawText(cs, fontReg, headerFontSize, TIME_DELIVERY_X, TIME_DELIVERY_Y, safe(form.getTimeOfDelivery()));

                    // ── Checklist ───────────────────────────────────────────
                    drawCheckMark(cs, fontBold, CHK_PACKING_X,   CHK_PACKING_Y,   form.isPackingIsClean());
                    drawCheckMark(cs, fontBold, CHK_LABELS_X,    CHK_LABELS_Y,    form.isLabelsApplied());
                    drawCheckMark(cs, fontBold, CHK_TEMP_X,      CHK_TEMP_Y,      form.isTempIsAcceptable());
                    drawCheckMark(cs, fontBold, CHK_COUNT_X,     CHK_COUNT_Y,     form.isCountAndWeight());
                    drawCheckMark(cs, fontBold, CHK_PACKAGING_X, CHK_PACKAGING_Y, form.isPackagingNotBroken());
                    drawCheckMark(cs, fontBold, CHK_MSC_X,       CHK_MSC_Y,       form.isMsc());
                    drawCheckMark(cs, fontBold, CHK_RECEIVED_X,  CHK_RECEIVED_Y,  form.isReceivedInGoodOrder());

                    // ── Carrier / Signature ─────────────────────────────────
                    drawText(cs, fontReg, tableFontSize, PCP_X,       PCP_Y,       safe(form.getPcpApproved()));
                    drawText(cs, fontReg, tableFontSize, SIGNATURE_X, SIGNATURE_Y, safe(form.getSignature()));
                    drawText(cs, fontReg, tableFontSize, CARRIER_X,   CARRIER_Y,   safe(form.getNameOfCarrier()));
                    drawText(cs, fontReg, tableFontSize, DRIVER_X,    DRIVER_Y,    safe(form.getDriversPrintNameSign()));
                    drawText(cs, fontReg, tableFontSize, CONSIGNEE_X, CONSIGNEE_Y, safe(form.getConsignee()));

                    // ── Truck temperature ───────────────────────────────────
                    drawText(cs, fontReg, headerFontSize, TRUCK_TEMP_X, TRUCK_TEMP_Y,
                            safe(form.getTruckTemperaturePreLoading()));

                    // ── Copy label (fixed small size, at bottom margin) ───────
                    cs.setNonStrokingColor(Color.BLACK);
                    drawText(cs, fontBold, 8, COPY_LABEL_X, COPY_LABEL_Y, copyLabel);
                }
            }

            outputDoc.save(outputPath);
            log.info("PDF generated: {}", outputPath);
        }

        return outputPath;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void drawText(PDPageContentStream cs, PDType1Font font, float size,
                          float x, float y, String text) throws IOException {
        if (text == null || text.isBlank()) return;
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
    }

    private void drawCheckMark(PDPageContentStream cs, PDType1Font font,
                                float x, float y, boolean checked) throws IOException {
        if (checked) {
            drawText(cs, font, 10, x, y, "X");
        }
    }

    private String safe(String s)          { return s != null ? s : ""; }
    private String numStr(Integer n)       { return n != null ? String.valueOf(n) : ""; }
    private String decStr(Double d)        { return d != null ? String.format("%.2f", d) : ""; }
}
