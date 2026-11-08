package com.oopay.receipt;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.lingala.zip4j.io.outputstream.ZipOutputStream;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.*;
import org.openpdf.text.pdf.*;

public final class DocumentSecurity {
  private DocumentSecurity() {}

  public static byte[] pdf(byte[] source, String accountNumber) {
    try (var output = new ByteArrayOutputStream()) {
      var reader = new PdfReader(source);
      var stamper = new PdfStamper(reader, output);
      stamper.setEncryption(accountNumber.getBytes(StandardCharsets.UTF_8),
          UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8),
          PdfWriter.ALLOW_PRINTING, PdfWriter.ENCRYPTION_AES_128);
      stamper.close();
      reader.close();
      return output.toByteArray();
    } catch (Exception e) { throw new IllegalStateException("Could not protect the document", e); }
  }

  public static byte[] zip(byte[] source, String filename, String accountNumber) {
    try (var output = new ByteArrayOutputStream()) {
      try (var zip = new ZipOutputStream(output, accountNumber.toCharArray())) {
        var entry = new ZipParameters();
        entry.setFileNameInZip(filename);
        entry.setEncryptFiles(true);
        entry.setEncryptionMethod(EncryptionMethod.AES);
        entry.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256);
        zip.putNextEntry(entry);
        zip.write(source);
        zip.closeEntry();
      }
      return output.toByteArray();
    } catch (IOException e) { throw new IllegalStateException("Could not protect the export", e); }
  }
}
