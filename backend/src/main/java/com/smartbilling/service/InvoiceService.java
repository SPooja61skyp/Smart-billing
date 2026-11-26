package com.smartbilling.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smartbilling.dto.BillItemResponse;
import com.smartbilling.dto.BillResponse;
import com.smartbilling.exception.InvoiceGenerationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class InvoiceService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
                    .withZone(ZoneId.of("Asia/Kolkata"));

    private final BillingService billingService;
    private final String shopName;
    private final String shopAddress;

    public InvoiceService(
            BillingService billingService,
            @Value("${app.shop.name}") String shopName,
            @Value("${app.shop.address}") String shopAddress
    ) {
        this.billingService = billingService;
        this.shopName = shopName;
        this.shopAddress = shopAddress;
    }

    public byte[] generate(Long billId, String email) {
        // Reuse billing's ownership check before generating any PDF.
        BillResponse bill = billingService.getById(billId, email);

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Document document = new Document(
                PageSize.A4,
                36,
                36,
                36,
                36
        );

        try {
            PdfWriter.getInstance(document, output);

            document.addTitle("Invoice " + bill.id());
            document.addAuthor(shopName);
            document.open();

            addHeading(document, bill);
            addItems(document, bill);
            addTotals(document, bill);

            Paragraph footer = new Paragraph(
                    "Thank you for shopping with us!",
                    new Font(Font.HELVETICA, 10)
            );
            footer.setSpacingBefore(18);
            document.add(footer);

            document.close();

            return output.toByteArray();
        } catch (DocumentException exception) {
            throw new InvoiceGenerationException(exception);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private void addHeading(
            Document document,
            BillResponse bill
    ) throws DocumentException {

        Font titleFont = new Font(
                Font.HELVETICA,
                18,
                Font.BOLD
        );

        Font normalFont = new Font(Font.HELVETICA, 10);

        document.add(new Paragraph(shopName, titleFont));
        document.add(new Paragraph(shopAddress, normalFont));

        Paragraph invoiceTitle = new Paragraph(
                "SALES INVOICE - DEMO",
                new Font(Font.HELVETICA, 13, Font.BOLD)
        );
        invoiceTitle.setSpacingBefore(15);
        invoiceTitle.setSpacingAfter(8);
        document.add(invoiceTitle);

        document.add(new Paragraph(
                "Invoice number: INV-" + bill.id(),
                normalFont
        ));

        document.add(new Paragraph(
                "Date: " + DATE_FORMAT.format(bill.billDate()) + " IST",
                normalFont
        ));

        document.add(new Paragraph(
                "Cashier ID: " + bill.cashierId(),
                normalFont
        ));

        document.add(new Paragraph(
                "Currency: INR",
                normalFont
        ));
    }

    private void addItems(
            Document document,
            BillResponse bill
    ) throws DocumentException {

        PdfPTable table = new PdfPTable(8);

        table.setWidthPercentage(100);
        table.setSpacingBefore(18);
        table.setSpacingAfter(15);

        table.setWidths(new float[]{
                3.2f, 0.6f, 1.1f, 1.1f,
                1.2f, 0.8f, 1.1f, 1.2f
        });

        table.setHeaderRows(1);
        table.setSplitRows(true);
        table.setSplitLate(false);

        String[] headers = {
                "Product",
                "Qty",
                "Unit price",
                "Discount",
                "Taxable",
                "GST %",
                "GST",
                "Total"
        };

        for (String header : headers) {
            addHeader(table, header);
        }

        for (BillItemResponse item : bill.items()) {
            BigDecimal taxableAmount =
                    item.subtotal().subtract(item.discount());

            addCell(
                    table,
                    item.productName() + "\n" + item.barcode(),
                    Element.ALIGN_LEFT
            );

            addCell(
                    table,
                    String.valueOf(item.quantity()),
                    Element.ALIGN_RIGHT
            );

            addCell(table, amount(item.price()), Element.ALIGN_RIGHT);
            addCell(table, amount(item.discount()), Element.ALIGN_RIGHT);
            addCell(table, amount(taxableAmount), Element.ALIGN_RIGHT);
            addCell(table, amount(item.gstPercent()), Element.ALIGN_RIGHT);
            addCell(table, amount(item.gstAmount()), Element.ALIGN_RIGHT);
            addCell(table, amount(item.lineTotal()), Element.ALIGN_RIGHT);
        }

        document.add(table);
    }

    private void addTotals(
            Document document,
            BillResponse bill
    ) throws DocumentException {

        PdfPTable totals = new PdfPTable(2);

        totals.setWidthPercentage(55);
        totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totals.setWidths(new float[]{2, 1});

        addTotal(totals, "Subtotal", bill.subtotal());
        addTotal(totals, "Discount", bill.discount());

        addTotal(
                totals,
                "Taxable amount",
                bill.subtotal().subtract(bill.discount())
        );

        addTotal(totals, "GST total", bill.gstTotal());
        addTotal(totals, "Grand total (INR)", bill.grandTotal());

        document.add(totals);
    }

    private void addHeader(PdfPTable table, String text) {
        Font font = new Font(Font.HELVETICA, 8, Font.BOLD);

        PdfPCell cell = new PdfPCell(new Phrase(text, font));

        cell.setBackgroundColor(new Color(230, 235, 240));
        cell.setPadding(6);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        table.addCell(cell);
    }

    private void addCell(
            PdfPTable table,
            String text,
            int alignment
    ) {
        Font font = new Font(Font.HELVETICA, 8);

        PdfPCell cell = new PdfPCell(new Phrase(text, font));

        cell.setPadding(5);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        table.addCell(cell);
    }

    private void addTotal(
            PdfPTable table,
            String label,
            BigDecimal value
    ) {
        addCell(table, label, Element.ALIGN_LEFT);
        addCell(table, amount(value), Element.ALIGN_RIGHT);
    }

    private String amount(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}