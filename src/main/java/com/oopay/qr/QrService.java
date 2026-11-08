package com.oopay.qr;

import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import com.oopay.exception.PaymentException;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class QrService {
  public static int crc16(String text) {
    int crc = 0xffff;
    for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
      crc ^= (b & 255) << 8;
      for (int i = 0; i < 8; i++) crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
      crc &= 0xffff;
    }
    return crc;
  }

  private String tlv(String tag, String value) {
    if (value.length() > 99) throw new PaymentException("QR field is too long.");
    return tag + String.format("%02d", value.length()) + value;
  }

  public String build(
      String account, String name, String city, String mcc, BigDecimal amount, String reference) {
    String text =
        tlv("00", "01")
            + tlv("01", amount == null ? "11" : "12")
            + tlv("26", account)
            + tlv("52", mcc)
            + tlv("53", "050")
            + (amount == null ? "" : tlv("54", amount.setScale(2).toPlainString()))
            + tlv("58", "BD")
            + tlv("59", ascii(name, 25))
            + tlv("60", ascii(city, 15))
            + (reference == null || reference.isBlank() ? "" : tlv("62", ascii(reference, 40)))
            + "6304";
    return text + String.format("%04X", crc16(text));
  }

  private String ascii(String text, int length) {
    String a = text.replaceAll("[^ -~]", "");
    return a.substring(0, Math.min(length, a.length()));
  }

  public Map<String, String> parse(String text) {
    if (text == null
        || text.length() < 20
        || text.length() > 1024
        || !text.matches("[ -~]+")
        || !text.substring(text.length() - 8).startsWith("6304"))
      throw new PaymentException("This QR format is not supported.");
    String prefix = text.substring(0, text.length() - 4);
    if (!String.format("%04X", crc16(prefix)).equalsIgnoreCase(text.substring(text.length() - 4)))
      throw new PaymentException("QR checksum failed. Scan the code again.");
    Map<String, String> tags = new LinkedHashMap<>();
    int i = 0;
    try {
      while (i < text.length()) {
        String tag = text.substring(i, i + 2);
        int length = Integer.parseInt(text.substring(i + 2, i + 4));
        String value = text.substring(i + 4, i + 4 + length);
        if (tags.put(tag, value) != null) throw new IllegalArgumentException();
        i += 4 + length;
      }
    } catch (Exception e) {
      throw new PaymentException("The QR data is incomplete or invalid.");
    }
    if (!"01".equals(tags.get("00"))
        || !"050".equals(tags.get("53"))
        || !"BD".equals(tags.get("58"))
        || !Set.of("11", "12").contains(tags.getOrDefault("01", ""))
        || !tags.containsKey("26")) throw new PaymentException("Use a supported BDT demo QR code.");
    if ("12".equals(tags.get("01")) && !tags.containsKey("54"))
      throw new PaymentException("This dynamic QR is missing its amount.");
    if (tags.containsKey("54")) {
      try {
        BigDecimal a = new BigDecimal(tags.get("54"));
        if (a.signum() <= 0 || a.scale() > 2) throw new IllegalArgumentException();
      } catch (Exception e) {
        throw new PaymentException("The QR amount is invalid.");
      }
    }
    return tags;
  }

  public byte[] image(String text) {
    try {
      var matrix =
          new QRCodeWriter()
              .encode(text, BarcodeFormat.QR_CODE, 320, 320, Map.of(EncodeHintType.MARGIN, 2));
      var output = new ByteArrayOutputStream();
      MatrixToImageWriter.writeToStream(matrix, "PNG", output);
      return output.toByteArray();
    } catch (Exception e) {
      throw new PaymentException("Could not generate the QR image.");
    }
  }
}
