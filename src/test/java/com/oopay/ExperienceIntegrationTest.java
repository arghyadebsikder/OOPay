package com.oopay;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.oopay.repository.*;
import com.oopay.service.UserService;
import com.oopay.web.Pagination;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@ActiveProfiles("test")
class ExperienceIntegrationTest {
  @Autowired org.springframework.web.context.WebApplicationContext context;
  @Autowired UserRepository users;
  @Autowired AccountRepository accounts;
  @Autowired InstitutionRepository institutions;
  @Autowired ReceiptRepository receipts;
  @Autowired UserService service;
  MockMvc mvc;

  @BeforeEach void setup() {
    mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
        .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity()).build();
  }

  @Test void demoAccountsAndUniversityAreMigrated() {
    assertThat(users.findByRole("AUDITOR")).isEmpty();
    assertThat(users.findAll().stream().filter(u -> u.getMobile().matches("0170000000[1-7]") && "CUSTOMER".equals(u.getRole()))).hasSize(5);
    assertThat(users.findByMobile("01700000007").orElseThrow().getRole()).isEqualTo("MERCHANT");
    assertThat(accounts.findByUserId(users.findByMobile("01700000007").orElseThrow().getId()).orElseThrow().getAccountNo()).isEqualTo("100000000013");
    assertThat(institutions.findAll()).anyMatch(i -> i.getName().equals("Daffodil International University"));
  }

  @Test void walletPasswordIsRejectedAndPinIsAccepted() throws Exception {
    mvc.perform(post("/login").with(csrf()).param("mobile","01700000002").param("password","DemoPass123!"))
        .andExpect(redirectedUrl("/login?error"));
    mvc.perform(post("/login").with(csrf()).param("mobile","01700000002").param("password","12345"))
        .andExpect(redirectedUrl("/app/dashboard"));
    mvc.perform(post("/login").with(csrf()).param("mobile","01700000007").param("password","12345"))
        .andExpect(redirectedUrl("/app/dashboard"));
    mvc.perform(post("/login").with(csrf()).param("mobile","01700000005").param("password","12345"))
        .andExpect(redirectedUrl("/login?error"));
  }

  @Test @WithMockUser(username="01700000001",roles="CUSTOMER")
  void pdfNeedsAccountNumberAndDownloadHasTimestamp() throws Exception {
    var bytes = mvc.perform(get("/app/statement")).andExpect(status().isOk())
        .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.matchesPattern("attachment; filename=\"oopay-statement_\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}-\\d{3}_BDT.pdf\"")))
        .andReturn().getResponse().getContentAsByteArray();
    assertThatThrownBy(() -> new org.openpdf.text.pdf.PdfReader(bytes)).isInstanceOf(Exception.class);
    var reader = new org.openpdf.text.pdf.PdfReader(bytes,"100000000001".getBytes(StandardCharsets.UTF_8));
    assertThat(reader.isEncrypted()).isTrue(); assertThat(reader.getNumberOfPages()).isPositive(); reader.close();
  }

  @Test @WithMockUser(username="01700000001",roles="CUSTOMER")
  void csvIsInsideAnAccountProtectedAesZip() throws Exception {
    byte[] data = mvc.perform(get("/app/history.csv")).andExpect(status().isOk())
        .andExpect(content().contentType("application/zip")).andReturn().getResponse().getContentAsByteArray();
    try (var zip = new net.lingala.zip4j.io.inputstream.ZipInputStream(new java.io.ByteArrayInputStream(data), "100000000001".toCharArray())) {
      var entry = zip.getNextEntry(); assertThat(entry.isEncrypted()).isTrue();
      assertThat(entry.getFileName()).startsWith("oopay-transactions_").endsWith(".csv");
      assertThat(new String(zip.readAllBytes(),StandardCharsets.UTF_8)).contains("TrxID,Date,Type");
    }
  }

  @Test @WithMockUser(username="01700000001",roles="CUSTOMER")
  void dynamicPersonalQrCannotHaveItsAmountOverriddenBySender() throws Exception {
    var image = mvc.perform(get("/app/qr/my.png").param("amount","5000")).andExpect(status().isOk())
        .andReturn().getResponse().getContentAsByteArray();
    var buffered = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(image));
    var bitmap = new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(new com.google.zxing.client.j2se.BufferedImageLuminanceSource(buffered)));
    String payload = new com.google.zxing.MultiFormatReader().decode(bitmap).getText();
    // A different sender scans the QR; the server trusts the encoded amount, not their input.
    mvc.perform(post("/app/qr/review").with(user("01700000002").roles("CUSTOMER")).with(csrf()).param("payload",payload).param("amount","1"))
        .andExpect(status().is3xxRedirection()).andDo(result -> {
          var flows = (java.util.Map<?,?>) result.getRequest().getSession().getAttribute("flows");
          var request = (com.oopay.payment.TransactionRequest) flows.values().iterator().next();
          assertThat(request.amount()).isEqualByComparingTo("5000");
        });
    mvc.perform(get("/app/qr/my.png").param("amount","-1")).andExpect(status().is4xxClientError());
  }

  @Test @WithMockUser(username="01700000007",roles="MERCHANT")
  void merchantCannotDownloadOtherWalletDocuments() throws Exception {
    var receipt = receipts.findAll().stream().filter(r -> "Arghya Sikder".equals(r.getSnapshot().get("from")) && !"North End Coffee".equals(r.getSnapshot().get("to"))).findFirst().orElseThrow();
    mvc.perform(get("/app/receipt/"+receipt.getReceiptNo()+"/pdf")).andExpect(status().isForbidden());
  }

  @Test void paginationWindowsShowTenRealPagesAndReachLastPage() {
    var pages = new Pagination();
    assertThat(pages.numbers(30,0)).containsExactly(0,1,2,3,4,5,6,7,8,9);
    assertThat(pages.numbers(30,29)).hasSize(10).endsWith(29);
    assertThat(pages.numbers(3,0)).containsExactly(0,1,2);
  }

  @Test void googleUsesLinkedSubjectAndDoesNotAllowUnknownIdentities() {
    assertThatThrownBy(() -> service.googleLogin("unlinked-google-subject")).isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);
    var customer = users.findByMobile("01700000006").orElseThrow();
    service.linkGoogle(customer.getId(),"experience-google-subject");
    assertThat(service.googleLogin("experience-google-subject").getId()).isEqualTo(customer.getId());
    assertThatThrownBy(() -> service.linkGoogle(users.findByMobile("01700000007").orElseThrow().getId(),"experience-google-subject"))
        .isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);
  }
}
