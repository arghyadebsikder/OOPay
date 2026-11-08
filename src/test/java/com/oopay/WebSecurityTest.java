package com.oopay;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.oopay.domain.*;
import com.oopay.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityTest {
  @Autowired org.springframework.web.context.WebApplicationContext context;

  @BeforeEach
  void configureMvc() {
    mvc =
        org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
            .apply(
                org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers
                    .springSecurity())
            .build();
  }

  @Autowired MockMvc mvc;
  @Autowired ReceiptRepository receipts;
  @Autowired PaymentTransactionRepository transactions;
  @Autowired UserRepository users;
  @Autowired MerchantRepository merchants;
  @Autowired LoanRepository loans;

  @ParameterizedTest
  @ValueSource(strings = {"/", "/login", "/register"})
  void publicPagesRender(String path) throws Exception {
    mvc.perform(get(path)).andExpect(status().isOk());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/app/dashboard",
        "/app/send",
        "/app/add-money",
        "/app/recharge",
        "/app/pay",
        "/app/bills",
        "/app/education",
        "/app/history",
        "/app/loans",
        "/app/loans/apply",
        "/app/qr/scan",
        "/app/qr/my",
        "/app/profile",
        "/app/contacts",
        "/app/notifications"
      })
  @WithMockUser(username = "01700000001", roles = "CUSTOMER")
  void customerPagesRender(String path) throws Exception {
    mvc.perform(get(path)).andExpect(status().isOk());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/admin/profile",
        "/admin/dashboard",
        "/admin/users",
        "/admin/accounts",
        "/admin/transactions",
        "/admin/loans",
        "/admin/merchants",
        "/admin/operators",
        "/admin/packages",
        "/admin/billers",
        "/admin/institutions",
        "/admin/fee-types",
        "/admin/charges",
        "/admin/loan-products",
        "/admin/reports",
        "/admin/ledger-check",
        "/admin/audit",
        "/admin/settings"
      })
  @WithMockUser(username = "01700000005", roles = "ADMIN")
  void adminPagesRender(String path) throws Exception {
    mvc.perform(get(path)).andExpect(status().isOk());
  }

  @Test
  void loginUsesSeedPasswordAndRoleRedirect() throws Exception {
    mvc.perform(
            post("/login")
                .with(csrf())
                .param("mobile", "01700000001")
                .param("password", "12345"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/app/dashboard"));
    mvc.perform(
            post("/login")
                .with(csrf())
                .param("mobile", "01700000005")
                .param("password", "DemoPass123!"))
        .andExpect(redirectedUrl("/admin/dashboard"));
  }

  @Test
  @WithMockUser(username = "01700000007", roles = "MERCHANT")
  void merchantHasWalletAccessButCannotEnterAdministration() throws Exception {
    mvc.perform(get("/app/dashboard")).andExpect(status().isOk());
    mvc.perform(get("/admin/settings")).andExpect(status().isForbidden());
    mvc.perform(post("/admin/settings").with(csrf()).param("maintenance", "true"))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(username = "01700000001", roles = "CUSTOMER")
  void customerCannotEnterAdminAndCsrfIsRequired() throws Exception {
    mvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
    mvc.perform(
            post("/app/send/review")
                .with(csrf().useInvalidToken())
                .param("recipient", "01700000002")
                .param("amount", "10"))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(username = "01700000001", roles = "CUSTOMER")
  void ownReceiptAndMinimalPublicVerification() throws Exception {
    var receipt =
        receipts.findAll().stream()
            .filter(r -> "Arghya Sikder".equals(r.getSnapshot().get("from")))
            .findFirst()
            .orElseThrow();
    mvc.perform(get("/app/receipt/" + receipt.getReceiptNo())).andExpect(status().isOk());
    mvc.perform(get("/app/receipt/" + receipt.getReceiptNo() + "/pdf"))
        .andExpect(status().isOk())
        .andExpect(content().contentType("application/pdf"));
    var verify =
        mvc.perform(get("/verify/" + receipt.getReceiptNo()))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(verify).doesNotContain("Arghya Sikder", "01700000001");
  }

  @Test
  @WithMockUser(username = "01700000004", roles = "CUSTOMER")
  void otherCustomersReceiptsAreForbidden() throws Exception {
    var r =
        receipts.findAll().stream()
            .filter(x -> "Arghya Sikder".equals(x.getSnapshot().get("from")))
            .findFirst()
            .orElseThrow();
    mvc.perform(get("/app/receipt/" + r.getReceiptNo())).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(username = "01700000005", roles = "ADMIN")
  void detailAndQrPagesRender() throws Exception {
    mvc.perform(get("/admin/users/" + users.findByMobile("01700000001").orElseThrow().getId()))
        .andExpect(status().isOk());
    mvc.perform(get("/admin/transactions/" + transactions.findAll().getFirst().getTrxId()))
        .andExpect(status().isOk());
    mvc.perform(get("/admin/merchants/" + merchants.findAll().getFirst().getId() + "/qr"))
        .andExpect(status().isOk());
  }

  @Test
  @WithMockUser(username = "01700000001", roles = "CUSTOMER")
  void reviewPinAndSuccessPagesRender() throws Exception {
    var result =
        mvc.perform(
                post("/app/send/review")
                    .with(csrf())
                    .param("recipient", "01700000002")
                    .param("amount", "20"))
            .andExpect(status().is3xxRedirection())
            .andReturn();
    var session = (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession();
    String url = result.getResponse().getRedirectedUrl();
    mvc.perform(get(url).session(session)).andExpect(status().isOk());
    mvc.perform(get(url.replace("/review?", "/pin?")).session(session)).andExpect(status().isOk());
    String token = url.substring(url.indexOf("token=") + 6);
    var paid =
        mvc.perform(
                post("/app/send/confirm")
                    .session(session)
                    .with(csrf())
                    .param("token", token)
                    .param("pin", "12345"))
            .andExpect(status().is3xxRedirection())
            .andReturn();
    assertThat(paid.getResponse().getRedirectedUrl()).contains("/done?trx=");
    mvc.perform(get(paid.getResponse().getRedirectedUrl()).session(session))
        .andExpect(status().isOk());
  }
}
