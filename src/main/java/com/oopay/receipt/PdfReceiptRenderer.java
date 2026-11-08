package com.oopay.receipt;

import com.oopay.domain.*;
import com.oopay.qr.QrService;
import com.oopay.util.Display;
import java.awt.Color;
import java.io.*;
import java.math.BigDecimal;
import java.util.List;
import org.openpdf.text.*;
import org.openpdf.text.pdf.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PdfReceiptRenderer implements ReceiptRenderer {
  private final QrService qr;
  private final String baseUrl;

  public PdfReceiptRenderer(QrService qr, @Value("${oopay.base-url}") String baseUrl) {
    this.qr = qr;
    this.baseUrl = baseUrl;
  }

  private Font font(float size, boolean bold) {
    return new Font(Font.HELVETICA, size, bold ? Font.BOLD : Font.NORMAL, new Color(11, 42, 63));
  }

  public byte[] render(Receipt receipt) {
    try {
      var out = new ByteArrayOutputStream();
      Document doc = new Document(PageSize.A4, 48, 48, 48, 45);
      PdfWriter writer = PdfWriter.getInstance(doc, out);
      doc.open();
      var s = receipt.getSnapshot();
      doc.add(new Paragraph("OOPay   /   Receipt", font(25, true)));
      doc.add(new Paragraph("DEMO  |  " + receipt.getReceiptNo(), font(10, false)));
      doc.add(new Paragraph("\n" + s.get("type"), font(16, true)));
      PdfPTable table = new PdfPTable(2);
      table.setWidthPercentage(100);
      table.setSpacingBefore(24);
      for (String[] row :
          new String[][] {
            {"Transaction ID", s.get("trxId")},
            {"Date (Asia/Dhaka)", s.get("date")},
            {"Status", s.get("status")},
            {"From", s.get("from") + "  " + s.get("fromNumber")},
            {"To", s.get("to") + "  " + s.get("toNumber")},
            {"Amount", "BDT " + s.get("amount")},
            {"Fee", "BDT " + s.get("fee")},
            {"Total debit", "BDT " + s.get("total")}
          }) row(table, row[0], row[1]);
      s.forEach(
          (k, v) -> {
            if (k.startsWith("detail:")) row(table, k.substring(7), v);
          });
      if (!s.getOrDefault("note", "").isBlank()) row(table, "Note", s.get("note"));
      if (!s.getOrDefault("reference", "").isBlank()) row(table, "Reference", s.get("reference"));
      doc.add(table);
      doc.add(new Paragraph("\n" + s.get("words"), font(11, false)));
      Image seal = Image.getInstance(DemoSeal.image(), null);
      seal.scaleAbsolute(110, 110);
      seal.setAlignment(Element.ALIGN_RIGHT);
      doc.add(seal);
      Image verification =
          Image.getInstance(qr.image(baseUrl + "/verify/" + receipt.getReceiptNo()));
      verification.scaleAbsolute(65, 65);
      doc.add(verification);
      doc.add(
          new Paragraph(
              "Verify this demo record using the QR code.\n\n"
                  + "System generated demo receipt for an academic project. No real money was"
                  + " transferred.",
              font(9, false)));
      PdfContentByte under = writer.getDirectContentUnder();
      ColumnText.showTextAligned(
          under,
          Element.ALIGN_CENTER,
          new Phrase("DEMO", new Font(Font.HELVETICA, 110, Font.BOLD, new Color(232, 246, 254))),
          300,
          420,
          35);
      doc.close();
      return out.toByteArray();
    } catch (Exception e) {
      throw new IllegalStateException("Could not render receipt PDF", e);
    }
  }

  private void row(PdfPTable table, String key, String value) {
    for (String text : new String[] {key, value == null ? "" : value}) {
      PdfPCell cell = new PdfPCell(new Phrase(text, font(10, false)));
      cell.setPadding(10);
      cell.setBorderColor(new Color(224, 242, 254));
      table.addCell(cell);
    }
  }

  public byte[] statement(
      String name,
      List<PaymentTransaction> items,
      java.util.UUID accountId,
      BigDecimal opening,
      BigDecimal closing) {
    try {
      var out = new ByteArrayOutputStream();
      Document doc = new Document(PageSize.A4, 36, 36, 40, 85);
      PdfWriter writer = PdfWriter.getInstance(doc, out);
      writer.setPageEvent(
          new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter w, Document d) {
              try {
                Image seal = Image.getInstance(DemoSeal.image(), null);
                seal.scaleAbsolute(55, 55);
                seal.setAbsolutePosition(500, 20);
                w.getDirectContent().addImage(seal);
                ColumnText.showTextAligned(
                    w.getDirectContent(),
                    Element.ALIGN_LEFT,
                    new Phrase(
                        "Academic demo. No real money was transferred.  |  Page "
                            + w.getPageNumber(),
                        font(8, false)),
                    36,
                    35,
                    0);
              } catch (Exception ex) {
                throw new IllegalStateException(ex);
              }
            }
          });
      doc.open();
      doc.add(new Paragraph("OOPay / Account statement", font(23, true)));
      doc.add(
          new Paragraph(
              name
                  + "\nOpening balance: BDT "
                  + opening
                  + "    Closing balance: BDT "
                  + closing
                  + "\n ",
              font(10, false)));
      PdfPTable t = new PdfPTable(new float[] {2, 2, 3, 2});
      t.setWidthPercentage(100);
      for (String h : List.of("Date", "TrxID", "Type / status", "Amount (BDT)"))
        t.addCell(new Phrase(h, font(9, true)));
      t.setHeaderRows(1);
      for (var p : items) {
        for (String value :
            List.of(
                new Display().date(p.getCreatedAt()),
                p.getTrxId(),
                p.getType().getLabel() + " / " + p.getStatus(),
                (p.getToAccountId().equals(accountId) ? "+" : "-")
                    + (p.getToAccountId().equals(accountId)
                            ? p.getAmount()
                            : p.getAmount().add(p.getFee()))
                        .toPlainString())) {
          PdfPCell c = new PdfPCell(new Phrase(value, font(8, false)));
          c.setPadding(7);
          t.addCell(c);
        }
      }
      doc.add(t);
      doc.close();
      return out.toByteArray();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
